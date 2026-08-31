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
 * T128-CANDIDATE-REVIEW-1 (R2) locks: after the #53 R2 path-ownership fix,
 * the audited MODERN_REPLACEMENT conversion batch
 * (012-t128-modern-replacement.json, decision T128-TRIAGE-1) carries
 * exactly 75 rows - the original 241 minus the 166 systematic misjudgments
 * (82+82 materialicons form-set overlay pairs misread as prefix+material,
 * and the 2 grindstone machine-art textures misread via the Stone symbol).
 * The removed rows return to needs-human under their path owners.
 */
class T128CandidateReview1Test {
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));

    @Test
    void conversionBatchCarriesExactlyTheAudited75Rows() throws IOException {
        JsonObject summary = load("migration/generated/semantic-coverage-summary.json");
        assertTrue(summary.get("unreviewedEntryCount").getAsInt() <= 21_865);
        // R-integration: the merged T128 asset/fluid batches legally raised the
        // terminal MODERN_REPLACEMENT total (authored 110 -> 686); the audited
        // TRIAGE-1 conversion batch itself still carries exactly its 75 rows.
        assertTrue(summary.getAsJsonObject("resolutionCounts")
            .get("MODERN_REPLACEMENT").getAsInt() >= 110,
            "terminal MODERN_REPLACEMENT total may only grow from the audited base");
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
        assertEquals(75, triaged, "the R2-audited conversion batch carries 75 rows");
    }

    @Test
    void triageNoLongerListsModernReplacementCandidates() throws IOException {
        JsonObject triage = load("migration/generated/t128-triage.json");
        assertTrue(triage.getAsJsonObject("summary").getAsJsonObject("bySuggestedTerminal")
            .get("CANDIDATE_MODERN_REPLACEMENT") == null,
            "converted rows must leave the candidate lists entirely"
        );
    }

    /**
     * R2 golden locks: none of the known systematic misjudgment classes
     * (materialicons form-set files, machine-domain textures) may appear
     * as a converted MODERN_REPLACEMENT row of this batch.
     */
    @Test
    void r2GoldenNoSystematicMisjudgmentClassConverted() throws IOException {
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            if ("T128-TRIAGE-1".equals(orEmpty(row, "decision"))) {
                String legacyId = row.get("legacyId").getAsString();
                assertTrue(
                    !legacyId.contains("materialicons/"),
                    () -> "form-set file must not be converted: " + legacyId
                );
                assertTrue(
                    !legacyId.contains("/machines/"),
                    () -> "machine-domain texture must not be converted: " + legacyId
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
