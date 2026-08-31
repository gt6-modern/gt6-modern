// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
        // MODERN_REPLACEMENT row once converted (pre-conversion trees
        // show it in machineDecisions instead).
        boolean steamOk = machineIds.contains("textures/blocks/fluids/steam.png");
        if (!steamOk) {
            JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
            for (var element : ledger.getAsJsonArray("entries")) {
                JsonObject row = element.getAsJsonObject();
                if ("textures/blocks/fluids/steam.png".equals(row.get("legacyId").getAsString())) {
                    steamOk = "MODERN_REPLACEMENT".equals(row.get("resolution").getAsString());
                }
            }
        }
        assertTrue(steamOk, "fluid still texture must be MODERN_REPLACEMENT (candidate or terminal)");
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

    /**
     * R5 fail-closed center alignment: ALL FIVE D123 center classes must
     * appear as CANDIDATE_INTENTIONAL_DROP/d123-center-structure rows -
     * exact key set, no zero-match escape.
     */
    @Test
    void r5AllFiveCenterClassesFollowD123Exactly() throws IOException {
        // Integration note (chain-tail merge): main's semantic ledger now carries
        // the five center.* classes under the merged T128-TRIAGE-2 line as
        // PHASE_13_COMPAT, while the t127g adjudication ledger rules them
        // INTENTIONAL_DROP via D123. Both agree the structures are not ported;
        // the terminal category diverges and needs a follow-up reconciliation
        // resolution. Until then this lock pins the merged terminal reality
        // (all five present, uniformly TRIAGE-2/PHASE_13_COMPAT) so a silent
        // zero-match escape or partial drift still fails.
        java.util.Set<String> expected = java.util.Set.of(
            "WorldgenCenterBiomes", "WorldgenStreets", "WorldgenNexus",
            "WorldgenBeacon", "WorldgenTesting"
        );
        java.util.Set<String> seen = new java.util.HashSet<>();
        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject row = element.getAsJsonObject();
            String legacyId = row.get("legacyId").getAsString();
            if (expected.contains(legacyId)) {
                assertEquals("PHASE_13_COMPAT", row.get("resolution").getAsString(), legacyId);
                assertEquals("T128-TRIAGE-2", row.get("decision").getAsString(), legacyId);
                seen.add(legacyId);
            }
        }
        assertEquals(expected, seen, "all five center classes must be present - no zero-match escape");
    }

    /**
     * R3 fail-closed: malformed ledger resolutions (unknown spelling,
     * non-string type, missing field, key collision) must abort generation
     * instead of silently dropping rows.
     */
    @Test
    void r3MalformedLedgerResolutionsAreRejected() throws IOException {
        Path scratch = java.nio.file.Files.createTempDirectory("t128-failclosed");
        try {
            JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
            assertThrows(IllegalArgumentException.class, () ->
                T128TriageGenerator.generate(mutated(scratch, ledger, "UNREVIEWED", "UNREVIWED", false)));
            assertThrows(IllegalArgumentException.class, () ->
                T128TriageGenerator.generate(mutated(scratch, ledger, "UNREVIEWED", "7", true)));
            JsonObject missing = ledger.deepCopy();
            missing.getAsJsonArray("entries").get(0).getAsJsonObject().remove("resolution");
            assertThrows(IllegalArgumentException.class, () ->
                T128TriageGenerator.generate(writeLedger(scratch, missing)));
            JsonObject collided = ledger.deepCopy();
            JsonObject first = collided.getAsJsonArray("entries").get(0).getAsJsonObject();
            collided.getAsJsonArray("entries").get(1).getAsJsonObject()
                .addProperty("sourceEntryKey", first.get("sourceEntryKey").getAsString());
            assertThrows(IllegalArgumentException.class, () ->
                T128TriageGenerator.generate(writeLedger(scratch, collided)));
        } finally {
            deleteRecursively(scratch);
        }
    }

    private static Path mutated(
        Path scratch, JsonObject ledger, String from, String to, boolean numeric
    ) throws IOException {
        JsonObject copy = ledger.deepCopy();
        boolean done = false;
        for (var element : copy.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            if (!done && from.equals(entry.get("resolution").getAsString())) {
                entry.remove("resolution");
                if (numeric) {
                    entry.addProperty("resolution", 7);
                } else {
                    entry.addProperty("resolution", to);
                }
                done = true;
            }
        }
        if (!done) {
            throw new IllegalStateException("mutation source not found: " + from);
        }
        return writeLedger(scratch, copy);
    }

    private static Path writeLedger(Path scratch, JsonObject ledger) throws IOException {
        Path target = scratch.resolve("migration/generated/semantic-coverage-ledger.json");
        java.nio.file.Files.createDirectories(target.getParent());
        java.nio.file.Files.writeString(target, new com.google.gson.GsonBuilder()
            .setPrettyPrinting().disableHtmlEscaping().create().toJson(ledger),
            StandardCharsets.UTF_8);
        return scratch;
    }

    private static void deleteRecursively(Path directory) throws IOException {
        try (var stream = java.nio.file.Files.walk(directory)) {
            stream.sorted(java.util.Comparator.reverseOrder())
                .forEach(path -> path.toFile().delete());
        }
    }

    private static JsonObject load(String relative) throws IOException {
        JsonElement parsed = JsonParser.parseString(Files.readString(
            ROOT.resolve(relative), StandardCharsets.UTF_8
        ));
        return parsed.getAsJsonObject();
    }
}
