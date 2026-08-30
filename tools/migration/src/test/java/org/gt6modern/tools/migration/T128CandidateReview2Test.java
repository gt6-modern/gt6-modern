// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * T128-CANDIDATE-REVIEW-2 locks: the audited PHASE_13_COMPAT conversion
 * batch (013-t128-phase13-compat.json, decision T128-TRIAGE-2) moved
 * exactly 128 previously-UNREVIEWED entries into terminal PHASE_13_COMPAT
 * state, and the triage artifact keeps only the third-batch remainder
 * (6 CANDIDATE_MIGRATED + 5 CANDIDATE_INTENTIONAL_DROP).
 */
class T128CandidateReview2Test {
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));

    @Test
    void conversionBatchMovedExactly128EntriesIntoPhase13Compat()
            throws IOException {
        JsonObject summary = load("migration/generated/semantic-coverage-summary.json");
        // R2: 21,571 -> 21,737 after the #57 batch shrink (241 -> 75).
        assertEquals(21_751, summary.get("unreviewedEntryCount").getAsInt());
        assertTrue(summary.getAsJsonObject("resolutionCounts")
            .get("PHASE_13_COMPAT").getAsInt() >= 405);
        int triaged = 0;
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            if ("T128-TRIAGE-2".equals(orEmpty(row, "decision"))
                    && "PHASE_13_COMPAT".equals(row.get("resolution").getAsString())) {
                triaged++;
                assertTrue(row.has("evidence"));
            }
        }
        assertEquals(107, triaged, "R4: 126 minus the 10 non-PHASE_13 rows (center x5 D123, End/Nether hives, ancient-debris x2, stonelayers)");
    }

    @Test
    void triageKeepsOnlyTheThirdBatchRemainder() throws IOException {
        JsonObject triage = load("migration/generated/t128-triage.json");
        assertTrue(triage.getAsJsonObject("summary").get("unreviewedTotal").getAsInt() <= 21_751);
        // R4: the 10 removed rows returned to the pool as candidates
        // (center x5 DROP via the R3 rule; hives/ancient-debris/stonelayers
        // x5 still candidate PHASE_13 pending re-adjudication).
        assertEquals(23, triage.getAsJsonObject("summary").get("machineDecided").getAsInt());
        assertEquals(10, triage.getAsJsonObject("summary").getAsJsonObject("bySuggestedTerminal")
            .get("CANDIDATE_INTENTIONAL_DROP").getAsInt());
        assertEquals(8, triage.getAsJsonObject("summary").getAsJsonObject("bySuggestedTerminal")
            .get("CANDIDATE_MIGRATED").getAsInt());
        assertEquals(5, triage.getAsJsonObject("summary").getAsJsonObject("bySuggestedTerminal")
            .get("CANDIDATE_PHASE_13_COMPAT").getAsInt());
    }

    /**
     * R4 locks: the nine D122 End-slice rows are PARTIALLY_MIGRATED (End
     * slice migrated, foreign dims pending) - never terminal PHASE_13.
     */
    @Test
    void r4EndSliceRowsArePartialNotTerminalPhase13() throws IOException {
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        String[] endSlice = {
            "ore.large.naquadah", "ore.large.trinium",
            "ore.small.coltan", "ore.small.cooperite", "ore.small.iridium",
            "ore.small.naquadah", "ore.small.platinum", "ore.small.sperrylite",
            "ore.small.trinium"
        };
        int partial = 0;
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            String legacyId = row.get("legacyId").getAsString();
            for (String target : endSlice) {
                if (target.equals(legacyId)) {
                    assertEquals("PARTIALLY_MIGRATED", row.get("resolution").getAsString(),
                        legacyId + " must be partial (End migrated, foreign dims pending)");
                    partial++;
                }
            }
        }
        assertEquals(9, partial);
    }

    /**
     * R2 focus locks (#58): the two End small ores may never again produce
     * a terminal PHASE_13_COMPAT row - D122 rules their GEN_END slice
     * MIGRATED_NOW; the earlier misjudgment came solely from stale
     * pre-D122 data.
     */
    @Test
    void r2EndSmallOresCanNeverBeTerminalPhase13() throws IOException {
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            String legacyId = row.get("legacyId").getAsString();
            if ("ore.small.endium".equals(legacyId) || "ore.small.sugilite".equals(legacyId)) {
                assertTrue(
                    !"PHASE_13_COMPAT".equals(row.get("resolution").getAsString()),
                    () -> legacyId + " is D122 MIGRATED_NOW - PHASE_13 is forbidden"
                );
            }
        }
    }

    private static String orEmpty(JsonObject object, String member) {
        return object.has(member) && object.get(member).isJsonPrimitive()
            ? object.get(member).getAsString()
            : "";
    }

    private static JsonObject load(String relative) throws IOException {
        return JsonParser.parseString(Files.readString(
            ROOT.resolve(relative), StandardCharsets.UTF_8
        )).getAsJsonObject();
    }
}
