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
import org.junit.jupiter.api.Test;

/**
 * T128-CANDIDATE-REVIEW-1 locks: the audited MODERN_REPLACEMENT conversion
 * batch (012-t128-modern-replacement.json, decision T128-TRIAGE-1) moved
 * exactly 241 previously-UNREVIEWED entries into terminal MODERN_REPLACEMENT
 * state, and the triage artifact no longer lists them (no remaining
 * CANDIDATE_MODERN_REPLACEMENT rows). PHASE_13_COMPAT candidates (128) stay
 * untouched for the next batch.
 */
class T128CandidateReview1Test {
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));

    @Test
    void conversionBatchMovedExactly241EntriesIntoModernReplacement()
            throws IOException {
        JsonObject summary = load("migration/generated/semantic-coverage-summary.json");
        // Batch 2 (T128-TRIAGE-2) legitimately lowered this further; the
        // immutable lock is the 241-row batch itself plus the ceiling.
        assertTrue(summary.get("unreviewedEntryCount").getAsInt() <= 21_699);
        // Later batches (T128-WORLDGEN-1 etc.) legitimately grow this; the
        // immutable lock is the 241-row batch below plus this floor.
        assertTrue(summary.getAsJsonObject("resolutionCounts")
            .get("MODERN_REPLACEMENT").getAsInt() >= 276);
        int triaged = 0;
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            if ("T128-TRIAGE-1".equals(orEmpty(row, "decision"))
                    && "MODERN_REPLACEMENT".equals(row.get("resolution").getAsString())) {
                triaged++;
                assertTrue(row.has("target") && row.has("evidence"));
            }
        }
        assertEquals(241, triaged, "the audited conversion batch must carry 241 rows");
    }

    @Test
    void triageNoLongerListsModernReplacementCandidates() throws IOException {
        JsonObject triage = load("migration/generated/t128-triage.json");
        assertTrue(triage.getAsJsonObject("summary").getAsJsonObject("bySuggestedTerminal")
            .get("CANDIDATE_MODERN_REPLACEMENT") == null,
            "converted rows must leave the candidate lists entirely"
        );
        // The PHASE_13 count lock moved to T128CandidateReview2Test after
        // batch 2 converted those rows as well.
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
