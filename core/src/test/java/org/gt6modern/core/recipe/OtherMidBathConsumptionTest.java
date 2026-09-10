// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.recipe.rule.OtherMidBathRuleDefinitions;
import org.junit.jupiter.api.Test;

class OtherMidBathConsumptionTest {
    @Test void paperSlicerKeepsGridAsUnconsumedSelectorAndProducesNineTinyPlates() {
        var recipe = onlySourceLine(420);
        assertEquals(RecipeMapId.gt6Modern("slicer"), recipe.recipeMapId());
        assertEquals(16, recipe.durationTicks());
        assertEquals(16, recipe.energy().unitsPerTick());
        assertEquals(2, recipe.itemInputs().size());
        assertEquals(1, recipe.itemInputs().getFirst().itemCount());
        assertEquals(0, recipe.itemInputs().get(1).itemCount());
        assertEquals(9, recipe.itemOutputs().getFirst().itemCount());
    }

    @Test void paperBathKeepsSelectorsAndExactGlueProgression() {
        long[] selectors = {2, 3, 4, 5};
        long[] glue = {125, 250, 375, 500};
        long[] durations = {16, 32, 48, 64};
        int[] lines = {439, 440, 441, 442};
        for (int i = 0; i < lines.length; i++) {
            var recipe = onlySourceLine(lines[i]);
            assertEquals(RecipeMapId.gt6Modern("bath"), recipe.recipeMapId());
            assertEquals(durations[i], recipe.durationTicks());
            assertEquals(0, recipe.energy().unitsPerTick());
            assertEquals(selectors[i], recipe.selector(), "ST.tag value is the recipe selector");
            assertEquals(1, recipe.itemInputs().size(), "selector must not become a catalyst slot");
            assertEquals(glue[i], recipe.fluidInputs().getFirst().amountMb());
            assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
        }
    }

    @Test void registeredColoredFullBlocksAndAsphaltSlabUseRealStateStacksAndDyeAmounts() {
        assertEquals(52, atSourceLine(450).size());
        assertEquals(52, atSourceLine(451).size());
        assertEquals(52, atSourceLine(452).size());
        assertEquals(52, atSourceLine(453).size());
        assertEquals(52, atSourceLine(456).size());
        var blackAsphalt = atSourceLine(451).stream()
            .filter(recipe -> recipe.itemOutputs().getFirst().components().get(
                NamespacedId.parse("minecraft:block_state")).contains("\"color\":\"0\""))
            .toList();
        assertEquals(4, blackAsphalt.size());
        assertTrue(blackAsphalt.stream().allMatch(recipe -> recipe.fluidInputs().getFirst().amountMb() == 6));
        var redSlab = atSourceLine(456).stream()
            .filter(recipe -> recipe.itemOutputs().getFirst().components().get(
                NamespacedId.parse("minecraft:block_state")).contains("\"color\":\"1\""))
            .toList();
        assertEquals(4, redSlab.size());
        assertEquals(List.of(3L, 3L, 3L, 6L), redSlab.stream()
            .map(recipe -> recipe.fluidInputs().getFirst().amountMb()).sorted().toList());
    }

    @Test void remainingSlabFamiliesUseFiniteStateCarriers() {
        assertEquals(52, atSourceLine(455).size());
        assertEquals(52, atSourceLine(457).size());
        assertEquals(52, atSourceLine(458).size());
    }

    @Test void remainingPanelFamiliesUseFiniteStateCarriers() {
        assertEquals(832, atSourceLine(461).size());
        assertEquals(832, atSourceLine(462).size());
        assertEquals(832, atSourceLine(463).size());
        assertTrue(atSourceLine(461).stream().allMatch(recipe -> recipe.flags().equals(RecipeFlags.LEGACY_DEFAULTS)));
        assertTrue(atSourceLine(461).stream().allMatch(recipe -> {
            long amount = recipe.fluidInputs().getFirst().amountMb();
            return amount == 1 || amount == 2;
        }));
    }

    @Test void remainingGrassFamiliesUseFiniteStateCarriers() {
        int[] grassLines = {467, 468, 469, 470, 471, 472};
        int[] grassCounts = {3, 3, 4, 3, 3, 3};
        for (int i = 0; i < grassLines.length; i++) {
            var recipes = atSourceLine(grassLines[i]);
            assertEquals(grassCounts[i], recipes.size());
            int variant = i;
            assertTrue(recipes.stream().allMatch(recipe -> recipe.itemOutputs().getFirst().components()
                .get(NamespacedId.parse("minecraft:block_state"))
                .contains("\"variant\":\"" + variant + "\"")));
            assertTrue(recipes.stream().allMatch(recipe -> recipe.fluidInputs().getFirst().amountMb() == 6));
        }
    }

    private static UniversalProcessingRecipe onlySourceLine(int line) {
        List<UniversalProcessingRecipe> matches = atSourceLine(line);
        assertEquals(1, matches.size(), "expected one reachable recipe for source line " + line);
        return matches.getFirst();
    }

    private static List<UniversalProcessingRecipe> atSourceLine(int line) {
        String source = "source_%04d/".formatted(line);
        return OtherMidBathRuleDefinitions.all().stream()
            .filter(recipe -> recipe.id().value().path().contains(source))
            .toList();
    }
}
