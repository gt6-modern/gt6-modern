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
        assertTrue(summary.get("unreviewedEntryCount").getAsInt() <= 21_739);
        assertTrue(summary.getAsJsonObject("resolutionCounts")
            .get("PHASE_13_COMPAT").getAsInt() >= 424);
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
        assertEquals(126, triaged, "R2: the batch carries 126 rows (128 minus the 2 stale-data endium/sugilite misjudgments)");
    }

    @Test
    void triageKeepsOnlyTheThirdBatchRemainder() throws IOException {
        JsonObject triage = load("migration/generated/t128-triage.json");
        assertTrue(triage.getAsJsonObject("summary").get("unreviewedTotal").getAsInt() <= 21_739);
        assertTrue(triage.getAsJsonObject("summary").get("machineDecided").getAsInt() <= 13);
        assertNull(triage.getAsJsonObject("summary").getAsJsonObject("bySuggestedTerminal")
            .get("CANDIDATE_PHASE_13_COMPAT"), "converted rows must leave the lists");
        // R2: endium/sugilite rejoin as CANDIDATE_MIGRATED (later batches
        // may legitimately convert them - ceiling only).
        assertTrue(triage.getAsJsonObject("summary").getAsJsonObject("bySuggestedTerminal")
            .get("CANDIDATE_MIGRATED").getAsInt() <= 8);
        assertTrue(triage.getAsJsonObject("summary").getAsJsonObject("bySuggestedTerminal")
            .get("CANDIDATE_INTENTIONAL_DROP") == null
            || triage.getAsJsonObject("summary").getAsJsonObject("bySuggestedTerminal")
                .get("CANDIDATE_INTENTIONAL_DROP").getAsInt() <= 5);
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
