// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;
import org.gt6modern.core.machine.tool.MoldState;
import org.gt6modern.core.machine.tool.MoltenMaterialState;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.data.MaterialFamilyTextures;
import org.junit.jupiter.api.Test;

class ToolMoldTextureMeshTest {
    // S3a: family sprites resolve through the content-addressed map, so the expected
    // names are the artifact names rather than the old per-set paths.
    private static final String ROUGH_BASE =
        MaterialFamilyTextures.blockLocation("rough", "blocksolid");
    private static final String ROUGH_OVERLAY =
        MaterialFamilyTextures.blockLocation("rough", "blocksolid_overlay");
    private static final String METALLIC_BASE =
        MaterialFamilyTextures.blockLocation("metallic", "blocksolid");
    private static final String METALLIC_OVERLAY =
        MaterialFamilyTextures.blockLocation("metallic", "blocksolid_overlay");
    private static final String METALLIC_MOLTEN =
        MaterialFamilyTextures.blockLocation("metallic", "molten");
    private static final String METALLIC_MOLTEN_OVERLAY =
        MaterialFamilyTextures.blockLocation("metallic", "molten_overlay");

    private static final String MATERIAL_FAMILY = "gt6modern:block/material_family/";
    private static final String RESOURCES = "neoforge/src/main/resources";
    private static volatile Path repoRoot;

    // Per-instance: JUnit builds a new test instance, so each test sees its own tally.
    private final Map<String, int[]> spriteSizes = new HashMap<>();
    private final Set<String> animatedSprites = new TreeSet<>();

    // M8: the former guard matched paths ending in "/molten", which the content-addressed map
    // never emits (the molten rows resolve to molten_v1..molten_v4 and molten_overlay), so the
    // animation assertion could not fire. The reviewed map rows are pinned as literals instead:
    // a row rewritten to another *existing* artifact fails here instead of resolving quietly.
    @Test void familySpriteNamesAreTheReviewedMapRows() {
        assertEquals("gt6modern:block/material_family/blocksolid_v2", ROUGH_BASE);
        assertEquals("gt6modern:block/material_family/blocksolid_overlay", ROUGH_OVERLAY);
        assertEquals("gt6modern:block/material_family/blocksolid_v2", METALLIC_BASE);
        assertEquals("gt6modern:block/material_family/blocksolid_overlay", METALLIC_OVERLAY);
        assertEquals("gt6modern:block/material_family/molten_v1", METALLIC_MOLTEN);
        assertEquals("gt6modern:block/material_family/molten_overlay", METALLIC_MOLTEN_OVERLAY);
    }

