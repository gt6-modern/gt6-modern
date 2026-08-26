// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class StarterWorldgenResourcesTest {
    @Test
    void configuredAndPlacedFeatureUseTheReviewedCatalogAndSpacing() throws IOException {
        JsonObject configured = load(
            "/data/gt6modern/worldgen/configured_feature/starter_overworld.json"
        );
        assertEquals("gt6modern:large_ore_vein", configured.get("type").getAsString());
        JsonObject config = configured.getAsJsonObject("config");
        assertEquals("gt6modern:starter_overworld", config.get("catalog").getAsString());
        assertEquals(3, config.get("grid_spacing_chunks").getAsInt());

        JsonObject placed = load(
            "/data/gt6modern/worldgen/placed_feature/starter_overworld.json"
        );
        assertEquals("gt6modern:starter_overworld", placed.get("feature").getAsString());
        assertEquals(0, placed.getAsJsonArray("placement").size());

        JsonObject cleanupConfigured = load(
            "/data/gt6modern/worldgen/configured_feature/"
                + "vanilla_noise_vein_cleanup.json"
        );
        assertEquals(
            "gt6modern:vanilla_noise_vein_cleanup",
            cleanupConfigured.get("type").getAsString()
        );
        assertEquals(0, cleanupConfigured.getAsJsonObject("config").size());

        JsonObject cleanupPlaced = load(
            "/data/gt6modern/worldgen/placed_feature/vanilla_noise_vein_cleanup.json"
        );
        assertEquals(
            "gt6modern:vanilla_noise_vein_cleanup",
            cleanupPlaced.get("feature").getAsString()
        );
        assertEquals(0, cleanupPlaced.getAsJsonArray("placement").size());

        // T127G task 5 (D091): the 33 GEN_FLOOR bedrock ores ride their own
        // configured/placed feature pair, per-chunk rolled like the legacy
        // WorldgenOresBedrock generator.
        JsonObject bedrockConfigured = load(
            "/data/gt6modern/worldgen/configured_feature/overworld_bedrock_ores.json"
        );
        assertEquals("gt6modern:bedrock_ore", bedrockConfigured.get("type").getAsString());
        assertEquals(
            "gt6modern:overworld_bedrock_ores",
            bedrockConfigured.getAsJsonObject("config").get("catalog").getAsString()
        );

        JsonObject bedrockPlaced = load(
            "/data/gt6modern/worldgen/placed_feature/overworld_bedrock_ores.json"
        );
        assertEquals(
            "gt6modern:overworld_bedrock_ores",
            bedrockPlaced.get("feature").getAsString()
        );
        assertEquals(0, bedrockPlaced.getAsJsonArray("placement").size());

        JsonObject clayConfigured = load(
            "/data/gt6modern/worldgen/configured_feature/vanilla_clay_pit.json"
        );
        assertEquals("gt6modern:vanilla_clay_pit", clayConfigured.get("type").getAsString());
        JsonObject clayConfig = clayConfigured.getAsJsonObject("config");
        assertEquals(1, clayConfig.get("chance").getAsInt());
        assertEquals(320, clayConfig.get("divider").getAsInt());
        assertEquals(7, clayConfig.get("maximum_layers").getAsInt());
        assertEquals("minecraft:clay", clayConfig.get("target_block").getAsString());
        assertEquals(
            org.gt6modern.core.worldgen.ClayPitCandidate.VANILLA_SELECTION_SALT,
            clayConfig.get("selection_salt").getAsLong()
        );
        assertEquals(16, clayConfig.get("upper_sea_level_offset").getAsInt());
        assertEquals(8, clayConfig.get("lower_sea_level_offset").getAsInt());

        JsonObject clayPlaced = load(
            "/data/gt6modern/worldgen/placed_feature/vanilla_clay_pit.json"
        );
        assertEquals("gt6modern:vanilla_clay_pit", clayPlaced.get("feature").getAsString());
        assertEquals(0, clayPlaced.getAsJsonArray("placement").size());
    }

    @Test
    void activationAddsGt6AndRemovesExactlyTheEightOverworldFeatures() throws IOException {
        JsonObject added = load(
            "/data/gt6modern/neoforge/biome_modifier/add_starter_overworld_veins.json"
        );
        assertEquals("neoforge:add_features", added.get("type").getAsString());
        assertEquals("#minecraft:is_overworld", added.get("biomes").getAsString());
        assertEquals("gt6modern:starter_overworld", added.get("features").getAsString());
        assertEquals("top_layer_modification", added.get("step").getAsString());

        JsonObject removed = load(
            "/data/gt6modern/neoforge/biome_modifier/remove_vanilla_overworld_metals.json"
        );
        assertEquals("neoforge:remove_features", removed.get("type").getAsString());
        assertEquals("#minecraft:is_overworld", removed.get("biomes").getAsString());
        assertEquals("underground_ores", removed.get("steps").getAsString());
        JsonArray features = removed.getAsJsonArray("features");
        assertEquals(
            List.of(
                "minecraft:ore_iron_upper",
                "minecraft:ore_iron_middle",
                "minecraft:ore_iron_small",
                "minecraft:ore_gold_extra",
                "minecraft:ore_gold",
                "minecraft:ore_gold_lower",
                "minecraft:ore_copper",
                "minecraft:ore_copper_large"
            ),
            features.asList().stream().map(value -> value.getAsString()).toList()
        );
        assertFalse(features.asList().stream().anyMatch(
            value -> value.getAsString().contains("nether")
        ));

        // T127G W-A1 (D088): the coal-family veins replace the two vanilla Overworld
        // coal placed features in the same data change that enables them.
        JsonObject removedCoal = load(
            "/data/gt6modern/neoforge/biome_modifier/remove_vanilla_overworld_coal.json"
        );
        assertEquals("neoforge:remove_features", removedCoal.get("type").getAsString());
        assertEquals("#minecraft:is_overworld", removedCoal.get("biomes").getAsString());
        assertEquals("underground_ores", removedCoal.get("steps").getAsString());
        assertEquals(
            List.of(
                "minecraft:ore_coal_upper",
                "minecraft:ore_coal_lower"
            ),
            removedCoal.getAsJsonArray("features").asList().stream()
                .map(value -> value.getAsString()).toList()
        );

        // T127G task 4 (D089): the legacy gem veins replace all vanilla Overworld
        // diamond/lapis/redstone placed features (names verified against the
        // 1.21.1 client jar data report) in the same data change that enables them.
        JsonObject removedDiamond = load(
            "/data/gt6modern/neoforge/biome_modifier/remove_vanilla_overworld_diamond.json"
        );
        assertEquals("neoforge:remove_features", removedDiamond.get("type").getAsString());
        assertEquals("#minecraft:is_overworld", removedDiamond.get("biomes").getAsString());
        assertEquals("underground_ores", removedDiamond.get("steps").getAsString());
        assertEquals(
            List.of(
                "minecraft:ore_diamond",
                "minecraft:ore_diamond_buried",
                "minecraft:ore_diamond_large",
                "minecraft:ore_diamond_medium"
            ),
            removedDiamond.getAsJsonArray("features").asList().stream()
                .map(value -> value.getAsString()).toList()
        );
        JsonObject removedLapis = load(
            "/data/gt6modern/neoforge/biome_modifier/remove_vanilla_overworld_lapis.json"
        );
        assertEquals(
            List.of("minecraft:ore_lapis", "minecraft:ore_lapis_buried"),
            removedLapis.getAsJsonArray("features").asList().stream()
                .map(value -> value.getAsString()).toList()
        );
        JsonObject removedRedstone = load(
            "/data/gt6modern/neoforge/biome_modifier/remove_vanilla_overworld_redstone.json"
        );
        assertEquals(
            List.of("minecraft:ore_redstone", "minecraft:ore_redstone_lower"),
            removedRedstone.getAsJsonArray("features").asList().stream()
                .map(value -> value.getAsString()).toList()
        );
        // Vanilla emerald generation stays: the legacy beryllium vein is not the
        // vanilla emerald ore species (D089).
        try (java.io.InputStream absent = StarterWorldgenResourcesTest.class
                .getResourceAsStream(
                    "/data/gt6modern/neoforge/biome_modifier/remove_vanilla_overworld_emerald.json"
                )) {
            assertNull(absent, "No emerald removal modifier is registered");
        }

        JsonObject cleanup = load(
            "/data/gt6modern/neoforge/biome_modifier/"
                + "add_vanilla_noise_vein_cleanup.json"
        );
        assertEquals("neoforge:add_features", cleanup.get("type").getAsString());
        assertEquals("#minecraft:is_overworld", cleanup.get("biomes").getAsString());
        assertEquals(
            "gt6modern:vanilla_noise_vein_cleanup",
            cleanup.get("features").getAsString()
        );
        assertEquals("raw_generation", cleanup.get("step").getAsString());

        // T127G task 5 (D091): the bedrock-ore deposits join the underground
        // ore step; vanilla gold below Y=0 stays (no vanilla feature covers the
        // legacy bedrock-floor niche, so nothing is removed for this batch).
        JsonObject bedrock = load(
            "/data/gt6modern/neoforge/biome_modifier/add_overworld_bedrock_ores.json"
        );
        assertEquals("neoforge:add_features", bedrock.get("type").getAsString());
        assertEquals("#minecraft:is_overworld", bedrock.get("biomes").getAsString());
        assertEquals(
            "gt6modern:overworld_bedrock_ores",
            bedrock.get("features").getAsString()
        );
        assertEquals("underground_ores", bedrock.get("step").getAsString());

        JsonObject clay = load(
            "/data/gt6modern/neoforge/biome_modifier/add_vanilla_clay_pit.json"
        );
        assertEquals("neoforge:add_features", clay.get("type").getAsString());
        assertEquals("#minecraft:is_overworld", clay.get("biomes").getAsString());
        assertEquals("gt6modern:vanilla_clay_pit", clay.get("features").getAsString());
        assertEquals("top_layer_modification", clay.get("step").getAsString());

        // T127G task 7 (D093): the Overworld stone layers ride the
        // underground-ores step; the add_gt6_stone_layers modifier id sorts
        // before the other GT underground-ores modifiers, so the layer pass
        // runs first (legacy "MUST BE FIRST", Loader_Worldgen.java L59).
        JsonObject stoneLayerConfigured = load(
            "/data/gt6modern/worldgen/configured_feature/overworld_stone_layers.json"
        );
        assertEquals("gt6modern:stone_layer", stoneLayerConfigured.get("type").getAsString());
        assertEquals(0, stoneLayerConfigured.getAsJsonObject("config").size());

        JsonObject stoneLayerPlaced = load(
            "/data/gt6modern/worldgen/placed_feature/overworld_stone_layers.json"
        );
        assertEquals(
            "gt6modern:overworld_stone_layers",
            stoneLayerPlaced.get("feature").getAsString()
        );
        assertEquals(0, stoneLayerPlaced.getAsJsonArray("placement").size());

        JsonObject stoneLayers = load(
            "/data/gt6modern/neoforge/biome_modifier/add_gt6_stone_layers.json"
        );
        assertEquals("neoforge:add_features", stoneLayers.get("type").getAsString());
        assertEquals("#minecraft:is_overworld", stoneLayers.get("biomes").getAsString());
        assertEquals(
            "gt6modern:overworld_stone_layers",
            stoneLayers.get("features").getAsString()
        );
        assertEquals("underground_ores", stoneLayers.get("step").getAsString());

        JsonObject eligibleBiomes = load(
            "/data/gt6modern/tags/worldgen/biome/clay_pit_eligible.json"
        );
        assertFalse(eligibleBiomes.get("replace").getAsBoolean());
        assertEquals(
            List.of(
                "minecraft:plains",
                "minecraft:sunflower_plains",
                "minecraft:meadow",
                "#minecraft:is_savanna"
            ),
            eligibleBiomes.getAsJsonArray("values").asList().stream()
                .map(value -> value.getAsString()).toList()
        );
    }

    private static JsonObject load(String path) throws IOException {
        try (InputStream input = StarterWorldgenResourcesTest.class.getResourceAsStream(path)) {
            assertNotNull(input, "Missing worldgen activation resource: " + path);
            return JsonParser.parseReader(
                new InputStreamReader(input, StandardCharsets.UTF_8)
            ).getAsJsonObject();
        }
    }
}
