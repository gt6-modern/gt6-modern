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
    void generationUsesPinnedLoaderAcrossLfCrlfAndDirtyWorkingTree(@TempDir Path temp)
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

}
