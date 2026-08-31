// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Locks the bounded RM.java thermal recipe-map identity arbitration in batch 031. */
class ThermalRecipeMapIdentityResolutionTest {
    private static final String SOURCE = "src/main/java/gregapi/data/RM.java";
    private static final String BATCH = "t128-rm-maps-thermal";
    private static final ExpectedMap CALCINER = map(
        85,
        "recipes/gt.recipe.calciner-6fa13d41abce59dc",
        "Calciner",
        "gt.recipe.calciner",
        "CALCINER",
        "calciner",
        0
    );
    private static final List<ExpectedMap> REPLACED = List.of(
        map(73, "recipes/gt.recipe.crystallisationcrucible-66c57cf017c9b898",
            "CrystallisationCrucible", "gt.recipe.crystallisationcrucible",
            "CRYSTALLISATION_CRUCIBLE", "crystallisation_crucible", 4),
        map(76, "recipes/gt.recipe.burnmixer-6413772f79d56cfa",
            "BurnMixer", "gt.recipe.burnmixer", "BURN_MIXER", "burn_mixer", 4),
        map(77, "recipes/gt.recipe.cryomixer-30f698b8d23c21df",
            "CryoMixer", "gt.recipe.cryomixer", "CRYO_MIXER", "cryo_mixer", 5),
        map(78, "recipes/gt.recipe.cokeoven-1ade08e7b9927de8",
            "CokeOven", "gt.recipe.cokeoven", "COKE_OVEN", "coke_oven", 1),
        map(79, "recipes/gt.recipe.roaster-536d3e8e9211b6de",
            "Roasting", "gt.recipe.roaster", "ROASTING", "roasting", 4),
        map(82, "recipes/gt.recipe.magneticseparator-882c66bbd22ddf65",
            "MagneticSeparator", "gt.recipe.magneticseparator",
            "MAGNETIC_SEPARATOR", "magnetic_separator", 5),
        map(83, "recipes/gt.recipe.sifter-1537dc203989d28f",
            "Sifting", "gt.recipe.sifter", "SIFTING", "sifting", 10),
        map(86, "recipes/gt.recipe.implosioncompressor-7de568c257156b7d",
            "ImplosionCompressor", "gt.recipe.implosioncompressor",
            "IMPLOSION_COMPRESSOR", "implosion_compressor", 1)
    );
    private static final Set<Integer> SCOPE_LINES = Set.of(73, 76, 77, 78, 79, 82, 83, 85, 86);

    @Test
    void pinnedSourceAndModernIdentityEvidenceRemainExact() throws IOException {
        Map<Integer, JsonObject> inventory = inventoryRowsByLine();
        assertEquals(SCOPE_LINES, inventory.keySet());

        String constants = Files.readString(root().resolve(
            "core/src/main/java/org/gt6modern/core/recipe/StarterRecipeMaps.java"
        ), StandardCharsets.UTF_8);
        Map<String, Integer> machineMapCounts = machineMapCounts();

        for (ExpectedMap expected : REPLACED) {
            JsonObject row = inventory.get(expected.line());
            assertSourceRow(expected, row);
            assertTrue(constants.contains(
                "public static final RecipeMapId " + expected.modernConstant()
                    + " = RecipeMapId.gt6Modern(\"" + expected.modernPath() + "\");"
            ), expected.modernConstant());
            assertEquals(expected.machineConsumerCount(),
                machineMapCounts.getOrDefault(expected.legacySymbol(), 0),
                expected.legacySymbol());
        }

        assertSourceRow(CALCINER, inventory.get(CALCINER.line()));
        assertFalse(constants.contains("RecipeMapId CALCINER"),
            "Calciner must not be terminal without a modern identity");
        assertEquals(0, machineMapCounts.getOrDefault(CALCINER.legacySymbol(), 0));
    }

