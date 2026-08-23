// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class SurfaceRockWorldgenResourcesTest {
    @Test
    void configuredAndPlacedFeatureUseTheReviewedLegacyScheduling() throws IOException {
        JsonObject configured = load(
            "/data/gt6modern/worldgen/configured_feature/overworld_surface_rocks.json"
        );
        assertEquals(
            "gt6modern:overworld_surface_rocks",
            configured.get("type").getAsString()
        );
        JsonObject config = configured.getAsJsonObject("config");
        assertEquals(2, config.get("amount").getAsInt());
        assertEquals(3, config.get("probability").getAsInt());

        JsonObject placed = load(
            "/data/gt6modern/worldgen/placed_feature/overworld_surface_rocks.json"
        );
        assertEquals(
            "gt6modern:overworld_surface_rocks",
            placed.get("feature").getAsString()
        );
        assertEquals(0, placed.getAsJsonArray("placement").size());
    }

    @Test
    void biomeModifierRunsInTheVegetalDecorationStepForOverworldChunks()
        throws IOException {
        JsonObject modifier = load(
            "/data/gt6modern/neoforge/biome_modifier/add_overworld_surface_rocks.json"
        );
        assertEquals("neoforge:add_features", modifier.get("type").getAsString());
        assertEquals("#minecraft:is_overworld", modifier.get("biomes").getAsString());
        assertEquals(
            "gt6modern:overworld_surface_rocks",
            modifier.get("features").getAsString()
        );
        assertEquals("vegetal_decoration", modifier.get("step").getAsString());
    }

    @Test
    void hostAndBiomeTagsCarryTheReviewedLegacyCategories() throws IOException {
        JsonObject ground = load(
            "/data/gt6modern/tags/block/surface_rock_ground.json"
        );
        assertFalse(ground.get("replace").getAsBoolean());
        assertEquals(
            List.of("#minecraft:dirt", "#minecraft:sand", "minecraft:gravel"),
            values(ground)
        );

        JsonObject biomes = load(
            "/data/gt6modern/tags/worldgen/biome/surface_rock_eligible.json"
        );
        assertFalse(biomes.get("replace").getAsBoolean());
        assertEquals(
            List.of(
                "#minecraft:is_badlands",
                "#minecraft:is_taiga",
                "#minecraft:is_savanna",
                "#minecraft:is_forest",
                "#minecraft:is_mountain",
                "#minecraft:is_hill",
                "minecraft:desert",
                "minecraft:swamp",
                "minecraft:mangrove_swamp",
                "minecraft:plains",
                "minecraft:sunflower_plains"
            ),
            values(biomes)
        );
    }

    private static List<String> values(JsonObject object) {
        return object.getAsJsonArray("values").asList().stream()
            .map(value -> value.getAsString()).toList();
    }

    private static JsonObject load(String path) throws IOException {
        try (InputStream input = SurfaceRockWorldgenResourcesTest.class
                .getResourceAsStream(path)) {
            assertNotNull(input, "Missing surface-rock resource: " + path);
            return JsonParser.parseReader(
                new InputStreamReader(input, StandardCharsets.UTF_8)
            ).getAsJsonObject();
        }
    }
}
