// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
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
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** T128 source audit for every pinned Loader_Recipes_Food.java recipe call. */
class FoodRecipeSourceResolutionTest {
    private static final String SOURCE_PATH =
        "src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java";
    private static final String CATALOG_PATH = "legacy-reference/" + SOURCE_PATH;
    private static final String MIGRATED_KEY =
        "recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-742-c23-"
            + "addrecipe0-9a44d0e66a8bd25b";
    private static final Pattern ITEM_SYMBOL = Pattern.compile(
        "\\bIL\\.|\\bST\\.(?:make|amount)\\(|\\baEvent\\b|\\baStack\\d?\\b|"
            + "\\btOutput\\b|\\btStack\\b|\\b(?:Items|Blocks|MD)\\."
    );
    private static final Pattern MATERIAL_FORM = Pattern.compile(
        "\\bOM\\.|\\bOP\\.|\\b(?:dust|dustTiny|dustSmall|nugget|chunkGt|billet|"
            + "ingot|gemChipped|ingotDouble)\\s*\\.mat\\("
    );
    private static final Pattern RECEIVER = Pattern.compile("RM\\.([A-Za-z0-9_]+)");

    @Test
    void inventoryCatalogAndEveryMachineMapArePinned() throws IOException {
        JsonArray inventory = foodInventory();
        JsonArray catalog = foodCatalog();

        assertEquals(304, inventory.size());
        assertEquals(304, catalog.size());
        assertEquals(304, uniqueInventoryKeys(inventory).size());
        assertEquals(304, uniqueInventoryLines(inventory).size());

        Map<String, Integer> maps = new HashMap<>();
        for (var element : inventory) {
            JsonObject entry = element.getAsJsonObject();
            var matcher = RECEIVER.matcher(evidence(entry));
            assertTrue(matcher.find(), entry.get("entryKey").getAsString());
            maps.merge(matcher.group(1), 1, Integer::sum);
        }
        assertEquals(Map.ofEntries(
            Map.entry("Autoclave", 1),
            Map.entry("Bath", 6),
            Map.entry("Boxinator", 1),
            Map.entry("Centrifuge", 8),
            Map.entry("Coagulator", 13),
            Map.entry("Compressor", 1),
            Map.entry("CryoMixer", 1),
            Map.entry("Distillery", 23),
            Map.entry("Drying", 4),
            Map.entry("Fermenter", 73),
            Map.entry("Injector", 6),
            Map.entry("Juicer", 7),
            Map.entry("Melter", 9),
            Map.entry("Mixer", 118),
            Map.entry("Mortar", 8),
            Map.entry("Press", 5),
            Map.entry("RollingMill", 1),
            Map.entry("Shredder", 2),
            Map.entry("Slicer", 2),
            Map.entry("Smelter", 9),
            Map.entry("Squeezer", 6)
        ), maps);
    }

    @Test
    void blockerAuditClassifiesAll304CallsWithoutFabricatingCoverage() throws IOException {
        JsonArray inventory = foodInventory();
        Map<Integer, JsonObject> catalogByLine = catalogByLine(foodCatalog());
        Map<String, Integer> buckets = new HashMap<>();

        for (var element : inventory) {
            JsonObject entry = element.getAsJsonObject();
            int line = entry.getAsJsonObject("source").get("line").getAsInt();
            buckets.merge(primaryBucket(entry, catalogByLine.get(line)), 1, Integer::sum);
        }

        assertEquals(Map.of(
            "dynamic-argument", 104,
            "fluid-map-parity", 75,
            "item-symbol", 6,
            "loop-context", 44,
            "material-form", 16,
            "migrated-fluid-slice", 1,
            "selector-dependent", 58
        ), buckets);
    }

