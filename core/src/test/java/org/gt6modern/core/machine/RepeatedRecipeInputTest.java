// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.energy.StarterEnergyTypes;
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

class RepeatedRecipeInputTest {
    @Test
    void repeatedConsumedInputsRequireCombinedCountAcrossSlots() {
        // Loader_Recipes_Handlers L175: two separate ingot ×1 requirements are two items.
        var variant = StarterProcessingRecipes.COPPER_ORE.input().variant();
        var one = new MaterialFormStack(variant, 1);
        var two = new MaterialFormStack(variant, 2);
        var recipe = ProcessingRecipe.generalized(RecipeId.gt6Modern("f08/repeated_input"),
            StarterRecipeMaps.CRUSHER, List.of(RecipeItemInput.of(one), RecipeItemInput.of(one)),
            StarterProcessingRecipes.COPPER_ORE.outputs(), null, List.of(), List.of(), 2,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), 0,
            RecipeFlags.LEGACY_DEFAULTS);
        var index = new RecipeIndex(List.of(recipe));
        assertTrue(index.find(StarterRecipeMaps.CRUSHER, one, 16).isEmpty());
        assertEquals(recipe, index.find(StarterRecipeMaps.CRUSHER, two, 16).orElseThrow());
        var config = new BasicProcessingConfig(StarterRecipeMaps.CRUSHER,
            StarterEnergyTypes.KINETIC_PUSH, 1, 16, 32, 10_000, 4, false, false);
        assertEquals(1, BasicProcessingPlanner.maximumBatch(config, recipe,
            List.of(one, one), List.of()));
        var plan = BasicProcessingPlanner.plan(config, recipe, List.of(one, one), List.of(),
            1, bound -> 0);
        assertEquals(2, plan.consumedItemInputs().stream().mapToLong(MaterialFormStack::itemCount).sum());
    }
}
