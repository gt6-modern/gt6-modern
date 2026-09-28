// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.junit.jupiter.api.Test;

class FluidProcessingRecipeTest {
    @Test
    void selectedBronzeRecipePreservesExactLegacyValues() {
        FluidProcessingRecipe recipe = StarterFluidProcessingRecipes.MOLTEN_BRONZE;

        assertEquals(RecipeId.gt6Modern("mixer/molten_bronze"), recipe.id());
        assertEquals(StarterRecipeMaps.MIXER, recipe.recipeMapId());
        assertEquals(2, recipe.selector());
        assertEquals(
            List.of(
                new FluidVolume(StarterFluids.MOLTEN_COPPER, 3),
                new FluidVolume(StarterFluids.MOLTEN_TIN, 1)
            ),
            recipe.fluidInputs()
        );
        assertEquals(
            List.of(new FluidVolume(StarterFluids.MOLTEN_BRONZE, 4)),
            recipe.fluidOutputs()
        );
        assertEquals(4, recipe.durationTicks());
        assertEquals(StarterEnergyTypes.KINETIC_ROTATION, recipe.requiredEnergy().energyType());
        assertEquals(16, recipe.requiredEnergy().unitsPerTick());
        assertEquals(
            recipe.fluidInputs().stream().mapToLong(FluidVolume::amountMb).sum(),
            recipe.fluidOutputs().stream().mapToLong(FluidVolume::amountMb).sum()
        );
    }

    @Test
    void indexMatchesOrderIndependentlyAndKeepsRuDistinctFromKu() {
        FluidRecipeIndex index = new FluidRecipeIndex(StarterFluidProcessingRecipes.all());
        List<FluidVolume> reversedAndSplit = List.of(
            new FluidVolume(StarterFluids.MOLTEN_TIN, 1),
            new FluidVolume(StarterFluids.MOLTEN_COPPER, 1),
            new FluidVolume(StarterFluids.MOLTEN_COPPER, 2)
        );

        assertEquals(
            StarterFluidProcessingRecipes.MOLTEN_BRONZE,
            index.find(
                StarterRecipeMaps.MIXER,
                2,
                reversedAndSplit,
                StarterEnergyTypes.KINETIC_ROTATION,
                16
            ).orElseThrow()
        );
        assertFalse(index.find(
            StarterRecipeMaps.MIXER,
            2,
            reversedAndSplit,
            StarterEnergyTypes.KINETIC_PUSH,
            16
        ).isPresent());
        assertFalse(index.find(
            StarterRecipeMaps.MIXER,
            1,
            reversedAndSplit,
            StarterEnergyTypes.KINETIC_ROTATION,
            16
        ).isPresent());
        assertFalse(index.find(
            StarterRecipeMaps.MIXER,
            2,
            reversedAndSplit,
            StarterEnergyTypes.KINETIC_ROTATION,
            15
        ).isPresent());
        // Complete aggregate: old 124-row starter/reviewed slice plus the
        // current reviewed F05 fluid recipes.
        assertEquals(337, index.size());
        assertTrue(index.findById(StarterFluidProcessingRecipes.MOLTEN_BRONZE.id()).isPresent());
    }

    @Test
    void duplicateDefinitionFluidsAndInvalidPowerFailClosed() {
        FluidProcessingRecipe recipe = StarterFluidProcessingRecipes.MOLTEN_BRONZE;
        assertThrows(
            IllegalArgumentException.class,
            () -> new FluidProcessingRecipe(
                recipe.id(),
                recipe.recipeMapId(),
                recipe.selector(),
                List.of(
                    new FluidVolume(StarterFluids.MOLTEN_COPPER, 1),
                    new FluidVolume(StarterFluids.MOLTEN_COPPER, 2)
                ),
                recipe.fluidOutputs(),
                recipe.durationTicks(),
                recipe.requiredEnergy()
            )
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION, -1)
        );
        // Legacy mEUt = 0 recipes are legal since T127F batch D2 (energy carried by fluids).
        new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION, 0);
    }
}