    @Test
    void crossCuttingFoodDrinkNbtAndItemDependenciesStayVisible() throws IOException {
        JsonArray inventory = foodInventory();

        assertEquals(43, countEvidence(inventory, Pattern.compile("IL\\.Food_")));
        assertEquals(0, countEvidence(inventory, Pattern.compile("IL\\.Drink_")));
        assertEquals(45, countEvidence(inventory, Pattern.compile("\\bIL\\.")));
        assertEquals(61, countEvidence(inventory, Pattern.compile("\\bST\\.tag\\(")));
        assertEquals(9, countEvidence(inventory, Pattern.compile("\\bST\\.make\\(")));
        assertEquals(14, countEvidence(inventory, Pattern.compile("\\b(?:Items|Blocks)\\.")));
        assertEquals(110, countEvidence(inventory, MATERIAL_FORM));
        assertEquals(218, countEvidence(inventory, Pattern.compile("\\bFL\\.")));
        assertEquals(90, countEvidence(inventory,
            Pattern.compile("\\b(?:aEvent|aStack\\d?|tOutput|tStack)\\b")));
    }

    @Test
    void sixExactAddRecipeXRowsAreExtractedWithoutChangingInventoryCoverage() throws IOException {
        JsonArray inventory = foodInventory();
        var catalog=catalogByLine(foodCatalog());
        Set<Integer> catalogLines = catalog.keySet();
        Set<Integer> gaps = new HashSet<>();
        Set<Integer> multiInput = new HashSet<>();
        for (var element : inventory) {
            JsonObject entry = element.getAsJsonObject();
            int line = entry.getAsJsonObject("source").get("line").getAsInt();
            if (entry.get("label").getAsString().equals("addRecipeX")) {
                multiInput.add(line);
                assertTrue(evidence(entry).contains("RM.Mixer"));
                assertTrue(evidence(entry).contains("aEvent.mStack"));
                assertEquals("addRecipeX",catalog.get(line).get("method").getAsString());
                // Preserve extractor classification; this is not semantic loop expansion evidence.
                assertEquals(Set.of(394,523,524).contains(line)?"loop-context":"dynamic-argument",
                    catalog.get(line).get("unresolvedReason").getAsString());
            }
            if (!catalogLines.contains(line)) gaps.add(line);
        }
        assertEquals(Set.of(394, 395, 396, 397, 523, 524), multiInput);
        assertEquals(Set.of(),gaps);
        assertEquals(uniqueInventoryLines(inventory),catalogLines);
    }

    @Test
    void resolution018MigratesOnlyTheProvenLine742Slice() throws IOException {
        JsonObject resolution = load("migration/resolutions/018-t128-recipes-food.json");
        assertEquals("018-t128-recipes-food", resolution.get("batchId").getAsString());
        assertEquals("migration/reviewed/batch-007-food-fluids.json",
            resolution.get("reviewedBatch").getAsString());
        assertEquals(1, resolution.getAsJsonArray("entries").size());

        JsonObject entry = resolution.getAsJsonArray("entries").get(0).getAsJsonObject();
        assertEquals(MIGRATED_KEY, entry.get("sourceEntryKey").getAsString());
        assertEquals("MIGRATED", entry.get("resolution").getAsString());
        assertEquals("migration/reviewed/batch-007-food-fluids.json",
            entry.get("target").getAsString());
        assertEquals("T127H-FOOD/migrated-coffee-fluid-slice",
            entry.get("decision").getAsString());
        assertTrue(entry.get("evidence").getAsString().contains("T127H ownership"));
        assertTrue(entry.get("evidence").getAsString().contains("source-audit coverage only"));
        assertTrue(entry.get("evidence").getAsString().contains("125+125 -> 250 mB"));
        assertTrue(entry.getAsJsonArray("testEvidence").toString()
            .contains("FoodFluidRecipeBatchTest"));
        assertFalse(entry.get("resolution").getAsString().equals("PARTIALLY_MIGRATED"));
    }

