// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * P12-F06 S2: locks the reviewed fuel batch (batch-021-fuels) against the
 * T120 inventory and resolution 020 — the 81 owned Loader_Fuels keys split
 * into 75 partially-migrated keys (120 runtime rows) plus 6 runtime-honest
 * drops, with the pinned numeric anchors.
 */
class FuelReviewedBatchLedgerTest {
    private static final String FUEL_SOURCE =
        "src/main/java/gregtech/loaders/b/Loader_Fuels.java";
    private static final String BATCH = "migration/reviewed/batch-021-fuels.json";
    private static final String RESOLUTION = "migration/resolutions/020-t128-recipes-fuels.json";

    private static final Set<String> FUEL_MAPS = Set.of(
        "fluid_bed", "burn", "gas", "hot", "plasma", "engine", "turbine", "magic");
    private static final Map<String, Integer> ROW_LEDGER = Map.of(
        "fluid_bed", 37, "burn", 45, "gas", 9, "hot", 11, "engine", 17, "turbine", 1);

    @Test
    void batchStructureAndRowLedgerStayPinned() throws IOException {
        JsonObject batch = load(BATCH);
        assertEquals("batch-021-fuels", batch.get("batchId").getAsString());
        assertEquals("fuel-entries", batch.get("kind").getAsString());
        assertEquals("APPROVED_FOR_GENERATION", batch.get("reviewStatus").getAsString());

        JsonArray entries = batch.getAsJsonArray("fuelEntries");
        assertEquals(120, entries.size());
        Map<String, Integer> mapCounts = new HashMap<>();
        Set<String> modernIds = new HashSet<>();
        for (JsonElement element : entries) {
            JsonObject entry = element.getAsJsonObject();
            String map = entry.get("fuelMap").getAsString();
            assertTrue(FUEL_MAPS.contains(map), map);
            mapCounts.merge(map, 1, Integer::sum);
            assertTrue(modernIds.add(entry.get("modernId").getAsString()),
                "duplicate modernId " + entry.get("modernId").getAsString());

            assertTrue(entry.get("burnRatePerTick").getAsLong() < 0,
                "fuel rate is generation semantics: " + entry.get("modernId").getAsString());
            assertTrue(entry.get("burnDurationTicks").getAsLong() > 0);
            assertTrue(entry.getAsJsonObject("legacyProvenance").keySet()
                .containsAll(Set.of("reviewBasis", "legacyFile", "legacyLines",
                    "registrationSite")));
            int inputs = 0;
            if (entry.has("inputFluid")) {
                inputs++;
                assertTrue(entry.getAsJsonObject("inputFluid").get("amountMb").getAsLong() > 0);
            }
            if (entry.has("inputMaterial")) {
                inputs++;
                assertTrue(entry.has("inputForm"));
            }
            assertTrue(inputs >= 1, "fuel entry needs an input: "
                + entry.get("modernId").getAsString());
        }
        assertEquals(ROW_LEDGER, mapCounts);

        // The furnace map stays row-less (runtime-derived), as do plasma/magic.
        Set<String> mapsWithRows = Set.copyOf(mapCounts.keySet());
        assertTrue(!mapsWithRows.contains("furnace"));
        assertTrue(!mapsWithRows.contains("plasma"));
        assertTrue(!mapsWithRows.contains("magic"));
    }

    @Test
    void ownedKeysSplitIntoSeventyFivePartialAndSixDrops() throws IOException {
        JsonObject batch = load(BATCH);
        Set<String> inventory = inventoryKeys();
        assertEquals(108, inventory.size());

        Set<String> rowKeys = new HashSet<>();
        batch.getAsJsonArray("fuelEntries").forEach(element ->
            rowKeys.add(element.getAsJsonObject().get("sourceEntryKey").getAsString()));
        assertEquals(75, rowKeys.size());
        rowKeys.forEach(key -> assertTrue(inventory.contains(key), key));

        Set<String> dropKeys = new HashSet<>();
        batch.getAsJsonArray("runtimeHonestDrops").forEach(element ->
            dropKeys.add(element.getAsJsonObject().get("sourceEntryKey").getAsString()));
        // A key that also contributed surviving rows stays PARTIALLY_MIGRATED;
        // its inner drops are provenance details inside that key's entry.
        dropKeys.removeAll(rowKeys);
        assertEquals(6, dropKeys.size());
        dropKeys.forEach(key -> assertTrue(inventory.contains(key), key));

        Set<String> keyIntersection = new HashSet<>(rowKeys);
        keyIntersection.retainAll(dropKeys);
        assertTrue(keyIntersection.isEmpty(), "a key is either partial or dropped");
        assertEquals(81, rowKeys.size() + dropKeys.size());

        JsonObject resolution = load(RESOLUTION);
        assertEquals(Map.of(
            "PHASE_13_COMPAT", 27,
            "PARTIALLY_MIGRATED", 75,
            "INTENTIONAL_DROP", 6,
            "UNREVIEWED_BLOCKED", 0), mapOf(resolution.getAsJsonObject("decisionSummary")));
        Map<String, String> resolutionByKey = new HashMap<>();
        resolution.getAsJsonArray("entries").forEach(element -> {
            JsonObject entry = element.getAsJsonObject();
            resolutionByKey.put(entry.get("sourceEntryKey").getAsString(),
                entry.get("resolution").getAsString());
        });
        rowKeys.forEach(key -> assertEquals("PARTIALLY_MIGRATED", resolutionByKey.get(key), key));
        dropKeys.forEach(key -> assertEquals("INTENTIONAL_DROP", resolutionByKey.get(key), key));
    }

