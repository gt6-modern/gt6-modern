// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Data-pack activation contract for the T127G-W-END End slice (D122; renumbers the void predeclared D103). */
class EndWorldgenResourcesTest {
    @Test
    void endSmallOreResourcesTargetTheEndCatalog() throws IOException {
        JsonObject configured = load(
            "/data/gt6modern/worldgen/configured_feature/end_small_ores.json"
        );
        assertEquals("gt6modern:small_ore", configured.get("type").getAsString());
        assertEquals(
            "gt6modern:end_small_ores",
            configured.getAsJsonObject("config").get("catalog").getAsString()
        );

        JsonObject placed = load(
            "/data/gt6modern/worldgen/placed_feature/end_small_ores.json"
        );
        assertEquals("gt6modern:end_small_ores", placed.get("feature").getAsString());
        assertEquals(0, placed.getAsJsonArray("placement").size());

        JsonObject modifier = load(
            "/data/gt6modern/neoforge/biome_modifier/add_end_small_ores.json"
        );
        assertEquals("neoforge:add_features", modifier.get("type").getAsString());
        assertEquals("#minecraft:is_end", modifier.get("biomes").getAsString());
        assertEquals("gt6modern:end_small_ores", modifier.get("features").getAsString());
        assertEquals("underground_ores", modifier.get("step").getAsString());
    }

    @Test
    void endLargeVeinResourcesTargetTheEndCatalog() throws IOException {
        JsonObject configured = load(
            "/data/gt6modern/worldgen/configured_feature/end_large_veins.json"
        );
        assertEquals("gt6modern:large_ore_vein", configured.get("type").getAsString());
        assertEquals(
            "gt6modern:end_large_veins",
            configured.getAsJsonObject("config").get("catalog").getAsString()
        );
        assertEquals(
            3,
            configured.getAsJsonObject("config")
                .get("grid_spacing_chunks").getAsInt()
        );

        JsonObject placed = load(
            "/data/gt6modern/worldgen/placed_feature/end_large_veins.json"
        );
        assertEquals("gt6modern:end_large_veins", placed.get("feature").getAsString());
        assertEquals(0, placed.getAsJsonArray("placement").size());

        JsonObject modifier = load(
            "/data/gt6modern/neoforge/biome_modifier/add_end_large_veins.json"
        );
        assertEquals("neoforge:add_features", modifier.get("type").getAsString());
        assertEquals("#minecraft:is_end", modifier.get("biomes").getAsString());
        assertEquals(
            "gt6modern:end_large_veins", modifier.get("features").getAsString()
        );
        assertEquals("top_layer_modification", modifier.get("step").getAsString());
    }

    @Test
    void catalogsResolveThroughTheCodeOwnedRegistries() {
        assertTrue(Gt6SmallOreCatalogs.find(Gt6SmallOreCatalogs.endSmallOresId()).isPresent());
        assertSame(
            org.gt6modern.core.worldgen.EndSmallOres.catalog(),
            Gt6SmallOreCatalogs.find(Gt6SmallOreCatalogs.endSmallOresId()).orElseThrow()
        );
        assertTrue(Gt6OreVeinCatalogs.find(Gt6OreVeinCatalogs.endLargeOreVeinsId()).isPresent());
        assertSame(
            org.gt6modern.core.worldgen.EndLargeOreVeins.catalog(),
            Gt6OreVeinCatalogs.find(Gt6OreVeinCatalogs.endLargeOreVeinsId()).orElseThrow()
        );
    }

    private static JsonObject load(String path) throws IOException {
        try (InputStream input = EndWorldgenResourcesTest.class
                .getResourceAsStream(path)) {
            assertNotNull(input, "Missing End worldgen resource: " + path);
            return JsonParser.parseReader(
                new InputStreamReader(input, StandardCharsets.UTF_8)
            ).getAsJsonObject();
        }
    }
}
