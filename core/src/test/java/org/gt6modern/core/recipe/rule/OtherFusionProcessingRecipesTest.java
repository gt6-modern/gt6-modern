// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.junit.jupiter.api.Test;

class OtherFusionProcessingRecipesTest {
    @Test
    void adaptsEverySignedDescriptorWithoutTurningOutputIntoInputEnergy() {
        var definitions = OtherFusionRuleDefinitions.all();
        var recipes = OtherFusionProcessingRecipes.all();
        assertEquals(18, recipes.size());
        assertEquals(definitions.size(), recipes.size());

        for (int index = 0; index < definitions.size(); index++) {
            var source = definitions.get(index);
            var recipe = recipes.get(index);
            assertEquals(StarterRecipeMaps.FUSION, recipe.recipeMapId());
            assertEquals(source.selector(), recipe.selector());
            assertEquals(source.durationTicks(), recipe.durationTicks());
            assertEquals(source.specialValue(), recipe.specialValue());
            assertEquals(source.fluidInputs(), recipe.fluidInputs());
            assertEquals(source.fluidOutputs(), recipe.fluidOutputs());
            assertEquals(source.itemOutputs(), recipe.itemOutputs());
            assertEquals(StarterEnergyTypes.ELECTRICITY, recipe.energy().energyType());
            assertEquals(0, recipe.energy().unitsPerTick());
            assertTrue(recipe.energyProfile().specialValueIsStartupEnergy());

            if (source.legacyEuPerTick() < 0) {
                var production = recipe.energyProfile().production().orElseThrow();
                assertEquals(StarterEnergyTypes.ELECTRICITY, production.energyType());
                assertEquals(8192, production.unitsPerTick());
            } else {
                assertFalse(recipe.energyProfile().production().isPresent());
            }
        }
    }
}
