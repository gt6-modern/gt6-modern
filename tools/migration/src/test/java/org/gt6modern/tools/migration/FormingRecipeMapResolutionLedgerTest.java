// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Locks resolution 027 to exact modern map identities, never recipe runtime or parity. */
class FormingRecipeMapResolutionLedgerTest {
    private static final Path ROOT = Path.of(System.getProperty("gt6modern.repoRoot"));
    private static final String SOURCE_PATH = "src/main/java/gregapi/data/RM.java";
    private static final String DECISION = "T128-RM-MAPS-FORMING/identity-only";
    private static final Pattern STARTER_MAP = Pattern.compile(
        "public static final RecipeMapId\\s+([A-Z0-9_]+)\\s*=\\s*"
            + "RecipeMapId\\.gt6Modern\\(\\\"([^\\\"]+)\\\"\\)"
    );

    private static final List<ScopeEntry> SCOPE = List.of(
        new ScopeEntry(112, "recipes/gt.recipe.clustermill-90f3ed241597e208",
            "gt.recipe.clustermill", "CLUSTER_MILL", "cluster_mill"),
        new ScopeEntry(113, "recipes/gt.recipe.rollingmill-617f95976c69ba8f",
            "gt.recipe.rollingmill", "ROLLING_MILL", "rolling_mill"),
        new ScopeEntry(114, "recipes/gt.recipe.rollbender-c9f8e7e44ecc2eff",
            "gt.recipe.rollbender", "ROLL_BENDER", "roll_bender"),
        new ScopeEntry(115, "recipes/gt.recipe.rollformer-6ca0d25b79f7b865",
            "gt.recipe.rollformer", "ROLL_FORMER", "roll_former"),
        new ScopeEntry(116, "recipes/gt.recipe.laserengraver-6d01d0cfd07d8041",
            "gt.recipe.laserengraver", "LASER_ENGRAVER", "laser_engraver"),
        new ScopeEntry(118, "recipes/gt.recipe.anvil-d6116ebe3f3b647e",
            "gt.recipe.anvil", null, null),
        new ScopeEntry(119, "recipes/gt.recipe.anvil.bend.small-4d47197c8e9e451e",
            "gt.recipe.anvil.bend.small", null, null),
        new ScopeEntry(120, "recipes/gt.recipe.anvil.bend.big-ba0915f639039efa",
            "gt.recipe.anvil.bend.big", null, null),
        new ScopeEntry(125, "recipes/gt.recipe.toolhead-ccfc0521d2030065",
            "gt.recipe.toolhead", null, null),
        new ScopeEntry(126, "recipes/gt.recipe.sharpener-0fbf104a7c8b770d",
            "gt.recipe.sharpener", "SHARPENING", "sharpening"),
        new ScopeEntry(128, "recipes/gt.recipe.cruciblealloying-19f57f505b3472f4",
            "gt.recipe.cruciblealloying", "CRUCIBLE_ALLOYING", "crucible_alloying"),
        new ScopeEntry(129, "recipes/gt.recipe.cruciblesmelting-d88260474c794d1d",
            "gt.recipe.cruciblesmelting", "CRUCIBLE_SMELTING", "crucible_smelting")
    );

    @Test
    void pinnedInventoryScopeContainsExactlyTheTwelveClaimedRows() throws IOException {
        JsonArray recipes = load("migration/generated/legacy-inventory.json")
            .getAsJsonObject("categories").getAsJsonArray("recipes");
        Map<Integer, JsonObject> byLine = new HashMap<>();
        Set<Integer> claimedLines = new HashSet<>();
        SCOPE.forEach(entry -> claimedLines.add(entry.line()));
        for (JsonElement element : recipes) {
            JsonObject row = element.getAsJsonObject();
            JsonObject source = row.getAsJsonObject("source");
            if (SOURCE_PATH.equals(source.get("path").getAsString())
                    && claimedLines.contains(source.get("line").getAsInt())) {
                assertEquals(null, byLine.put(source.get("line").getAsInt(), row),
                    "duplicate inventory line");
            }
        }

        assertEquals(12, byLine.size());
        for (ScopeEntry expected : SCOPE) {
            JsonObject actual = byLine.get(expected.line());
            assertNotNull(actual, "missing RM.java L" + expected.line());
            assertEquals(expected.sourceEntryKey(), actual.get("entryKey").getAsString());
            assertEquals(expected.legacyId(), actual.get("legacyId").getAsString());
            assertEquals("UNREVIEWED", actual.get("reviewState").getAsString());
        }
    }

