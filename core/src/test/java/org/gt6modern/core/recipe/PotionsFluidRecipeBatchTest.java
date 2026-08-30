// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.recipe.generated.GeneratedReviewedFluidProcessingRecipes;
import org.junit.jupiter.api.Test;

/** T128: runtime lock for the reviewed Potions fluid-only slice. */
class PotionsFluidRecipeBatchTest {
    private static final CompleteFluidCatalog FLUIDS = CompleteFluidCatalog.loadDefault();

    @Test
    void generatedRuntimeContainsExactlyThe99PotionRecipes() {
        List<FluidProcessingRecipe> potions = potionRecipes();
        assertEquals(99, potions.size());
        assertEquals(30, potions.stream()
            .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.MIXER)).count());
        assertEquals(69, potions.stream()
            .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.FERMENTER)).count());
        assertEquals(99, potions.stream().map(FluidProcessingRecipe::id).distinct().count());

        for (FluidProcessingRecipe recipe : potions) {
            assertEquals(0, recipe.selector(), recipe.id().toString());
            assertEquals(StarterEnergyTypes.ELECTRICITY,
                recipe.requiredEnergy().energyType(), recipe.id().toString());
            assertEquals(16, recipe.requiredEnergy().unitsPerTick(), recipe.id().toString());
            assertTrue(recipe.durationTicks() == 1
                || recipe.durationTicks() == 64
                || recipe.durationTicks() == 128, recipe.id().toString());
            recipe.fluidInputs().forEach(volume ->
                assertTrue(FLUIDS.get(volume.fluidId()).isPresent(), recipe.id().toString()));
            recipe.fluidOutputs().forEach(volume ->
                assertTrue(FLUIDS.get(volume.fluidId()).isPresent(), recipe.id().toString()));
        }
    }

    @Test
    void potionRecipesShareTheStarterIndexWithoutCollisions() {
        FluidRecipeIndex index = new FluidRecipeIndex(StarterFluidProcessingRecipes.all());
        assertEquals(123, index.size());
        assertNotNull(index.findById(RecipeId.gt6Modern("mixer/potion_damage_lingering")));
        assertNotNull(index.findById(RecipeId.gt6Modern(
            "fermenter/potion_waterbreathing_long_lingering_to_potion_damage_lingering"
        )));
    }

    private static List<FluidProcessingRecipe> potionRecipes() {
        return GeneratedReviewedFluidProcessingRecipes.all().stream()
            .filter(recipe -> recipe.id().value().path().startsWith("mixer/potion_")
                || recipe.id().value().path().startsWith("fermenter/potion_"))
            .toList();
    }
}
