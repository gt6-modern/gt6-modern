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

    /**
     * R2 golden locks (#53): the legacy form-set textures under
     * materialicons/<set>/ (oreBedrock / gemLegendary overlay pairs) and the
     * machine-domain grindstone stone pair must land in needs-human via the
     * path-ownership rules - never as decomposed prefix+material or
     * stem-symbol machine decisions. Positive counterpart: real per-fluid
     * textures and the D122-migrated End small ores still machine-decide.
     */
    @Test
    void r2GoldenPathOwnershipLocks() throws IOException {
        JsonObject triage = load("migration/generated/t128-triage.json");
        Set<String> machineIds = new HashSet<>();
        for (JsonElement element : triage.getAsJsonArray("machineDecisions")) {
            machineIds.add(element.getAsJsonObject().get("legacyId").getAsString());
        }
        // Negative goldens: no materialicons/ or machines/ path may be
        // machine-decided (the 164 form-set + 2 grindstone misjudgments).
        for (String id : machineIds) {
            assertTrue(
                !id.startsWith("textures/items/materialicons/")
                    && !id.startsWith("textures/blocks/materialicons/")
                    && !id.startsWith("textures/blocks/machines/")
                    && !id.startsWith("textures/items/machines/"),
                () -> "path-owned asset must stay needs-human: " + id
            );
        }
        // Specific negatives: the named R2 offenders exist as needs-human rows.
        Set<String> needsHumanIds = new HashSet<>();
        for (JsonElement element : triage.getAsJsonArray("needsHuman")) {
            needsHumanIds.add(element.getAsJsonObject().get("legacyId").getAsString());
        }
        assertTrue(
            needsHumanIds.contains("textures/blocks/materialicons/DULL/oreBedrock.png"),
            "oreBedrock form-set file must be needs-human"
        );
        assertTrue(
            needsHumanIds.stream().anyMatch(id -> id.endsWith("/gemLegendary.png")),
            "gemLegendary form-set file must be needs-human"
        );
        assertTrue(
            needsHumanIds.contains("textures/blocks/machines/tools/grindstone/colored/stone.png"),
            "grindstone stone texture must be needs-human (machine visual)"
        );
        // Positive golden: per-fluid texture holds a terminal
        // MODERN_REPLACEMENT row once converted (on pre-conversion trees
        // it appears in machineDecisions instead).
        boolean steamTerminal = machineIds.contains("textures/blocks/fluids/steam.png");
        if (!steamTerminal) {
            JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
            for (var element : ledger.getAsJsonArray("entries")) {
                JsonObject row = element.getAsJsonObject();
                if ("textures/blocks/fluids/steam.png".equals(row.get("legacyId").getAsString())) {
                    steamTerminal = "MODERN_REPLACEMENT".equals(
                        row.get("resolution").getAsString());
                }
            }
        }
        assertTrue(steamTerminal, "fluid still texture must be MODERN_REPLACEMENT (candidate or terminal)");
        boolean endiumMigrated = false;
        for (JsonElement element : triage.getAsJsonArray("machineDecisions")) {
            JsonObject row = element.getAsJsonObject();
            if ("ore.small.endium".equals(row.get("legacyId").getAsString())) {
                endiumMigrated = "CANDIDATE_MIGRATED".equals(
                    row.get("suggestedTerminal").getAsString());
            }
        }
        assertTrue(endiumMigrated, "ore.small.endium must follow the D122 MIGRATED_NOW ruling");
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
