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
import java.util.Map;
import org.gt6modern.core.worldgen.StoneLayerBiomeGroup;
import org.junit.jupiter.api.Test;

/**
 * T127G task 8 (D094): locks the 19 {@code gt6modern:stone_layer_biomes/*}
 * biome-tag resources against the reviewed 1.7.10 {@code BIOMES_*}
 * → 1.21.1 successor mapping (legacy CS.java L248-L296 membership; the
 * mod-only groups map to intentionally empty tags — clean-install parity).
 */
class StoneLayerBiomeTagsTest {

    @Test
    void everyGroupHasATagResourceWithTheReviewedMembership() throws IOException {
        for (Map.Entry<StoneLayerBiomeGroup, List<String>> entry
                : expectedMembership().entrySet()) {
            String path = entry.getKey().tagId().path();
            JsonObject tag = load("/data/gt6modern/tags/worldgen/biome/" + path + ".json");
            assertFalse(tag.get("replace").getAsBoolean(), path);
            assertEquals(entry.getValue(), values(tag), path);
        }
    }

    @Test
    void theEnumCoversExactlyTheShippedResources() {
        // One resource per enum constant — no orphan tags, no missing tags.
        int resources = 0;
        for (StoneLayerBiomeGroup group : StoneLayerBiomeGroup.values()) {
            assertNotNull(
                StoneLayerBiomeTagsTest.class.getResourceAsStream(
                    "/data/gt6modern/tags/worldgen/biome/" + group.tagId().path() + ".json"
                ),
                "missing tag resource for " + group
            );
            resources++;
        }
        assertEquals(19, resources);
    }

    /**
     * The reviewed mapping: vanilla 1.7.10 members become their 1.21.1
     * successor ids (or vanilla group tags where the 1.18 split successors
     * are best expressed as a tag, e.g. ocean temperature variants); the
     * fully mod-hosted groups (VOLCANIC L284, MAGICAL L288, RADIOACTIVE
     * L294) stay empty exactly as in a clean legacy install.
     */
    private static Map<StoneLayerBiomeGroup, List<String>> expectedMembership() {
        return Map.ofEntries(
            // CS.java L281: extremeHills/Edge/Plus + stoneBeach.
            Map.entry(StoneLayerBiomeGroup.MOUNTAINS, List.of(
                "#minecraft:is_mountain", "#minecraft:is_hill",
                "minecraft:stony_shore", "minecraft:windswept_gravelly_hills")),
            // L255: jungle/jungleHills/jungleEdge.
            Map.entry(StoneLayerBiomeGroup.JUNGLE, List.of("#minecraft:is_jungle")),
            // L284: Fire Swamp/Volcano/... — mod biomes only.
            Map.entry(StoneLayerBiomeGroup.VOLCANIC, List.of()),
            // L269: icePlains/iceMountains/coldTaiga(+Hills)/frozenRiver +
            // "Ice Ocean"/"Ice Plains Spikes".
            Map.entry(StoneLayerBiomeGroup.FROZEN, List.of(
                "minecraft:snowy_plains", "minecraft:ice_spikes",
                "minecraft:snowy_taiga", "minecraft:frozen_river",
                "minecraft:frozen_ocean", "minecraft:deep_frozen_ocean",
                "minecraft:snowy_slopes")),
            // L266: taiga family incl. cold/mega variants.
            Map.entry(StoneLayerBiomeGroup.TAIGA, List.of("#minecraft:is_taiga")),
            // L259: desert/desertHills.
            Map.entry(StoneLayerBiomeGroup.DESERT, List.of("minecraft:desert")),
            // L276: plains + "Sunflower Plains".
            Map.entry(StoneLayerBiomeGroup.PLAINS, List.of(
                "minecraft:plains", "minecraft:sunflower_plains")),
            // L263: swampland.
            Map.entry(StoneLayerBiomeGroup.SWAMP, List.of("minecraft:swamp")),
            // L251: ocean/frozenOcean/deepOcean — the 1.18 temperature
            // splits are successors of the single 1.7.10 ocean.
            Map.entry(StoneLayerBiomeGroup.OCEAN, List.of("#minecraft:is_ocean")),
            // L252: ocean family + beach/coldBeach/stoneBeach/mushroomIslandShore.
            Map.entry(StoneLayerBiomeGroup.OCEAN_BEACH, List.of(
                "#minecraft:is_ocean", "#minecraft:is_beach",
                "minecraft:stony_shore", "minecraft:mushroom_field_shore")),
            // L249: river/frozenRiver.
            Map.entry(StoneLayerBiomeGroup.RIVER_LAKE, List.of(
                "minecraft:river", "minecraft:frozen_river")),
            // L272: forest/forestHills.
            Map.entry(StoneLayerBiomeGroup.FOREST, List.of("minecraft:forest")),
            // L274: roofedForest.
            Map.entry(StoneLayerBiomeGroup.DARK_FOREST, List.of("minecraft:dark_forest")),
            // L288: Magical Forest/Eldritch/... — mod biomes only.
            Map.entry(StoneLayerBiomeGroup.MAGICAL, List.of()),
            // L294: Radioactive Wasteland — mod biome only.
            Map.entry(StoneLayerBiomeGroup.RADIOACTIVE, List.of()),
            // L260: mesa/mesaPlateau/mesaPlateau_F.
            Map.entry(StoneLayerBiomeGroup.MESA, List.of("#minecraft:is_badlands")),
            // L261: savanna/savannaPlateau.
            Map.entry(StoneLayerBiomeGroup.SAVANNA, List.of("#minecraft:is_savanna")),
            // L286: mushroomIsland/mushroomIslandShore.
            Map.entry(StoneLayerBiomeGroup.SHROOM, List.of(
                "minecraft:mushroom_fields", "minecraft:mushroom_field_shore")),
            // L271: forest/forestHills/roofedForest/birchForest(+Hills) +
            // "Flower Forest"/"Birch Hills".
            Map.entry(StoneLayerBiomeGroup.WOODS, List.of(
                "minecraft:forest", "minecraft:dark_forest",
                "minecraft:birch_forest", "minecraft:old_growth_birch_forest",
                "minecraft:flower_forest"))
        );
    }

    private static List<String> values(JsonObject object) {
        return object.getAsJsonArray("values").asList().stream()
            .map(value -> value.getAsString()).toList();
    }

    private static JsonObject load(String path) throws IOException {
        try (InputStream input = StoneLayerBiomeTagsTest.class
                .getResourceAsStream(path)) {
            assertNotNull(input, "Missing stone-layer biome tag: " + path);
            return JsonParser.parseReader(
                new InputStreamReader(input, StandardCharsets.UTF_8)
            ).getAsJsonObject();
        }
    }
}
