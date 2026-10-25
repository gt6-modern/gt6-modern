// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.AnvilRuleDefinitions;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The complete source conditions behind the six bounded Iron/Flint/Wood acquisition paths. */
class B02HandFormingSourceParityTest {
    @BeforeAll static void requireSource() { LegacyReferenceAvailability.assumePresent(); }

    @Test void sourcePatternsCountsMirrorsAndEnclosingMaterialGates() throws Exception {
        var tools = lines("gregtech/loaders/a/Loader_Tools.java");
        contains(tools.get(255), "for (Object[] tHandle", "{ANY.Wood, OD.stickAnyWood}");
        contains(tools.get(257), "KNIFE", "MT.Flint", "(OreDictMaterial)tHandle[0]", "CR.DEF_MIR",
            "\"SX\"", "'S', tHandle[1]", "'X', OD.itemFlint");
        contains(tools.get(264), "new OreDictMaterial[] {MT.Obsidian}");
        var stoneLoop = String.join("\n", tools.subList(278, 286));
        assertTrue(stoneLoop.contains("ANY.Stone.mToThis"));
        assertFalse(stoneLoop.contains("KNIFE"), "Stone does not provide the Flint-knife path");
        contains(tools.get(303), "toolHeadFile", "FILE", "\" P \", \" Pk\"", "ANTIMATTER.NOT",
            "MT.Wood.NOT", "COATED.NOT", "typemin(2)", "qualmax(2)");
        contains(tools.get(309), "toolHeadWrench", "WRENCH", ",F,F,0,0,", "\"PhP\", \" P \", \" P \"",
            "ANTIMATTER.NOT", "MT.Wood.NOT", "typemin(2)", "qualmin(1)");
        contains(String.join("\n", tools.subList(401, 430)), "mUseNormalHandle = aUseNormalHandle",
            "aEvent.mNotAlreadyRegisteredName", "aEvent.mMaterial.mToolTypes > 0", "mCondition.isTrue(aEvent.mMaterial)");
        contains(tools.get(450), "getToolWithStats(mToolID, 1, aEvent.mMaterial",
            "mUseNormalHandle?aEvent.mMaterial.mHandleMaterial:aEvent.mMaterial");
        contains(String.join("\n", tools.subList(451, 560)), "CR.DEF_NCC", "'P', aEvent.mMaterial==MT.Wood?OD.plankWood:plate.dat(aEvent.mMaterial)");
        contains(tools.get(346), "AdvancedCraftingTool(FILE", "toolHeadFile", "MT.Pb");
        var advanced = text("gregapi/recipes/AdvancedCraftingTool.java");
        contains(advanced, "mToolHead = aToolHead", "rHead = tData.mMaterial.mMaterial", "rRod = tData.mMaterial.mMaterial",
            "mCondition.isTrue(rHead)", "rHead.mHandleMaterial == rRod", "rRod.mReRegistrations.contains(rHead.mHandleMaterial)", "mTool.getToolWithStats(mToolID, rHead, rRod)", "getRecipeSize() {return 2;}");

        var handlers = lines("gregtech/loaders/c/Loader_Recipes_Handlers.java");
        contains(handlers.get(417), "stick", "OreProcessing_CraftFrom( 1,", "\"X \", \" f\"", "ingot",
            "ANTIMATTER.NOT", "COATED.NOT");
        var craft = text("gregtech/loaders/b/Loader_OreProcessing.java");
        contains(craft, "RECIPE_BITS = CR.DEF_NCC | CR.ONLY_IF_HAS_RESULT", "mOutputAmount = aOutputAmount",
            "aEvent.mPrefix.mat(aEvent.mMaterial, mOutputAmount", "mSpecialPrefix1.dat(aEvent.mMaterial)",
            "aEvent.mNotAlreadyRegisteredName && mCondition.isTrue(aEvent.mMaterial)");
        var multi = lines("gregtech/loaders/b/Loader_MultiTileEntities.java").get(2184);
        contains(multi, "aMat = MT.Stone", "32025", "NBT_DURABILITY,            10000L",
            "\"RRR\", \"hR \", \"RRR\"", "'R', Blocks.stone");
        contains(text("gregapi/block/multitileentity/MultiTileEntityRegistry.java"),
            "CR.shaped(getItem(aClassContainer.mID), CR.DEF_REV_NCC, aRecipe)");
        var bits = text("gregapi/util/CR.java");
        contains(bits, "DEF = BUF|NO_REM", "DEF_MIR = DEF|MIR", "DEF_NCC = DEF|NO_COLLISION_CHECK",
            "DEF_REV = DEF|REV", "DEF_REV_NCC = DEF_REV|NO_COLLISION_CHECK");
    }

