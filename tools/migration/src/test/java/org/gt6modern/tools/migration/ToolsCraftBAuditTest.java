// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import org.junit.jupiter.api.BeforeAll;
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
import org.junit.jupiter.api.Test;

/** Locks the blocker-only T128 audit for Loader_Tools.java lines 341-350. */
class ToolsCraftBAuditTest {

    @BeforeAll
    static void requireLegacyReferenceSources() {
        LegacyReferenceAvailability.assumePresent();
    }
    private static final String SOURCE =
        "src/main/java/gregtech/loaders/a/Loader_Tools.java";
    private static final String CATALOG_SOURCE = "legacy-reference/" + SOURCE;
    private static final String RESERVED_BATCH_ID = "030-t128-tools-craft-b";
    private static final Set<String> BLOCKERS = Set.of(
        "component-aware-dynamic-crafting",
        "handle-material-compatibility",
        "materialized-tool-output-state"
    );
    private static final Map<Integer, ExpectedTool> EXPECTED = expectedTools();

    @Test
    void auditCoversExactlyTheTenOwnedKeysWithoutResolvingThem() throws IOException {
        JsonObject audit = load("migration/generated/t128-tools-craft-b-audit.json");
        assertEquals(1, audit.get("schemaVersion").getAsInt());
        assertEquals(RESERVED_BATCH_ID, audit.get("reservedResolutionBatch").getAsString());
        assertEquals("BLOCKER_AUDIT_ONLY", audit.get("auditStatus").getAsString());
        assertFalse(audit.get("resolutionEmitted").getAsBoolean());
        assertEquals(0, audit.get("readyRecipeCount").getAsInt());
        assertEquals("", audit.get("runtimeBatch").getAsString());

        JsonObject inventory = load("migration/generated/legacy-inventory.json");
        Set<String> expectedKeys = new HashSet<>();
        for (JsonElement element : inventory.getAsJsonObject("categories")
                .getAsJsonArray("recipes")) {
            JsonObject entry = element.getAsJsonObject();
            int line = entry.getAsJsonObject("source").get("line").getAsInt();
            if (SOURCE.equals(entry.getAsJsonObject("source").get("path").getAsString())
                    && EXPECTED.containsKey(line)) {
                expectedKeys.add(entry.get("entryKey").getAsString());
            }
        }
        assertEquals(10, expectedKeys.size());

        Set<String> actualKeys = new HashSet<>();
        Set<Integer> actualLines = new HashSet<>();
        Map<String, Integer> blockerCounts = new HashMap<>();
        for (JsonElement element : audit.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get("sourceEntryKey").getAsString();
            int line = entry.get("sourceLine").getAsInt();
            ExpectedTool expected = EXPECTED.get(line);
            assertNotNull(expected, "out-of-scope line " + line);
            assertTrue(actualKeys.add(key), "duplicate audit key " + key);
            assertTrue(actualLines.add(line), "duplicate audit line " + line);
            assertEquals(expected.toolSymbol(), entry.get("toolSymbol").getAsString());
            assertEquals(expected.toolHeadLegacyId(), entry.get("toolHeadLegacyId").getAsString());
            assertEquals(expected.toolHeadModernPath(), entry.get("toolHeadModernPath").getAsString());
            assertEquals(expected.suggestedHeadMaterial(), entry.get("suggestedHeadMaterial").getAsString());
            assertEquals(expected.modernToolId(), entry.get("modernToolId").getAsString());
            assertEquals("BLOCKED", entry.get("readiness").getAsString());
            assertEquals("UNREVIEWED", entry.get("ledgerResolution").getAsString());

            Set<String> entryBlockers = new HashSet<>();
            for (JsonElement blocker : entry.getAsJsonArray("blockers")) {
                String value = blocker.getAsString();
                entryBlockers.add(value);
                blockerCounts.merge(value, 1, Integer::sum);
            }
            assertEquals(BLOCKERS, entryBlockers, key);
        }
        assertEquals(expectedKeys, actualKeys);
        assertEquals(EXPECTED.keySet(), actualLines);
        assertEquals(Map.of(
            "component-aware-dynamic-crafting", 10,
            "handle-material-compatibility", 10,
            "materialized-tool-output-state", 10
        ), blockerCounts);
        assertSummaryEquals(blockerCounts, audit.getAsJsonObject("blockerSummary"));
        assertFalse(Files.exists(root().resolve(
            "migration/resolutions/030-t128-tools-craft-b.json"
        )));
    }

