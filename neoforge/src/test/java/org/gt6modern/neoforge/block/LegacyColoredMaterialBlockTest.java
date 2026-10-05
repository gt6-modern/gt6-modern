// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.junit.jupiter.api.Test;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Locks the twelve registered source BlockMetaType color carriers (six families, full plus slab). */
class LegacyColoredMaterialBlockTest {
    private static final Map<String, Physical> FULL = Map.of(
        "glass", new Physical(0.75F, 3.0F, 0.375F, 1.5F, 0, false),
        "glass_glow", new Physical(0.75F, 3.0F, 0.375F, 1.5F, 15, false),
        "asphalt", new Physical(1.5F, 6.0F, 0.75F, 3.0F, 0, true),
        "cfoam", new Physical(2.25F, 24.0F, 1.125F, 12.0F, 0, true),
        "concrete", new Physical(1.5F, 12.0F, 0.75F, 6.0F, 0, true),
        "concrete_reinforced", new Physical(6.0F, 48.0F, 3.0F, 24.0F, 0, true)
    );

    @Test
    void exactTwelveIdsCarryAllSixteenSourceColors() throws Exception {
        Class<?> fullType = Class.forName("org.gt6modern.neoforge.block.LegacyColoredMaterialBlock");
        Class<?> slabType = Class.forName("org.gt6modern.neoforge.block.LegacyColoredMaterialSlabBlock");
        Method fullHandles = fullType.getMethod("handles", String.class);
        Method slabHandles = slabType.getMethod("handles", String.class);

        for (var entry : FULL.entrySet()) {
            String path = entry.getKey();
            assertTrue((boolean) fullHandles.invoke(null, path), path);
            assertFalse((boolean) slabHandles.invoke(null, path), path);
            assertBlock(registered(path), entry.getValue(), false);

            String slabPath = path + "_slab";
            assertFalse((boolean) fullHandles.invoke(null, slabPath), slabPath);
            assertTrue((boolean) slabHandles.invoke(null, slabPath), slabPath);
            assertBlock(registered(slabPath), entry.getValue(), true);
        }
        for (String rejected : new String[] {"", "glass_2", "asphalt_red", "planks", "rail_road"}) {
            assertFalse((boolean) fullHandles.invoke(null, rejected), rejected);
            assertFalse((boolean) slabHandles.invoke(null, rejected), rejected);
        }
    }

    @Test
    void exactTwelveCarriersAreRegistered() throws Exception {
        Class<?> fullType = Class.forName("org.gt6modern.neoforge.block.LegacyColoredMaterialBlock");
        Class<?> slabType = Class.forName("org.gt6modern.neoforge.block.LegacyColoredMaterialSlabBlock");
        Method fullHandles = fullType.getMethod("handles", String.class);
        Method slabHandles = slabType.getMethod("handles", String.class);

        Set<ResourceLocation> expected = new HashSet<>();
        for (var entry : FULL.entrySet()) {
            expected.add(ResourceLocation.fromNamespaceAndPath("gt6modern", entry.getKey()));
            expected.add(ResourceLocation.fromNamespaceAndPath("gt6modern", entry.getKey() + "_slab"));
        }
        Set<ResourceLocation> handled = Gt6Blocks.catalogStandaloneBlocks().keySet().stream()
            .filter(id -> {
                try {
                    return (boolean) fullHandles.invoke(null, id.getPath())
                        || (boolean) slabHandles.invoke(null, id.getPath());
                } catch (ReflectiveOperationException failure) {
                    throw new AssertionError(failure);
                }
            })
            .collect(Collectors.toSet());
        assertEquals(expected, handled);
    }

    @Test
    void itemDefaultAndAsphaltWalkingMatchPinnedSource() throws Exception {
        Class<?> fullType = Class.forName("org.gt6modern.neoforge.block.LegacyColoredMaterialBlock");
        var itemState = (BlockItemStateProperties) fullType.getMethod("defaultItemState").invoke(null);
        assertEquals(Map.of("color", "0"), itemState.properties());

        Method speed = fullType.getDeclaredMethod(
            "asphaltWalkMultiplier", boolean.class, boolean.class, boolean.class, boolean.class, float.class
        );
        speed.setAccessible(true);
        assertEquals(1.3D, (double) speed.invoke(null, true, false, false, false, 0.6F));
        assertEquals(1.05D, (double) speed.invoke(null, true, false, false, true, 0.8F));
        assertEquals(1.0D, (double) speed.invoke(null, false, false, false, false, 0.6F));
        assertEquals(1.0D, (double) speed.invoke(null, true, true, false, false, 0.6F));
        assertEquals(1.0D, (double) speed.invoke(null, true, false, true, false, 0.6F));
    }

