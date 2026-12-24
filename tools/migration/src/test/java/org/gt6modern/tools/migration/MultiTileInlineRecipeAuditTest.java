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
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Locks the T128 blocker-only audit for inline recipes in Loader_MultiTileEntities.java. */
class MultiTileInlineRecipeAuditTest {
    private static final String SOURCE =
        "src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java";
    private static final String CATALOG_SOURCE = "legacy-reference/" + SOURCE;
    private static final String RESERVED_BATCH_ID = "022-t128-recipes-multitile";
    // 2026-12-22 docs restructure: the ledger's 195 ownership targets moved from
    // docs/PLANS/PHASE12-capability-packages.md to docs/archive/plans/; no other byte changed.
    private static final String BASE_LEDGER_SHA256 =
        "0ecd458018d21aae5e92ee6e7c8d3c4292740ad54e32da1b3b09c0ae33ac3f15";
    private static final String BASE_SUMMARY_SHA256 =
        "de700bdc7c145db38e4efca0362fee8fb5512748cf35d8338f23d0054bdfd166";
    private static final Pattern KEY_CALL = Pattern.compile(
        ".*loader_multitileentities\\.java-(\\d+)-c\\d+-(addrecipe\\d+)-.*"
    );

    @Test
    void auditCoversExactlyTheSeventySevenOwnedKeysWithoutResolvingThem() throws IOException {
        JsonObject audit = load("migration/generated/t128-recipes-multitile-audit.json");
        JsonObject inventory = load("migration/generated/legacy-inventory.json");
        Set<String> expected = new HashSet<>();
        for (JsonElement element : inventory.getAsJsonObject("categories")
                .getAsJsonArray("recipes")) {
            JsonObject entry = element.getAsJsonObject();
            if (SOURCE.equals(entry.getAsJsonObject("source").get("path").getAsString())) {
                expected.add(entry.get("entryKey").getAsString());
            }
        }
        assertEquals(77, expected.size());

        Set<String> actual = new HashSet<>();
        for (JsonElement element : audit.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get("sourceEntryKey").getAsString();
            assertTrue(actual.add(key), "duplicate audit key " + key);
            assertEquals("BLOCKED", entry.get("readiness").getAsString());
            assertEquals("UNREVIEWED", entry.get("ledgerResolution").getAsString());
            assertEquals("migration/generated/recipe-catalog.json", entry.get("catalogTarget").getAsString());
            assertEquals(2, entry.getAsJsonArray("testEvidence").size());
            assertFalse(entry.getAsJsonArray("blockers").isEmpty(), key);
        }
        assertEquals(expected, actual);
    }

    @Test
    void decisionAndBlockerCountsAreExactAndNoRecipeIsClaimedReady() throws IOException {
        JsonObject audit = load("migration/generated/t128-recipes-multitile-audit.json");
        assertEquals(RESERVED_BATCH_ID, audit.get("reservedResolutionBatch").getAsString());
        assertEquals("BLOCKER_AUDIT_ONLY", audit.get("auditStatus").getAsString());
        assertFalse(audit.get("resolutionEmitted").getAsBoolean());
        assertEquals(0, audit.get("readyRecipeCount").getAsInt());
        assertEquals("", audit.get("runtimeBatch").getAsString());

        Map<String, Integer> decisions = new HashMap<>();
        Map<String, Integer> blockers = new HashMap<>();
        Set<String> allowedBlockers = Set.of(
            "item-reference-model",
            "form-runtime-model",
            "circuit-selector",
            "energy-bearing-stack-state",
            "dynamic-material-expansion"
        );
        for (JsonElement element : audit.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            decisions.merge(entry.get("classification").getAsString(), 1, Integer::sum);
            for (JsonElement blocker : entry.getAsJsonArray("blockers")) {
                String value = blocker.getAsString();
                assertTrue(allowedBlockers.contains(value), value);
                blockers.merge(value, 1, Integer::sum);
            }
        }
        assertSummaryEquals(decisions, audit.getAsJsonObject("classificationSummary"));
        assertSummaryEquals(blockers, audit.getAsJsonObject("blockerSummary"));
        assertEquals(24, decisions.get("T128-RCP-SRC-MULTITILE/reactor-canner-item-form-pending"));
        assertEquals(1, decisions.get("T128-RCP-SRC-MULTITILE/reactor-canner-item-pending"));
        assertEquals(20, decisions.get("T128-RCP-SRC-MULTITILE/reactor-centrifuge-item-form-pending"));
        assertEquals(4, decisions.get("T128-RCP-SRC-MULTITILE/power-cell-energy-item-pending"));
        assertEquals(22, decisions.get("T128-RCP-SRC-MULTITILE/wall-welder-selector-item-form-pending"));
        assertEquals(6, decisions.get("T128-RCP-SRC-MULTITILE/redstone-laminator-loop-item-form-pending"));
        assertEquals(77, blockers.get("item-reference-model"));
        assertEquals(72, blockers.get("form-runtime-model"));
        assertEquals(22, blockers.get("circuit-selector"));
        assertEquals(4, blockers.get("energy-bearing-stack-state"));
        assertEquals(6, blockers.get("dynamic-material-expansion"));
    }

