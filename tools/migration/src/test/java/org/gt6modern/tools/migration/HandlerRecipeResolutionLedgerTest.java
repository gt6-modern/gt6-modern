// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import org.gt6modern.core.recipe.rule.HandlerCraftingRuleCatalog;
import org.junit.jupiter.api.Test;

class HandlerRecipeResolutionLedgerTest {
    private static final String SOURCE = HandlerCraftingRuleCatalog.LEGACY_SOURCE;

    @Test
    void onlyRuntimeProvenHandlerKeysAreMigrated() throws IOException {
        JsonObject resolution = read("migration/resolutions/025-t128-recipes-handlers.json");
        JsonObject reviewed = read("migration/reviewed/batch-014-handler-rules.json");
        Set<String> reviewedKeys = keys(reviewed, "handlerRules");
        Set<String> resolvedKeys = keys(resolution, "entries");
        assertEquals(45, resolvedKeys.size());
        assertEquals(reviewedKeys, resolvedKeys);
        for (JsonElement element : resolution.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            assertEquals("MIGRATED", entry.get("resolution").getAsString());
            assertEquals("gt6modern:handler_material_conversion", entry.get("target").getAsString());
            assertEquals("D086", entry.get("decision").getAsString());
            assertFalse(entry.getAsJsonArray("testEvidence").isEmpty());
        }
    }

    @Test
    void semanticLedgerKeepsAmbiguousOneToYKeysUnreviewed() throws IOException {
        JsonObject ledger = read("migration/generated/semantic-coverage-ledger.json");
        int migrated = 0;
        int unreviewed = 0;
        int partial = 0;
        for (JsonElement element : ledger.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            if (!SOURCE.equals(entry.get("sourcePath").getAsString())) {
                continue;
            }
            switch (entry.get("resolution").getAsString()) {
                case "MIGRATED" -> migrated++;
                case "UNREVIEWED" -> unreviewed++;
                case "PARTIALLY_MIGRATED" -> partial++;
                default -> throw new AssertionError("unexpected handler resolution " + entry);
            }
        }
        assertEquals(45, migrated);
        assertEquals(19, unreviewed);
        assertEquals(0, partial);
    }

    @Test
    void auditExplicitlyMarksEveryUnreviewedRuleNonTerminal() throws IOException {
        JsonObject audit = read(HandlerRecipeRuleAuditGenerator.OUTPUT);
        Set<Integer> blocked = new HashSet<>();
        audit.getAsJsonObject("auditOnlyBlocker").getAsJsonArray("sourceLines")
            .forEach(line -> blocked.add(line.getAsInt()));
        assertEquals(19, blocked.size());
        for (JsonElement element : audit.getAsJsonArray("rules")) {
            JsonObject rule = element.getAsJsonObject();
            if (blocked.contains(rule.get("sourceLine").getAsInt())) {
                assertEquals("AUDIT_ONLY_UNREVIEWED", rule.get("runtimeStatus").getAsString());
            } else {
                assertEquals("MIGRATED_RUNTIME", rule.get("runtimeStatus").getAsString());
            }
        }
        assertTrue(blocked.containsAll(Set.of(552, 560, 615, 616, 625)));
        assertFalse(blocked.contains(574));
    }

    private static Set<String> keys(JsonObject object, String array) {
        Set<String> result = new HashSet<>();
        object.getAsJsonArray(array).forEach(element ->
            assertTrue(result.add(element.getAsJsonObject().get("sourceEntryKey").getAsString()))
        );
        return result;
    }

    private static JsonObject read(String relative) throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        return JsonParser.parseString(Files.readString(root.resolve(relative), StandardCharsets.UTF_8)).getAsJsonObject();
    }
}
