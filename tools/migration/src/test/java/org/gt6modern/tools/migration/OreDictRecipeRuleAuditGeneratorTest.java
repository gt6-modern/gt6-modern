// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Locks the T128 source-domain audit without promoting blockers to migration evidence. */
class OreDictRecipeRuleAuditGeneratorTest {
    private static final Set<Integer> WATER_LOOP_LINES = Set.of(
        105, 124, 132, 141, 150, 159, 189
    );
    private static final Set<Integer> EXTRACTED_MULTI_INPUT_LINES = Set.of(107, 108, 116, 117);

    @Test
    void generationIsDeterministicAndMatchesTheTrackedAudit() throws IOException {
        Path root = repoRoot();
        var first = OreDictRecipeRuleAuditGenerator.generate(root);
        var second = OreDictRecipeRuleAuditGenerator.generate(root);
        assertEquals(first.files(), second.files());
        assertEquals(Set.of(OreDictRecipeRuleAuditGenerator.AUDIT_PATH), first.files().keySet());
        Path ledger = root.resolve("migration/generated/semantic-coverage-ledger.json");
        Path summary = root.resolve("migration/generated/semantic-coverage-summary.json");
        byte[] ledgerBefore = Files.readAllBytes(ledger);
        byte[] summaryBefore = Files.readAllBytes(summary);
        first.writeTo(root);
        assertArrayEquals(ledgerBefore, Files.readAllBytes(ledger));
        assertArrayEquals(summaryBefore, Files.readAllBytes(summary));
        first.verifyAgainst(root);
    }

    @Test
    void auditPartitionsAllSeventyFourKeysWithoutAStaticExpansion() throws IOException {
        JsonObject audit = generatedAudit();
        assertEquals(74, audit.get("sourceEntryCount").getAsInt());
        assertEquals(16, audit.get("listenerRuleCount").getAsInt());
        assertEquals(74, audit.get("catalogCallCount").getAsInt());
        assertEquals(0, audit.get("noCatalogExtractionCount").getAsInt());
        assertEquals(0, audit.get("runtimeRecipeCount").getAsInt());
        assertEquals(0, audit.get("readySourceEntryCount").getAsInt());
        assertEquals("NOT_ESTABLISHED", audit.get("legacyExpansionParity").getAsString());
        assertFalse(audit.get("resolutionBatchEmitted").getAsBoolean());

        Set<Integer> ruleLines = new HashSet<>();
        for (var element : audit.getAsJsonArray("rules")) {
            JsonObject rule = element.getAsJsonObject();
            assertEquals(
                rule.get("sourceEntryCount").getAsInt(),
                rule.getAsJsonArray("sourceLines").size(),
                rule.get("ruleId").getAsString()
            );
            for (var line : rule.getAsJsonArray("sourceLines")) {
                assertTrue(ruleLines.add(line.getAsInt()), "duplicate rule line " + line);
            }
            assertTrue(
                rule.get("expansionBoundary").getAsString().contains("aEvent.mStack")
            );
        }

        Set<Integer> entryLines = new HashSet<>();
        Set<String> entryKeys = new HashSet<>();
        Map<String, Integer> buckets = new HashMap<>();
        for (var element : audit.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            assertTrue(entryKeys.add(entry.get("sourceEntryKey").getAsString()));
            assertTrue(entryLines.add(entry.get("sourceLine").getAsInt()));
            assertEquals("UNREVIEWED", entry.get("ledgerResolution").getAsString());
            assertEquals("BLOCKED_NO_PARITY", entry.get("readiness").getAsString());
            assertTrue(entry.get("evidence").getAsString().contains("aEvent.mStack"));
            buckets.merge(entry.get("bucket").getAsString(), 1, Integer::sum);
        }
        assertEquals(74, entryKeys.size());
        assertEquals(ruleLines, entryLines);
        assertEquals(67, buckets.get("listener-rule-expansion-pending"));
        assertEquals(7, buckets.get("listener-water-expansion-pending"));
        assertEquals(0, buckets.getOrDefault("multi-input-extraction-pending",0));
    }

    @Test
    void catalogAndListenerBoundariesStayExact() throws IOException {
        JsonObject audit = generatedAudit();
        Set<Integer> water = new HashSet<>();
        Set<Integer> noCatalog = new HashSet<>();
        Set<Integer> multiInput = new HashSet<>();
        for (var element : audit.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            int line = entry.get("sourceLine").getAsInt();
            switch (entry.get("catalogClassification").getAsString()) {
                case "loop-context" -> water.add(line);
                case "not-extracted-addRecipeX" -> noCatalog.add(line);
                case "dynamic-argument" -> {
                    if (EXTRACTED_MULTI_INPUT_LINES.contains(line)) {
                        multiInput.add(line);
                        assertTrue(entry.get("evidence").getAsString().contains("RM.Loom"));
                        assertTrue(entry.get("evidence").getAsString().contains("addRecipeX"));
                        assertTrue(entry.get("sourceEntryKey").getAsString().contains("-"+line+"-c20-addrecipex-"));
                    }
                }
                default -> throw new AssertionError("Unexpected classification at line " + line);
            }
        }
        assertEquals(WATER_LOOP_LINES, water);
        assertEquals(Set.of(), noCatalog);
        assertEquals(EXTRACTED_MULTI_INPUT_LINES,multiInput);
        assertEquals("netherrack-rock-processing", ruleAt(audit, 91));
        assertEquals("generic-slime-processing", ruleAt(audit, 124));
        assertEquals("plank-processing", ruleAt(audit, 263));
    }

    @Test
    void blockerAuditDoesNotAlterSemanticLedgerStatus() throws IOException {
        Path root = repoRoot();
        assertFalse(
            Files.exists(root.resolve(OreDictRecipeRuleAuditGenerator.PLANNED_RESOLUTION_PATH)),
            "No empty or blocker-only resolution 023 may be emitted"
        );
        JsonObject ledger = JsonParser.parseString(Files.readString(
            root.resolve("migration/generated/semantic-coverage-ledger.json"),
            StandardCharsets.UTF_8
        )).getAsJsonObject();
        int count = 0;
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            if (!entry.get("sourcePath").getAsString()
                    .equals(OreDictRecipeRuleAuditGenerator.SOURCE_PATH)) {
                continue;
            }
            assertEquals("UNREVIEWED", entry.get("resolution").getAsString());
            assertFalse(entry.has("reviewSource"));
            count++;
        }
        assertEquals(74, count);
    }

    private static String ruleAt(JsonObject audit, int line) {
        for (var element : audit.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            if (entry.get("sourceLine").getAsInt() == line) {
                return entry.get("ruleId").getAsString();
            }
        }
        throw new AssertionError("No audit entry for line " + line);
    }

    private static JsonObject generatedAudit() throws IOException {
        String json = OreDictRecipeRuleAuditGenerator.generate(repoRoot()).files()
            .get(OreDictRecipeRuleAuditGenerator.AUDIT_PATH);
        return JsonParser.parseString(json).getAsJsonObject();
    }

    private static Path repoRoot() {
        return Path.of(System.getProperty("gt6modern.repoRoot"));
    }
}
