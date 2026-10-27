// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Independent pinned-source and committed-data checks for the iron-only tool input branch. */
class B02HandToolSupplySourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test void headsAndDirectCutterRetainLiteralPatternsAndSourceEligibility() throws Exception {
        var tools = source("gregtech/loaders/a/Loader_Tools.java");
        contains(tools.get(305), "toolHeadScrewdriver", "SCREWDRIVER", "{{\"hS\" , \"Sf\"", "typemin(2)");
        contains(tools.get(306), "toolHeadSaw", "SAW", "{{\"PP\" , \"fh\"", "typemin(2)");
        contains(tools.get(323), "WIRECUTTER", ",F,F,0,0,", "{{\"PfP\", \"hPd\", \"STS\"}",
            "BOUNCY.NOT", "STRETCHY.NOT", "typemin(2)");
        var text = String.join("\n", tools);
        contains(text, "CR.DEF_NCC | (mDismantleable?CR.DISMANTLE:0)",
            "'S', stick.dat(aEvent.mMaterial)", "'T', screw.dat(aEvent.mMaterial)",
            "mUseNormalHandle?aEvent.mMaterial.mHandleMaterial:aEvent.mMaterial");
        assertPattern("iron_screwdriver_head", List.of("hS", "Sf"), 306);
        assertPattern("iron_saw_head", List.of("PP", "fh"), 307);
        assertPattern("iron_wirecutter", List.of("PfP", "hPd", "STS"), 324);
        var iron = MaterialId.gt6Modern("iron");
        var profile = RuleMaterialProfiles.require(iron);
        for (var prohibited : List.of("ANTIMATTER", "COATED", "BOUNCY", "STRETCHY"))
            assertFalse(profile.hasProperty(prohibited));
        var catalog = CompleteContentCatalog.loadDefault();
        for (var form : List.of("plate", "stick", "bolt", "screw", "tool_head_saw", "tool_head_screwdriver"))
            assertTrue(catalog.supports(iron, form), form);
        assertFalse(catalog.supports(iron, "plate_gem"), "generic source gem alternative is not an iron recipe");
        assertEquals("gt6modern:iron", recipe("iron_wirecutter").getAsJsonObject("result")
            .getAsJsonObject("components").getAsJsonObject("gt6modern:tool_state").get("secondary_material").getAsString());
    }

    @Test void boltAndScrewKeepSourceYieldAndPaidSawFileBindings() throws Exception {
        var source = source("gregtech/loaders/b/Loader_OreProcessing.java");
        contains(source.get(163), "OreProcessing_CraftFrom( 2", "stick2bolt", "{{\"s \" , \" S\"", "MT.Wood.NOT");
        contains(source.get(164), "OreProcessing_CraftFrom( 1", "bolt2screw", "{{\"fX\" , \"X \"", "bolt");
        contains(source.get(65), "RECIPE_BITS = CR.DEF_NCC | CR.ONLY_IF_HAS_RESULT");
        assertPattern("iron_bolt", List.of("s ", " S"), 164);
        assertPattern("iron_screw", List.of("fX", "X "), 165);
        assertEquals(2, recipe("iron_bolt").getAsJsonObject("result").get("count").getAsInt());
        assertEquals(1, recipe("iron_screw").getAsJsonObject("result").get("count").getAsInt());
        assertEquals("craftingToolSaw", recipe("iron_bolt").getAsJsonObject("key").getAsJsonObject("s").get("tool").getAsString());
        assertEquals("craftingToolFile", recipe("iron_screw").getAsJsonObject("key").getAsJsonObject("f").get("tool").getAsString());
    }

    @Test void assembledToolsRetainActualWoodHandleAndSourceCraftingWear() throws Exception {
        var tools = source("gregtech/loaders/a/Loader_Tools.java");
        contains(tools.get(348), "AdvancedCraftingTool(SCREWDRIVER", "toolHeadScrewdriver");
        contains(tools.get(349), "AdvancedCraftingTool(SAW", "toolHeadSaw");
        contains(String.join("\n", source("gregapi/recipes/AdvancedCraftingTool.java")),
            "tData.mPrefix == OP.stick", "tData.mPrefix == mToolHead", "rHead.mHandleMaterial == rRod",
            "mTool.getToolWithStats(mToolID, rHead, rRod)");
        for (var tool : List.of("screwdriver", "saw")) {
            var recipe = recipe("iron_" + tool);
            assertEquals("gt6modern:source_shapeless", recipe.get("type").getAsString());
            assertEquals(2, recipe.getAsJsonArray("ingredients").size());
            var state = recipe.getAsJsonObject("result").getAsJsonObject("components").getAsJsonObject("gt6modern:tool_state");
            assertEquals("gt6modern:iron", state.get("primary_material").getAsString());
            assertEquals("gt6modern:wood", state.get("secondary_material").getAsString());
            assertEquals(25600, state.get("maximum_durability").getAsLong());
        }
        for (var tool : List.of("machine/GT_Tool_Screwdriver", "machine/GT_Tool_WireCutter", "crafting/GT_Tool_File"))
            contains(String.join("\n", source("gregtech/items/tools/" + tool + ".java")),
                "getToolDamagePerContainerCraft() {\n\t\treturn 400;");
        contains(String.join("\n", source("gregtech/items/tools/early/GT_Tool_Saw.java")),
            "getToolDamagePerContainerCraft() {\n\t\treturn 100;");
    }

    private static void assertPattern(String name, List<String> pattern, int line) throws Exception {
        var recipe = recipe(name);
        assertEquals(pattern, recipe.getAsJsonArray("pattern").asList().stream().map(e -> e.getAsString()).toList());
        assertFalse(recipe.get("mirrored").getAsBoolean());
        assertEquals(Integer.toString(line), recipe.getAsJsonObject("source").get("legacyLines").getAsString());
        assertTrue(recipe.getAsJsonObject("source").get("sourceEntryKey").getAsString()
            .endsWith("@3703e40308c8c030763fd6297dea8b210d2a77b1"));
    }
    private static JsonObject recipe(String name) throws Exception {
        return JsonParser.parseString(Files.readString(root().resolve(
            "neoforge/src/generated/resources/data/gt6modern/recipe/b02/" + name + ".json"))).getAsJsonObject();
    }
    private static Path root() { return Path.of(System.getProperty("gt6modern.repoRoot")); }
    private static List<String> source(String path) throws Exception {
        return Files.readAllLines(root().resolve("legacy-reference/src/main/java/" + path));
    }
    private static void contains(String value, String... tokens) {
        for (var token : tokens) assertTrue(value.contains(token), token);
    }
}