    @Test
    void resolutionClosesOnlyEightIdentityObjects() throws IOException {
        JsonObject batch = load("migration/resolutions/031-t128-rm-maps-thermal.json");
        assertEquals(BATCH, batch.get("batchId").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", batch.get("reviewStatus").getAsString());
        assertEquals(SOURCE, batch.get("sourcePath").getAsString());
        assertTrue(batch.get("coverageBoundary").getAsString().contains("identity only"));
        assertEquals(8, batch.getAsJsonObject("decisionSummary")
            .get("MODERN_REPLACEMENT").getAsInt());
        assertEquals(1, batch.getAsJsonObject("decisionSummary")
            .get("UNREVIEWED_BLOCKED").getAsInt());
        assertEquals(CALCINER.line(), batch.getAsJsonObject("blockerSummary")
            .get("legacyLine").getAsInt());

        Map<Integer, ExpectedMap> expectedByLine = new LinkedHashMap<>();
        REPLACED.forEach(expected -> assertNull(expectedByLine.put(expected.line(), expected)));
        JsonArray entries = batch.getAsJsonArray("entries");
        assertEquals(REPLACED.size(), entries.size());
        for (JsonElement element : entries) {
            JsonObject entry = element.getAsJsonObject();
            int line = entry.get("legacyLine").getAsInt();
            ExpectedMap expected = expectedByLine.remove(line);
            assertNotNull(expected, "unexpected or duplicate terminal line " + line);
            assertEquals(expected.sourceEntryKey(), entry.get("sourceEntryKey").getAsString());
            assertEquals("MODERN_REPLACEMENT", entry.get("resolution").getAsString());
            assertEquals("gt6modern:" + expected.modernPath(),
                entry.get("target").getAsString());
            assertEquals("D075", entry.get("decision").getAsString());
            assertEquals("RM." + expected.legacySymbol(),
                entry.get("legacyMapSymbol").getAsString());
            assertEquals(expected.legacyRegistryId(),
                entry.get("legacyRegistryId").getAsString());
            assertEquals("StarterRecipeMaps." + expected.modernConstant(),
                entry.get("modernConstant").getAsString());
            assertEquals(expected.machineConsumerCount(),
                entry.get("machineCatalogConsumerCount").getAsInt());
            assertTrue(entry.get("evidence").getAsString().contains("identity coverage only"));
            assertEquals(List.of("ThermalRecipeMapIdentityResolutionTest"),
                strings(entry.getAsJsonArray("testEvidence")));
        }
        assertTrue(expectedByLine.isEmpty());
        assertFalse(entries.toString().contains(CALCINER.sourceEntryKey()));
    }

    @Test
    void semanticLedgerMovesEightAndKeepsCalcinerUnreviewed() throws IOException {
        JsonArray entries = load("migration/generated/semantic-coverage-ledger.json")
            .getAsJsonArray("entries");
        Map<Integer, JsonObject> scope = new HashMap<>();
        for (JsonElement element : entries) {
            JsonObject entry = element.getAsJsonObject();
            if (SOURCE.equals(entry.get("sourcePath").getAsString())
                    && SCOPE_LINES.contains(entry.get("sourceLine").getAsInt())) {
                assertNull(scope.put(entry.get("sourceLine").getAsInt(), entry));
            }
        }
        assertEquals(SCOPE_LINES, scope.keySet());

        for (ExpectedMap expected : REPLACED) {
            JsonObject row = scope.get(expected.line());
            assertEquals(expected.sourceEntryKey(), row.get("sourceEntryKey").getAsString());
            assertEquals("MODERN_REPLACEMENT", row.get("resolution").getAsString());
            assertEquals("gt6modern:" + expected.modernPath(), row.get("target").getAsString());
            assertEquals("D075", row.get("decision").getAsString());
            assertEquals(BATCH, row.get("reviewSource").getAsString());
        }

        JsonObject calciner = scope.get(CALCINER.line());
        assertEquals(CALCINER.sourceEntryKey(), calciner.get("sourceEntryKey").getAsString());
        assertEquals("UNREVIEWED", calciner.get("resolution").getAsString());
        assertFalse(calciner.has("target"));
        assertFalse(calciner.has("decision"));
        assertFalse(calciner.has("reviewSource"));
    }

    private static void assertSourceRow(ExpectedMap expected, JsonObject row) {
        assertNotNull(row, "missing inventory line " + expected.line());
        assertEquals(expected.sourceEntryKey(), row.get("entryKey").getAsString());
        assertEquals(expected.legacyRegistryId(), row.get("legacyId").getAsString());
        assertEquals("UNREVIEWED", row.get("reviewState").getAsString());
        String evidence = row.getAsJsonObject("source").get("evidence").getAsString();
        assertTrue(evidence.contains(expected.legacySymbol()), expected.legacySymbol());
        assertTrue(evidence.contains(expected.legacyRegistryId()), expected.legacyRegistryId());
    }

    private static Map<Integer, JsonObject> inventoryRowsByLine() throws IOException {
        Map<Integer, JsonObject> result = new HashMap<>();
        JsonArray recipes = load("migration/generated/legacy-inventory.json")
            .getAsJsonObject("categories").getAsJsonArray("recipes");
        for (JsonElement element : recipes) {
            JsonObject row = element.getAsJsonObject();
            JsonObject source = row.getAsJsonObject("source");
            int line = source.get("line").getAsInt();
            if (SOURCE.equals(source.get("path").getAsString()) && SCOPE_LINES.contains(line)) {
                assertNull(result.put(line, row));
            }
        }
        return result;
    }

    private static Map<String, Integer> machineMapCounts() throws IOException {
        Map<String, Integer> counts = new HashMap<>();
        JsonArray machines = load("migration/generated/machine-catalog.json")
            .getAsJsonArray("machineDefinitions");
        for (JsonElement element : machines) {
            String map = element.getAsJsonObject().get("recipeMap").getAsString();
            if (!map.isBlank()) {
                counts.merge(map, 1, Integer::sum);
            }
        }
        return counts;
    }

    private static ExpectedMap map(
        int line,
        String sourceEntryKey,
        String legacySymbol,
        String legacyRegistryId,
        String modernConstant,
        String modernPath,
        int machineConsumerCount
    ) {
        return new ExpectedMap(line, sourceEntryKey, legacySymbol, legacyRegistryId,
            modernConstant, modernPath, machineConsumerCount);
    }

    private static List<String> strings(JsonArray values) {
        return values.asList().stream().map(JsonElement::getAsString).toList();
    }

    private static JsonObject load(String relativePath) throws IOException {
        return JsonParser.parseString(Files.readString(
            root().resolve(relativePath), StandardCharsets.UTF_8
        )).getAsJsonObject();
    }

    private static Path root() {
        return Path.of(System.getProperty("gt6modern.repoRoot"));
    }

    private record ExpectedMap(
        int line,
        String sourceEntryKey,
        String legacySymbol,
        String legacyRegistryId,
        String modernConstant,
        String modernPath,
        int machineConsumerCount
    ) {
    }
}
