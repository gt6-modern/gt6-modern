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

/** Locks the blocker-only T128 audit for the owned Loader_Recipes_Hints display calls. */
class HintsTreeDisplayAuditTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final String SOURCE =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_Hints.java";
    private static final String CATALOG_SOURCE = "legacy-reference/" + SOURCE;
    private static final String RESERVED_BATCH_ID = "028-t128-hints-trees";
    private static final Set<Integer> OWNED_LINES = Set.of(
        128, 144, 162, 171, 180, 189, 198, 207, 216, 225, 234, 244
    );
    private static final Map<Integer, String> CALL_SHA256 = Map.ofEntries(
        Map.entry(128, "0c2142b7de162e2d59850939b01a5d466b6f897cc1ac64abd9bc8ed04727114e"),
        Map.entry(144, "9955906f836b1bc20fe45c363c14a6a11011683bfc1e8ce4ca70d5cec06ff1ad"),
        Map.entry(162, "a6431ce77fae470d56a79533c741933905cd15afcd1fddea622cfd8827cea5a3"),
        Map.entry(171, "643bd347fca7721029b52dc75e5c03122e6ffb6ec60daa4744d1c6360289a049"),
        Map.entry(180, "85cfb56bab3abf4602e37cadaf6731022bd8ccbcb012daf06f87224ff70e3cb9"),
        Map.entry(189, "1e1f8c5bdbeeaa4ef7c02197961e1a96bbc500d5df4f62b9028bd273c08d90c8"),
        Map.entry(198, "5956a7ca9c77d679e6f6872ef1218ea8496e1950d8a4c64cba8176e4ba8d71a4"),
        Map.entry(207, "ac7f625881f31fa96a1392fc80a6b02fca369af60ab4d47687c612548b6e92d6"),
        Map.entry(216, "639963652d3cace3410e738078e443a9db8c6a23e7b1d68adebf46743d4b8346"),
        Map.entry(225, "d93f78b56ec2e8b19176933116c149df8a7b4d5fc6ec4954b12c970aaf18413b"),
        Map.entry(234, "3bd0b6e8c736d6f225ced6d71442db1ade4150ed005b778426689529bb932e8d"),
        Map.entry(244, "299f32627ce77ae6ccd3866ab217d199b964d378bb9d1ef2a7741137fe6cdd2c")
    );

    @Test
    void auditCoversExactlyTheTwelveOwnedKeysWithoutResolvingThem() throws IOException {
        JsonObject audit = load("migration/generated/t128-hints-trees-audit.json");
        JsonObject inventory = load("migration/generated/legacy-inventory.json");
        Set<String> expected = new HashSet<>();
        Set<String> inventorySourceHashes = new HashSet<>();
        for (JsonElement element : inventory.getAsJsonObject("categories")
                .getAsJsonArray("recipes")) {
            JsonObject entry = element.getAsJsonObject();
            JsonObject source = entry.getAsJsonObject("source");
            if (SOURCE.equals(source.get("path").getAsString())
                    && OWNED_LINES.contains(source.get("line").getAsInt())) {
                expected.add(entry.get("entryKey").getAsString());
                inventorySourceHashes.add(source.get("fileSha256").getAsString());
            }
        }
        assertEquals(12, expected.size());
        assertEquals(1, inventorySourceHashes.size());
        assertEquals(inventorySourceHashes.iterator().next(),
            audit.get("sourceFileSha256").getAsString());

        Set<String> actual = new HashSet<>();
        Set<Integer> actualLines = new HashSet<>();
        for (JsonElement element : audit.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get("sourceEntryKey").getAsString();
            int line = entry.get("sourceLine").getAsInt();
            assertTrue(actual.add(key), "duplicate audit key " + key);
            assertTrue(actualLines.add(line), "duplicate source line " + line);
            assertEquals(CALL_SHA256.get(line), entry.get("callSha256").getAsString());
            assertEquals("BLOCKED", entry.get("readiness").getAsString());
            assertEquals("UNREVIEWED", entry.get("ledgerResolution").getAsString());
            assertFalse(entry.getAsJsonArray("blockers").isEmpty(), key);
            assertEquals("recipe-viewer-display-layer",
                entry.getAsJsonArray("blockers").get(0).getAsString());
            assertEquals(2, entry.getAsJsonArray("testEvidence").size());
        }
        assertEquals(expected, actual);
        assertEquals(OWNED_LINES, actualLines);
    }

    @Test
    void auditIsBlockerOnlyAndClassificationCountsAreExact() throws IOException {
        JsonObject audit = load("migration/generated/t128-hints-trees-audit.json");
        assertEquals(RESERVED_BATCH_ID, audit.get("reservedResolutionBatch").getAsString());
        assertEquals("BLOCKER_AUDIT_ONLY", audit.get("auditStatus").getAsString());
        assertFalse(audit.get("resolutionEmitted").getAsBoolean());
        assertEquals(0, audit.get("readyEntryCount").getAsInt());
        assertEquals("", audit.get("runtimeBatch").getAsString());

        Map<String, Integer> classifications = new HashMap<>();
        Map<String, Integer> blockers = new HashMap<>();
        for (JsonElement element : audit.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            classifications.merge(entry.get("classification").getAsString(), 1, Integer::sum);
            for (JsonElement blocker : entry.getAsJsonArray("blockers")) {
                blockers.merge(blocker.getAsString(), 1, Integer::sum);
            }
        }
        assertSummaryEquals(classifications, audit.getAsJsonObject("classificationSummary"));
        assertSummaryEquals(blockers, audit.getAsJsonObject("blockerSummary"));
        assertEquals(2,
            classifications.get("T128-RCP-HINTS-TREES/dust-block-display-pending"));
        assertEquals(9,
            classifications.get("T128-RCP-HINTS-TREES/fixed-tree-guidance-display-pending"));
        assertEquals(1,
            classifications.get("T128-RCP-HINTS-TREES/dynamic-tree-dictionary-display-pending"));
        assertEquals(12, blockers.get("recipe-viewer-display-layer"));
        assertEquals(1, blockers.get("dynamic-tree-dictionary-expansion"));
    }

    @Test
    void pinnedSourceLocksFakeOnlySemanticsAndEveryOwnedDisplaySubject() throws IOException {
        Path root = repoRoot();
        List<String> hints = Files.readAllLines(root.resolve("legacy-reference").resolve(SOURCE));
        for (int line : OWNED_LINES) {
            String text = line(hints, line);
            assertTrue(text.contains("addFakeRecipe("), line + ": " + text);
            if (line == 244) {
                assertTrue(text.contains("RM.Trees.addFakeRecipe"), text);
            } else {
                assertTrue(text.contains("RM.DidYouKnow.addFakeRecipe"), text);
            }
        }

        assertContains(line(hints, 129), "OREMATS.Magnetite");
        assertContains(line(hints, 139), "OREMATS.Cassiterite");
        assertContains(line(hints, 145), "MT.Sand");
        assertContains(line(hints, 157), "OREMATS.QuartzSand");
        assertContains(line(hints, 163), "Saplings_AB");
        assertContains(line(hints, 169), "FL.Resin_Rubber.make(250)");
        assertContains(line(hints, 178), "FL.Sap_Maple.make(250)");
        assertContains(line(hints, 187), "MT.WOODS.Willow");
        assertContains(line(hints, 196), "MT.WOODS.BlueMahoe");
        assertContains(line(hints, 205), "Food_Hazelnut");
        assertContains(line(hints, 214), "HaC_Cinnamon");
        assertContains(line(hints, 223), "Food_Coconut");
        assertContains(line(hints, 232), "FL.Sap_Rainbow.make(250)");
        assertContains(line(hints, 241), "ZL_IS");
        assertContains(line(hints, 243), "WoodDictionary.LIST_SAPLINGS");
        assertContains(line(hints, 256), "mCharcoalCount");

        List<String> recipes = Files.readAllLines(root.resolve(
            "legacy-reference/src/main/java/gregapi/recipes/Recipe.java"));
        assertContains(line(recipes, 293), "Only used for fake Recipe Handlers to show something in NEI");
        assertContains(line(recipes, 293), "findRecipe wont find fake Recipes");
        assertContains(line(recipes, 501), "!tRecipe.mFakeRecipe");
    }

    @Test
    void executableRecipeCatalogExcludesEveryOwnedFakeDisplayCall() throws IOException {
        JsonObject catalog = load("migration/generated/recipe-catalog.json");
        int matches = 0;
        for (JsonElement element : catalog.getAsJsonArray("recipeCalls")) {
            JsonObject call = element.getAsJsonObject();
            JsonObject source = call.getAsJsonObject("source");
            if (CATALOG_SOURCE.equals(source.get("path").getAsString())
                    && OWNED_LINES.contains(source.get("line").getAsInt())) {
                matches++;
            }
        }
        assertEquals(0, matches,
            "D078 excludes addFakeRecipe calls from the executable recipe catalog");
    }

    @Test
    void generatedCoverageLeavesOwnedKeysUnreviewedWithoutAResolutionBatch()
            throws IOException {
        JsonObject audit = load("migration/generated/t128-hints-trees-audit.json");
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
        assertFalse(Files.exists(repoRoot().resolve(
            "migration/resolutions/028-t128-hints-trees.json")));
    }

    private static void assertSummaryEquals(Map<String, Integer> actual, JsonObject summary) {
        assertEquals(actual.size(), summary.size());
        summary.entrySet().forEach(entry ->
            assertEquals(entry.getValue().getAsInt(), actual.get(entry.getKey()), entry.getKey())
        );
    }

    private static String line(List<String> lines, int oneBasedLine) {
        return lines.get(oneBasedLine - 1);
    }

    private static void assertContains(String actual, String expectedFragment) {
        assertTrue(actual.contains(expectedFragment), actual);
    }

    private static JsonObject load(String relativePath) throws IOException {
        return JsonParser.parseString(Files.readString(
            repoRoot().resolve(relativePath),
            StandardCharsets.UTF_8
        )).getAsJsonObject();
    }

    private static Path repoRoot() {
        return Path.of(System.getProperty("gt6modern.repoRoot"));
    }

}