    @Test
    void recipeCatalogMatchesOwnedInventoryAndLocksFamilySemantics() throws IOException {
        JsonObject inventory = load("migration/generated/legacy-inventory.json");
        JsonObject catalog = load("migration/generated/recipe-catalog.json");
        Map<String, Integer> inventoryCalls = new HashMap<>();
        for (JsonElement element : inventory.getAsJsonObject("categories")
                .getAsJsonArray("recipes")) {
            JsonObject entry = element.getAsJsonObject();
            if (!SOURCE.equals(entry.getAsJsonObject("source").get("path").getAsString())) {
                continue;
            }
            Matcher matcher = KEY_CALL.matcher(entry.get("entryKey").getAsString());
            assertTrue(matcher.matches(), entry.get("entryKey").getAsString());
            inventoryCalls.merge(matcher.group(1) + "|" + matcher.group(2), 1, Integer::sum);
        }

        Map<String, Integer> catalogCalls = new HashMap<>();
        List<JsonObject> ownedCalls = new ArrayList<>();
        for (JsonElement element : catalog.getAsJsonArray("recipeCalls")) {
            JsonObject call = element.getAsJsonObject();
            if (!CATALOG_SOURCE.equals(call.getAsJsonObject("source").get("path").getAsString())) {
                continue;
            }
            ownedCalls.add(call);
            String key = call.getAsJsonObject("source").get("line").getAsInt()
                + "|" + call.get("method").getAsString().toLowerCase(java.util.Locale.ROOT);
            catalogCalls.merge(key, 1, Integer::sum);
        }
        assertEquals(77, ownedCalls.size());
        assertEquals(inventoryCalls, catalogCalls);

        assertContains(callText(ownedCalls, 742).getFirst(), "OP.stick.mat(aMat, 1)");
        assertContains(callText(ownedCalls, 742).getFirst(), "IL.Reactor_Rod_Empty");
        assertContains(callText(ownedCalls, 764).getFirst(), "OP.scrapGt");
        assertContains(callText(ownedCalls, 764).getFirst(), "OP.dustDiv72");
        assertContains(callText(ownedCalls, 789).getFirst(), "aMat.mGas");

        List<String> powerCellCalls = callText(ownedCalls, 1096);
        assertEquals(2, powerCellCalls.size());
        assertTrue(powerCellCalls.stream().anyMatch(text -> text.contains("NBT_ACTIVE_ENERGY")));
        assertTrue(powerCellCalls.stream().allMatch(text -> text.contains("Power_Cell_Empty")
            || text.contains("aRegistry.getItem()")));

        assertContains(callText(ownedCalls, 1143).getFirst(), "ST.tag(10)");
        assertContains(callText(ownedCalls, 1143).getFirst(), "OP.plate.mat");
        assertContains(callText(ownedCalls, 1155).getFirst(), "OP.plateDense.mat");
        assertTrue(callsAt(ownedCalls, 1905).getFirst().get("unresolvedReason").getAsString()
            .equals("loop-context"));
        assertContains(callText(ownedCalls, 1906).getFirst(), "OP.foil");
    }

    @Test
    void generatedCoverageLeavesAllOwnedKeysUnreviewed() throws IOException {
        JsonObject audit = load("migration/generated/t128-recipes-multitile-audit.json");
        Set<String> ownedKeys = new HashSet<>();
        for (JsonElement element : audit.getAsJsonArray("entries")) {
            ownedKeys.add(element.getAsJsonObject().get("sourceEntryKey").getAsString());
        }

        JsonObject coverage = load("migration/generated/semantic-coverage-ledger.json");
        Set<String> seen = new HashSet<>();
        for (JsonElement element : coverage.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get("sourceEntryKey").getAsString();
            if (!ownedKeys.contains(key)) {
                continue;
            }
            assertTrue(seen.add(key), "duplicate coverage key " + key);
            assertEquals(SOURCE, entry.get("sourcePath").getAsString());
            assertEquals("recipes", entry.get("category").getAsString());
            assertEquals("UNREVIEWED", entry.get("resolution").getAsString());
            assertFalse(entry.has("reviewSource"));
        }
        assertEquals(ownedKeys, seen);
    }

    @Test
    void semanticCoverageArtifactsRemainByteIdenticalToBase()
            throws IOException, NoSuchAlgorithmException {
        assertEquals(BASE_LEDGER_SHA256, sha256("migration/generated/semantic-coverage-ledger.json"));
        assertEquals(BASE_SUMMARY_SHA256, sha256("migration/generated/semantic-coverage-summary.json"));
    }

    private static void assertSummaryEquals(Map<String, Integer> actual, JsonObject summary) {
        assertEquals(actual.size(), summary.size());
        summary.entrySet().forEach(entry ->
            assertEquals(entry.getValue().getAsInt(), actual.get(entry.getKey()), entry.getKey())
        );
    }

    private static List<JsonObject> callsAt(List<JsonObject> calls, int line) {
        return calls.stream()
            .filter(call -> call.getAsJsonObject("source").get("line").getAsInt() == line)
            .toList();
    }

    private static List<String> callText(List<JsonObject> calls, int line) {
        return callsAt(calls, line).stream().map(call -> {
            List<String> arguments = new ArrayList<>();
            for (JsonElement element : call.getAsJsonArray("args")) {
                arguments.add(element.getAsJsonObject().get("text").getAsString());
            }
            return String.join(" | ", arguments);
        }).toList();
    }

    private static void assertContains(String actual, String expectedFragment) {
        assertTrue(actual.contains(expectedFragment), actual);
    }

    private static JsonObject load(String relativePath) throws IOException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        return JsonParser.parseString(Files.readString(
            root.resolve(relativePath),
            StandardCharsets.UTF_8
        )).getAsJsonObject();
    }

    private static String sha256(String relativePath) throws IOException, NoSuchAlgorithmException {
        Path root = Path.of(System.getProperty("gt6modern.repoRoot"));
        byte[] bytes = Files.readAllBytes(root.resolve(relativePath));
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
