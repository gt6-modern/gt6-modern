// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Exact data-pack discovery contract for the T127G-W-I3a slice. */
class NetherDecorWorldgenResourcesTest {
    private static final Map<String, String> FEATURES = Map.of(
        "nether_clay_red", "gt6modern:nether_clay_red",
        "nether_netherquartz", "gt6modern:nether_netherquartz",
        "nether_lava_spring", "gt6modern:nether_lava_spring",
        "nether_crystals", "gt6modern:nether_crystals"
    );

    @Test
    void allNineResourcesFormThreeExactActivationGraphs() throws IOException {
        for (var entry : FEATURES.entrySet()) {
            String resource = entry.getKey();
            String feature = entry.getValue();
            JsonObject configured = load(
                "/data/gt6modern/worldgen/configured_feature/" + resource + ".json"
            );
            assertEquals(feature, configured.get("type").getAsString());
            assertEquals(new JsonObject(), configured.getAsJsonObject("config"));

            JsonObject placed = load(
                "/data/gt6modern/worldgen/placed_feature/" + resource + ".json"
            );
            assertEquals(feature, placed.get("feature").getAsString());
            assertEquals(0, placed.getAsJsonArray("placement").size());
        }

        assertModifier("add_nether_clay_red", FEATURES.get("nether_clay_red"));
        assertModifier(
            "add_nether_quartz_scatter", FEATURES.get("nether_netherquartz")
        );
        assertModifier(
            "add_nether_r_lava_spring", FEATURES.get("nether_lava_spring")
        );
        assertModifier("add_nether_qz_crystals", FEATURES.get("nether_crystals"));
        assertFalse(resourceExists(
            "/data/gt6modern/neoforge/biome_modifier/add_nether_spring.json"
        ));
    }

    @Test
    void actualNetherModifierDiscoveryKeepsTheLegacyRegistrationOrder()
            throws IOException {
        Path directory = Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("neoforge/src/main/resources/data/gt6modern/neoforge/biome_modifier");
        Set<String> targetFeatures = Set.of(
            "gt6modern:nether_bedrock_ores",
            "gt6modern:nether_clay_red",
            "gt6modern:nether_netherquartz",
            "gt6modern:nether_rocks",
            "gt6modern:nether_crystals",
            "gt6modern:nether_lava_spring",
            "gt6modern:nether_small_ores"
        );
        List<String> discovered;
        try (var files = Files.list(directory)) {
            discovered = files
                .filter(path -> path.getFileName().toString().endsWith(".json"))
                .filter(path -> targets(path, targetFeatures))
                .map(path -> path.getFileName().toString())
                .sorted()
                .toList();
        }
        assertEquals(List.of(
            "add_nether_bedrock_ores.json",
            "add_nether_clay_red.json",
            "add_nether_quartz_scatter.json",
            "add_nether_quartz_surface_rocks.json",
            "add_nether_qz_crystals.json",
            "add_nether_r_lava_spring.json",
            "add_nether_small_ores.json"
        ), discovered);
    }

    private static boolean targets(Path path, Set<String> targetFeatures) {
        try {
            JsonObject object = JsonParser.parseString(Files.readString(
                path, StandardCharsets.UTF_8
            )).getAsJsonObject();
            return object.has("features")
                && object.get("features").isJsonPrimitive()
                && targetFeatures.contains(object.get("features").getAsString());
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot inspect " + path, exception);
        }
    }

    private static void assertModifier(String name, String feature) throws IOException {
        JsonObject modifier = load(
            "/data/gt6modern/neoforge/biome_modifier/" + name + ".json"
        );
        assertEquals("neoforge:add_features", modifier.get("type").getAsString());
        assertEquals("#minecraft:is_nether", modifier.get("biomes").getAsString());
        assertEquals(feature, modifier.get("features").getAsString());
        assertEquals("underground_ores", modifier.get("step").getAsString());
        assertEquals(Set.of("type", "biomes", "features", "step"), modifier.keySet());
    }

    private static boolean resourceExists(String path) throws IOException {
        try (InputStream input = NetherDecorWorldgenResourcesTest.class
                .getResourceAsStream(path)) {
            return input != null;
        }
    }

    private static JsonObject load(String path) throws IOException {
        try (InputStream input = NetherDecorWorldgenResourcesTest.class
                .getResourceAsStream(path)) {
            assertNotNull(input, "Missing Nether decor resource: " + path);
            JsonObject object = JsonParser.parseReader(
                new InputStreamReader(input, StandardCharsets.UTF_8)
            ).getAsJsonObject();
            assertTrue(object.size() > 0, path);
            return object;
        }
    }
}
