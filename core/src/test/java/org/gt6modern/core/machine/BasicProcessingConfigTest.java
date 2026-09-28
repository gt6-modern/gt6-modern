// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.FluidProcessingRecipe;
import org.gt6modern.core.recipe.StarterFluidProcessingRecipes;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.junit.jupiter.api.Test;

class BasicProcessingConfigTest {
    @Test
    void crusherCatalogRowNormalizesMapEnergyWindowAndParallelDuration() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(20021).getFirst();

        BasicProcessingConfig config = BasicProcessingConfig.fromCatalog(entry);

        assertEquals(StarterRecipeMaps.CRUSHER, config.recipeMapId());
        assertEquals(StarterEnergyTypes.KINETIC_PUSH, config.acceptedEnergyType());
        assertEquals(16, config.minimumInputUnits());
        assertEquals(32, config.recommendedInputUnits());
        assertEquals(64, config.maximumInputUnits());
        assertEquals(10_000, config.efficiencyBasisPoints());
        assertEquals(4, config.parallelLimit());
        assertTrue(config.parallelDuration());
        assertFalse(config.timeUnit());
    }

    @Test
    void zeroCatalogParallelUsesOneAndTimeUnitNeedsNoExternalPacket() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(22004).getFirst();

        BasicProcessingConfig config = BasicProcessingConfig.fromCatalog(entry);

        assertEquals("gt6modern:autoclave", config.recipeMapId().toString());
        assertEquals("gt6modern:tu", config.acceptedEnergyType().toString());
        assertEquals(1, config.parallelLimit());
        assertFalse(config.parallelDuration());
        assertTrue(config.timeUnit());
    }

    @Test
    void steamCrackingCatalogSpellingNormalizesToLoadedRecipeMap() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(20491).getFirst();

        assertEquals("gt6modern:steam_cracking",
            BasicProcessingConfig.fromCatalog(entry).recipeMapId().toString());
    }

    @Test
    void cryoMixerCatalogSpellingNormalizesToLoadedRecipeMap() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().entries().stream()
            .filter(candidate -> candidate.recipeMapId().endsWith("/cryomixer"))
            .findFirst()
            .orElseThrow();

        assertEquals("gt6modern:cryo_mixer",
            BasicProcessingConfig.fromCatalog(entry).recipeMapId().toString());
    }

    @Test
    void pressureWasherCatalogSpellingNormalizesToLoadedRecipeMap() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().ofFamily(MachineFamily.BASIC_PROCESSING)
            .stream()
            .filter(candidate -> candidate.recipeMapId().equals("gt6modern:recipe_map/pressurewasher"))
            .findFirst()
            .orElseThrow();

        assertEquals("gt6modern:pressure_washer",
            BasicProcessingConfig.fromCatalog(entry).recipeMapId().toString());
    }

    @Test
    void everyLoadedFluidOnlyRecipeHasACompatibleBasicMachineConsumer() {
        java.util.List<FluidProcessingRecipe> recipes = StarterFluidProcessingRecipes.all();
        java.util.List<FluidProcessingRecipe> originalRecipes = recipes.stream()
            .filter(recipe -> !recipe.id().value().path().contains("/f05_"))
            .toList();
        java.util.List<MachineCatalogEntry> machines = MachineCatalog.loadDefault()
            .ofFamily(MachineFamily.BASIC_PROCESSING);

        // This is the complete generated fluid-only aggregate, not the older
        // T127F chemistry slice whose size is locked by ChemFluidRecipeBatchTest.
        assertEquals(337, recipes.size());
        assertEquals(131, originalRecipes.size());
        for (FluidProcessingRecipe recipe : recipes) {
            assertTrue(machines.stream().map(BasicProcessingConfig::fromCatalog).anyMatch(config ->
                config.recipeMapId().equals(recipe.recipeMapId())
                    && (recipe.requiredEnergy().unitsPerTick() == 0
                        || config.acceptedEnergyType().equals(
                            recipe.requiredEnergy().energyType()
                        ))
            ), recipe.id().toString());
        }
        assertEquals(31, machines.stream().filter(machine -> {
            BasicProcessingConfig config = BasicProcessingConfig.fromCatalog(machine);
            return originalRecipes.stream().anyMatch(recipe ->
                config.recipeMapId().equals(recipe.recipeMapId())
                    && (recipe.requiredEnergy().unitsPerTick() == 0
                        || config.acceptedEnergyType().equals(
                            recipe.requiredEnergy().energyType()
                        ))
            );
        }).count());
        assertEquals(46, machines.stream().filter(machine -> {
            BasicProcessingConfig config = BasicProcessingConfig.fromCatalog(machine);
            return recipes.stream().anyMatch(recipe ->
                config.recipeMapId().equals(recipe.recipeMapId())
                    && (recipe.requiredEnergy().unitsPerTick() == 0
                        || config.acceptedEnergyType().equals(
                            recipe.requiredEnergy().energyType()
                        ))
            );
        }).count());
    }
}
