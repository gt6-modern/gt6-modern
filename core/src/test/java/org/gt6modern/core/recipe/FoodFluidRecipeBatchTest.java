// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.generated.GeneratedReviewedFluidProcessingRecipes;
import org.junit.jupiter.api.Test;

/**
 * D085/T127H dedicated food sub-batch: locks the one item-free fluid recipe at legacy line 742.
 * T128-RCP-SRC-FOOD coordinates the source audit; it does not own this runtime slice.
 */
class FoodFluidRecipeBatchTest {
    private static final RecipeId RECIPE_ID = RecipeId.gt6Modern("mixer/coffee_with_milk");

    @Test
    void coffeeMixingRecipePreservesEveryLegacyField() {
        assertEquals(1, GeneratedReviewedFluidProcessingRecipes.all().stream()
            .filter(candidate -> candidate.id().equals(RECIPE_ID))
            .count());
        FluidProcessingRecipe recipe = recipe();

        assertEquals(StarterRecipeMaps.MIXER, recipe.recipeMapId());
        assertEquals(0, recipe.selector());
        assertEquals(List.of(
            new FluidVolume(id("potion_darkcoffee"), 125),
            new FluidVolume(id("milk"), 125)
        ), recipe.fluidInputs());
        assertEquals(
            List.of(new FluidVolume(id("potion_coffee"), 250)),
            recipe.fluidOutputs()
        );
        assertEquals(16, recipe.durationTicks());
        assertEquals(StarterEnergyTypes.ELECTRICITY, recipe.requiredEnergy().energyType());
        assertEquals(16, recipe.requiredEnergy().unitsPerTick());
    }

    @Test
    void everyFoodSliceFluidIsACompleteCatalogIdentity() {
        CompleteFluidCatalog fluids = CompleteFluidCatalog.loadDefault();
        for (FluidVolume input : recipe().fluidInputs()) {
            assertTrue(fluids.get(input.fluidId()).isPresent(), input.fluidId().toString());
            assertEquals("EXPLICIT_CREATE", fluids.get(input.fluidId()).orElseThrow().provenance());
        }
        for (FluidVolume output : recipe().fluidOutputs()) {
            assertTrue(fluids.get(output.fluidId()).isPresent(), output.fluidId().toString());
            assertEquals("EXPLICIT_CREATE", fluids.get(output.fluidId()).orElseThrow().provenance());
        }
    }

    @Test
    void fluidIndexMatchesOnlyWithTheLegacySelectorInputsAndPower() {
        FluidRecipeIndex index = new FluidRecipeIndex(StarterFluidProcessingRecipes.all());
        List<FluidVolume> exactInputsInReverseOrder = List.of(
            new FluidVolume(id("milk"), 125),
            new FluidVolume(id("potion_darkcoffee"), 125)
        );

        assertEquals(
            RECIPE_ID,
            index.find(
                StarterRecipeMaps.MIXER,
                0,
                exactInputsInReverseOrder,
                StarterEnergyTypes.ELECTRICITY,
                16
            ).orElseThrow().id()
        );
        assertTrue(index.find(
            StarterRecipeMaps.MIXER,
            1,
            exactInputsInReverseOrder,
            StarterEnergyTypes.ELECTRICITY,
            16
        ).isEmpty());
        assertTrue(index.find(
            StarterRecipeMaps.MIXER,
            0,
            exactInputsInReverseOrder,
            StarterEnergyTypes.ELECTRICITY,
            15
        ).isEmpty());
        assertTrue(index.find(
            StarterRecipeMaps.MIXER,
            0,
            List.of(
                new FluidVolume(id("milk"), 125),
                new FluidVolume(id("potion_darkcoffee"), 124)
            ),
            StarterEnergyTypes.ELECTRICITY,
            16
        ).isEmpty());
    }

    private static FluidProcessingRecipe recipe() {
        return GeneratedReviewedFluidProcessingRecipes.all().stream()
            .filter(candidate -> candidate.id().equals(RECIPE_ID))
            .findFirst()
            .orElseThrow();
    }

    private static FluidId id(String path) {
        return FluidId.gt6Modern(path);
    }
}