    @Test
    void reviewedNumericAnchorsMatchThePinnedLegacyCalls() throws IOException {
        JsonObject batch = load(BATCH);
        Map<String, JsonObject> byId = new HashMap<>();
        batch.getAsJsonArray("fuelEntries").forEach(element -> {
            JsonObject entry = element.getAsJsonObject();
            byId.put(entry.get("modernId").getAsString(), entry);
        });

        // Loader_Fuels L45: glue 1 mB, 4 EU/t for 1 tick -> 1 mB CO2.
        JsonObject glue = byId.get("burn/glue");
        assertNotNull(glue);
        assertEquals(-4, glue.get("burnRatePerTick").getAsLong());
        assertEquals(1, glue.get("burnDurationTicks").getAsLong());
        assertEquals(1, glue.getAsJsonObject("inputFluid").get("amountMb").getAsLong());

        // Loader_Fuels L39: one coal dust + 72 mB calcite water, 1 EU/t for
        // 120000 ticks (200 * 8 * 3 * 25), nine 1/72nd dark-ash piles.
        JsonObject coalDust = byId.get("fluid_bed/coal_dust");
        assertNotNull(coalDust);
        assertEquals("gt6modern:coal", coalDust.get("inputMaterial").getAsString());
        assertEquals("dust", coalDust.get("inputForm").getAsString());
        assertEquals(-1, coalDust.get("burnRatePerTick").getAsLong());
        assertEquals(120_000, coalDust.get("burnDurationTicks").getAsLong());
        JsonObject output = coalDust.getAsJsonArray("itemOutputs").get(0).getAsJsonObject();
        assertEquals("gt6modern:dark_ashes", output.get("material").getAsString());
        assertEquals("dust_div72", output.get("form").getAsString());
        assertEquals(9, output.get("count").getAsLong());

        // Loader_Fuels L38: the block row scales by nine and burns to 648 mB.
        JsonObject charcoalBlock = byId.get("fluid_bed/charcoal_block_dust");
        assertNotNull(charcoalBlock);
        assertEquals(1_080_000, charcoalBlock.get("burnDurationTicks").getAsLong());
        assertEquals(648, charcoalBlock.getAsJsonObject("inputFluid").get("amountMb").getAsLong());

        // Loader_Fuels L42 (1/72nd dust rows) is a runtime-honest full drop.
        assertNull(byId.get("fluid_bed/coal_dust_div72"));
        assertNull(byId.get("fluid_bed/charcoal_dust_div72"));

        // Loader_Fuels L213: 160 mB steam -> 1 mB distilled water at 5 ticks.
        JsonObject steam = byId.get("turbine/steam");
        assertNotNull(steam);
        assertEquals(160, steam.getAsJsonObject("inputFluid").get("amountMb").getAsLong());
        assertEquals(5, steam.get("burnDurationTicks").getAsLong());

        // Loader_Fuels L192: lava is the only native-namespace fuel input.
        JsonObject lava = byId.get("hot/lava");
        assertNotNull(lava);
        assertEquals("minecraft:lava", lava.getAsJsonObject("inputFluid").get("fluid").getAsString());
        assertEquals(5, lava.get("burnDurationTicks").getAsLong());
    }

    @Test
    void fluidIdentitiesStayCatalogBacked() throws IOException {
        JsonObject batch = load(BATCH);
        Set<String> catalogIds = new HashSet<>();
        JsonObject catalog = load("migration/generated/fluid-catalog.json");
        catalog.getAsJsonArray("fluids").forEach(element ->
            catalogIds.add(element.getAsJsonObject().get("id").getAsString()));
        Set<String> allowedNative = Set.of("minecraft:water", "minecraft:lava");

        batch.getAsJsonArray("fuelEntries").forEach(element -> {
            JsonObject entry = element.getAsJsonObject();
            if (entry.has("inputFluid")) {
                String fluid = entry.getAsJsonObject("inputFluid").get("fluid").getAsString();
                assertTrue(catalogIds.contains(fluid) || allowedNative.contains(fluid),
                    "uncatalogued fluid " + fluid + " in " + entry.get("modernId").getAsString());
            }
            entry.getAsJsonArray("fluidOutputs").forEach(output -> {
                String fluid = output.getAsJsonObject().get("fluid").getAsString();
                assertTrue(catalogIds.contains(fluid) || allowedNative.contains(fluid),
                    "uncatalogued fluid " + fluid + " in " + entry.get("modernId").getAsString());
            });
        });
    }

    private static Map<String, Integer> mapOf(JsonObject object) {
        Map<String, Integer> values = new HashMap<>();
        object.entrySet().forEach(entry ->
            values.put(entry.getKey(), entry.getValue().getAsInt()));
        return values;
    }

    private static Set<String> inventoryKeys() throws IOException {
        // Loader_Fuels owns 108 of the inventory's ~3.2k recipe keys; the
        // T128 fuel scope is the loader-prefixed slice only.
        String prefix = "recipes/src-main-java-gregtech-loaders-b-loader_fuels.java-";
        Set<String> keys = new HashSet<>();
        load("migration/generated/legacy-inventory.json")
            .getAsJsonObject("categories").getAsJsonArray("recipes")
            .forEach(element -> {
                String key = element.getAsJsonObject().get("entryKey").getAsString();
                if (key.startsWith(prefix)) keys.add(key);
            });
        return keys;
    }

    private static JsonObject load(String relativePath) throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        return JsonParser.parseString(Files.readString(
            root.resolve(relativePath), StandardCharsets.UTF_8)).getAsJsonObject();
    }
}
