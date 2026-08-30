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
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Locks the T128 audit-only boundary for Loader_Tools.java lines 332-340. */
class AdvancedCraftingToolRecipeAuditTest {
    private static final String SOURCE =
        "src/main/java/gregtech/loaders/a/Loader_Tools.java";
    private static final String CATALOG_SOURCE = "legacy-reference/" + SOURCE;
    private static final String ADVANCED_TOOL_SOURCE =
        "legacy-reference/src/main/java/gregapi/recipes/AdvancedCraftingTool.java";
    private static final String MODERN_ITEM_REGISTRY_SOURCE =
        "neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Items.java";
    private static final String RESERVED_RESOLUTION =
        "migration/resolutions/032-t128-tools-craft-a.json";
    private static final String BASE_LEDGER_SHA256 =
        "481c3adf79128e28c84c2160a56399b3832b55a211a26a68ec8ea54a992d400e";
    private static final String BASE_SUMMARY_SHA256 =
        "6515745f19cd5528f6d73ed8a3da4d987242dde2181c37217ef2b80743585ed6";

    private static final Map<Integer, List<String>> EXPECTED_CALL_FRAGMENTS = Map.ofEntries(
        Map.entry(332, List.of("MAGNIFYING_GLASS", "lens", "typemin(1)", "MT.Glass")),
        Map.entry(333, List.of("HARDHAMMER", "toolHeadHammer", "new Nor(WOOD, BOUNCY, STRETCHY)")),
        Map.entry(334, List.of("SOFTHAMMER", "toolHeadHammer", "new Or (WOOD, BOUNCY, STRETCHY)", "MT.Rubber")),
        Map.entry(335, List.of("SWORD", "toolHeadSword")),
        Map.entry(336, List.of("BUILDERWAND", "toolHeadBuilderwand", "MT.YellowSapphire")),
        Map.entry(337, List.of("CONSTRUCTION_PICK", "toolHeadConstructionPickaxe")),
        Map.entry(338, List.of("GEM_PICK", "toolHeadPickaxeGem", "MT.Amber")),
        Map.entry(339, List.of("PICKAXE", "toolHeadPickaxe", "MT.Bronze")),
        Map.entry(340, List.of("SHOVEL", "toolHeadShovel", "MT.Bronze"))
    );

    private static final Map<String, String> EXPECTED_OUTPUTS = Map.ofEntries(
        Map.entry("ToolsGT.MAGNIFYING_GLASS", "gt6modern:standalone_tool_magnifying_glass"),
        Map.entry("ToolsGT.HARDHAMMER", "gt6modern:standalone_tool_hardhammer"),
        Map.entry("ToolsGT.SOFTHAMMER", "gt6modern:standalone_tool_softhammer"),
        Map.entry("ToolsGT.SWORD", "gt6modern:standalone_tool_sword"),
        Map.entry("ToolsGT.BUILDERWAND", "gt6modern:standalone_tool_builderwand"),
        Map.entry("ToolsGT.CONSTRUCTION_PICK", "gt6modern:standalone_tool_construction_pick"),
        Map.entry("ToolsGT.GEM_PICK", "gt6modern:standalone_tool_gem_pick"),
        Map.entry("ToolsGT.PICKAXE", "gt6modern:standalone_tool_pickaxe"),
        Map.entry("ToolsGT.SHOVEL", "gt6modern:standalone_tool_shovel")
    );

    private static final Map<String, String> EXPECTED_INPUT_FORMS = Map.ofEntries(
        Map.entry("lens", "lens"),
        Map.entry("toolHeadHammer", "tool_head_hammer"),
        Map.entry("toolHeadSword", "tool_head_sword"),
        Map.entry("toolHeadBuilderwand", "tool_head_builderwand"),
        Map.entry("toolHeadConstructionPickaxe", "tool_head_construction_pickaxe"),
        Map.entry("toolHeadPickaxeGem", "tool_head_pickaxe_gem"),
        Map.entry("toolHeadPickaxe", "tool_head_pickaxe"),
        Map.entry("toolHeadShovel", "tool_head_shovel"),
        Map.entry("stick", "stick")
    );

    @Test
    void inventoryCoversExactlyTheNineOwnedCalls() throws IOException {
        Map<Integer, JsonObject> calls = inventoryCalls();
        assertEquals(EXPECTED_CALL_FRAGMENTS.keySet(), calls.keySet());

        calls.forEach((line, entry) -> {
            assertEquals("recipes", entry.get("category").getAsString());
            assertEquals("recipe-registration-call", entry.get("kind").getAsString());
            assertEquals("HEURISTIC_REVIEW_REQUIRED", entry.get("confidence").getAsString());
            assertEquals("UNREVIEWED", entry.get("reviewState").getAsString());
            String evidence = entry.getAsJsonObject("source").get("evidence").getAsString();
            assertTrue(evidence.startsWith("GameRegistry.addRecipe(new AdvancedCraftingTool("), evidence);
            EXPECTED_CALL_FRAGMENTS.get(line).forEach(fragment ->
                assertTrue(evidence.contains(fragment), line + " missing " + fragment)
            );
        });
    }