    // Missing the uncolored overlay removes half the actual source shell surface layers.
    @Test void parameterizedCeramicVesselUsesRoughBasePlusUntintedOverlay() {
        var quads = mesh(false, "ceramic", empty(), Set.of(ROUGH_BASE, ROUGH_OVERLAY));
        assertEquals(190, quads.size());
        assertEquals(95, quads.stream().filter(q -> color(q) == 0xff4682dc).count());
        assertEquals(95, quads.stream().filter(q -> color(q) == -1).count());
    }
    // The very same ceramic identity uses generic outer walls but copied terracotta contents.
    @Test void solidCeramicContentsUseTheirCopiedSurfaceNotTheVesselTexture() {
        var quads = mesh(true, "ceramic", state("ceramic", false), Set.of(
            ROUGH_BASE, ROUGH_OVERLAY, "minecraft:block/terracotta"));
        assertEquals(29, quads.size());
        var contents = quads.stream().filter(ToolMoldTextureMeshTest::contents).toList();
        assertEquals(1, contents.size());
        assertEquals(-1, color(contents.getFirst()));
    }
    // Molten content needs its own animated family pair, liquid color and luminous overlay.
    @Test void moltenSteelSurfaceKeepsBothAnimatedLayersAndLiquidColor() {
        var quads = mesh(true, "steel", state("steel", true), Set.of(
            METALLIC_BASE, METALLIC_OVERLAY, METALLIC_MOLTEN, METALLIC_MOLTEN_OVERLAY));
        assertEquals(30, quads.size());
        var contents = quads.stream().filter(ToolMoldTextureMeshTest::contents).toList();
        assertEquals(2, contents.size());
        assertTrue(contents.stream().anyMatch(q -> color(q) == 0xff0a14ff));
        assertTrue(contents.stream().anyMatch(q -> color(q) == -1));
        assertTrue(contents.stream().allMatch(q -> q.getVertices()[IQuadTransformer.UV2] == 0x00f000f0));
    }
    @Test void everyCatalogMaterialSurfaceReferencesPackagedSourceTextures() {
        for (var entry : MaterialCatalog.loadDefault().entries()) {
            assertPackaged(entry.id(), empty());
            var material = new MoltenMaterialState(entry.id(), new MaterialAmount(1));
            assertPackaged(MaterialId.gt6Modern("ceramic"),
                new MoldState.Snapshot(1, 293, Optional.empty(), Optional.of(material), false));
            assertPackaged(MaterialId.gt6Modern("ceramic"),
                new MoldState.Snapshot(1, Integer.MAX_VALUE, Optional.of(material), Optional.empty(), false));
        }
        // The anti-vacuity guard for M8: if no vertical frame strip is ever requested, the
        // animation branch below has silently degraded back into dead code.
        assertFalse(animatedSprites.isEmpty(),
            "no animated family sprite was requested; the animation sidecar assertion is dead");
    }
    private void assertPackaged(MaterialId vessel, MoldState.Snapshot state) {
        assertDoesNotThrow(() -> ToolMoldMesh.bakeTextured(true, 0, vessel, state, path -> {
            if (path.startsWith("gt6modern:")) {
                String relative = path.substring("gt6modern:".length());
                assertNotNull(ToolMoldTextureMeshTest.class.getResource(
                    "/assets/gt6modern/textures/" + relative + ".png"),
                    "Missing Mold surface texture gt6modern:" + relative);
                assertAnimationSidecar(path, relative);
            }
            return UnitTextureAtlasSprite.INSTANCE;
        }));
    }
    /**
     * D191: a family sprite is animated exactly when its committed PNG is a vertical frame
     * strip. Such a strip must ship a {@code .mcmeta} sidecar with an {@code animation.frames}
     * list; a 16x16 single-frame artifact owes none. The header is read from the committed
     * resource tree, so no Gradle build output is involved.
     */
    private void assertAnimationSidecar(String location, String relative) {
        if (!location.startsWith(MATERIAL_FAMILY)) {
            return;
        }
        Path png = repositoryRoot().resolve(RESOURCES)
            .resolve("assets/gt6modern/textures/" + relative + ".png");
        assertTrue(Files.isRegularFile(png), "missing committed texture " + png);
        int[] size = spriteSizes.computeIfAbsent(relative, ignored -> pngSize(png));
        // A frame strip is 16 px wide and taller than one frame. A 32x32 still sprite is
        // also taller than 16 px but is not a strip and owes no sidecar, so both conditions
        // are required (measured: blockgem_v5, ore_v7, oredense_v7, oresmall_v7, orebedrock_v7).
        if (size[0] != 16 || size[1] <= 16) {
            return;
        }
        Path meta = png.resolveSibling(png.getFileName() + ".mcmeta");
        assertTrue(Files.isRegularFile(meta),
            "animated frame strip without sidecar: " + meta + " (" + size[0] + "x" + size[1] + ")");
        JsonObject animation = assertDoesNotThrow(
            () -> JsonParser.parseString(Files.readString(meta)).getAsJsonObject()
                .getAsJsonObject("animation"),
            "unreadable animation metadata " + meta);
        assertNotNull(animation, "missing animation block in " + meta);
        assertNotNull(animation.getAsJsonArray("frames"), "animation without frames in " + meta);
        assertFalse(animation.getAsJsonArray("frames").isEmpty(), "empty frame list in " + meta);
        animatedSprites.add(relative);
    }
    private static int[] pngSize(Path png) {
        return assertDoesNotThrow(() -> {
            byte[] header;
            try (var stream = Files.newInputStream(png)) {
                header = stream.readNBytes(24);
            }
            assertEquals(24, header.length, "truncated PNG header " + png);
            assertEquals((byte) 0x89, header[0], "not a PNG " + png);
            ByteBuffer buffer = ByteBuffer.wrap(header);
            return new int[] {buffer.getInt(16), buffer.getInt(20)};
        }, "cannot read PNG header " + png);
    }
    /** Repository root: the build passes {@code gt6modern.repoRoot}; otherwise walk up to the marker. */
    private static Path repositoryRoot() {
        Path known = repoRoot;
        if (known != null) {
            return known;
        }
        String configured = System.getProperty("gt6modern.repoRoot");
        if (configured != null && !configured.isBlank()) {
            Path root = Path.of(configured).toAbsolutePath().normalize();
            if (Files.isDirectory(root.resolve(RESOURCES))) {
                repoRoot = root;
                return root;
            }
            throw new IllegalStateException(
                "gt6modern.repoRoot=" + configured + " has no " + RESOURCES + " directory");
        }
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("settings.gradle"))) {
                repoRoot = current;
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("Cannot locate the gt6modern repository root above "
            + Path.of("").toAbsolutePath()
            + "; pass -Dgt6modern.repoRoot=<repository root> or run through Gradle");
    }
    private static boolean contents(BakedQuad quad) {
        return quad.getDirection() == Direction.UP && Float.intBitsToFloat(quad.getVertices()[1]) == 15 / 16F;
    }
    private static int color(BakedQuad quad) { return quad.getVertices()[IQuadTransformer.COLOR]; }
    private static MoldState.Snapshot empty() { return new MoldState.Snapshot(1, 293, Optional.empty(), Optional.empty(), false); }
    private static MoldState.Snapshot state(String material, boolean molten) {
        var content = new MoltenMaterialState(MaterialId.gt6Modern(material), new MaterialAmount(5837832000L));
        return new MoldState.Snapshot(1, molten ? 2200 : 293, molten ? Optional.of(content) : Optional.empty(),
            molten ? Optional.empty() : Optional.of(content), false);
    }
    private static List<BakedQuad> mesh(boolean basin, String vessel, MoldState.Snapshot state, Set<String> available) {
        return assertDoesNotThrow(() -> ToolMoldMesh.bakeTextured(basin, 0, MaterialId.gt6Modern(vessel), state, path -> {
            if (!available.contains(path)) throw new IllegalArgumentException("Surface requested a non-source texture: " + path);
            return UnitTextureAtlasSprite.INSTANCE;
        }));
    }
}
