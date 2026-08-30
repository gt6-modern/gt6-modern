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
 * T128-CANDIDATE-REVIEW-3 (machine-line closing batch) locks: the audited
 * closing batch (014-t128-machine-closing.json, decision T128-TRIAGE-3)
 * moved the last 11 machine-decided candidates (6 MIGRATED mirroring
 * T127G MIGRATED_NOW rulings + 5 INTENTIONAL_DROP mirroring the D123
 * center.* rulings) into terminal state. The triage artifact now carries
 * zero machineDecisions rows - the entire remaining UNREVIEWED surface is
 * the needs-human backlog.
 */
class T128CandidateReview3Test {
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));

    @Test
    void closingBatchMovedTheLastElevenCandidates() throws IOException {
        JsonObject summary = load("migration/generated/semantic-coverage-summary.json");
        // R2 chain: 21,560 -> 21,728 (batch-1 shrink) then -11 (this batch).
        assertTrue(summary.get("unreviewedEntryCount").getAsInt() <= 21_728);
        int migrated = 0;
        int dropped = 0;
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            if ("T128-TRIAGE-3".equals(orEmpty(row, "decision"))) {
                if ("MIGRATED".equals(row.get("resolution").getAsString())) {
                    migrated++;
                    assertTrue(row.has("target") && row.has("testEvidence"));
                } else if ("INTENTIONAL_DROP".equals(row.get("resolution").getAsString())) {
                    dropped++;
                }
            }
        }
        assertEquals(6, migrated, "6 MIGRATED mirrors (nether decor/rocks/crystals/lava + nikolite)");
        assertEquals(5, dropped, "5 INTENTIONAL_DROP mirrors (D123 center.*)");
    }

    @Test
    void triageMachineLineIsClosed() throws IOException {
        JsonObject triage = load("migration/generated/t128-triage.json");
        assertTrue(triage.getAsJsonObject("summary").get("unreviewedTotal").getAsInt() <= 21_728);
        // R2: endium/sugilite returned as CANDIDATE_MIGRATED after the
        // stale rows left batch 013; they await the next conversion batch.
        assertTrue(triage.getAsJsonObject("summary").get("machineDecided").getAsInt() <= 2);
        assertTrue(triage.getAsJsonObject("summary").get("needsHuman").getAsInt() <= 21_726);
        // R2: the two returned End rows may remain as CANDIDATE_MIGRATED
        // until the next conversion batch - no other candidate class may.
        assertTrue(triage.getAsJsonObject("summary").getAsJsonObject("bySuggestedTerminal")
            .keySet().stream().allMatch(key -> key.equals("CANDIDATE_MIGRATED")),
            "only CANDIDATE_MIGRATED rows may remain");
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
