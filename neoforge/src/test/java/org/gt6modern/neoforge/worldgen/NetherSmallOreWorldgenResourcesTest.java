// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Data-pack activation contract for the focused T127G-W-I1 Nether slice. */
class NetherSmallOreWorldgenResourcesTest {
    @Test
    void configuredPlacedAndModifierResourcesTargetOnlyTheNetherCatalog()
            throws IOException {
        JsonObject configured = load(
            "/data/gt6modern/worldgen/configured_feature/nether_small_ores.json"
        );
        assertEquals("gt6modern:small_ore", configured.get("type").getAsString());
        assertEquals(
            "gt6modern:nether_small_ores",
            configured.getAsJsonObject("config").get("catalog").getAsString()
        );

        JsonObject placed = load(
            "/data/gt6modern/worldgen/placed_feature/nether_small_ores.json"
        );
        assertEquals("gt6modern:nether_small_ores", placed.get("feature").getAsString());
        assertEquals(0, placed.getAsJsonArray("placement").size());

        JsonObject modifier = load(
            "/data/gt6modern/neoforge/biome_modifier/add_nether_small_ores.json"
        );
        assertEquals("neoforge:add_features", modifier.get("type").getAsString());
        assertEquals("#minecraft:is_nether", modifier.get("biomes").getAsString());
        assertEquals("gt6modern:nether_small_ores", modifier.get("features").getAsString());
        assertEquals("underground_ores", modifier.get("step").getAsString());
    }

    @Test
    void noRemoveFeaturesModifierTargetsAnyNetherBiomeRegardlessOfFileName()
            throws IOException {
        Path sourceRoot = Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("neoforge/src");
        try (var resources = Files.walk(sourceRoot)) {
            for (Path resource : resources
                    .filter(Files::isRegularFile)
                    .filter(NetherSmallOreWorldgenResourcesTest::isBiomeModifierJson)
                    .sorted()
                    .toList()) {
                JsonObject modifier = JsonParser.parseString(Files.readString(
                    resource, StandardCharsets.UTF_8
                )).getAsJsonObject();
                if (!"neoforge:remove_features".equals(
                        modifier.get("type").getAsString())) {
                    continue;
                }
                assertFalse(
                    targetsNether(modifier.get("biomes")),
                    () -> "Nether remove_features modifier is forbidden: " + resource
                );
            }
        }
    }

    private static boolean isBiomeModifierJson(Path resource) {
        String path = resource.toString().replace('\\', '/');
        return path.contains("/data/")
            && path.contains("/neoforge/biome_modifier/")
            && path.endsWith(".json");
    }

    private static boolean targetsNether(JsonElement selector) {
        if (selector == null) {
            return false;
        }
        if (selector.isJsonArray()) {
            return selector.getAsJsonArray().asList().stream()
                .anyMatch(NetherSmallOreWorldgenResourcesTest::targetsNether);
        }
        if (!selector.isJsonPrimitive() || !selector.getAsJsonPrimitive().isString()) {
            return false;
        }
        return Set.of(
            "#minecraft:is_nether",
            "minecraft:nether_wastes",
            "minecraft:soul_sand_valley",
            "minecraft:crimson_forest",
            "minecraft:warped_forest",
            "minecraft:basalt_deltas"
        ).contains(selector.getAsString());
    }

    private static JsonObject load(String path) throws IOException {
        try (InputStream input = NetherSmallOreWorldgenResourcesTest.class
                .getResourceAsStream(path)) {
            assertNotNull(input, "Missing Nether worldgen resource: " + path);
            return JsonParser.parseReader(
                new InputStreamReader(input, StandardCharsets.UTF_8)
            ).getAsJsonObject();
        }
    }
}
