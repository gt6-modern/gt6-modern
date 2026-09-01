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
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Locks the narrow T128 utility-map identity audit without claiming recipe runtime. */
class RecipeMapUtilityResolutionLedgerTest {
    private static final List<Integer> DOMAIN_LINES = List.of(98, 103, 104, 105, 106, 108);

    private static final List<String> DOMAIN_KEYS = List.of(
        "recipes/gt.recipe.bumblequeen-34c7648424d93e52",
        "recipes/gt.recipe.cooker-b0c5cb9f7df4337d",
        "recipes/gt.recipe.microwave-33127cdfb7eb6fbe",
        "recipes/gt.recipe.pressurewasher-13965a8da8290741",
        "recipes/gt.recipe.trees-e530130d7d2ad64a",
        "recipes/mc.recipe.furnace-beba8a09466e167e"
    );

    private static final List<String> TERMINAL_KEYS = List.of(
        "recipes/mc.recipe.furnace-beba8a09466e167e"
    );

    private static final List<String> UNREVIEWED_KEYS = List.of(
        "recipes/gt.recipe.bumblequeen-34c7648424d93e52",
        "recipes/gt.recipe.cooker-b0c5cb9f7df4337d",
        "recipes/gt.recipe.microwave-33127cdfb7eb6fbe",
        "recipes/gt.recipe.pressurewasher-13965a8da8290741",
        "recipes/gt.recipe.trees-e530130d7d2ad64a"
    );

    @Test
    void auditCoversExactlyTheSixPinnedRmRows() throws IOException {
        JsonObject resolution = loadJson("migration/resolutions/035-t128-rm-maps-utility.json");
        JsonObject audit = resolution.getAsJsonObject("audit");

        assertEquals("src/main/java/gregapi/data/RM.java", audit.get("sourcePath").getAsString());
        assertEquals(6, audit.get("inventoryCount").getAsInt());
        assertEquals(1, audit.get("resolvedCount").getAsInt());
        assertEquals(5, audit.get("unreviewedCount").getAsInt());
        assertEquals(TERMINAL_KEYS, strings(audit.getAsJsonArray("modernMapIdentity")));
        assertEquals(
            UNREVIEWED_KEYS,
            strings(audit.getAsJsonArray("noCurrentJoinCompatibleMapIdentity"))
        );

        JsonObject inventory = loadJson("migration/generated/legacy-inventory.json");
        JsonArray recipes = inventory.getAsJsonObject("categories").getAsJsonArray("recipes");
        List<Integer> actualLines = new ArrayList<>();
        List<String> actualKeys = new ArrayList<>();
        for (var element : recipes) {
            JsonObject entry = element.getAsJsonObject();
            JsonObject source = entry.getAsJsonObject("source");
            int line = source.get("line").getAsInt();
            if (source.get("path").getAsString().equals("src/main/java/gregapi/data/RM.java")
                    && DOMAIN_LINES.contains(line)) {
                actualLines.add(line);
                actualKeys.add(entry.get("entryKey").getAsString());
            }
        }
        actualLines.sort(Integer::compareTo);
        actualKeys.sort(String::compareTo);
        assertEquals(DOMAIN_LINES, actualLines);
        assertEquals(DOMAIN_KEYS, actualKeys);
    }

    @Test
    void onlyJoinCompatibleExactRecipeMapIdBecomesTerminal() throws IOException {
        JsonObject resolution = loadJson("migration/resolutions/035-t128-rm-maps-utility.json");
        assertEquals(1, resolution.get("schemaVersion").getAsInt());
        assertEquals("t128-rm-maps-utility", resolution.get("batchId").getAsString());
        assertEquals("APPROVED_FOR_COVERAGE", resolution.get("reviewStatus").getAsString());
        assertEquals("T128-RCP-RM-MAPS-UTILITY", resolution.get("taskId").getAsString());

        List<JsonObject> entries = resolution.getAsJsonArray("entries").asList().stream()
            .map(element -> element.getAsJsonObject())
            .toList();
        assertEquals(1, entries.size());
        assertEquals(
            TERMINAL_KEYS,
            entries.stream().map(entry -> entry.get("sourceEntryKey").getAsString()).toList()
        );
        assertEquals(
            List.of("gt6modern:furnace"),
            entries.stream().map(entry -> entry.get("target").getAsString()).toList()
        );
        entries.forEach(entry -> {
            assertEquals("MODERN_REPLACEMENT", entry.get("resolution").getAsString());
            assertEquals(
                "T128-RCP-RM-MAPS-UTILITY/MAP_IDENTITY",
                entry.get("decision").getAsString()
            );
            assertTrue(entry.get("evidence").getAsString().contains("identity"));
            assertTrue(entry.getAsJsonArray("testEvidence").size() >= 1);
        });

        String maps = Files.readString(
            repoRoot().resolve("core/src/main/java/org/gt6modern/core/recipe/StarterRecipeMaps.java"),
            StandardCharsets.UTF_8
        );
        assertTrue(maps.contains(
            "RecipeMapId FURNACE = RecipeMapId.gt6Modern(\"furnace\")"
        ));
        assertFalse(maps.contains("RecipeMapId MICROWAVE ="));
        assertFalse(maps.contains("RecipeMapId COOKING ="));
        assertFalse(maps.contains("RecipeMapId TREES ="));
    }

