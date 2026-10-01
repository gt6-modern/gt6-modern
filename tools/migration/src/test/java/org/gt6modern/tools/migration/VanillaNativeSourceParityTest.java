// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.tools.migration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.gt6modern.core.recipe.rule.VanillaNativeRecipeDefinitions;
import org.junit.jupiter.api.Test;

class VanillaNativeSourceParityTest {
    @Test
    void declarationsPointAtThePinnedNativeCallsTheyImplement() throws Exception {
        LegacyReferenceAvailability.assumePresent();
        assertCalls(VanillaNativeRecipeDefinitions.otherNativeTemplates(), "CR.shaped");
        assertCalls(VanillaNativeRecipeDefinitions.vanillaFurnaceRules(), "RM.add_smelting");
    }

    @Test
    void completeVanillaInventoryPointsAtItsExactCallCategory() throws Exception {
        LegacyReferenceAvailability.assumePresent();
        var lines = source(VanillaNativeRecipeDefinitions.VANILLA_SOURCE);
        for (var call : VanillaNativeRecipeDefinitions.vanillaSourceCalls()) {
            assertTrue(lines.get(call.sourceLine() - 1).contains(call.legacySymbol() + "("),
                () -> "wrong native call category at Vanilla:" + call.sourceLine());
        }
    }

    @Test
    void completeOtherInventoryPointsAtItsExactCallCategory() throws Exception {
        LegacyReferenceAvailability.assumePresent();
        var lines = source(VanillaNativeRecipeDefinitions.OTHER_SOURCE);
        for (var call : VanillaNativeRecipeDefinitions.otherSourceCalls()) {
            assertTrue(lines.get(call.sourceLine() - 1).contains(call.legacySymbol() + "("),
                () -> "wrong native call category at Other:" + call.sourceLine());
        }
    }

    @Test
    void typedRemovalAndFurnaceDefinitionsCoverTheirSourceOperationsExactly() {
        assertEquals(List.of(354,355,356,357,358,359,360,361,362,363,364,365,366,367,368,369,
            370,371,372,373,374,375,376,377,378,379,380,381,382,383,384,385,386,387,388,389,
            390,391,392,393,394),
            VanillaNativeRecipeDefinitions.otherRemovalRules().stream().map(VanillaNativeRecipeDefinitions.RemovalRule::sourceLine).toList());
        assertEquals(List.of(170,171,175,178,181),VanillaNativeRecipeDefinitions.otherFurnaceEdits().stream()
            .map(VanillaNativeRecipeDefinitions.FurnaceEditRule::sourceLine).toList());
        assertEquals(List.of(90,104,107,110,119,123,142,148,489,490,491,492,493,494,495,496,497,498,499,500),
            VanillaNativeRecipeDefinitions.vanillaGridRemovals().stream().map(VanillaNativeRecipeDefinitions.RemovalRule::sourceLine).toList());
        assertEquals(List.of(368,469,470,471,472,473),VanillaNativeRecipeDefinitions.vanillaOutputRemovals().stream()
            .map(VanillaNativeRecipeDefinitions.OutputRemovalRule::sourceLine).toList());
    }

    @Test
    void typedCraftingDefinitionsPointAtActualShapedOrShapelessCalls() throws Exception {
        LegacyReferenceAvailability.assumePresent();
        var lines=source(VanillaNativeRecipeDefinitions.VANILLA_SOURCE);
        for(var rule:VanillaNativeRecipeDefinitions.vanillaCraftingRules()) {
            String symbol=rule.shapeless()?"CR.shapeless":"CR.shaped";
            assertTrue(lines.get(rule.sourceLine()-1).contains(symbol+"("),
                ()->"typed crafting rule points at wrong symbol on Vanilla:"+rule.sourceLine());
        }
        var other=source(VanillaNativeRecipeDefinitions.OTHER_SOURCE);
        for(var rule:VanillaNativeRecipeDefinitions.otherCraftingRules()) {
            assertTrue(other.get(rule.sourceLine()-1).contains("CR.shaped("),
                ()->"typed crafting rule points at wrong symbol on Other:"+rule.sourceLine());
        }
    }