    @Test
    void generatedPrimarySlabCullsOnlyFacesOnTheBlockBoundary() throws Exception {
        Map<String, String> textures = Map.of(
            "glass_slab", "gt6modern:block/legacy/standalone/iconsets/glass_clear",
            "glass_glow_slab", "gt6modern:block/legacy/standalone/iconsets/glass_clear",
            "asphalt_slab", "gt6modern:block/legacy/standalone/iconsets/asphalt",
            "cfoam_slab", "gt6modern:block/legacy/standalone/iconsets/cfoam_hardened",
            "concrete_slab", "gt6modern:block/legacy/standalone/iconsets/concrete",
            "concrete_reinforced_slab", "gt6modern:block/legacy/standalone/iconsets/concrete_reinforced"
        );
        for (var entry : textures.entrySet()) {
            Path modelPath = generatedModel(
                "src/generated/resources/assets/gt6modern/models/block/" + entry.getKey() + "_variant_0.json"
            );
            var model = JsonParser.parseString(Files.readString(modelPath)).getAsJsonObject();
            assertEquals(entry.getValue(), model.getAsJsonObject("textures").get("all").getAsString(), entry.getKey());
            var faces = model.getAsJsonArray("elements").get(0).getAsJsonObject().getAsJsonObject("faces");
            for (String boundary : new String[] {"down", "north", "south", "west", "east"}) {
                assertNotNull(faces.getAsJsonObject(boundary).get("cullface"), entry.getKey() + ":" + boundary);
                assertEquals(boundary, faces.getAsJsonObject(boundary).get("cullface").getAsString(),
                    entry.getKey() + ":" + boundary);
            }
            assertNull(faces.getAsJsonObject("up").get("cullface"),
                entry.getKey() + " y=8 inner face must remain visible beside an upper neighbour");
        }
    }

    @Test
    void generatedFullBlocksRetainAllSixteenColorVariants() throws Exception {
        Map<String, String> textures = Map.of(
            "glass", "gt6modern:block/legacy/standalone/iconsets/glass_clear",
            "glass_glow", "gt6modern:block/legacy/standalone/iconsets/glass_clear",
            "asphalt", "gt6modern:block/legacy/standalone/iconsets/asphalt",
            "cfoam", "gt6modern:block/legacy/standalone/iconsets/cfoam_hardened",
            "concrete", "gt6modern:block/legacy/standalone/iconsets/concrete",
            "concrete_reinforced", "gt6modern:block/legacy/standalone/iconsets/concrete_reinforced"
        );
        for (var entry : textures.entrySet()) {
            String family = entry.getKey();
            String texture = entry.getValue();
            Path blockstatePath = generatedModel(
                "src/generated/resources/assets/gt6modern/blockstates/" + family + ".json"
            );
            var blockstate = JsonParser.parseString(Files.readString(blockstatePath)).getAsJsonObject();
            var variants = blockstate.getAsJsonObject("variants");
            assertEquals(16, variants.size(), family);
            for (int variant = 0; variant < 16; variant++) {
                var variantJson = variants.getAsJsonObject("color=" + variant);
                assertNotNull(variantJson, family + ":" + variant);
                assertEquals("gt6modern:block/" + family + "_variant_" + variant,
                    variantJson.get("model").getAsString(), family + ":" + variant);
            }
            for (int variant = 0; variant < 16; variant++) {
                Path modelPath = generatedModel(
                    "src/generated/resources/assets/gt6modern/models/block/" + family + "_variant_"
                        + variant + ".json"
                );
                var model = JsonParser.parseString(Files.readString(modelPath)).getAsJsonObject();
                assertEquals(texture, model.getAsJsonObject("textures").get("all").getAsString(),
                    family + ":" + variant);
                var faces = model.getAsJsonArray("elements").get(0).getAsJsonObject().getAsJsonObject("faces");
                assertEquals(6, faces.size(), family + ":" + variant);
                for (String face : new String[] {"down", "up", "north", "south", "west", "east"}) {
                    assertEquals(0, faces.getAsJsonObject(face).get("tintindex").getAsInt(),
                        family + ":" + variant + ":" + face);
                }
            }
            Path itemPath = generatedModel(
                "src/generated/resources/assets/gt6modern/models/item/" + family + ".json"
            );
            var item = JsonParser.parseString(Files.readString(itemPath)).getAsJsonObject();
            assertEquals("gt6modern:block/" + family + "_variant_0", item.get("parent").getAsString(),
                family);
        }
    }

    private static Path generatedModel(String relativePath) {
        Path start = Path.of("").toAbsolutePath();
        for (Path cursor = start; cursor != null; cursor = cursor.getParent()) {
            Path direct = cursor.resolve(relativePath);
            if (Files.isRegularFile(direct)) return direct;
            Path fromRoot = cursor.resolve("neoforge").resolve(relativePath);
            if (Files.isRegularFile(fromRoot)) return fromRoot;
        }
        throw new AssertionError("runData must generate the colored slab model below " + start);
    }

    private static void assertBlock(Block block, Physical expected, boolean slab) {
        var state = block.defaultBlockState();
        assertTrue(state.hasProperty(CatalogColoredBlock.COLOR));
        assertEquals(16, CatalogColoredBlock.COLOR.getPossibleValues().size());
        assertEquals(slab ? expected.slabHardness() : expected.hardness(), block.defaultDestroyTime());
        assertEquals(slab ? expected.slabResistance() : expected.resistance(), block.getExplosionResistance());
        assertEquals(expected.light(), state.getLightEmission());
        assertEquals(expected.occluding(), state.canOcclude());
        if (slab) {
            assertTrue(state.hasProperty(BlockStateProperties.FACING));
            assertTrue(state.hasProperty(BlockStateProperties.WATERLOGGED));
            assertEquals(Direction.DOWN, state.getValue(BlockStateProperties.FACING));
            assertEquals(16 * 6 * 2, block.getStateDefinition().getPossibleStates().size());
        } else {
            assertEquals(16, block.getStateDefinition().getPossibleStates().size());
        }
    }

    private static Block registered(String path) {
        return Gt6Blocks.catalogStandaloneBlocks().get(
            ResourceLocation.fromNamespaceAndPath("gt6modern", path)
        ).get();
    }

    private record Physical(
        float hardness, float resistance, float slabHardness, float slabResistance,
        int light, boolean occluding
    ) {}
}
