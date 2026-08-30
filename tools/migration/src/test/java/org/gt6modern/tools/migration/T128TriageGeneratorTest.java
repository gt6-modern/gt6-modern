// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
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
 * T128-LEDGER-PREP guard: the tracked triage artifact must cover EVERY
 * UNREVIEWED ledger entry exactly once across the two lists, must be the
 * deterministic output of the generator, and must never touch existing
 * ledger state.
 */
class T128TriageGeneratorTest {
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));

    @Test
    void triageCoversEveryUnreviewedEntryExactlyOnce() throws IOException {
        JsonObject triage = load("migration/generated/t128-triage.json");
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        Set<String> unreviewed = new HashSet<>();
        for (JsonElement element : ledger.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            if ("UNREVIEWED".equals(entry.get("resolution").getAsString())) {
                unreviewed.add(entry.get("sourceEntryKey").getAsString());
            }
        }
        Set<String> covered = new HashSet<>();
        for (String list : new String[] {"machineDecisions", "needsHuman"}) {
            for (JsonElement element : triage.getAsJsonArray(list)) {
                JsonObject row = element.getAsJsonObject();
                String key = row.get("sourceEntryKey").getAsString();
                assertTrue(covered.add(key), "duplicate triage row: " + key);
                assertTrue(
                    unreviewed.contains(key),
                    list + " row is not an UNREVIEWED entry: " + key
                );
            }
        }
        assertEquals(
            unreviewed,
            covered,
            "every UNREVIEWED entry must appear in exactly one triage list"
        );
        assertEquals(
            unreviewed.size(),
            triage.getAsJsonObject("summary").get("unreviewedTotal").getAsInt()
        );
        assertEquals(
            triage.getAsJsonObject("summary").get("machineDecided").getAsInt()
                + triage.getAsJsonObject("summary").get("needsHuman").getAsInt(),
            unreviewed.size()
        );
    }

    @Test
    void triageGenerationIsDeterministicAndLeavesLedgerStateUntouched()
            throws IOException {
        T128TriageGenerator.GeneratedFiles first = T128TriageGenerator.generate(ROOT);
        T128TriageGenerator.GeneratedFiles second = T128TriageGenerator.generate(ROOT);
        assertEquals(first.digest(), second.digest());
        assertEquals(
            Set.of("migration/generated/t128-triage.json"),
            first.files().keySet(),
            "the triage generator must only write its own artifact"
        );
        String tracked = Files.readString(
            ROOT.resolve("migration/generated/t128-triage.json"), StandardCharsets.UTF_8
        );
        assertEquals(
            first.files().get("migration/generated/t128-triage.json"),
            tracked,
            "tracked triage artifact is stale (run :migration-tools:generateT128Triage)"
        );
    }

    @Test
    void suggestionsAreCandidatePrefixedAndHumansCarryReasons() throws IOException {
        JsonObject triage = load("migration/generated/t128-triage.json");
        for (JsonElement element : triage.getAsJsonArray("machineDecisions")) {
            JsonObject row = element.getAsJsonObject();
            assertTrue(
                row.get("suggestedTerminal").getAsString().startsWith("CANDIDATE_"),
                "suggestions must stay candidate-prefixed: " + row
            );
            assertTrue(row.has("rule"), "machine decision must cite its rule");
        }
        for (JsonElement element : triage.getAsJsonArray("needsHuman")) {
            JsonObject row = element.getAsJsonObject();
            assertTrue(
                !row.get("reason").getAsString().isBlank(),
                "needs-human rows must carry a reason: " + row
            );
        }
    }

    private static JsonObject load(String relative) throws IOException {
        JsonElement parsed = JsonParser.parseString(Files.readString(
            ROOT.resolve(relative), StandardCharsets.UTF_8
        ));
        return parsed.getAsJsonObject();
    }
}