    @Test
    void recipeCatalogKeepsAllNineAsDynamicNonRmCalls() throws IOException {
        JsonObject catalog = load("migration/generated/recipe-catalog.json");
        Map<Integer, JsonObject> calls = new LinkedHashMap<>();
        for (JsonElement element : catalog.getAsJsonArray("recipeCalls")) {
            JsonObject call = element.getAsJsonObject();
            JsonObject source = call.getAsJsonObject("source");
            int line = source.get("line").getAsInt();
            if (CATALOG_SOURCE.equals(source.get("path").getAsString())
                    && EXPECTED_CALL_FRAGMENTS.containsKey(line)) {
                assertTrue(calls.putIfAbsent(line, call) == null, "duplicate catalog line " + line);
            }
        }
        assertEquals(EXPECTED_CALL_FRAGMENTS.keySet(), calls.keySet());

        calls.forEach((line, call) -> {
            assertEquals("GameRegistry", call.get("receiver").getAsString());
            assertEquals("addRecipe", call.get("method").getAsString());
            assertEquals("unresolved", call.get("status").getAsString());
            assertEquals("non-rm-receiver", call.get("unresolvedReason").getAsString());
            assertFalse(call.has("mapSymbol"));
            assertFalse(call.has("family"));
            assertFalse(call.has("eut"));
            assertFalse(call.has("duration"));
            assertEquals(1, call.getAsJsonArray("args").size());
            JsonObject argument = call.getAsJsonArray("args").get(0).getAsJsonObject();
            assertEquals("expression", argument.get("kind").getAsString());
            assertTrue(argument.get("dynamic").getAsBoolean());
            EXPECTED_CALL_FRAGMENTS.get(line).forEach(fragment ->
                assertTrue(argument.get("text").getAsString().contains(fragment),
                    line + " missing " + fragment)
            );
        });
    }

    @Test
    void legacyRecipeContractRequiresDynamicHeadAndHandleMaterialState() throws IOException {
        Path root = repoRoot();
        String recipe = Files.readString(root.resolve(ADVANCED_TOOL_SOURCE), StandardCharsets.UTF_8);

        assertContains(recipe,
            "AdvancedCraftingTool(long aToolID, OreDictPrefix aToolHead, ICondition aCondition) "
                + "{this(ToolsGT.sMetaTool, aToolID, aToolHead, aCondition, MT.Steel);}");
        assertContains(recipe, "aToolHead.addListener(this);");
        assertContains(recipe, "mCondition.isTrue(aEvent.mMaterial)");
        assertContains(recipe, "aEvent.mMaterial.mHandleMaterial");
        assertContains(recipe, "for (OreDictMaterial tHandleMaterial : aEvent.mMaterial.mHandleMaterial.mToThis)");
        assertContains(recipe, "if (rRod != null) return F;");
        assertContains(recipe, "if (rHead != null) return F;");
        assertContains(recipe, "rHead.mHandleMaterial == rRod");
        assertContains(recipe, "rRod.mReRegistrations.contains(rHead.mHandleMaterial)");
        assertContains(recipe, "mTool.getToolWithStats(mToolID, rHead, rRod)");
        assertContains(recipe, "getRecipeSize() {return 2;}");
    }

