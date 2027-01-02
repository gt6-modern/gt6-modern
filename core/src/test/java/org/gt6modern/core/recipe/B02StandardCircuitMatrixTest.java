// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.rule.B02AdvancedManufacturingRecipes;
import org.gt6modern.core.recipe.rule.B02BasicCircuitRecipes;
import org.junit.jupiter.api.Test;

class B02StandardCircuitMatrixTest {
    private static final int[][] BOARD_TIER = {{1,2,2,2,2,2},{1,2,3,4,4,4},{1,2,3,4,5,6}};
    private static final int[][] SOLDER_TIER = {{1,1,1},{1,2,2},{1,2,3},{2,3,4},{3,4,5},{4,5,6}};
    private static final String[] FLUID = {"molten_lead", "molten_tin", "molten_soldering_alloy"};

    @Test void everyExactStandardSourceHasItsPinnedInputsOutputTimingAndNoWrongOrShortDebit() {
        var recipes = new ArrayList<>(B02AdvancedManufacturingRecipes.all());
        recipes.addAll(B02BasicCircuitRecipes.all());
        var index = new UniversalRecipeIndex(recipes);
        verify(index, recipes, 574, 30000, 30003, 1, 30004, null);
        for (int material = 0; material < BOARD_TIER.length; material++) {
            for (int grade = 0; grade < BOARD_TIER[material].length; grade++) {
                verify(index, recipes, 674 + material * 6 + grade, 30002 + material * 2, 30101 + grade,
                    4, 30200 + BOARD_TIER[material][grade], null);
            }
        }
        for (int board = 0; board < SOLDER_TIER.length; board++) {
            for (int fluid = 0; fluid < FLUID.length; fluid++) {
                verify(index, recipes, 720 + 3 * board + fluid, 30201 + board, 0, 0,
                    30300 + SOLDER_TIER[board][fluid], FLUID[fluid]);
            }
        }
    }

    private static void verify(UniversalRecipeIndex index, List<UniversalProcessingRecipe> recipes, int line,
            int first, int second, int secondCount, int output, String fluid) {
        var exact = recipes.stream().filter(r -> List.of(r.id().value().path().split("/")).stream()
            .anyMatch(s -> s.equals("source_" + line) || s.equals("source_%04d".formatted(line)))).toList();
        assertEquals(1, exact.size(), "exact source L" + line);
        var recipe = exact.getFirst();
        var expected = B02AdvancedManufacturingRecipesTest.item("gt6modern:standalone_multi_item_technological_" + output, 1);
        assertEquals(expected.itemId(), recipe.itemOutputs().getFirst().itemId(), "output L" + line);
        assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
        assertEquals(64, recipe.durationTicks());
        var firstStack = B02AdvancedManufacturingRecipesTest.item("gt6modern:standalone_multi_item_technological_" + first, 1);
        var inputs = new ArrayList<RecipeItemStack>(List.of(firstStack));
        if (secondCount > 0) inputs.add(B02AdvancedManufacturingRecipesTest.item("gt6modern:standalone_multi_item_technological_" + second, secondCount));
        var map = fluid == null ? StarterRecipeMaps.PRESS : StarterRecipeMaps.BATH;
        var fluids = fluid == null ? List.<FluidVolume>of() : List.of(new FluidVolume(FluidId.gt6Modern(fluid), 72));
        int rate = fluid == null ? 16 : 0;
        assertEquals(new EnergyRequirement(fluid == null ? StarterEnergyTypes.KINETIC_PUSH : StarterEnergyTypes.ELECTRICITY, rate), recipe.energy());
        assertEquals(fluids, recipe.fluidInputs());
        assertEquals(recipe.id(), index.findMachineDriven(map, 0, inputs, fluids, rate).orElseThrow().recipe().id());
        if (fluid != null) assertTrue(UniversalRecipeMatcher.match(recipe, inputs, List.of(new FluidVolume(FluidId.gt6Modern(fluid), 71))).isEmpty());
        else if (secondCount == 1) assertTrue(UniversalRecipeMatcher.match(recipe, List.of(firstStack), fluids).isEmpty());
        else {
            inputs.set(1, B02AdvancedManufacturingRecipesTest.item("gt6modern:standalone_multi_item_technological_" + second, secondCount - 1));
            assertTrue(UniversalRecipeMatcher.match(recipe, inputs, fluids).isEmpty());
        }
    }
}