    @Test
    void machineCatalogJoinRejectsUnderscoreDrift() throws IOException {
        JsonObject catalog = loadJson("migration/generated/machine-catalog.json");
        JsonArray machines = catalog.getAsJsonArray("machineDefinitions");
        assertEquals(
            List.of("gt6modern:recipe_map/furnace"),
            catalogMapIds(machines, "Furnace")
        );
        assertEquals(
            List.of("gt6modern:recipe_map/pressurewasher"),
            catalogMapIds(machines, "PressureWasher")
        );
        assertEquals(
            List.of("gt6modern:recipe_map/bumblequeens"),
            catalogMapIds(machines, "BumbleQueens")
        );

        String binding = Files.readString(
            repoRoot().resolve("core/src/main/java/org/gt6modern/core/recipe/RecipeEnergyBinding.java"),
            StandardCharsets.UTF_8
        );
        assertTrue(binding.contains("CATALOG_RECIPE_MAP_PREFIX = \"recipe_map/\""));

        assertEquals(
            "gt6modern:recipe_map/furnace",
            bridgedCatalogMapId("furnace")
        );
        assertFalse(catalogMapIds(machines, "PressureWasher").contains(
            bridgedCatalogMapId("pressure_washer")
        ));
        assertFalse(catalogMapIds(machines, "BumbleQueens").contains(
            bridgedCatalogMapId("bumble_queens")
        ));

        JsonObject resolution = loadJson("migration/resolutions/035-t128-rm-maps-utility.json");
        List<String> terminal = resolution.getAsJsonArray("entries").asList().stream()
            .map(element -> element.getAsJsonObject().get("sourceEntryKey").getAsString())
            .toList();
        assertFalse(terminal.contains("recipes/gt.recipe.pressurewasher-13965a8da8290741"));
        assertFalse(terminal.contains("recipes/gt.recipe.bumblequeen-34c7648424d93e52"));
    }

    @Test
    void furnaceResolutionCannotBeReadAsRuntimeParity() throws IOException {
        JsonObject resolution = loadJson("migration/resolutions/035-t128-rm-maps-utility.json");
        JsonObject furnace = resolution.getAsJsonArray("entries").asList().stream()
            .map(element -> element.getAsJsonObject())
            .filter(entry -> entry.get("sourceEntryKey").getAsString()
                .equals("recipes/mc.recipe.furnace-beba8a09466e167e"))
            .findFirst()
            .orElseThrow();
        String evidence = furnace.get("evidence").getAsString();
        assertTrue(evidence.contains("identity only"));
        assertTrue(evidence.contains("does not establish the vanilla smelting-table mirror"));
        assertTrue(evidence.contains("D083 input-side component-matching blocker remains in force"));
    }

    private static List<String> strings(JsonArray array) {
        return array.asList().stream().map(element -> element.getAsString()).toList();
    }

    private static List<String> catalogMapIds(JsonArray machines, String recipeMap) {
        return machines.asList().stream()
            .map(element -> element.getAsJsonObject())
            .filter(machine -> machine.get("recipeMap").getAsString().equals(recipeMap))
            .map(machine -> machine.get("recipeMapId").getAsString())
            .distinct()
            .sorted()
            .toList();
    }

    private static String bridgedCatalogMapId(String recipeMapPath) {
        return "gt6modern:recipe_map/" + recipeMapPath;
    }

    private static JsonObject loadJson(String relativePath) throws IOException {
        return JsonParser.parseString(Files.readString(
            repoRoot().resolve(relativePath),
            StandardCharsets.UTF_8
        )).getAsJsonObject();
    }

    private static Path repoRoot() {
        return Path.of(System.getProperty("gt6modern.repoRoot"));
    }
}