    @Test
    void recipeCatalogPreservesEachAdvancedCraftingToolRegistration() throws IOException {
        JsonObject catalog = load("migration/generated/recipe-catalog.json");
        Map<Integer, JsonObject> calls = new LinkedHashMap<>();
        for (JsonElement element : catalog.getAsJsonArray("recipeCalls")) {
            JsonObject call = element.getAsJsonObject();
            int line = call.getAsJsonObject("source").get("line").getAsInt();
            if (CATALOG_SOURCE.equals(call.getAsJsonObject("source").get("path").getAsString())
                    && EXPECTED.containsKey(line)) {
                assertEquals(null, calls.put(line, call), "duplicate recipe call at line " + line);
            }
        }
        assertEquals(EXPECTED.keySet(), calls.keySet());

        calls.forEach((line, call) -> {
            ExpectedTool expected = EXPECTED.get(line);
            assertEquals("GameRegistry", call.get("receiver").getAsString());
            assertEquals("addRecipe", call.get("method").getAsString());
            assertEquals("unknown", call.get("signatureFamily").getAsString());
            assertEquals("unresolved", call.get("status").getAsString());
            assertEquals("non-rm-receiver", call.get("unresolvedReason").getAsString());
            assertEquals(1, call.getAsJsonArray("args").size());
            JsonObject argument = call.getAsJsonArray("args").get(0).getAsJsonObject();
            assertTrue(argument.get("dynamic").getAsBoolean());
            String text = argument.get("text").getAsString();
            assertTrue(text.contains("new AdvancedCraftingTool(" + expected.toolSymbol()), text);
            assertTrue(text.contains(expected.toolHeadLegacyId()), text);
            if (!expected.suggestedHeadMaterial().equals("MT.Steel")) {
                assertTrue(text.contains(expected.suggestedHeadMaterial()), text);
            }
        });
    }

