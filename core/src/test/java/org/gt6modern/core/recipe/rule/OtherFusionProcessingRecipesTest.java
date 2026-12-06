// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link OtherFusionProcessingRecipes} (one indirect test reference): the
 * lossless projection of the signed Fusion source descriptors. */
class OtherFusionProcessingRecipesTest {
    @Test
    void everyDefinitionIsProjectedOneToOne() {
        var definitions = OtherFusionRuleDefinitions.all();
        var recipes = OtherFusionProcessingRecipes.all();
        assertFalse(recipes.isEmpty());
        assertEquals(definitions.size(), recipes.size());
        Set<RecipeId> ids = new HashSet<>();
        for (int index = 0; index < definitions.size(); index++) {
            var source = definitions.get(index);
            var recipe = recipes.get(index);
            assertTrue(ids.add(recipe.id()), "duplicate id " + recipe.id().value().path());
            assertEquals(StarterRecipeMaps.FUSION, recipe.recipeMapId());
            assertTrue(recipe.id().value().path().startsWith(
                    "other/fusion/source_" + source.sourceLine() + "/selector_" + source.selector()),
                    recipe.id().value().path());
            assertTrue(recipe.itemInputs().isEmpty(), "fusion rows take no item inputs");
            assertEquals(source.itemOutputs(), recipe.itemOutputs());
            assertEquals(source.fluidInputs(), recipe.fluidInputs());
            assertEquals(source.fluidOutputs(), recipe.fluidOutputs());
            assertEquals(source.durationTicks(), recipe.durationTicks());
            assertEquals(source.specialValue(), recipe.specialValue());
            assertEquals(source.selector(), recipe.selector());
            assertEquals(source.flags(), recipe.flags());
            assertEquals(0L, recipe.energy().unitsPerTick(), "the runtime-neutral row carries no per-tick cost");
            assertTrue(recipe.energyProfile().specialValueIsStartupEnergy(),
                    "the projected profile keeps the startup-energy flag");
            assertEquals(recipe.itemOutputs().size(), recipe.outputChances().size());
            for (int chance : recipe.outputChances()) assertEquals(10_000, chance);
        }
    }

    @Test
    void negativeLegacyEuBecomesTheProductionProfile() {
        var definitions = OtherFusionRuleDefinitions.all();
        var recipes = OtherFusionProcessingRecipes.all();
        for (int index = 0; index < definitions.size(); index++) {
            long legacyEu = definitions.get(index).legacyEuPerTick();
            var production = recipes.get(index).energyProfile().production();
            if (legacyEu < 0) {
                assertTrue(production.isPresent(), recipes.get(index).id().value().path());
                assertEquals(StarterEnergyTypes.ELECTRICITY, production.get().energyType());
                assertEquals(Math.negateExact(legacyEu), production.get().unitsPerTick());
            } else {
                assertTrue(production.isEmpty(), recipes.get(index).id().value().path());
            }
        }
    }
}
