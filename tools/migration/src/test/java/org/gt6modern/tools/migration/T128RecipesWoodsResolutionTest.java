// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Locks the source-local T128 Woods audit without overstating unimplemented base content. */
class T128RecipesWoodsResolutionTest {
    private static final String SOURCE_PATH =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_Woods.java";
    private static final String LEGACY_SOURCE =
        "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Woods.java";
    private static final Set<Integer> FIREPROOF_GT_LINES = Set.of(
        48, 49, 50, 51, 53, 54, 55, 56, 57, 58,
        61, 62, 63, 64, 66, 67, 68, 69, 70, 71,
        74, 75, 76, 77, 78, 79, 80, 81, 82,
        86, 87, 88, 89, 91, 92, 93, 94, 96, 97, 98, 99
    );
    private static final Set<Integer> FORESTRY_LINES = Set.of(
        104, 105, 106, 107, 109, 110, 111, 112, 114, 115, 116, 117
    );
    private static final Set<Integer> GT_TREE_LINES = Set.of(122, 123, 124, 125);
    private static final Set<Integer> UNREACHABLE_SQUEEZER_LINES = Set.of(126, 127, 128, 129, 130);
    private static final Set<Integer> RAILCRAFT_LINES = Set.of(157, 158, 172);
    private static final Set<Integer> WOOD_DICTIONARY_LINES = Set.of(179, 200, 215, 262, 285, 302);
    private static final Set<Integer> OPTIONAL_FOREIGN_LINES = union(FORESTRY_LINES, RAILCRAFT_LINES);
    private static final Set<Integer> BASE_BLOCKED_LINES = union(
        FIREPROOF_GT_LINES, GT_TREE_LINES, UNREACHABLE_SQUEEZER_LINES, WOOD_DICTIONARY_LINES
    );
    private static final String EXTERNAL_RESOLUTION_SNAPSHOT =
        "tools/migration/src/test/resources/t128/external-resolutions-012-016-444b3fd.json";
    private static final String EXTERNAL_RESOLUTION_HEAD =
        "444b3fdede71622b0d9fe844cf320fc6c16167d5";
    private static final Map<String, Integer> EXTERNAL_BATCH_COUNTS = Map.of(
        "012-t128-modern-replacement.json", 73,
        "013-t128-phase13-compat.json", 116,
        "014-t128-machine-closing.json", 11,
        "015-t128-worldgen-adj.json", 185,
        "016-t128-worldgen-adj-2.json", 4
    );
    private static final int EXTERNAL_KEY_COUNT = 389;

    private final Path root = Path.of(System.getProperty("gt6modern.repoRoot"));

