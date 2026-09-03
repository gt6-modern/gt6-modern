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
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Locks the pure optional-IC2 boundary of Loader_ItemIterator's six food-can calls. */
class ItemIteratorIc2CanResolutionLedgerTest {
    private static final String SOURCE_PATH =
        "src/main/java/gregtech/loaders/b/Loader_ItemIterator.java";
    private static final String CATALOG_SOURCE_PATH = "legacy-reference/" + SOURCE_PATH;
    private static final String RESOLUTION_FILE =
        "migration/resolutions/036-t128-itemiterator-ic2-cans.json";
    private static final String DECISION = "T128-ITEMITER/optional-ic2-food-cans";
    private static final Set<Integer> SOURCE_LINES = Set.of(45, 46, 47, 48, 49, 63);
    private static final Map<Integer, String> KEYS_BY_LINE = Map.of(
        45, "recipes/src-main-java-gregtech-loaders-b-loader_itemiterator.java-45-c12-addrecipe2-0d478c25c774ad30",
        46, "recipes/src-main-java-gregtech-loaders-b-loader_itemiterator.java-46-c12-addrecipe2-94f958bbdc3ca45c",
        47, "recipes/src-main-java-gregtech-loaders-b-loader_itemiterator.java-47-c12-addrecipe2-95a66ef8cec41f35",
        48, "recipes/src-main-java-gregtech-loaders-b-loader_itemiterator.java-48-c12-addrecipe2-0cc34cc13d3e6929",
        49, "recipes/src-main-java-gregtech-loaders-b-loader_itemiterator.java-49-c12-addrecipe2-5ae892eb70253897",
        63, "recipes/src-main-java-gregtech-loaders-b-loader_itemiterator.java-63-c34-addrecipe2-7ec88260df032cff"
    );

    @Test
    void resolution036ChangesExactlyTheSixClaimedInventoryKeys() throws IOException {
        Path root = repoRoot();
        JsonObject resolution = load(root.resolve(RESOLUTION_FILE));
        assertEquals("036-t128-itemiterator-ic2-cans", resolution.get("batchId").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", resolution.get("reviewStatus").getAsString());

        JsonObject audit = resolution.getAsJsonObject("audit");
        assertEquals(SOURCE_PATH, audit.get("sourcePath").getAsString());
        assertEquals(6, audit.get("inventoryCount").getAsInt());
        assertEquals(6, audit.get("resolvedCount").getAsInt());
        assertEquals(0, audit.get("unreviewedCount").getAsInt());
        assertEquals(0, audit.get("runtimeReadyCount").getAsInt());

        Set<String> inventoryKeys = inventoryKeys(root);
        assertEquals(new HashSet<>(KEYS_BY_LINE.values()), inventoryKeys);

        JsonArray entries = resolution.getAsJsonArray("entries");
        assertEquals(6, entries.size());
        Set<String> resolvedKeys = new LinkedHashSet<>();
        for (JsonElement element : entries) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get("sourceEntryKey").getAsString();
            assertTrue(inventoryKeys.contains(key), key);
            assertTrue(resolvedKeys.add(key), "duplicate resolution key " + key);
            assertEquals("PHASE_13_COMPAT", entry.get("resolution").getAsString());
            assertEquals(DECISION, entry.get("decision").getAsString());
            assertTrue(entry.get("evidence").getAsString().contains("IC2"));
            assertFalse(entry.has("target"), "compat deferral must not claim runtime parity");
            assertEquals(
                Set.of("ItemIteratorIc2CanResolutionLedgerTest"),
                strings(entry.getAsJsonArray("testEvidence"))
            );
        }
        assertEquals(inventoryKeys, resolvedKeys);
    }

    @Test
    void pinnedControlFlowMakesEveryCallAnIc2OnlyBridge() throws IOException {
        LegacyReferenceAvailability.assumePresent();
        Path root = repoRoot();
        List<String> loader = Files.readAllLines(
            root.resolve("legacy-reference").resolve(SOURCE_PATH), StandardCharsets.UTF_8
        );
        assertTrue(line(loader, 42).contains("IL.IC2_Food_Can_Empty.exists()"));
        assertTrue(line(loader, 42).contains("IL.IC2_Food_Can_Filled.exists()"));
        assertTrue(line(loader, 44).contains("if (tCheckCans)"));
        for (int sourceLine = 45; sourceLine <= 49; sourceLine++) {
            assertTrue(line(loader, sourceLine).contains("RM.Canner.addRecipe2"));
            assertTrue(line(loader, sourceLine).contains("IL.IC2_Food_Can_Empty"));
            assertTrue(line(loader, sourceLine).contains("IL.IC2_Food_Can_"));
        }
        assertTrue(line(loader, 50).contains("}"));

        assertTrue(line(loader, 54).contains("!ST.isGT(tItem)"));
        assertTrue(line(loader, 61).contains("tCheckCans"));
        assertTrue(line(loader, 61).contains("tItem instanceof ItemFood"));
        assertTrue(line(loader, 63).contains("RM.Canner.addRecipe2"));
        assertTrue(line(loader, 63).contains("IL.IC2_Food_Can_Empty.get(tFoodValue)"));
        assertTrue(line(loader, 63).contains("IL.IC2_Food_Can_Filled.get(tFoodValue)"));

        List<String> itemList = Files.readAllLines(
            root.resolve("legacy-reference/src/main/java/gregapi/load/LoaderItemList.java"),
            StandardCharsets.UTF_8
        );
        assertTrue(line(itemList, 766).contains("ST.make(Items.poisonous_potato"));
        assertTrue(line(itemList, 2144).contains("IC2_Food_Can_Empty"));
        assertTrue(line(itemList, 2144).contains("ST.mkic(\"tinCan\""));
        assertTrue(line(itemList, 2145).contains("IC2_Food_Can_Filled"));
        assertTrue(line(itemList, 2145).contains("ST.mkic(\"filledTinCan\""));
        assertTrue(line(itemList, 2146).contains("ST.mkic(\"filledTinCan\""));
        assertTrue(line(itemList, 2147).contains("ST.mkic(\"filledTinCan\""));

        List<String> stackUtils = Files.readAllLines(
            root.resolve("legacy-reference/src/main/java/gregapi/util/ST.java"),
            StandardCharsets.UTF_8
        );
        assertTrue(line(stackUtils, 364).contains("IC2Items.getItem(aItem)"));
        assertTrue(line(stackUtils, 366).contains("MD.IC2.mLoaded"));
    }

