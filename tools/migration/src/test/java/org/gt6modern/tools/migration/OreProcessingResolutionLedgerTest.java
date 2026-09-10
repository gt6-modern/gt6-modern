// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.google.gson.JsonArray;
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
import org.junit.jupiter.api.Test;

/** Locks the final P12-F02 ownership arbitration for the legacy ore-processing domain. */
class OreProcessingResolutionLedgerTest {
    private static final int EXPECTED_ENTRY_COUNT = 296;

    @Test
    void everyOwnedRowHasTheResolutionRequiredByItsTerminalDecision() throws IOException {
        JsonObject ledger = loadLedger();
        assertEquals("fixed-source-ownership-table", ledger.get("classificationMode").getAsString());

        Set<String> sourceKeys = new HashSet<>();
        Map<String, Integer> families = new HashMap<>();
        for (var element : entries(ledger)) {
            JsonObject entry = element.getAsJsonObject();
            String sourceKey = entry.get("sourceEntryKey").getAsString();
            String resolution = entry.get("resolution").getAsString();
            String decision = entry.get("decision").getAsString();
            assertTrue(sourceKeys.add(sourceKey), "duplicate sourceEntryKey: " + sourceKey);

            if (decision.startsWith("P12-F02/")) {
                assertEquals("MIGRATED", resolution, sourceKey);
                families.merge("P12-F02", 1, Integer::sum);
            } else if (decision.startsWith("P12-F03/")) {
                assertEquals("PARTIALLY_MIGRATED", resolution, sourceKey);
                families.merge("P12-F03", 1, Integer::sum);
            } else if (decision.startsWith("P12-F08/")) {
                assertEquals("PARTIALLY_MIGRATED", resolution, sourceKey);
                families.merge("P12-F08", 1, Integer::sum);
            } else if (decision.startsWith("PHASE_13_COMPAT/")) {
                assertEquals("PHASE_13_COMPAT", resolution, sourceKey);
                families.merge("PHASE_13_COMPAT", 1, Integer::sum);
            } else if (decision.startsWith("INTENTIONAL_DROP/")) {
                assertEquals("INTENTIONAL_DROP", resolution, sourceKey);
                families.merge("INTENTIONAL_DROP", 1, Integer::sum);
            } else {
                fail("unknown decision family for " + sourceKey + ": " + decision);
            }
            assertFalse(
                resolution.equals("PARTIALLY_MIGRATED") && decision.startsWith("P12-F02/"),
                sourceKey
            );
        }

        assertEquals(EXPECTED_ENTRY_COUNT, sourceKeys.size());
        assertTrue(families.getOrDefault("P12-F02", 0) > 0);
        assertTrue(families.getOrDefault("P12-F03", 0) > 0);
        assertTrue(families.getOrDefault("P12-F08", 0) > 0);
        assertTrue(families.getOrDefault("PHASE_13_COMPAT", 0) > 0);
        assertEquals(1, families.getOrDefault("INTENTIONAL_DROP", 0));
    }

    @Test
    void byProductListDisplayRecipeIsAnExplicitIntentionalDrop() throws IOException {
        JsonObject fake = null;
        for (var element : entries(loadLedger())) {
            JsonObject entry = element.getAsJsonObject();
            if (entry.get("sourceEntryKey").getAsString().contains("addfakerecipe")) {
                assertNull(fake, "multiple fake recipe entries");
                fake = entry;
            }
        }
        assertNotNull(fake);
        assertEquals("INTENTIONAL_DROP", fake.get("resolution").getAsString());
        assertEquals(
            "INTENTIONAL_DROP/byproduct-list-display",
            fake.get("decision").getAsString()
        );
        assertTrue(fake.get("evidence").getAsString().contains("ByProductList"));
        assertTrue(fake.get("evidence").getAsString().contains("D079"));
    }

    @Test
    void compatibilityRowsAreDeferredToPhaseThirteen() throws IOException {
        int compatibilityRows = 0;
        for (var element : entries(loadLedger())) {
            JsonObject entry = element.getAsJsonObject();
            if (entry.get("decision").getAsString().startsWith("PHASE_13_COMPAT/")) {
                assertEquals("PHASE_13_COMPAT", entry.get("resolution").getAsString());
                compatibilityRows++;
            }
        }
        assertTrue(compatibilityRows >= 35, "expected IC2 and cross-mod compatibility rows");
    }

    @Test
    void baseGameAndGtOwnedSiftingRowsRemainWithTheSharedRecipePackage() throws IOException {
        JsonObject ledger = loadLedger();
        for (int line : new int[] {224, 225, 242, 254, 264, 267, 271, 272, 273, 274}) {
            JsonObject entry = entryAtLine(ledger, line);
            assertEquals("PARTIALLY_MIGRATED", entry.get("resolution").getAsString(),
                "Loader_Recipes_Ores.java:" + line);
            assertEquals(
                "P12-F08/shared-handler-or-alternate-processing",
                entry.get("decision").getAsString(),
                "Loader_Recipes_Ores.java:" + line
            );
        }

        for (int line : new int[] {193, 223, 243, 279}) {
            JsonObject entry = entryAtLine(ledger, line);
            assertEquals("PHASE_13_COMPAT", entry.get("resolution").getAsString(),
                "Loader_Recipes_Ores.java:" + line);
            assertTrue(entry.get("decision").getAsString().startsWith("PHASE_13_COMPAT/"));
        }
    }

    @Test
    void decisionSummaryMatchesEveryEntry() throws IOException {
        JsonObject ledger = loadLedger();
        Map<String, Integer> actual = new HashMap<>();
        for (var element : entries(ledger)) {
            String decision = element.getAsJsonObject().get("decision").getAsString();
            actual.merge(decision, 1, Integer::sum);
        }
        JsonObject summary = ledger.getAsJsonObject("decisionSummary");
        assertEquals(actual.size(), summary.size());
        summary.entrySet().forEach(entry ->
            assertEquals(entry.getValue().getAsInt(), actual.get(entry.getKey()), entry.getKey())
        );
        assertEquals(EXPECTED_ENTRY_COUNT, actual.values().stream().mapToInt(Integer::intValue).sum());
    }

    private static JsonArray entries(JsonObject ledger) {
        return ledger.getAsJsonArray("entries");
    }

    private static JsonObject entryAtLine(JsonObject ledger, int line) {
        String anchor = "loader_recipes_ores.java-" + line + "-";
        JsonObject match = null;
        for (var element : entries(ledger)) {
            JsonObject entry = element.getAsJsonObject();
            if (entry.get("sourceEntryKey").getAsString().contains(anchor)) {
                assertNull(match, "multiple entries at Loader_Recipes_Ores.java:" + line);
                match = entry;
            }
        }
        assertNotNull(match, "missing Loader_Recipes_Ores.java:" + line);
        return match;
    }

    @Test
    void trackedLedgerStaysLfOnly() throws IOException {
        // Regression guard: tracked resolution JSON is LF-only regardless of OS
        // defaults (.gitattributes *.json eol=lf); a CRLF rewrite by a Windows
        // tool must fail here instead of being masked by clean-filter renorm.
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        byte[] raw = Files.readAllBytes(
            root.resolve("migration/resolutions/007-t127f-ore-processing-recipes.json")
        );
        for (byte b : raw) {
            assertFalse(b == '\r', "tracked ledger must use LF only, found CR");
        }
    }

    private static JsonObject loadLedger() throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        return JsonParser.parseString(Files.readString(
            root.resolve("migration/resolutions/007-t127f-ore-processing-recipes.json"),
            StandardCharsets.UTF_8
        )).getAsJsonObject();
    }
}
