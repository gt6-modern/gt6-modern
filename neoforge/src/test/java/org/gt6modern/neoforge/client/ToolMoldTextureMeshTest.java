// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.Optional;
import java.util.Set;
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
    }
    private static void assertPackaged(MaterialId vessel, MoldState.Snapshot state) {
        assertDoesNotThrow(() -> ToolMoldMesh.bakeTextured(true, 0, vessel, state, path -> {
            if (path.startsWith("gt6modern:")) {
                String resource = "/assets/gt6modern/textures/" + path.substring("gt6modern:".length()) + ".png";
                assertNotNull(ToolMoldTextureMeshTest.class.getResource(resource),
                    "Missing Mold surface texture " + resource);
                // The pinned GAS and PLASMA masks are single-frame source PNGs; the other 39 families are animated.
                if (path.endsWith("/molten") && !path.endsWith("/gas/molten")
                        && !path.endsWith("/plasma/molten")) {
                    assertNotNull(ToolMoldTextureMeshTest.class.getResource(resource + ".mcmeta"),
                        "Missing Mold molten animation metadata " + resource + ".mcmeta");
                }
            }
            return UnitTextureAtlasSprite.INSTANCE;
        }));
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
