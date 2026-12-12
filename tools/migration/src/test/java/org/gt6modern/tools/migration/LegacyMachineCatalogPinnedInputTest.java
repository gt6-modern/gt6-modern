// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;

class LegacyMachineCatalogPinnedInputTest {

    private static final List<String> METADATA = List.of(
        "migration/generated/legacy-inventory.json",
        "migration/generated/material-catalog.json",
        "migration/generated/energy-transport-cover-catalog.json"
    );
    private static final String LOADER =
        "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";

    private static final String WOOD_LOADER =
        "src/main/java/gregapi/load/LoaderWoodDictionary.java";

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }

    @Test
    void generationUsesPinnedLoaderAcrossLfCrlfAndDirtyWorkingTree(@TempDir(cleanup = CleanupMode.NEVER) Path temp)
            throws IOException {
        Path repoRoot = Path.of(System.getProperty("gt6modern.repoRoot"));
        Path legacyRoot = repoRoot.resolve("legacy-reference");
        String commit = BlobDigestTestSupport.legacyCommit(repoRoot);

        Path fixture = temp.resolve("fixture");
        PinnedInputFixtures.copyMetadata(repoRoot, fixture, METADATA);
        PinnedInputFixtures.clonePinnedBlobs(
            legacyRoot, fixture.resolve("legacy-reference"), commit, List.of(LOADER, WOOD_LOADER));

        Path loader = fixture.resolve("legacy-reference").resolve(LOADER);
        byte[] pinned = Files.readAllBytes(loader);
        Path woodLoader = fixture.resolve("legacy-reference").resolve(WOOD_LOADER);
        byte[] pinnedWoods = Files.readAllBytes(woodLoader);
        byte[] lfBytes = PinnedInputFixtures.withLineEndings(pinned, "\n");
        byte[] crlfBytes = PinnedInputFixtures.withLineEndings(pinned, "\r\n");
        assertTrue(new String(crlfBytes, StandardCharsets.UTF_8).contains("\r"),
            "CRLF fixture must contain carriage returns");
        assertNotEquals(new String(lfBytes, StandardCharsets.UTF_8),
            new String(crlfBytes, StandardCharsets.UTF_8),
            "LF and CRLF fixture bytes must differ");

        // Baseline is the real repo's generator output on the untouched checkout.
        var expected = LegacyMachineCatalogGenerator.generate(repoRoot);

        Files.write(loader, lfBytes);
        Files.write(woodLoader, PinnedInputFixtures.withLineEndings(pinnedWoods, "\n"));
        assertEquals(expected.files(), LegacyMachineCatalogGenerator.generate(fixture).files(),
            "LF checkout must not change generated output");

        Files.write(loader, crlfBytes);
        Files.write(woodLoader, PinnedInputFixtures.withLineEndings(pinnedWoods, "\r\n"));
        assertEquals(expected.files(), LegacyMachineCatalogGenerator.generate(fixture).files(),
            "CRLF working-tree bytes must not change generated output");

        // Destructive dirty write: if working-tree bytes leaked into the parse
        // or vocabulary precheck, generation would change or fail here.
        Files.writeString(loader, "dirty working tree sentinel\n", StandardCharsets.UTF_8);
        Files.writeString(woodLoader, "dirty wood identity sentinel\n", StandardCharsets.UTF_8);
        assertEquals(expected.files(), LegacyMachineCatalogGenerator.generate(fixture).files(),
            "Dirty working-tree machine and wood loaders must not change generated output");
    }
    @Test void chestLockerPinnedTemplatesRejectInputAndRecipeDrift() throws Exception {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        List<String> lines;
        try (var blobs = LegacyGitBlobDigests.open(root.resolve("legacy-reference"))) {
            lines = new String(blobs.content(BlobDigestTestSupport.legacyCommit(root), LOADER), StandardCharsets.UTF_8)
                .lines().toList();
        }
        var verify = LegacyMachineCatalogGenerator.class.getDeclaredMethod("verifyChestLockerTemplates", List.class);
        verify.setAccessible(true);
        verify.invoke(null, lines);
        var replacements = java.util.Map.of(
            "NBT_INV_SIZE, 54", "NBT_INV_SIZE, 53",
            "OP.ring.dat(aMat)", "OP.plate.dat(aMat)",
            "\"sPw\"", "\"wPs\"",
            "aRegistry.getItem(aID)", "aRegistry.getItem(500+aID)",
            "OD.craftingLeather", "OD.itemLeatherTreated",
            "OP.casingMachine.dat(aMat)", "OP.casingSmall.dat(aMat)");
        for (var replacement : replacements.entrySet()) {
            var changed = new java.util.ArrayList<>(lines);
            int index = lines.get(131).contains(replacement.getKey()) ? 131 : 137;
            assertTrue(changed.get(index).contains(replacement.getKey()), replacement.getKey());
            changed.set(index, changed.get(index).replace(replacement.getKey(), replacement.getValue()));
            var failure = org.junit.jupiter.api.Assertions.assertThrows(java.lang.reflect.InvocationTargetException.class,
                () -> verify.invoke(null, changed), replacement.getKey());
            assertTrue(failure.getCause() instanceof IllegalArgumentException, replacement.getKey());
        }
        var offsets = new java.util.HashSet<Integer>();
        for (String line : lines.subList(185, 245)) {
            var args = line.substring(line.indexOf('(') + 1, line.lastIndexOf(')')).split(",");
            assertEquals(10, args.length);
            assertTrue(offsets.add(Integer.parseInt(args[6].trim())));
        }
        assertEquals(java.util.stream.IntStream.range(0, 60).boxed().collect(java.util.stream.Collectors.toSet()), offsets);
    }

    @Test void hopperTemplatesPinLevelZeroSourceSlotsAndBothCraftingPatterns() throws Exception {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot")); List<String> lines;
        try (var blobs = LegacyGitBlobDigests.open(root.resolve("legacy-reference"))) {
            lines = new String(blobs.content(BlobDigestTestSupport.legacyCommit(root), LOADER), StandardCharsets.UTF_8).lines().toList();
        }
        var verify = LegacyMachineCatalogGenerator.class.getDeclaredMethod("verifyHopperTemplates", List.class);
        verify.setAccessible(true); verify.invoke(null, lines);
        for (int index : new int[]{144, 145}) {
            var tokens = new java.util.ArrayList<>(List.of("16, aMachine", "NBT_MATERIAL, aMat", "aHardness",
                "aResistance", "aHopperSize", "OP.plate.dat(aMat)", "OP.plateCurved.dat(aMat)", "OD.craftingChest"));
            tokens.addAll(index == 144 ? List.of("8000+aID", "MultiTileEntityHopper", "PwP", " Xh", "Math.max(1")
                : List.of("8200+aID", "MultiTileEntityQueueHopper", "PCP", "wXh", "Math.max(2"));
            for (String token : tokens) {
                var changed = new java.util.ArrayList<>(lines);
                assertTrue(changed.get(index).contains(token), token);
                changed.set(index, changed.get(index).replace(token, "DRIFT"));
                var failure = org.junit.jupiter.api.Assertions.assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> verify.invoke(null, changed), token);
                assertTrue(failure.getCause() instanceof IllegalArgumentException, token);
            }
            var changed = new java.util.ArrayList<>(lines);
            changed.set(index, changed.get(index).replaceFirst("class\\s*,\\s*0", "class, 1"));
            org.junit.jupiter.api.Assertions.assertThrows(java.lang.reflect.InvocationTargetException.class,
                () -> verify.invoke(null, changed));
        }
        int[] expectedSlots = {1,4,6,6,18,4,5,9,4,3,5,9,12,14,27,36,2,27,6,7,8,4,3,5,8,7,36,9,36,36,18,27,36,36,36,27,36,3,4,6,9,36,18,7,9,18,6,2,27,8,36,12,12,9,6,27,5,4,5,36};
        var seen = new java.util.HashSet<Integer>();
        for (String line : lines.subList(185, 245)) {
            String[] args = line.substring(line.indexOf('(') + 1, line.lastIndexOf(')')).split(",");
            assertEquals(10, args.length); int offset = Integer.parseInt(args[6].trim());
            assertTrue(seen.add(offset)); assertEquals(expectedSlots[offset], Integer.parseInt(args[9].trim()), line);
        }
        assertEquals(60, seen.size());
        assertTrue(lines.get(100).replaceAll("\\s+", "").contains("Block.soundTypeMetal,TOOL_wrench,0,0,15,F,F"));
    }

    @Test void hoppersInheritPerSlotGarbageExplosionAndKeepSourceFacingAndInventoryRules() throws Exception {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        try (var blobs = LegacyGitBlobDigests.open(root.resolve("legacy-reference"))) {
            String commit = BlobDigestTestSupport.legacyCommit(root);
            java.util.function.Function<String, String> source = path -> {
                try { return new String(blobs.content(commit, "src/main/java/" + path + ".java"), StandardCharsets.UTF_8).replaceAll("\\s+", ""); }
                catch (IOException failure) { throw new java.io.UncheckedIOException(failure); }
            };
            String hopper = source.apply("gregtech/tileentity/inventories/MultiTileEntityHopper");
            String queue = source.apply("gregtech/tileentity/inventories/MultiTileEntityQueueHopper");
            for (String body : List.of(hopper, queue)) {
                assertTrue(body.contains("extendsTileEntityBase09FacingSingle"));
                assertTrue(!body.contains("onExploded("));
                assertTrue(body.contains("allowCovers(byteaSide){returnSIDES_TOP[aSide];}"));
                assertTrue(body.contains("getDefaultSide(){returnSIDE_BOTTOM;}"));
                assertTrue(body.contains("getValidSides(){returnSIDES_VALID;}"));
                assertTrue(body.contains("useInversePlacementRotation(){returnT;}"));
                assertTrue(body.contains("mMaterial.contains(TD.Properties.GLOWING)"));
            }
            assertTrue(hopper.contains("getAccessibleSlotsFromSide2(byteaSide){returnUT.Code.getAscendingArray(invsize());}"));
            assertTrue(hopper.contains("returnmMode<=0?64:mMode*Math.max(1,64/mMode);"));
            assertTrue(queue.contains("getAccessibleSlotsFromSide2(byteaSide){returnnewint[]{0,invsize()-1};}"));
            assertTrue(queue.contains("canInsertItem2(intaSlot,ItemStackaStack,byteaSide){returnaSlot==0;}"));
            assertTrue(queue.contains("returnaSlot==invsize()-1&&(mLock||aSide!=mFacing);"));
            String inventory = source.apply("gregapi/tileentity/base/TileEntityBase05Inventories");
            assertTrue(inventory.contains("for(inti=0;i<mInventory.length;i++)if(RNGSUS.nextInt(3)!=0)GarbageGT.trash(mInventory,i);setToAir();"));
            assertTrue(inventory.contains("keepSlot(intaSlot){returnF;}"));
            String garbage = source.apply("gregapi/data/CS");
            assertTrue(garbage.contains("GARBAGE_ITEMS"));
            assertTrue(garbage.contains("GARBAGE_MAP_ITEMS"));
        }
    }

    @Test void drawerMassPinnedTemplatesRejectIdentityMaterialStrengthAndRecipeDrift() throws Exception {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot")); List<String> lines;
        try (var blobs = LegacyGitBlobDigests.open(root.resolve("legacy-reference"))) {
            lines = new String(blobs.content(BlobDigestTestSupport.legacyCommit(root), LOADER), StandardCharsets.UTF_8).lines().toList();
        }
        var verify = LegacyMachineCatalogGenerator.class.getDeclaredMethod("verifyDrawerMassTemplates", List.class);
        verify.setAccessible(true); verify.invoke(null, lines);
        for (int index : new int[]{139, 140}) {
            var tokens = new java.util.ArrayList<>(List.of("aMat.mToolQuality", "16, aMachine", "NBT_MATERIAL, aMat",
                "aHardness", "aResistance", "OP.screw.dat(aMat)", "aRegistry.getItem(aID)"));
            tokens.addAll(index == 139 ? List.of("4000+aID", "MultiTileEntityDrawerQuad", "CTC", "TdT")
                : List.of("6000+aID", "MultiTileEntityMassStorageStandard", "TCT", "wMd", "OP.casingMachine.dat(aMat)"));
            for (String token : tokens) {
                var changed = new java.util.ArrayList<>(lines);
                assertTrue(changed.get(index).contains(token), token);
                changed.set(index, changed.get(index).replace(token, "DRIFT"));
                var failure = org.junit.jupiter.api.Assertions.assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> verify.invoke(null, changed), "line " + (index + 1) + "/" + token);
                assertTrue(failure.getCause() instanceof IllegalArgumentException, token);
            }
        }
    }

    @Test void drawerMassRuntimeDefaultsKeepSourceSlotStackFacingFireAndExplosionContracts() throws Exception {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        try (var blobs = LegacyGitBlobDigests.open(root.resolve("legacy-reference"))) {
            String commit = BlobDigestTestSupport.legacyCommit(root);
            java.util.function.Function<String, String> source = path -> {
                try { return new String(blobs.content(commit, "src/main/java/" + path + ".java"), StandardCharsets.UTF_8).replaceAll("\\s+", ""); }
                catch (IOException failure) { throw new java.io.UncheckedIOException(failure); }
            };
            String drawer = source.apply("gregtech/tileentity/inventories/MultiTileEntityDrawerQuad");
            String standard = source.apply("gregtech/tileentity/inventories/MultiTileEntityMassStorageStandard");
            String mass = source.apply("gregapi/tileentity/inventories/MultiTileEntityMassStorage");
            String inventory = source.apply("gregapi/tileentity/base/TileEntityBase05Inventories");
            String facing = source.apply("gregapi/tileentity/base/TileEntityBase09FacingSingle");
            String paint = source.apply("gregapi/tileentity/base/TileEntityBase07Paintable");
            assertTrue(drawer.contains("extendsTileEntityBase09FacingSingle"));
            assertTrue(drawer.contains("getDefaultInventory(NBTTagCompoundaNBT){returnnewItemStack[144];}"));
            assertTrue(inventory.contains("getInventoryStackLimit(){return64;}"));
            assertTrue(!drawer.contains("getInventoryStackLimit("));
            assertTrue(drawer.contains("allowCovers(byteaSide){returnaSide!=mFacing;}"));
            assertTrue(!drawer.contains("getValidSides("));
            assertTrue(facing.contains("getDefaultSide(){returnSIDE_UP;}"));
            assertTrue(facing.contains("getValidSides(){returnSIDES_VALID;}"));
            assertTrue(standard.contains("extendsMultiTileEntityMassStorage"));
            assertTrue(mass.contains("mMaxStorage=1000000"));
            assertTrue(mass.contains("getDefaultInventory(NBTTagCompoundaNBT){returnnewItemStack[2];}"));
            assertTrue(mass.contains("getValidSides(){returnSIDES_HORIZONTAL;}"));
            assertTrue(mass.contains("getDefaultSide(){returnSIDE_FRONT;}"));
            assertTrue(mass.contains("attachCoversFirst(byteaSide){returnaSide!=mFacing;}"));
            assertTrue(mass.contains("getInventoryStackLimit(){returnMath.min(slotHas(1)?getMaxContent()-slot(1).stackSize:getMaxContent(),64);}"));
            assertTrue(paint.contains("mFlammability=0;"));
            assertTrue(paint.contains("getFlammability(byteaSide,booleanaDefault){returnmFlammability;}"));
            assertTrue(paint.contains("getFireSpreadSpeed(byteaSide,booleanaDefault){returnmFlammability;}"));
            assertTrue(drawer.contains("mMaterial.contains(TD.Properties.GLOWING)"));
            assertTrue(standard.contains("mMaterial.contains(TD.Properties.GLOWING)"));
            assertTrue(!drawer.contains("onExploded("));
            assertTrue(inventory.contains("for(inti=0;i<mInventory.length;i++)if(RNGSUS.nextInt(3)!=0)GarbageGT.trash(mInventory,i);setToAir();"));
            assertTrue(mass.contains("onExploded(ExplosionaExplosion){slotKill(1);super.onExploded(aExplosion);}"));
            assertTrue(mass.contains("keepSlot(intaSlot){returnaSlot==1&&(mMode&B[3])!=0;}"));
        }
    }

    @Test void reinforcedChestRuntimeFollowsBase05RootNotDeclaredFlammability() throws Exception {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        try (var blobs = LegacyGitBlobDigests.open(root.resolve("legacy-reference"))) {
            String commit = BlobDigestTestSupport.legacyCommit(root);
            java.util.function.Function<String, String> source = path -> {
                try { return new String(blobs.content(commit, "src/main/java/" + path + ".java"), StandardCharsets.UTF_8); }
                catch (IOException failure) { throw new java.io.UncheckedIOException(failure); }
            };
            String chest = source.apply("gregapi/block/multitileentity/example/MultiTileEntityChest");
            assertTrue(chest.contains("extends TileEntityBase05Inventories"));
            assertTrue(!chest.contains("NBT_FLAMMABILITY"));
            String[] chain = {"TileEntityBase05Inventories", "TileEntityBase04MultiTileEntities",
                "TileEntityBase03TicksAndSync", "TileEntityBase02AdjacentTEBuffer", "TileEntityBase01Root"};
            for (int index = 0; index < chain.length - 1; index++) {
                String current = source.apply("gregapi/tileentity/base/" + chain[index]);
                assertTrue(current.contains("extends " + chain[index + 1]), chain[index]);
                assertTrue(!current.contains("NBT_FLAMMABILITY"), chain[index]);
                assertTrue(!current.contains("getFlammability("), chain[index]);
                assertTrue(!current.contains("getFireSpreadSpeed("), chain[index]);
            }
            String base = source.apply("gregapi/tileentity/base/TileEntityBase01Root").replaceAll("\\s+", "");
            assertTrue(base.contains("getFlammability(byteaSide,booleanaDefault){returnaDefault?150:0;}"));
            assertTrue(base.contains("getFireSpreadSpeed(byteaSide,booleanaDefault){returnaDefault?150:0;}"));
            String block = source.apply("gregapi/block/multitileentity/MultiTileEntityBlock").replaceAll("\\s+", "");
            assertTrue(block.contains("getFlammability(UT.Code.side(aSide),getMaterial().getCanBurn())"));
            assertTrue(block.contains("getFireSpreadSpeed(UT.Code.side(aSide),getMaterial().getCanBurn())"));
            String loader = new String(blobs.content(commit, LOADER), StandardCharsets.UTF_8).replaceAll("\\s+", "");
            assertTrue(loader.contains("Material.wood,Block.soundTypeWood,TOOL_axe,0,0,15"));
            assertTrue(loader.contains("NBT_FLAMMABILITY,aMat.contains(TD.Properties.UNBURNABLE)?0:100"));
        }
    }

    @Test void reinforcedChestPinnedTemplateRejectsWoodRecipeStrengthAndFireDeclarationDrift() throws Exception {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot")); List<String> lines;
        try (var blobs = LegacyGitBlobDigests.open(root.resolve("legacy-reference"))) {
            lines = new String(blobs.content(BlobDigestTestSupport.legacyCommit(root), LOADER), StandardCharsets.UTF_8).lines().toList();
        }
        var verify = LegacyMachineCatalogGenerator.class.getDeclaredMethod("verifyChestLockerTemplates", List.class);
        verify.setAccessible(true);
        for (String token : List.of("500+aID", "aWooden", "aHardness/2", "aResistance/2", "woodchest",
                "UNBURNABLE", "?0:100", "sSw", "RCR", "SSS", "OD.craftingChest")) {
            var changed = new java.util.ArrayList<>(lines);
            assertTrue(changed.get(132).contains(token), token);
            changed.set(132, changed.get(132).replace(token, "DRIFT"));
            var failure = org.junit.jupiter.api.Assertions.assertThrows(java.lang.reflect.InvocationTargetException.class,
                () -> verify.invoke(null, changed), token);
            assertTrue(failure.getCause() instanceof IllegalArgumentException, token);
        }
    }

}