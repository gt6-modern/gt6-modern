// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.gt6modern.neoforge.block.FluidSpringIndicatorGrassBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/** Production-state, registry and generated-resource lock for W-E2 grass. */
class FluidSpringIndicatorGrassTest {
    @Test void exactPlantableStatesAndLegacyTypesAreLocked() {
        var block = Gt6Blocks.FLUID_SPRING_INDICATOR_GRASS.get();
        assertEquals(ResourceLocation.fromNamespaceAndPath("gt6modern", "fluid_spring_indicator_grass"),
            net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block));
        assertEquals(Items.AIR, block.asItem());
        assertFalse(block.defaultBlockState().is(Blocks.GRASS_BLOCK));
        assertEquals(FluidSpringIndicatorGrassBlock.Kind.YELLOW,
            FluidSpringIndicatorGrassBlock.Kind.fromIndicatorType(1));
        assertEquals(FluidSpringIndicatorGrassBlock.Kind.BROWN,
            FluidSpringIndicatorGrassBlock.Kind.fromIndicatorType(2));
        assertEquals(FluidSpringIndicatorGrassBlock.Kind.GREEN,
            FluidSpringIndicatorGrassBlock.Kind.fromIndicatorType(3));
        assertEquals(true, Gt6FluidSpringFeature.isPlantableIndicatorGrass(Blocks.GRASS_BLOCK.defaultBlockState()));
        assertEquals(true, Gt6FluidSpringFeature.isPlantableIndicatorGrass(block.defaultBlockState()));
    }

    @Test void threeStateResourcesLockTextureSlotsAndNoItemOrLoot() throws Exception {
        JsonObject variants = load("/assets/gt6modern/blockstates/fluid_spring_indicator_grass.json")
            .getAsJsonObject("variants");
        assertEquals(3, variants.size());
        assertModel(variants, "kind=green", "green", "minecraft:block/grass_block_side", "minecraft:block/dirt", "minecraft:block/grass_block_top");
        assertModel(variants, "kind=yellow", "yellow", "minecraft:block/sandstone", "minecraft:block/dirt", "minecraft:block/sand");
        assertModel(variants, "kind=brown", "brown", "minecraft:block/dirt", "minecraft:block/dirt", "minecraft:block/coarse_dirt");
        assertFalse(resource("/assets/gt6modern/models/item/fluid_spring_indicator_grass.json"));
        assertFalse(resource("/data/gt6modern/loot_table/blocks/fluid_spring_indicator_grass.json"));
        String en = Files.readString(root().resolve("neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json"));
        String zh = Files.readString(root().resolve("neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json"));
        assertEquals(true, en.contains("\"block.gt6modern.fluid_spring_indicator_grass\""));
        assertEquals(true, zh.contains("\"block.gt6modern.fluid_spring_indicator_grass\""));
    }

    private static void assertModel(JsonObject variants, String key, String suffix, String side, String bottom, String top) throws Exception {
        assertEquals("gt6modern:block/fluid_spring_indicator_grass_" + suffix, variants.getAsJsonObject(key).get("model").getAsString());
        JsonObject textures = load("/assets/gt6modern/models/block/fluid_spring_indicator_grass_" + suffix + ".json").getAsJsonObject("textures");
        assertEquals(side, textures.get("side").getAsString()); assertEquals(bottom, textures.get("bottom").getAsString()); assertEquals(top, textures.get("top").getAsString());
    }
    private static JsonObject load(String path) throws Exception { try (InputStream in = FluidSpringIndicatorGrassTest.class.getResourceAsStream(path)) { assertNotNull(in, path); return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject(); } }
    private static boolean resource(String path) { return FluidSpringIndicatorGrassTest.class.getResource(path) != null; }
    private static Path root() { return Path.of(System.getProperty("gt6modern.repoRoot")); }
}