    @Test
    void resolutionChangesExactlyTheFifteenOptionalForeignKeys() throws IOException {
        JsonObject resolution = load("migration/resolutions/024-t128-recipes-woods.json");
        assertEquals(1, resolution.get("schemaVersion").getAsInt());
        assertEquals("t128-recipes-woods", resolution.get("batchId").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", resolution.get("reviewStatus").getAsString());

        Map<String, JsonObject> woodsInventory = woodsInventory();
        List<JsonObject> entries = objects(resolution.getAsJsonArray("entries"));
        assertEquals(15, entries.size());
        assertEquals(15, entries.stream().map(entry -> entry.get("sourceEntryKey").getAsString())
            .distinct().count());

        Set<Integer> changedLines = new HashSet<>();
        for (JsonObject entry : entries) {
            String key = entry.get("sourceEntryKey").getAsString();
            JsonObject source = woodsInventory.get(key);
            assertTrue(source != null, "resolution key must be owned by Loader_Recipes_Woods.java");
            changedLines.add(source.getAsJsonObject("source").get("line").getAsInt());
            assertEquals("PHASE_13_COMPAT", entry.get("resolution").getAsString());
            assertEquals("T128-WOODS/optional-foreign-compat", entry.get("decision").getAsString());
            assertTrue(entry.get("evidence").getAsString().contains("no GT6-owned base-progression output"));
        }
        assertEquals(OPTIONAL_FOREIGN_LINES, changedLines);
    }

    @Test
    void fiftySixBaseRowsStayUnreviewedAndBlockerFamiliesAreExhaustive() throws IOException {
        Map<String, JsonObject> woodsInventory = woodsInventory();
        assertEquals(71, woodsInventory.size());
        assertEquals(41, FIREPROOF_GT_LINES.size());
        assertEquals(4, GT_TREE_LINES.size());
        assertEquals(5, UNREACHABLE_SQUEEZER_LINES.size());
        assertEquals(6, WOOD_DICTIONARY_LINES.size());
        assertEquals(56, BASE_BLOCKED_LINES.size());
        assertEquals(71, union(OPTIONAL_FOREIGN_LINES, BASE_BLOCKED_LINES).size());

        JsonObject ledger = load("migration/generated/semantic-coverage-ledger.json");
        Map<String, JsonObject> ledgerByKey = new HashMap<>();
        for (JsonObject entry : objects(ledger.getAsJsonArray("entries"))) {
            ledgerByKey.put(entry.get("sourceEntryKey").getAsString(), entry);
        }

        Map<String, JsonObject> catalogByLine = woodsCatalogByLine();
        assertEquals(71, catalogByLine.size());
        for (Map.Entry<String, JsonObject> inventoryEntry : woodsInventory.entrySet()) {
            JsonObject source = inventoryEntry.getValue().getAsJsonObject("source");
            int line = source.get("line").getAsInt();
            JsonObject ledgerEntry = ledgerByKey.get(inventoryEntry.getKey());
            assertTrue(ledgerEntry != null);
            if (BASE_BLOCKED_LINES.contains(line)) {
                assertEquals("UNREVIEWED", ledgerEntry.get("resolution").getAsString(),
                    "base row without a proven implementation must remain UNREVIEWED at line " + line);
            } else {
                assertEquals("PHASE_13_COMPAT", ledgerEntry.get("resolution").getAsString());
            }
            assertTrue(catalogByLine.containsKey(Integer.toString(line)));
        }
    }

    @Test
    void currentMainHasNoReachableInputForTheFiveStaticWoodDustSqueezerRows() throws IOException {
        JsonObject progression = load("migration/generated/progression-report.json");
        Set<String> reachableNodes = new HashSet<>();
        JsonObject initialItems = progression.getAsJsonObject("assumptions").getAsJsonObject("initialItems");
        reachableNodes.addAll(initialItems.keySet());
        JsonObject recipes = progression.getAsJsonObject("recipes");
        for (Map.Entry<String, JsonElement> recipe : recipes.entrySet()) {
            JsonObject value = recipe.getValue().getAsJsonObject();
            if (value.has("unlockedNodes")) {
                for (JsonElement node : value.getAsJsonArray("unlockedNodes")) {
                    reachableNodes.add(node.getAsString());
                }
            }
        }

        assertFalse(reachableNodes.contains("item:wood_rubber/dust"));
        assertFalse(reachableNodes.contains("item:spruce/dust"));
        assertFalse(reachableNodes.contains("item:blue_spruce/dust"));
        assertFalse(reachableNodes.contains("item:maple/dust"));
        assertFalse(reachableNodes.contains("item:rainbowood/dust"));

        Map<String, JsonObject> catalog = woodsCatalogByLine();
        for (int line : UNREACHABLE_SQUEEZER_LINES) {
            JsonObject call = catalog.get(Integer.toString(line));
            assertEquals("gt6modern:recipe_map/squeezer", call.get("recipeMapId").getAsString());
            assertEquals(16, call.get("euPerTick").getAsInt());
            assertEquals(16, call.get("duration").getAsInt());
        }
    }

    @Test
    void resolutionDoesNotDuplicateDeformationVanillaOrExternalBatchKeys() throws IOException {
        Set<String> owned = resolutionKeys(load("migration/resolutions/024-t128-recipes-woods.json"));
        Set<String> deformation = resolutionKeys(
            load("migration/resolutions/009-t127f-deformation-vanilla-recipes.json")
        );
        assertTrue(disjoint(owned, deformation), "Woods keys must not duplicate resolution 009");

        JsonObject snapshot = load(EXTERNAL_RESOLUTION_SNAPSHOT);
        assertEquals(1, snapshot.get("schemaVersion").getAsInt());
        assertEquals(EXTERNAL_RESOLUTION_HEAD, snapshot.get("sourceHead").getAsString());

        Map<String, Integer> observedCounts = new HashMap<>();
        int observedTotal = 0;
        for (JsonObject batch : objects(snapshot.getAsJsonArray("batches"))) {
            int entryCount = batch.get("entryCount").getAsInt();
            observedCounts.put(batch.get("file").getAsString(), entryCount);
            observedTotal += entryCount;
        }
        assertEquals(EXTERNAL_BATCH_COUNTS, observedCounts);
        assertEquals(EXTERNAL_KEY_COUNT, observedTotal);

        JsonArray externalKeySnapshot = snapshot.getAsJsonArray("sourceEntryKeys");
        Set<String> externalKeys = new HashSet<>();
        for (JsonElement key : externalKeySnapshot) {
            externalKeys.add(key.getAsString());
        }
        assertEquals(EXTERNAL_KEY_COUNT, externalKeySnapshot.size());
        assertEquals(EXTERNAL_KEY_COUNT, externalKeys.size(), "external snapshot keys must be unique");
        assertTrue(disjoint(owned, externalKeys),
            "Woods keys must not duplicate the locked resolution 012-016 key snapshot");
    }

    @Test
    void legacyGatesAndWoodDictionaryYieldSemanticsRemainVisible() throws IOException {
        LegacyReferenceAvailability.assumePresent();
        String source = Files.readString(root.resolve(LEGACY_SOURCE), StandardCharsets.UTF_8);
        assertTrue(source.contains("if (MD.FR.mLoaded)"));
        assertTrue(source.contains("if (IL.RC_Tie_Wood.exists())"));
        assertTrue(source.contains("if (IL.RC_Creosote_Wood.exists())"));
        assertTrue(source.contains("for (WoodEntry aEntry : WoodDictionary.LIST_WOODS)"));
        assertTrue(source.contains("for (BeamEntry aEntry : WoodDictionary.LIST_BEAMS)"));
        assertTrue(source.contains("for (PlankEntry aEntry : WoodDictionary.LIST_PLANKS)"));
        assertTrue(source.contains("aEntry.mPlankCountBuzz"));
        assertTrue(source.contains("aEntry.mStickCountLathe"));
        assertTrue(source.contains("aEntry.mCharcoalCount"));
        assertTrue(source.contains("aEntry.mCreosoteAmount"));
        assertTrue(source.contains("ToolsGT.CLUB"));
        assertTrue(source.contains("ST.tag(0)"));
    }

    private Map<String, JsonObject> woodsInventory() throws IOException {
        JsonObject inventory = load("migration/generated/legacy-inventory.json");
        Map<String, JsonObject> result = new HashMap<>();
        for (JsonObject entry : objects(inventory.getAsJsonObject("categories").getAsJsonArray("recipes"))) {
            if (SOURCE_PATH.equals(entry.getAsJsonObject("source").get("path").getAsString())) {
                result.put(entry.get("entryKey").getAsString(), entry);
            }
        }
        return result;
    }

    private Map<String, JsonObject> woodsCatalogByLine() throws IOException {
        JsonObject catalog = load("migration/generated/recipe-catalog.json");
        Map<String, JsonObject> result = new HashMap<>();
        for (JsonObject call : objects(catalog.getAsJsonArray("recipeCalls"))) {
            JsonObject source = call.getAsJsonObject("source");
            if (source.get("path").getAsString().endsWith("Loader_Recipes_Woods.java")) {
                result.put(Integer.toString(source.get("line").getAsInt()), call);
            }
        }
        return result;
    }

    private JsonObject load(String relative) throws IOException {
        return load(root.resolve(relative));
    }

    private static JsonObject load(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static List<JsonObject> objects(JsonArray array) {
        List<JsonObject> result = new ArrayList<>();
        for (JsonElement element : array) {
            result.add(element.getAsJsonObject());
        }
        return result;
    }

    private static Set<String> resolutionKeys(JsonObject batch) {
        Set<String> result = new HashSet<>();
        for (JsonObject entry : objects(batch.getAsJsonArray("entries"))) {
            result.add(entry.get("sourceEntryKey").getAsString());
        }
        return result;
    }

    @SafeVarargs
    private static <T> Set<T> union(Set<T>... sets) {
        Set<T> result = new HashSet<>();
        for (Set<T> set : sets) {
            result.addAll(set);
        }
        return Set.copyOf(result);
    }

    private static <T> boolean disjoint(Set<T> left, Set<T> right) {
        Set<T> intersection = new HashSet<>(left);
        intersection.retainAll(right);
        return intersection.isEmpty();
    }
}
