// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.recipe.generated.GeneratedReviewedFluidProcessingRecipes;
import org.junit.jupiter.api.Test;

/**
 * Runtime lock for the T127H dedicated Potions sub-batch executed under T128
 * source-audit coordination; D085 is not treated as generic T128 runtime
 * authorization.
 */
class PotionsFluidRecipeBatchTest {
    private static final CompleteFluidCatalog FLUIDS = CompleteFluidCatalog.loadDefault();
    private static final MachineCatalog MACHINES = MachineCatalog.loadDefault();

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
            assertEquals(recipe.recipeMapId().equals(StarterRecipeMaps.MIXER)
                    ? StarterEnergyTypes.ELECTRICITY : StarterEnergyTypes.HEAT,
                recipe.requiredEnergy().energyType(), recipe.id().toString());
            assertEquals(16, recipe.requiredEnergy().unitsPerTick(), recipe.id().toString());
            assertTrue(RecipeEnergyBinding.isEnergyTypeAccepted(MACHINES, recipe),
                recipe.id().toString());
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
    void machineCatalogBindsPotionMixersToEuAndFermentersToHu() {
        assertEquals(Set.of("EU", "RU"),
            RecipeEnergyBinding.acceptedLegacyUnitCodes(MACHINES, StarterRecipeMaps.MIXER));
        assertEquals(Set.of("HU"),
            RecipeEnergyBinding.acceptedLegacyUnitCodes(MACHINES, StarterRecipeMaps.FERMENTER));

        FluidProcessingRecipe fermenter = recipe(
            "fermenter/potion_awkward_to_potion_weakness");
        assertTrue(RecipeEnergyBinding.isEnergyTypeAccepted(MACHINES, fermenter));
        FluidProcessingRecipe wrongFamily = new FluidProcessingRecipe(
            fermenter.id(), fermenter.recipeMapId(), fermenter.selector(),
            fermenter.fluidInputs(), fermenter.fluidOutputs(), fermenter.durationTicks(),
            new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16)
        );
        assertFalse(RecipeEnergyBinding.isEnergyTypeAccepted(MACHINES, wrongFamily));
    }

    @Test
    void fermenterSelectorZeroMatchesAndSelectorOneRejectsTheSameFluids() {
        FluidProcessingRecipe target = recipe("fermenter/potion_awkward_to_potion_weakness");
        FluidRecipeIndex index = new FluidRecipeIndex(StarterFluidProcessingRecipes.all());
        assertEquals(target.id(), index.find(
            StarterRecipeMaps.FERMENTER,
            0,
            target.fluidInputs(),
            StarterEnergyTypes.HEAT,
            16
        ).orElseThrow().id());
        assertTrue(index.find(
            StarterRecipeMaps.FERMENTER,
            1,
            target.fluidInputs(),
            StarterEnergyTypes.HEAT,
            16
        ).isEmpty());
    }

    @Test
    void potionRecipesShareTheStarterIndexWithoutCollisions() {
        FluidRecipeIndex index = new FluidRecipeIndex(StarterFluidProcessingRecipes.all());
        // The original Potions slice remains independently selected above;
        // the shared index now also includes the reviewed F05 fluid rows.
        assertEquals(342, index.size());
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

    private static FluidProcessingRecipe recipe(String id) {
        return potionRecipes().stream()
            .filter(recipe -> recipe.id().equals(RecipeId.gt6Modern(id)))
            .findFirst()
            .orElseThrow();
    }
}
