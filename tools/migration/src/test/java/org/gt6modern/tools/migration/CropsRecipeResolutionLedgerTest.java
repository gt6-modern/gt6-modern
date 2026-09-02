// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Locks the fail-closed T128 adjudication of Loader_Recipes_Crops.java. */
class CropsRecipeResolutionLedgerTest {
    private static final String SOURCE_PATH =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_Crops.java";
    private static final String KEY_PREFIX =
        "recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-";
    private static final String TERMINAL_KEY = KEY_PREFIX
        + "742-c32-addrecipe1-4124a7aed8c50674";
    private static final Pattern LINE = Pattern.compile(
        Pattern.quote(KEY_PREFIX) + "(\\d+)-c\\d+-[a-z0-9]+-[0-9a-f]+"
    );

    @Test
    void adjudicationCatalogLocksEverySourceKeyAndAllFourBuckets() throws IOException {
        JsonObject catalog = load("migration/generated/t128-recipes-crops-adjudication.json");
        assertEquals("t128-recipes-crops-adjudication", catalog.get("catalogId").getAsString());
        assertEquals(SOURCE_PATH, catalog.get("sourcePath").getAsString());
        assertEquals(133, catalog.get("entryCount").getAsInt());
        assertEquals(0, catalog.get("runtimeReadyCount").getAsInt());
        assertEquals(1, catalog.get("terminalCount").getAsInt());
        assertEquals(132, catalog.get("unchangedUnreviewedCount").getAsInt());
        assertEquals(Set.of(TERMINAL_KEY), strings(catalog.getAsJsonArray("terminalSourceEntryKeys")));

        Map<String, Integer> expectedCounts = Map.of(
            "T128-CROPS/runtime-oredict-listener", 120,
            "T128-CROPS/runtime-loop-context", 11,
            "T128-CROPS/extractor-addreciplex-gap", 1,
            "T128-CROPS/optional-harvestcraft-phase13", 1
        );
        JsonObject summary = catalog.getAsJsonObject("classificationCounts");
        assertEquals(expectedCounts.keySet(), summary.keySet());
        expectedCounts.forEach((classification, count) ->
            assertEquals(count, summary.get(classification).getAsInt(), classification)
        );

        Set<String> keys = new HashSet<>();
        Set<Integer> loopLines = new HashSet<>();
        Map<String, Integer> actualCounts = new HashMap<>();
        JsonObject line49 = null;
        JsonObject line742 = null;
        int blocked = 0;
        int terminal = 0;
        for (JsonElement element : catalog.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get("sourceEntryKey").getAsString();
            assertTrue(keys.add(key), "duplicate catalog key " + key);
            Matcher matcher = LINE.matcher(key);
            assertTrue(matcher.matches(), "unexpected crop sourceEntryKey " + key);
            int line = Integer.parseInt(matcher.group(1));
            assertEquals(line, entry.get("sourceLine").getAsInt(), key);
            String classification = entry.get("classification").getAsString();
            actualCounts.merge(classification, 1, Integer::sum);
            if (classification.equals("T128-CROPS/runtime-loop-context")) {
                loopLines.add(line);
                assertEquals("loop-context", entry.get("unresolvedReason").getAsString());
            }
            if (classification.equals("T128-CROPS/runtime-oredict-listener")) {
                assertEquals("dynamic-argument", entry.get("unresolvedReason").getAsString());
            }
            if (entry.get("outcome").getAsString().equals("UNREVIEWED_BLOCKED")) {
                assertTrue(entry.get("blockerEvidence").getAsString().contains("UNREVIEWED"), key);
                blocked++;
            } else {
                assertEquals("PHASE_13_COMPAT", entry.get("outcome").getAsString(), key);
                terminal++;
            }
            if (line == 49) {
                line49 = entry;
            } else if (line == 742) {
                line742 = entry;
            }
        }

        assertEquals(133, keys.size());
        assertEquals(expectedCounts, actualCounts);
        assertEquals(132, blocked);
        assertEquals(1, terminal);
        assertEquals(Set.of(160, 176, 193, 210, 226, 242, 377, 456, 463, 810, 827), loopLines);

        assertNotNull(line49);
        assertEquals("T128-CROPS/extractor-addreciplex-gap",
            line49.get("classification").getAsString());
        assertEquals("missing", line49.get("catalogStatus").getAsString());
        assertEquals("extractor-gap", line49.get("unresolvedReason").getAsString());
        assertTrue(line49.get("blockerEvidence").getAsString().contains("two-name listener"));

        assertNotNull(line742);
        assertEquals(TERMINAL_KEY, line742.get("sourceEntryKey").getAsString());
        assertEquals("T128-CROPS/optional-harvestcraft-phase13",
            line742.get("classification").getAsString());
        assertEquals("resolved", line742.get("catalogStatus").getAsString());
        assertTrue(line742.get("blockerEvidence").getAsString().contains("HarvestCraft"));
    }

