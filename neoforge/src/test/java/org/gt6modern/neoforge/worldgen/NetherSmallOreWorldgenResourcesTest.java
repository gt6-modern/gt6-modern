// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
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
    void noVanillaNetherOreRemovalResourceIsAdded() {
        for (String name : new String[] {
            "remove_vanilla_nether_ores",
            "remove_vanilla_nether_gold",
            "remove_vanilla_nether_quartz",
            "remove_vanilla_ancient_debris"
        }) {
            assertNull(getClass().getResourceAsStream(
                "/data/gt6modern/neoforge/biome_modifier/" + name + ".json"
            ), name);
        }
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