    @Test
    void allTwoHundredFortyOwnedCallsHaveTypedOperationCoverage() {
        long vanillaCrafting=VanillaNativeRecipeDefinitions.vanillaCraftingRules().stream()
            .map(VanillaNativeRecipeDefinitions.CraftingRule::sourceLine).distinct().count();
        long mossOwned=VanillaNativeRecipeDefinitions.vanillaMossCraftingRules().stream()
            .filter(x->x.sourceLine()==580).map(VanillaNativeRecipeDefinitions.CraftingRule::sourceLine).distinct().count();
        long vanillaTyped=vanillaCrafting+VanillaNativeRecipeDefinitions.defaultDisabledCraftingSourceLines().size()+mossOwned+VanillaNativeRecipeDefinitions.vanillaGridRemovals().size()
            +VanillaNativeRecipeDefinitions.vanillaOutputRemovals().size()
            +VanillaNativeRecipeDefinitions.vanillaFurnaceEdits().size();
        long otherTyped=VanillaNativeRecipeDefinitions.otherCraftingRules().stream()
            .map(VanillaNativeRecipeDefinitions.CraftingRule::sourceLine).distinct().count()
            +VanillaNativeRecipeDefinitions.otherRemovalRules().size()
            +VanillaNativeRecipeDefinitions.otherFurnaceEdits().size();
        assertEquals(180,vanillaTyped);
        assertEquals(60,otherTyped);
        assertEquals(240,vanillaTyped+otherTyped);
    }

    @Test
    void mossNativeBranchesPointAtMixedAndNativeOnlyHelpers() throws Exception {
        LegacyReferenceAvailability.assumePresent();
        var lines=source(VanillaNativeRecipeDefinitions.VANILLA_SOURCE);
        for(var rule:VanillaNativeRecipeDefinitions.vanillaMossCraftingRules()) {
            String symbol=rule.sourceLine()==580?"RM.growmoss":"RM.moss";
            assertTrue(lines.get(rule.sourceLine()-1).replaceAll("\\s+","").contains(symbol+"("));
        }
    }

    @Test
    void selectorRecipesHaveTheirOwnTwentySixEntryDenominator() throws Exception {
        LegacyReferenceAvailability.assumePresent();
        var lines=source(VanillaNativeRecipeDefinitions.SELECTOR_SOURCE);
        var rules=VanillaNativeRecipeDefinitions.selectorCraftingRules();
        assertEquals(26,rules.size());
        for(var rule:rules) {
            String symbol=rule.shapeless()?"CR.shapeless":"CR.shaped";
            assertTrue(lines.get(rule.sourceLine()-1).contains(symbol+"("),
                ()->"selector rule points at wrong source call:"+rule.sourceLine());
        }
    }

    @Test
    void dynamicDeclarationsRemainGuardedByTheirActualSourceLoops() throws Exception {
        LegacyReferenceAvailability.assumePresent();
        var other = source(VanillaNativeRecipeDefinitions.OTHER_SOURCE);
        assertTrue(other.get(402).trim().startsWith("for (OreDictMaterial tWax : ANY.Wax.mToThis)"));
        assertTrue(other.get(406).trim().startsWith("for (OreDictMaterial tRubber : ANY.Rubber.mToThis)"));
        assertTrue(other.get(415).contains("INVALID_MATERIAL"));
        assertTrue(other.get(415).contains("COATED"));
        assertTrue(other.get(415).contains("WOOD"));
        assertTrue(other.get(415).contains("mTargetRegistration == tMat"));
    }

    private static void assertCalls(List<VanillaNativeRecipeDefinitions.Rule> rules, String symbol)
            throws Exception {
        assertEquals(rules.size(), rules.stream().map(VanillaNativeRecipeDefinitions.Rule::sourceEntryKey)
            .distinct().count());
        for (var rule : rules) {
            var lines = source(rule.legacySource());
            assertTrue(lines.size() >= rule.sourceLine());
            assertTrue(lines.get(rule.sourceLine() - 1).trim().startsWith(symbol + "("),
                () -> rule.legacySource() + ":" + rule.sourceLine() + " no longer starts with " + symbol);
            assertTrue(rule.sourceEntryKey().endsWith("@" + VanillaNativeRecipeDefinitions.LEGACY_COMMIT));
        }
    }

    private static List<String> source(String relative) throws Exception {
        return Files.readAllLines(Path.of(System.getProperty("gt6modern.repoRoot"))
            .resolve("legacy-reference").resolve(relative));
    }
}