    @Test
    void semanticLedgerWouldLeaveTheOther303KeysUnreviewed() throws IOException {
        Path root = root();
        SemanticCoverageGenerator.GeneratedFiles generated = SemanticCoverageGenerator.generate(
            root,
            root.resolve("migration/resolutions")
        );
        JsonObject ledger = JsonParser.parseString(generated.files().get(
            "migration/generated/semantic-coverage-ledger.json"
        )).getAsJsonObject();
        Map<String, Integer> states = new HashMap<>();
        for (var element : ledger.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            if (entry.get("sourcePath").getAsString().equals(SOURCE_PATH)) {
                states.merge(entry.get("resolution").getAsString(), 1, Integer::sum);
            }
        }
        assertEquals(Map.of("MIGRATED", 1, "UNREVIEWED", 303), states);
    }

    private static String primaryBucket(JsonObject entry, JsonObject catalog) {
        int line = entry.getAsJsonObject("source").get("line").getAsInt();
        if (line == 742) {
            return "migrated-fluid-slice";
        }
        if (catalog == null) {
            return "extraction-gap";
        }
        if (catalog.get("status").getAsString().equals("unresolved")) {
            return catalog.get("unresolvedReason").getAsString();
        }
        String evidence = evidence(entry);
        if (evidence.contains("ST.tag(")) {
            return "selector-dependent";
        }
        if (ITEM_SYMBOL.matcher(evidence).find()) {
            return "item-symbol";
        }
        if (MATERIAL_FORM.matcher(evidence).find()) {
            return "material-form";
        }
        return "fluid-map-parity";
    }

    private static int countEvidence(JsonArray inventory, Pattern pattern) {
        int count = 0;
        for (var element : inventory) {
            if (pattern.matcher(evidence(element.getAsJsonObject())).find()) {
                count++;
            }
        }
        return count;
    }

    private static Map<Integer, JsonObject> catalogByLine(JsonArray catalog) {
        Map<Integer, JsonObject> result = new HashMap<>();
        for (var element : catalog) {
            JsonObject call = element.getAsJsonObject();
            int line = call.getAsJsonObject("source").get("line").getAsInt();
            assertFalse(result.containsKey(line), "duplicate catalog line " + line);
            result.put(line, call);
        }
        return result;
    }

    private static Set<String> uniqueInventoryKeys(JsonArray inventory) {
        Set<String> result = new HashSet<>();
        for (var element : inventory) {
            assertTrue(result.add(element.getAsJsonObject().get("entryKey").getAsString()));
        }
        return result;
    }

    private static Set<Integer> uniqueInventoryLines(JsonArray inventory) {
        Set<Integer> result = new HashSet<>();
        for (var element : inventory) {
            assertTrue(result.add(element.getAsJsonObject()
                .getAsJsonObject("source").get("line").getAsInt()));
        }
        return result;
    }

    private static JsonArray foodInventory() throws IOException {
        JsonArray result = new JsonArray();
        JsonArray recipes = load("migration/generated/legacy-inventory.json")
            .getAsJsonObject("categories").getAsJsonArray("recipes");
        for (var element : recipes) {
            JsonObject entry = element.getAsJsonObject();
            if (entry.getAsJsonObject("source").get("path").getAsString().equals(SOURCE_PATH)) {
                result.add(entry);
            }
        }
        return result;
    }

    private static JsonArray foodCatalog() throws IOException {
        JsonArray result = new JsonArray();
        for (var element : load("migration/generated/recipe-catalog.json")
                .getAsJsonArray("recipeCalls")) {
            JsonObject call = element.getAsJsonObject();
            if (call.getAsJsonObject("source").get("path").getAsString().equals(CATALOG_PATH)) {
                result.add(call);
            }
        }
        return result;
    }

    private static String evidence(JsonObject entry) {
        return entry.getAsJsonObject("source").get("evidence").getAsString();
    }

    private static JsonObject load(String path) throws IOException {
        return JsonParser.parseString(Files.readString(
            root().resolve(path),
            StandardCharsets.UTF_8
        )).getAsJsonObject();
    }

    private static Path root() {
        return Path.of(System.getProperty("gt6modern.repoRoot"));
    }
}
