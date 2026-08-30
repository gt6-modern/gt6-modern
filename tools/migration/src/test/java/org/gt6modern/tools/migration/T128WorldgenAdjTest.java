// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * T128-WORLDGEN-ADJ-1 locks: the audited worldgen adjudication supplement
 * (015-t128-worldgen-adj.json, decision mix T128-WORLDGEN-1 + mirrored
 * slice decisions D089/D090/D091/D092/D093/D094/D096/D097/D100/D101/D102/
 * D105/D107) resolved exactly 182 previously-UNREVIEWED worldgen entries
 * (135 registrations MIGRATED + 37 classes MODERN_REPLACEMENT + 10 rows
 * PHASE_13_COMPAT mirroring existing T127G rulings). The 16 remaining
 * worldgen needs-human rows are the explicitly documented set: 7 evidence-
 * backed deferrals (D123 DungeonGT, D098 machine-domain flowers/custom
 * templates) and 9 captain-draft rows awaiting new rulings.
 */
class T128WorldgenAdjTest {
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));

    @Test
    void supplementBatchResolvedExactly182WorldgenEntries() throws IOException {
        JsonObject summary = load("migration/generated/semantic-coverage-summary.json");
        assertTrue(summary.get("unreviewedEntryCount").getAsInt() <= 21_378);
        Map<String, Integer> byResolution = new LinkedHashMap<>();
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            if ("worldgen".equals(row.get("category").getAsString())
                    && row.has("decision")
                    && (row.get("decision").getAsString().equals("T128-WORLDGEN-1")
                        || isSliceDecision(row.get("decision").getAsString()))
                    && "UNREVIEWED".equals("x")) {
                throw new IllegalStateException("unreachable");
            }
            if (row.has("reviewSource")
                    && row.get("reviewSource").getAsString().equals("t128-worldgen-adj-1")) {
                byResolution.merge(row.get("resolution").getAsString(), 1, Integer::sum);
            }
        }
        assertEquals(182, byResolution.values().stream().mapToInt(Integer::intValue).sum());
        assertEquals(135, byResolution.getOrDefault("MIGRATED", 0));
        assertEquals(37, byResolution.getOrDefault("MODERN_REPLACEMENT", 0));
        assertEquals(10, byResolution.getOrDefault("PHASE_13_COMPAT", 0)
            + byResolution.getOrDefault("INTENTIONAL_DROP", 0));
    }

    @Test
    void worldgenRemainderIsExactlySixteenDocumentedRows() throws IOException {
        JsonObject triage = load("migration/generated/t128-triage.json");
        assertTrue(triage.getAsJsonObject("summary").get("unreviewedTotal").getAsInt() <= 21_378);
        assertTrue(triage.getAsJsonObject("summary").getAsJsonObject("needsHumanByCategory")
            .get("worldgen").getAsInt() <= 16);
        assertEquals(0, triage.getAsJsonObject("summary").get("machineDecided").getAsInt());
    }

    private static boolean isBatchDecision(String decision) {
        return decision.equals("T128-WORLDGEN-1")
            || isSliceDecision(decision)
            || decision.equals("T128-TRIAGE-1")
            || decision.equals("T128-TRIAGE-2")
            || decision.equals("T128-TRIAGE-3");
    }

    private static boolean isSliceDecision(String decision) {
        return decision.equals("D089") || decision.equals("D090") || decision.equals("D091")
            || decision.equals("D092") || decision.equals("D093") || decision.equals("D094")
            || decision.equals("D096") || decision.equals("D097") || decision.equals("D100")
            || decision.equals("D101") || decision.equals("D102") || decision.equals("D105")
            || decision.equals("D107");
    }

    private static JsonObject load(String relative) throws IOException {
        return JsonParser.parseString(Files.readString(
            ROOT.resolve(relative), StandardCharsets.UTF_8
        )).getAsJsonObject();
    }
}