    @Test
    void modernIdentitiesRetainHistoricalAuditExceptThreeExactB02IronWoodTools() throws IOException {
        String legacy = Files.readString(root().resolve(
            "legacy-reference/src/main/java/gregapi/recipes/AdvancedCraftingTool.java"
        ), StandardCharsets.UTF_8);
        assertTrue(legacy.contains("aToolHead.addListener(this)"));
        assertTrue(legacy.contains("rHead.mHandleMaterial == rRod"));
        assertTrue(legacy.contains("rRod.mReRegistrations.contains(rHead.mHandleMaterial)"));
        assertTrue(legacy.contains("mTool.getToolWithStats(mToolID, rHead, rRod)"));

        JsonObject content = load("migration/generated/form-item-block-catalog.json");
        Map<String, JsonObject> forms = index(content.getAsJsonArray("forms"), "legacyId");
        Map<String, JsonObject> standalone = index(content.getAsJsonArray("standaloneItems"), "registryId");
        assertTrue(forms.get("stick").get("active").getAsBoolean());

        for (ExpectedTool expected : EXPECTED.values()) {
            JsonObject form = forms.get(expected.toolHeadLegacyId());
            assertNotNull(form, expected.toolHeadLegacyId());
            assertTrue(form.get("active").getAsBoolean());
            assertEquals(expected.toolHeadModernPath(), form.get("modernPath").getAsString());
            Set<String> tags = strings(form.getAsJsonArray("tags"));
            assertTrue(tags.contains("TOOL_HEAD"), expected.toolHeadLegacyId());
            assertTrue(tags.contains("NEEDS_HANDLE"), expected.toolHeadLegacyId());

            JsonObject tool = standalone.get(expected.modernToolId());
            assertNotNull(tool, expected.modernToolId());
            assertEquals("TOOL", tool.get("family").getAsString());
            assertEquals("DEFERRED_RECIPE", tool.get("obtainability").getAsString());
            assertEquals("VANILLA_DURABILITY", tool.get("stateOwnership").getAsString());
        }

        Set<String> availablePaths = new HashSet<>();
        for (JsonElement element : content.getAsJsonArray("materialFormVariants")) {
            for (JsonElement path : element.getAsJsonObject().getAsJsonArray("formPaths")) {
                availablePaths.add(path.getAsString());
            }
        }
        assertTrue(availablePaths.contains("stick"));
        EXPECTED.values().forEach(expected ->
            assertTrue(availablePaths.contains(expected.toolHeadModernPath()),
                expected.toolHeadModernPath())
        );

        List<String> recipeDocuments = recipeDocuments();
        for (ExpectedTool expected : EXPECTED.values()) {
            List<JsonElement> matchingRecipes = recipeDocuments.stream()
                .filter(document -> document.contains(expected.modernToolId()))
                .map(JsonParser::parseString).toList();
            if (Set.of("gt6modern:standalone_tool_file", "gt6modern:standalone_tool_screwdriver",
                    "gt6modern:standalone_tool_saw").contains(expected.modernToolId())) {
                // Exactly three Iron/Wood specializations, not the material-dynamic
                // T128 families. Keep all ten historical keys UNREVIEWED.
                JsonObject implemented = JsonParser.parseString("""
                    {
                      "type": "gt6modern:source_shapeless",
                      "ingredients": [
                        {
                          "ingredient": {
                            "type": "neoforge:components",
                            "components": {
                              "gt6modern:material_id": "gt6modern:iron"
                            },
                            "items": "gt6modern:form_tool_head_file"
                          }
                        },
                        {
                          "ingredient": {
                            "item": "minecraft:stick"
                          }
                        }
                      ],
                      "result": {
                        "components": {
                          "gt6modern:tool_state": {
                            "damage": 0,
                            "energy_capacity": 0,
                            "maximum_durability": 25600,
                            "mode": "file",
                            "primary_material": "gt6modern:iron",
                            "secondary_material": "gt6modern:wood",
                            "stored_energy": 0,
                            "version": 1,
                            "voltage": 0
                          }
                        },
                        "count": 1,
                        "id": "gt6modern:standalone_tool_file"
                      },
                      "source": {
                        "legacyLines": "347",
                        "legacyPath": "src/main/java/gregtech/loaders/a/Loader_Tools.java",
                        "legacySymbol": "FILE",
                        "sourceEntryKey": "source/src/main/java/gregtech/loaders/a/Loader_Tools.java#L347#FILE@3703e40308c8c030763fd6297dea8b210d2a77b1"
                      }
                    }
                    """).getAsJsonObject();
                if (!expected.modernToolId().equals("gt6modern:standalone_tool_file")) {
                    // Independently specified pinned L349/L350 contracts, never derived
                    // from generated runtime JSON. The L347 file literal above is retained.
                    boolean screwdriver = expected.modernToolId().equals("gt6modern:standalone_tool_screwdriver");
                    String mode = screwdriver ? "screwdriver" : "saw";
                    String line = screwdriver ? "349" : "350";
                    String symbol = screwdriver ? "SCREWDRIVER" : "SAW";
                    implemented.getAsJsonArray("ingredients").get(0).getAsJsonObject()
                        .getAsJsonObject("ingredient").addProperty("items", "gt6modern:form_tool_head_" + mode);
                    var result = implemented.getAsJsonObject("result");
                    result.addProperty("id", "gt6modern:standalone_tool_" + mode);
                    result.getAsJsonObject("components").getAsJsonObject("gt6modern:tool_state")
                        .addProperty("mode", mode);
                    var source = implemented.getAsJsonObject("source");
                    source.addProperty("legacyLines", line);
                    source.addProperty("legacySymbol", symbol);
                    source.addProperty("sourceEntryKey", "source/src/main/java/gregtech/loaders/a/Loader_Tools.java#L"
                        + line + "#" + symbol + "@3703e40308c8c030763fd6297dea8b210d2a77b1");
                }
                assertEquals(List.of(implemented), matchingRecipes,
                    "only the exact pinned B02 Iron/Wood specialization is implemented: " + expected.modernToolId());
            } else {
                assertTrue(matchingRecipes.isEmpty(),
                    "unexpected runtime recipe for " + expected.modernToolId());
            }
        }
    }

    @Test
    void semanticCoverageLeavesAllTenKeysUnreviewed() throws IOException {
        JsonObject audit = load("migration/generated/t128-tools-craft-b-audit.json");
        Set<String> ownedKeys = new HashSet<>();
        for (JsonElement element : audit.getAsJsonArray("entries")) {
            ownedKeys.add(element.getAsJsonObject().get("sourceEntryKey").getAsString());
        }

        JsonObject coverage = load("migration/generated/semantic-coverage-ledger.json");
        Set<String> seen = new HashSet<>();
        for (JsonElement element : coverage.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get("sourceEntryKey").getAsString();
            if (!ownedKeys.contains(key)) continue;
            assertTrue(seen.add(key), "duplicate coverage key " + key);
            assertEquals(SOURCE, entry.get("sourcePath").getAsString());
            assertEquals("recipes", entry.get("category").getAsString());
            assertEquals("UNREVIEWED", entry.get("resolution").getAsString());
            assertFalse(entry.has("reviewSource"));
        }
        assertEquals(ownedKeys, seen);
    }

