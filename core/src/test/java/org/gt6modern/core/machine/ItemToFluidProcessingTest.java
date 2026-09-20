// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIndex;
import org.gt6modern.core.recipe.RecipeItemInput;
import org.gt6modern.core.recipe.StarterProcessingRecipes;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.junit.jupiter.api.Test;

/** F08 shape regression: pinned Loader_Recipes_Potions.java L36 has no item output. */
class ItemToFluidProcessingTest {
    private static final MaterialFormStack INPUT = StarterProcessingRecipes.COPPER_ORE.input();

    @Test
    void itemToFluidPlanSurvivesBlockedOutputAndRestoreWithoutDuplicating() {
        // The material fixture isolates the shape from F05's real nether-wart/potion binding.
        ProcessingRecipe recipe = recipe(List.of(new FluidVolume(StarterFluids.STEAM, 750)));
        RecipeIndex index = new RecipeIndex(List.of(recipe));
        assertEquals(recipe, index.find(StarterRecipeMaps.CRUSHER, List.of(INPUT),
            List.of(), StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow());
        BasicProcessingConfig config = new BasicProcessingConfig(StarterRecipeMaps.CRUSHER,
            StarterEnergyTypes.KINETIC_PUSH, 1, 16, 32, 10_000, 1, false, false);
        BasicProcessingPlan plan = BasicProcessingPlanner.plan(config, recipe, List.of(INPUT),
            List.of(), 1, bound -> { throw new AssertionError("No item output means no roll"); });
        assertEquals(List.of(INPUT), plan.consumedItemInputs());
        assertTrue(plan.pendingItemOutputs().isEmpty());
        assertEquals(List.of(new FluidVolume(StarterFluids.STEAM, 750)), plan.pendingFluidOutputs());
        BasicProcessingRuntime runtime = new BasicProcessingRuntime();
        runtime.start(plan);
        assertEquals(ProcessingTickEvent.PROGRESSED, runtime.tick(true, false).event());
        runtime = BasicProcessingRuntime.restore(runtime.state());
        assertEquals(ProcessingTickEvent.OUTPUT_BLOCKED, runtime.tick(true, false).event());
        var complete = runtime.tick(false, true);
        assertEquals(ProcessingTickEvent.COMPLETED, complete.event());
        assertEquals(List.of(new FluidVolume(StarterFluids.STEAM, 750)), complete.completedFluidOutputs());
        assertTrue(runtime.tick(true, true).completedFluidOutputs().isEmpty());
    }

    @Test
    void noOutputOnEitherSideRemainsInvalid() {
        assertThrows(IllegalArgumentException.class, () -> recipe(List.of()));
    }

    private static ProcessingRecipe recipe(List<FluidVolume> fluidOutputs) {
        return ProcessingRecipe.generalized(RecipeId.gt6Modern("f08/item_to_fluid"),
            StarterRecipeMaps.CRUSHER, List.of(RecipeItemInput.of(INPUT)), List.of(), List.of(),
            List.of(), fluidOutputs, 2,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), 0,
            RecipeFlags.LEGACY_DEFAULTS);
    }
}