    @Test void materialStateToolWearAndOneShotStoneAnvilStaySourceBacked() throws Exception {
        var materials = lines("gregapi/data/MT.java");
        contains(materials.get(581).replace(" ", ""), ".qual(3,6.0,256,2)");
        contains(materials.get(1057).replace(" ", ""), ".qual(1,2.5,48,1)");
        assertEquals(256, RuleMaterialProfiles.toolDurability(MaterialId.gt6Modern("iron")));
        assertEquals(48, RuleMaterialProfiles.toolDurability(MaterialId.gt6Modern("flint")));
        var iron = RuleMaterialProfiles.require(MaterialId.gt6Modern("iron"));
        for (var forbidden : List.of("ANTIMATTER", "COATED", "WOOD", "FLAMMABLE")) assertFalse(iron.hasProperty(forbidden));
        assertTrue(iron.hasProperty("SMITHABLE"));
        assertEquals(iron.materialId(), iron.forging().materialId());
        assertTrue(iron.forging().amount().units() >= org.gt6modern.core.material.MaterialAmount.UNITS_PER_WHOLE);
        contains(text("gregapi/item/multiitem/MultiItemTool.java"), "aPrimaryMaterial.mToolDurability * 100L",
            "tToolStats.getMaxDurabilityMultiplier()");
        for (var pair : List.of(new String[]{"early/GT_Tool_Knife.java", "100"},
                new String[]{"crafting/GT_Tool_File.java", "400"}, new String[]{"machine/GT_Tool_Wrench.java", "800"},
                new String[]{"early/GT_Tool_HardHammer.java", "400"})) {
            var source = text("gregtech/items/tools/" + pair[0]);
            assertTrue(source.matches("(?s).*getToolDamagePerContainerCraft\\(\\)\\s*\\{\\s*return\\s+" + pair[1] + ";.*"));
        }
        for (var path : List.of("gregapi/item/multiitem/tools/ToolStats.java",
                "gregtech/items/tools/early/GT_Tool_Knife.java", "gregtech/items/tools/crafting/GT_Tool_File.java"))
            assertTrue(text(path).matches("(?s).*getMaxDurabilityMultiplier\\(\\)\\s*\\{\\s*return\\s+1.0F;.*"));
        contains(text("gregapi/item/multiitem/behaviors/Behavior_Tool.java"), "UT.Code.units(tDamage, 10000, mDamage, T)");
        var anvil = String.join("\n", lines("gregtech/tileentity/tools/MultiTileEntityAnvil.java").subList(94, 133));
        contains(anvil, "RM.Anvil", "RM.AnvilBendSmall", "RM.AnvilBendBig", "Long.MAX_VALUE",
            "Math.max(10000", "mDurability -= tDurability", "48+rng(16)", "setToAir()", "return tDurability");
        assertFalse(anvil.contains("aQuality <"));
        for (int sourceLine : new int[]{175, 193, 208, 214})
            assertTrue(AnvilRuleDefinitions.all().stream().anyMatch(rule -> rule.sourceLine() == sourceLine));
    }
    private static void contains(String source, String... tokens) {
        for (String token : tokens) assertTrue(source.contains(token), token);
    }
    private static List<String> lines(String path) throws Exception {
        return Files.readAllLines(Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("legacy-reference/src/main/java/" + path));
    }
    private static String text(String path) throws Exception { return String.join("\n", lines(path)); }
}