    @Test
    void recipeCatalogKeepsIdentitySeparateFromRuntimeParity() throws IOException {
        JsonObject catalog = load(repoRoot().resolve("migration/generated/recipe-catalog.json"));
        Map<Integer, JsonObject> calls = new LinkedHashMap<>();
        for (JsonElement element : catalog.getAsJsonArray("recipeCalls")) {
            JsonObject call = element.getAsJsonObject();
            JsonObject source = call.getAsJsonObject("source");
            if (CATALOG_SOURCE_PATH.equals(source.get("path").getAsString())) {
                calls.put(source.get("line").getAsInt(), call);
            }
        }
        assertEquals(SOURCE_LINES, calls.keySet());
        calls.forEach((sourceLine, call) -> {
            assertEquals("RM.Canner", call.get("receiver").getAsString(), "line " + sourceLine);
            assertEquals("gt6modern:recipe_map/canner", call.get("recipeMapId").getAsString());
        });
        for (int sourceLine = 45; sourceLine <= 49; sourceLine++) {
            assertEquals("resolved", calls.get(sourceLine).get("status").getAsString());
        }
        assertEquals("unresolved", calls.get(63).get("status").getAsString());
        assertEquals("dynamic-argument", calls.get(63).get("unresolvedReason").getAsString());

        String starterMaps = Files.readString(
            repoRoot().resolve("core/src/main/java/org/gt6modern/core/recipe/StarterRecipeMaps.java"),
            StandardCharsets.UTF_8
        );
        assertTrue(starterMaps.contains("RecipeMapId CANNER = RecipeMapId.gt6Modern(\"canner\")"));
    }

    @Test
    void generatedLedgerClosesOnlyTheseSixKeysAsCompat() throws IOException {
        Path root = repoRoot();
        SemanticCoverageGenerator.GeneratedFiles generated = SemanticCoverageGenerator.generate(
            root,
            root.resolve("migration/resolutions")
        );
        JsonObject ledger = JsonParser.parseString(generated.files().get(
            "migration/generated/semantic-coverage-ledger.json"
        )).getAsJsonObject();

        Map<String, JsonObject> entries = new HashMap<>();
        for (JsonElement element : ledger.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            if (SOURCE_PATH.equals(entry.get("sourcePath").getAsString())) {
                entries.put(entry.get("sourceEntryKey").getAsString(), entry);
            }
        }
        assertEquals(new HashSet<>(KEYS_BY_LINE.values()), entries.keySet());
        entries.forEach((key, entry) -> {
            assertEquals("PHASE_13_COMPAT", entry.get("resolution").getAsString(), key);
            assertEquals("036-t128-itemiterator-ic2-cans", entry.get("reviewSource").getAsString());
            assertEquals(DECISION, entry.get("decision").getAsString());
            assertEquals("", entry.get("target").getAsString());
        });
    }

    private static Set<String> inventoryKeys(Path root) throws IOException {
        JsonObject inventory = load(root.resolve("migration/generated/legacy-inventory.json"));
        Set<String> keys = new LinkedHashSet<>();
        for (JsonElement element : inventory.getAsJsonObject("categories").getAsJsonArray("recipes")) {
            JsonObject entry = element.getAsJsonObject();
            if (SOURCE_PATH.equals(entry.getAsJsonObject("source").get("path").getAsString())) {
                keys.add(entry.get("entryKey").getAsString());
            }
        }
        assertEquals(6, keys.size());
        return keys;
    }

    private static String line(List<String> lines, int oneBasedLine) {
        return lines.get(oneBasedLine - 1);
    }

    private static Set<String> strings(JsonArray array) {
        Set<String> result = new HashSet<>();
        array.forEach(element -> result.add(element.getAsString()));
        return result;
    }

    private static JsonObject load(Path path) throws IOException {
        return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static Path repoRoot() {
        return Path.of(System.getProperty("gt6modern.repoRoot"));
    }
}
