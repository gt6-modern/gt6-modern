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
        assertEquals(21_571, summary.get("unreviewedEntryCount").getAsInt());
        assertEquals(426, summary.getAsJsonObject("resolutionCounts")
            .get("PHASE_13_COMPAT").getAsInt());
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
        assertEquals(128, triaged, "the audited conversion batch must carry 128 rows");
    }

    @Test
    void triageKeepsOnlyTheThirdBatchRemainder() throws IOException {
        JsonObject triage = load("migration/generated/t128-triage.json");
        assertEquals(21_571, triage.getAsJsonObject("summary")
            .get("unreviewedTotal").getAsInt());
        assertEquals(11, triage.getAsJsonObject("summary")
            .get("machineDecided").getAsInt());
        assertNull(triage.getAsJsonObject("summary").getAsJsonObject("bySuggestedTerminal")
            .get("CANDIDATE_PHASE_13_COMPAT"), "converted rows must leave the lists");
        assertEquals(6, triage.getAsJsonObject("summary").getAsJsonObject("bySuggestedTerminal")
            .get("CANDIDATE_MIGRATED").getAsInt());
        assertEquals(5, triage.getAsJsonObject("summary").getAsJsonObject("bySuggestedTerminal")
            .get("CANDIDATE_INTENTIONAL_DROP").getAsInt());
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
