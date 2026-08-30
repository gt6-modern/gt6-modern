// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * T128-WORLDGEN-ADJ-1 (R2) locks: the audited worldgen adjudication
 * supplement (015-t128-worldgen-adj.json) resolved 183 previously-UNREVIEWED
 * worldgen entries (135 registrations MIGRATED + 37 classes
 * MODERN_REPLACEMENT + 10 rows PHASE_13_COMPAT + 1 spelling-normalized
 * russelite MIGRATED). Real invariants replace the former dead guard.
 */
class T128WorldgenAdjTest {
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));

    @Test
    void supplementBatchRowsAreAllTerminalWithEvidence() throws IOException {
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        int resolved = 0;
        Set<String> resolutions = new HashSet<>();
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            if (row.has("reviewSource")
                    && row.get("reviewSource").getAsString().equals("t128-worldgen-adj-1")) {
                resolved++;
                String resolution = row.get("resolution").getAsString();
                assertFalse(resolution.equals("UNREVIEWED"));
                assertFalse(resolution.equals("PARTIALLY_MIGRATED"));
                assertTrue(row.has("evidence"));
                assertTrue(!row.get("evidence").getAsString().isBlank());
                resolutions.add(resolution);
            }
        }
        assertEquals(183, resolved);
        assertTrue(resolutions.contains("MIGRATED"));
        assertTrue(resolutions.contains("MODERN_REPLACEMENT"));
        assertTrue(resolutions.contains("PHASE_13_COMPAT"));
    }

    @Test
    void russeliteIsResolvedNotParkedInNeedsHuman() throws IOException {
        JsonObject triage = load("migration/generated/t128-triage.json");
        for (String list : new String[] {"needsHuman", "machineDecisions"}) {
            for (var element : triage.getAsJsonArray(list)) {
                assertFalse(
                    "ore.bedrock.russelite".equals(
                        element.getAsJsonObject().get("legacyId").getAsString()),
                    () -> list + " must not carry ore.bedrock.russelite (resolved MIGRATED/D100)"
                );
            }
        }
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        boolean migrated = false;
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            if ("ore.bedrock.russelite".equals(row.get("legacyId").getAsString())) {
                migrated = "MIGRATED".equals(row.get("resolution").getAsString());
            }
        }
        assertTrue(migrated, "russelite must be terminal MIGRATED via D100");
    }

    @Test
    void worldgenRemainderIsTheDocumentedFifteen() throws IOException {
        JsonObject triage = load("migration/generated/t128-triage.json");
        assertTrue(triage.getAsJsonObject("summary").get("unreviewedTotal").getAsInt() <= 21_545);
        // Batch 016 (ADJ-2) resolves 4 PFAA rows: 15 -> 11; the exact keys
        // are locked in T128WorldgenAdj2Test.
        assertTrue(triage.getAsJsonObject("summary").getAsJsonObject("needsHumanByCategory")
            .get("worldgen").getAsInt() <= 15);
        assertTrue(triage.getAsJsonObject("summary").get("machineDecided").getAsInt() <= 2);
    }

    private static JsonObject load(String relative) throws IOException {
        return JsonParser.parseString(Files.readString(
            ROOT.resolve(relative), StandardCharsets.UTF_8
        )).getAsJsonObject();
    }
}