    @Test
    void modernCatalogHasInputAndOutputIdentitiesButNotRecipeParity() throws IOException {
        JsonObject catalog = load("migration/generated/form-item-block-catalog.json");
        Map<String, JsonObject> outputs = new HashMap<>();
        for (JsonElement element : catalog.getAsJsonArray("standaloneItems")) {
            JsonObject item = element.getAsJsonObject();
            String identity = item.get("legacyIdentity").getAsString();
            if (EXPECTED_OUTPUTS.containsKey(identity)) {
                outputs.put(identity, item);
            }
        }
        assertEquals(EXPECTED_OUTPUTS.keySet(), outputs.keySet());
        outputs.forEach((identity, item) -> {
            assertEquals(EXPECTED_OUTPUTS.get(identity), item.get("registryId").getAsString());
            assertEquals("TOOL", item.get("family").getAsString());
            assertEquals("DEFERRED_RECIPE", item.get("obtainability").getAsString());
            assertEquals("VANILLA_DURABILITY", item.get("stateOwnership").getAsString());
        });

        Set<String> outputSourceKeys = new HashSet<>();
        outputs.values().forEach(item -> outputSourceKeys.add(item.get("sourceEntryKey").getAsString()));
        JsonObject itemResolutions = load("migration/resolutions/003-t127b-forms-items-blocks.json");
        Set<String> partialOutputKeys = new HashSet<>();
        for (JsonElement element : itemResolutions.getAsJsonArray("entries")) {
            JsonObject resolution = element.getAsJsonObject();
            String key = resolution.get("sourceEntryKey").getAsString();
            if (outputSourceKeys.contains(key)) {
                assertEquals("PARTIALLY_MIGRATED", resolution.get("resolution").getAsString());
                partialOutputKeys.add(key);
            }
        }
        assertEquals(outputSourceKeys, partialOutputKeys);

        Map<String, JsonObject> forms = new HashMap<>();
        for (JsonElement element : catalog.getAsJsonArray("forms")) {
            JsonObject form = element.getAsJsonObject();
            String legacyId = form.get("legacyId").getAsString();
            if (EXPECTED_INPUT_FORMS.containsKey(legacyId)) {
                forms.put(legacyId, form);
            }
        }
        assertEquals(EXPECTED_INPUT_FORMS.keySet(), forms.keySet());
        forms.forEach((legacyId, form) -> {
            assertTrue(form.get("active").getAsBoolean(), legacyId);
            assertEquals(EXPECTED_INPUT_FORMS.get(legacyId), form.get("modernPath").getAsString());
        });

        String itemRegistry = Files.readString(
            repoRoot().resolve(MODERN_ITEM_REGISTRY_SOURCE), StandardCharsets.UTF_8
        );
        assertContains(itemRegistry, "entry.stateOwnership().equals(\"VANILLA_DURABILITY\")");
        assertContains(itemRegistry, "properties.durability(256);");
        assertContains(itemRegistry, "return new Item(properties);");
    }

    @Test
    void coverageRemainsUnreviewedAndNoEmptyResolutionIsEmitted()
            throws IOException, NoSuchAlgorithmException {
        Set<String> ownedKeys = new HashSet<>();
        inventoryCalls().values().forEach(entry -> ownedKeys.add(entry.get("entryKey").getAsString()));

        JsonObject coverage = load("migration/generated/semantic-coverage-ledger.json");
        Set<String> seen = new HashSet<>();
        for (JsonElement element : coverage.getAsJsonArray("entries")) {
            JsonObject entry = element.getAsJsonObject();
            String key = entry.get("sourceEntryKey").getAsString();
            if (!ownedKeys.contains(key)) {
                continue;
            }
            assertTrue(seen.add(key), "duplicate coverage key " + key);
            assertEquals("recipes", entry.get("category").getAsString());
            assertEquals(SOURCE, entry.get("sourcePath").getAsString());
            assertEquals("UNREVIEWED", entry.get("resolution").getAsString());
            assertFalse(entry.has("reviewSource"));
        }
        assertEquals(ownedKeys, seen);
        assertFalse(Files.exists(repoRoot().resolve(RESERVED_RESOLUTION)));
        assertEquals(BASE_LEDGER_SHA256, sha256("migration/generated/semantic-coverage-ledger.json"));
        assertEquals(BASE_SUMMARY_SHA256, sha256("migration/generated/semantic-coverage-summary.json"));
    }

    private static Map<Integer, JsonObject> inventoryCalls() throws IOException {
        JsonObject inventory = load("migration/generated/legacy-inventory.json");
        Map<Integer, JsonObject> calls = new LinkedHashMap<>();
        for (JsonElement element : inventory.getAsJsonObject("categories").getAsJsonArray("recipes")) {
            JsonObject entry = element.getAsJsonObject();
            JsonObject source = entry.getAsJsonObject("source");
            int line = source.get("line").getAsInt();
            if (SOURCE.equals(source.get("path").getAsString())
                    && EXPECTED_CALL_FRAGMENTS.containsKey(line)) {
                assertTrue(calls.putIfAbsent(line, entry) == null, "duplicate inventory line " + line);
            }
        }
        return calls;
    }

    private static void assertContains(String actual, String expected) {
        assertTrue(actual.contains(expected), "missing legacy contract fragment: " + expected);
    }

    private static JsonObject load(String relativePath) throws IOException {
        return JsonParser.parseString(Files.readString(
            repoRoot().resolve(relativePath), StandardCharsets.UTF_8
        )).getAsJsonObject();
    }

    private static Path repoRoot() {
        return Path.of(System.getProperty("gt6modern.repoRoot"));
    }

    private static String sha256(String relativePath)
            throws IOException, NoSuchAlgorithmException {
        byte[] bytes = Files.readAllBytes(repoRoot().resolve(relativePath));
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