    @Test
    void resolution019ChangesExactlyThePureHarvestCraftKey() throws IOException {
        JsonObject inventory = load("migration/generated/legacy-inventory.json");
        Set<String> inventoryKeys = new HashSet<>();
        for (JsonElement element : inventory.getAsJsonObject("categories").getAsJsonArray("recipes")) {
            JsonObject entry = element.getAsJsonObject();
            if (!SOURCE_PATH.equals(entry.getAsJsonObject("source").get("path").getAsString())) {
                continue;
            }
            assertEquals("UNREVIEWED", entry.get("reviewState").getAsString());
            inventoryKeys.add(entry.get("entryKey").getAsString());
        }
        assertEquals(133, inventoryKeys.size());

        JsonObject resolution = load("migration/resolutions/019-t128-recipes-crops.json");
        assertEquals("019-t128-recipes-crops", resolution.get("batchId").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", resolution.get("reviewStatus").getAsString());
        assertEquals(0, resolution.get("runtimeReadyCount").getAsInt());
        JsonArray entries = resolution.getAsJsonArray("entries");
        assertEquals(1, entries.size());
        JsonObject entry = entries.get(0).getAsJsonObject();
        assertEquals(TERMINAL_KEY, entry.get("sourceEntryKey").getAsString());
        assertTrue(inventoryKeys.contains(TERMINAL_KEY));
        assertEquals("PHASE_13_COMPAT", entry.get("resolution").getAsString());
        assertEquals("T128-CROPS/optional-harvestcraft-phase13",
            entry.get("decision").getAsString());
        assertFalse(entry.get("resolution").getAsString().equals("PARTIALLY_MIGRATED"));
        assertTrue(entry.get("evidence").getAsString().contains("MD.HaC.mLoaded"));
        assertTrue(strings(entry.getAsJsonArray("testEvidence"))
            .contains("CropsRecipeResolutionLedgerTest"));
    }

    @Test
    void generatedLedgerLeavesAllOtherCropKeysUnreviewed() throws IOException {
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        Map<String, Integer> counts = new HashMap<>();
        Set<String> cropKeys = new HashSet<>();
        Set<String> changedKeys = new HashSet<>();
        JsonObject terminal = null;
        for (JsonElement element : ledger.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get("sourceEntryKey").getAsString();
            if (!key.startsWith(KEY_PREFIX)) {
                continue;
            }
            cropKeys.add(key);
            String state = entry.get("resolution").getAsString();
            counts.merge(state, 1, Integer::sum);
            if (!state.equals("UNREVIEWED")) {
                changedKeys.add(key);
                terminal = entry;
            }
        }

        assertEquals(133, cropKeys.size());
        assertEquals(Map.of("UNREVIEWED", 132, "PHASE_13_COMPAT", 1), counts);
        assertEquals(Set.of(TERMINAL_KEY), changedKeys);
        assertNotNull(terminal);
        assertEquals("019-t128-recipes-crops", terminal.get("reviewSource").getAsString());
        assertEquals("T128-CROPS/optional-harvestcraft-phase13",
            terminal.get("decision").getAsString());
    }

    @Test
    void harvestCraftDeferralHasNoGt6BaseDependencyGap() throws IOException {
        JsonObject fluidCatalog = load("migration/generated/fluid-catalog.json");
        boolean distilledWater = false;
        for (JsonElement element : fluidCatalog.getAsJsonArray("fluids")) {
            if (element.getAsJsonObject().get("id").getAsString()
                .equals("gt6modern:distilled_water")) {
                distilledWater = true;
                break;
            }
        }
        assertTrue(distilledWater, "FL.DistW must already resolve in the base fluid catalog");

        JsonObject reviewed = load("migration/reviewed/batch-003-chem-fluids.json");
        boolean dryingMap = false;
        for (JsonElement element : reviewed.getAsJsonArray("fluidRecipes")) {
            if (element.getAsJsonObject().get("recipeMap").getAsString().equals("drying")) {
                dryingMap = true;
                break;
            }
        }
        assertTrue(dryingMap, "the GT6-owned Drying recipe map must already be reviewed");
    }

    private static Set<String> strings(JsonArray array) {
        Set<String> result = new HashSet<>();
        for (JsonElement element : array) {
            result.add(element.getAsString());
        }
        return result;
    }

    private static JsonObject load(String relativePath) throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        return JsonParser.parseString(Files.readString(
            root.resolve(relativePath), StandardCharsets.UTF_8
        )).getAsJsonObject();
    }
}
