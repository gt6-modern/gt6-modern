// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import org.junit.jupiter.api.BeforeAll;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Locks the audit-only boundary for the first eight DidYouKnow display entries. */
class HintsBaseDisplayAuditTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final String SOURCE =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_Hints.java";
    private static final String LEGACY_SOURCE = "legacy-reference/" + SOURCE;
    private static final List<Integer> CLAIMED_LINES = List.of(49, 58, 67, 76, 85, 94, 103, 112);
    private static final String RESERVED_RESOLUTION =
        "migration/resolutions/033-t128-hints-base.json";

    @Test
    void auditCoversExactlyTheEightClaimedInventoryKeys() throws IOException {
        JsonObject inventory = load("migration/generated/legacy-inventory.json");
        Map<Integer, String> expectedKeys = new HashMap<>();
        for (JsonElement element : inventory.getAsJsonObject("categories")
                .getAsJsonArray("recipes")) {
            JsonObject entry = element.getAsJsonObject();
            JsonObject source = entry.getAsJsonObject("source");
            int line = source.get("line").getAsInt();
            if (SOURCE.equals(source.get("path").getAsString()) && CLAIMED_LINES.contains(line)) {
                assertFalse(expectedKeys.containsKey(line), "duplicate inventory line " + line);
                expectedKeys.put(line, entry.get("entryKey").getAsString());
                assertEquals("RM.DidYouKnow.addFakeRecipe(F, ST.array(",
                    source.get("evidence").getAsString());
            }
        }
        assertEquals(new HashSet<>(CLAIMED_LINES), expectedKeys.keySet());

        JsonObject audit = load("migration/generated/t128-hints-base-audit.json");
        assertEquals("T128-RCP-HINTS-BASE", audit.get("auditId").getAsString());
        assertEquals("DISPLAY_AUDIT_ONLY", audit.get("auditStatus").getAsString());
        assertEquals("033-t128-hints-base", audit.get("reservedResolutionBatch").getAsString());
        assertFalse(audit.get("resolutionEmitted").getAsBoolean());
        assertEquals(0, audit.get("readyRecipeCount").getAsInt());

        Set<Integer> actualLines = new HashSet<>();
        Set<String> actualKeys = new HashSet<>();
        for (JsonElement element : audit.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            int line = entry.get("sourceLine").getAsInt();
            String key = entry.get("sourceEntryKey").getAsString();
            assertTrue(actualLines.add(line), "duplicate audit line " + line);
            assertTrue(actualKeys.add(key), "duplicate audit key " + key);
            assertEquals(expectedKeys.get(line), key);
            assertEquals("RM.DidYouKnow", entry.get("legacyMap").getAsString());
            assertEquals("addFakeRecipe", entry.get("legacyMethod").getAsString());
            assertEquals("DISPLAY_LAYER_PENDING", entry.get("auditConclusion").getAsString());
            assertEquals("UNREVIEWED", entry.get("ledgerResolution").getAsString());
            assertFalse(entry.get("terminalCandidate").getAsBoolean());
        }
        assertEquals(new HashSet<>(CLAIMED_LINES), actualLines);
        assertEquals(new HashSet<>(expectedKeys.values()), actualKeys);
    }

    @Test
    void allEightCoverageRowsRemainUnreviewedAndNoResolutionExists() throws IOException {
        JsonObject audit = load("migration/generated/t128-hints-base-audit.json");
        Set<String> expectedKeys = new HashSet<>();
        for (JsonElement element : audit.getAsJsonArray("entries")) {
            expectedKeys.add(element.getAsJsonObject().get("sourceEntryKey").getAsString());
        }

        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        Set<String> seen = new HashSet<>();
        for (JsonElement element : ledger.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get("sourceEntryKey").getAsString();
            if (!expectedKeys.contains(key)) {
                continue;
            }
            assertTrue(seen.add(key), "duplicate coverage key " + key);
            assertEquals(SOURCE, entry.get("sourcePath").getAsString());
            assertEquals("recipes", entry.get("category").getAsString());
            assertEquals("UNREVIEWED", entry.get("resolution").getAsString());
            assertFalse(entry.has("reviewSource"));
        }
        assertEquals(expectedKeys, seen);

        Path root = root();
        assertFalse(Files.exists(root.resolve(RESERVED_RESOLUTION)));
        try (var files = Files.list(root.resolve("migration/resolutions"))) {
            for (Path file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
                String text = Files.readString(file, StandardCharsets.UTF_8);
                for (String key : expectedKeys) {
                    assertFalse(text.contains(key), file + " must not resolve " + key);
                }
            }
        }
    }

    @Test
    void sourceEvidenceLocksBaseOwnershipWithoutMisclassifyingTheOptionalAlternative()
            throws IOException {
        JsonObject audit = load("migration/generated/t128-hints-base-audit.json");
        String legacyText = read(LEGACY_SOURCE);
        Map<String, Integer> ownershipCounts = new HashMap<>();
        for (JsonElement element : audit.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            String ownership = entry.get("ownership").getAsString();
            ownershipCounts.merge(ownership, 1, Integer::sum);
            for (JsonElement fragment : entry.getAsJsonArray("sourceEvidence")) {
                assertTrue(legacyText.contains(fragment.getAsString()),
                    entry.get("topic").getAsString() + ": " + fragment.getAsString());
            }
        }
        assertEquals(7, ownershipCounts.get("GT6_BASE_DISPLAY"));
        assertEquals(1, ownershipCounts.get("GT6_BASE_WITH_OPTIONAL_FOREIGN_ALTERNATIVE"));
        assertFalse(ownershipCounts.containsKey("PURE_FOREIGN_ONLY"));

        JsonObject summary = audit.getAsJsonObject("summary");
        assertEquals(8, summary.get("auditedEntryCount").getAsInt());
        assertEquals(8, summary.get("unreviewedEntryCount").getAsInt());
        assertEquals(0, summary.get("pureForeignOnlyCount").getAsInt());
        assertEquals(1, summary.get("mixedOptionalForeignAlternativeCount").getAsInt());
        assertEquals(7, summary.get("gt6BaseDisplayCount").getAsInt());
    }

    @Test
    void legacyAndModernBoundariesProveDisplayPendingRatherThanRecipeParity()
            throws IOException {
        String recipe = read("legacy-reference/src/main/java/gregapi/recipes/Recipe.java");
        assertTrue(recipe.contains("Only used for fake Recipe Handlers to show something in NEI"));
        assertTrue(recipe.contains("findRecipe wont find fake Recipes"));
        assertTrue(recipe.contains("!tRecipe.mFakeRecipe && tRecipe.isRecipeInputEqual"));

        String generator = read(
            "tools/migration/src/main/java/org/gt6modern/tools/migration/LegacyRecipeCatalogGenerator.java"
        );
        assertTrue(generator.contains("if (method.equals(\"addFakeRecipe\"))"));
        assertTrue(generator.contains("fakeCalls++;\n                    continue;"));

        JsonObject catalog = load("migration/generated/recipe-catalog.json");
        for (JsonElement element : catalog.getAsJsonArray("recipeCalls")) {
            JsonObject call = element.getAsJsonObject();
            assertFalse(LEGACY_SOURCE.equals(call.getAsJsonObject("source").get("path").getAsString()));
        }

        String decisions = read("docs/reference/DECISIONS.md");
        assertTrue(decisions.contains("### D086"));
        assertTrue(decisions.contains("fake NEI-only recipes are not migrated into core"));
        assertTrue(decisions.contains("their display equivalent is decided in the JEI/EMI phase"));

        String parity = read("docs/reference/PARITY_MATRIX.md");
        assertTrue(parity.contains("| EMI/JEI | `NOT_STARTED` |"));
    }

    private static JsonObject load(String relativePath) throws IOException {
        return JsonParser.parseString(read(relativePath)).getAsJsonObject();
    }

    private static String read(String relativePath) throws IOException {
        return Files.readString(root().resolve(relativePath), StandardCharsets.UTF_8)
            .replace("\r\n", "\n");
    }

    private static Path root() {
        return Path.of(System.getProperty("gt6modern.repoRoot"));
    }
}
