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

/**
 * Data-pack activation contract for the T127G-W-I2 (D100) Nether
 * bedrock-ore slice: 39 registrations on the exact Nether dimension.
 */
class NetherBedrockOreWorldgenResourcesTest {
    @Test
    void configuredPlacedAndModifierResourcesTargetOnlyTheNetherCatalog()
            throws IOException {
        JsonObject configured = load(
            "/data/gt6modern/worldgen/configured_feature/nether_bedrock_ores.json"
        );
        assertEquals("gt6modern:bedrock_ore", configured.get("type").getAsString());
        assertEquals(
            "gt6modern:nether_bedrock_ores",
            configured.getAsJsonObject("config").get("catalog").getAsString()
        );

        JsonObject placed = load(
            "/data/gt6modern/worldgen/placed_feature/nether_bedrock_ores.json"
        );
        assertEquals("gt6modern:nether_bedrock_ores", placed.get("feature").getAsString());
        assertEquals(0, placed.getAsJsonArray("placement").size());

        JsonObject modifier = load(
            "/data/gt6modern/neoforge/biome_modifier/add_nether_bedrock_ores.json"
        );
        assertEquals("neoforge:add_features", modifier.get("type").getAsString());
        assertEquals("#minecraft:is_nether", modifier.get("biomes").getAsString());
        assertEquals(
            "gt6modern:nether_bedrock_ores", modifier.get("features").getAsString()
        );
        assertEquals("underground_ores", modifier.get("step").getAsString());
    }

    /**
     * D100 vanilla-ore audit stance: vanilla Nether ores are untracked and
     * allowed (legacy additive semantics) - no removal modifier may exist.
     */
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
        try (InputStream input = NetherBedrockOreWorldgenResourcesTest.class
                .getResourceAsStream(path)) {
            assertNotNull(input, "Missing Nether worldgen resource: " + path);
            return JsonParser.parseReader(
                new InputStreamReader(input, StandardCharsets.UTF_8)
            ).getAsJsonObject();
        }
    }
}