    private static Map<Integer, ExpectedTool> expectedTools() {
        Map<Integer, ExpectedTool> expected = new LinkedHashMap<>();
        expected.put(341, new ExpectedTool(
            "SPADE", "toolHeadSpade", "tool_head_spade", "MT.Steel",
            "gt6modern:standalone_tool_spade"
        ));
        expected.put(342, new ExpectedTool(
            "AXE", "toolHeadAxe", "tool_head_axe", "MT.Bronze",
            "gt6modern:standalone_tool_axe"
        ));
        expected.put(343, new ExpectedTool(
            "DOUBLE_AXE", "toolHeadAxeDouble", "tool_head_axe_double", "MT.Steel",
            "gt6modern:standalone_tool_double_axe"
        ));
        expected.put(344, new ExpectedTool(
            "HOE", "toolHeadHoe", "tool_head_hoe", "MT.WOODS.Birch",
            "gt6modern:standalone_tool_hoe"
        ));
        expected.put(345, new ExpectedTool(
            "SENSE", "toolHeadSense", "tool_head_sense", "MT.Steel",
            "gt6modern:standalone_tool_sense"
        ));
        expected.put(346, new ExpectedTool(
            "PLOW", "toolHeadPlow", "tool_head_plow", "MT.WOODS.Spruce",
            "gt6modern:standalone_tool_plow"
        ));
        expected.put(347, new ExpectedTool(
            "FILE", "toolHeadFile", "tool_head_file", "MT.Pb",
            "gt6modern:standalone_tool_file"
        ));
        expected.put(348, new ExpectedTool(
            "CHISEL", "toolHeadChisel", "tool_head_chisel", "MT.Pb",
            "gt6modern:standalone_tool_chisel"
        ));
        expected.put(349, new ExpectedTool(
            "SCREWDRIVER", "toolHeadScrewdriver", "tool_head_screwdriver", "MT.Steel",
            "gt6modern:standalone_tool_screwdriver"
        ));
        expected.put(350, new ExpectedTool(
            "SAW", "toolHeadSaw", "tool_head_saw", "MT.Steel",
            "gt6modern:standalone_tool_saw"
        ));
        return Map.copyOf(expected);
    }

    private static Map<String, JsonObject> index(JsonArray entries, String keyName) {
        Map<String, JsonObject> result = new HashMap<>();
        for (JsonElement element : entries) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get(keyName).getAsString();
            assertEquals(null, result.put(key, entry), "duplicate " + keyName + " " + key);
        }
        return result;
    }

    private static Set<String> strings(JsonArray values) {
        Set<String> result = new HashSet<>();
        values.forEach(value -> result.add(value.getAsString()));
        return result;
    }

    private static List<String> recipeDocuments() throws IOException {
        Path data = root().resolve("neoforge/src/generated/resources/data");
        List<String> documents = new ArrayList<>();
        try (var files = Files.walk(data)) {
            for (Path file : files.filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".json")).toList()) {
                String normalized = data.relativize(file).toString().replace('\\', '/');
                if (normalized.contains("/recipe/")
                        || normalized.contains("/recipes/")
                        || normalized.contains("_recipes/")) {
                    documents.add(Files.readString(file, StandardCharsets.UTF_8));
                }
            }
        }
        return documents;
    }

    private static void assertSummaryEquals(Map<String, Integer> actual, JsonObject summary) {
        assertEquals(actual.size(), summary.size());
        summary.entrySet().forEach(entry ->
            assertEquals(entry.getValue().getAsInt(), actual.get(entry.getKey()), entry.getKey())
        );
    }

    private static JsonObject load(String relativePath) throws IOException {
        return JsonParser.parseString(Files.readString(
            root().resolve(relativePath), StandardCharsets.UTF_8
        )).getAsJsonObject();
    }

    private static Path root() {
        return Path.of(System.getProperty("gt6modern.repoRoot"));
    }

    private record ExpectedTool(
        String toolSymbol,
        String toolHeadLegacyId,
        String toolHeadModernPath,
        String suggestedHeadMaterial,
        String modernToolId
    ) {
    }
}