    @Test
    void starterRecipeMapsLocksEightExactConstantAndLiteralPairs() throws IOException {
        String source = Files.readString(
            ROOT.resolve("core/src/main/java/org/gt6modern/core/recipe/StarterRecipeMaps.java"),
            StandardCharsets.UTF_8
        );
        Map<String, String> constants = new HashMap<>();
        Matcher matcher = STARTER_MAP.matcher(source);
        while (matcher.find()) {
            assertEquals(null, constants.put(matcher.group(1), matcher.group(2)),
                "duplicate StarterRecipeMaps constant");
        }

        int proven = 0;
        for (ScopeEntry entry : SCOPE) {
            if (entry.constantName() == null) {
                continue;
            }
            assertEquals(entry.modernPath(), constants.get(entry.constantName()),
                "exact RecipeMapId literal drift for " + entry.constantName());
            proven++;
        }
        assertEquals(8, proven);
        assertFalse(constants.containsKey("ANVIL"));
        assertFalse(constants.containsKey("ANVIL_BEND_SMALL"));
        assertFalse(constants.containsKey("ANVIL_BEND_BIG"));
        assertFalse(constants.containsKey("TOOL_HEADS"));
    }

    @Test
    void resolution027ContainsOnlyTheEightProvenIdentityReplacements() throws IOException {
        JsonObject batch = load("migration/resolutions/027-t128-rm-maps-forming.json");
        assertEquals("027-t128-rm-maps-forming", batch.get("batchId").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", batch.get("reviewStatus").getAsString());
        assertEquals(12, batch.get("scopeEntryCount").getAsInt());
        assertEquals(8, batch.get("terminalEntryCount").getAsInt());
        assertEquals(4, batch.get("unchangedUnreviewedCount").getAsInt());

        Map<String, ScopeEntry> provenByKey = provenByKey();
        JsonArray entries = batch.getAsJsonArray("entries");
        assertEquals(8, entries.size());
        List<String> actualOrder = new ArrayList<>();
        for (JsonElement element : entries) {
            JsonObject row = element.getAsJsonObject();
            String key = row.get("sourceEntryKey").getAsString();
            actualOrder.add(key);
            ScopeEntry expected = provenByKey.get(key);
            assertNotNull(expected, "out-of-scope resolution " + key);
            assertEquals("MODERN_REPLACEMENT", row.get("resolution").getAsString());
            assertEquals("gt6modern:" + expected.modernPath(), row.get("target").getAsString());
            assertEquals(DECISION, row.get("decision").getAsString());
            assertTrue(row.get("evidence").getAsString().contains(
                "StarterRecipeMaps." + expected.constantName()));
            assertTrue(row.get("evidence").getAsString().contains(
                "RecipeMapId.gt6Modern(\"" + expected.modernPath() + "\")"));
            assertTrue(row.get("evidence").getAsString().contains(
                "no runtime recipe or parity claim"));
            assertEquals(Set.of("FormingRecipeMapResolutionLedgerTest"),
                strings(row.getAsJsonArray("testEvidence")));
        }
        List<String> sorted = actualOrder.stream().sorted().toList();
        assertEquals(sorted, actualOrder, "resolution entries must stay sourceEntryKey-sorted");
    }

    @Test
    void generatedLedgerChangesExactlyEightAndLeavesFourUnreviewed() throws IOException {
        JsonArray entries = load("migration/generated/semantic-coverage-ledger.json")
            .getAsJsonArray("entries");
        Map<String, ScopeEntry> expectedByKey = new LinkedHashMap<>();
        SCOPE.forEach(entry -> expectedByKey.put(entry.sourceEntryKey(), entry));
        Map<String, JsonObject> actualByKey = new HashMap<>();
        for (JsonElement element : entries) {
            JsonObject row = element.getAsJsonObject();
            String key = row.get("sourceEntryKey").getAsString();
            if (expectedByKey.containsKey(key)) {
                actualByKey.put(key, row);
            }
        }
        assertEquals(12, actualByKey.size());

        int terminal = 0;
        int unreviewed = 0;
        for (ScopeEntry expected : SCOPE) {
            JsonObject row = actualByKey.get(expected.sourceEntryKey());
            assertNotNull(row);
            if (expected.constantName() == null) {
                assertEquals("UNREVIEWED", row.get("resolution").getAsString());
                assertFalse(row.has("target"));
                unreviewed++;
            } else {
                assertEquals("MODERN_REPLACEMENT", row.get("resolution").getAsString());
                assertEquals("gt6modern:" + expected.modernPath(), row.get("target").getAsString());
                assertEquals(DECISION, row.get("decision").getAsString());
                assertEquals("027-t128-rm-maps-forming", row.get("reviewSource").getAsString());
                terminal++;
            }
        }
        assertEquals(8, terminal);
        assertEquals(4, unreviewed);
    }

    private static Map<String, ScopeEntry> provenByKey() {
        Map<String, ScopeEntry> result = new HashMap<>();
        SCOPE.stream().filter(entry -> entry.constantName() != null)
            .forEach(entry -> result.put(entry.sourceEntryKey(), entry));
        return result;
    }

    private static Set<String> strings(JsonArray array) {
        Set<String> result = new HashSet<>();
        for (JsonElement element : array) {
            result.add(element.getAsString());
        }
        return result;
    }

    private static JsonObject load(String relativePath) throws IOException {
        return JsonParser.parseString(Files.readString(
            ROOT.resolve(relativePath), StandardCharsets.UTF_8
        )).getAsJsonObject();
    }

    private record ScopeEntry(
        int line,
        String sourceEntryKey,
        String legacyId,
        String constantName,
        String modernPath
    ) {
    }
}
