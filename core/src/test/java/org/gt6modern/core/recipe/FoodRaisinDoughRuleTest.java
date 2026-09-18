// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.recipe.rule.FoodItemRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodRaisinDoughRuleTest {
    @Test
    void pairedRaisinListenersRequireBothNamesAndDoNotReprocessAlreadyFilledDough() {
        // Food253/257: two distinct TwoNames callbacks and explicit exclusions32004/32005.
        var dough = item(32001, "foodSugarDough");
        var raisins = item(61, "foodRaisins");
        var chocolate = item(72, "foodChocolateraisins");
        var filled = item(32004, "foodSugarDough");
        var chocolateFilled = item(32005, "foodSugarDough");
        var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(
            List.of(dough, raisins, chocolate, filled, chocolateFilled)));
        for (boolean coated : List.of(false, true)) {
            var fruit = coated ? chocolate : raisins;
            var recipe = index.find(StarterRecipeMaps.MIXER, List.of(dough, fruit), List.of(),
                StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
            assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + (coated ? 32005 : 32004)),
                recipe.itemOutputs().getFirst().itemId());
            assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
            assertEquals(16, recipe.durationTicks());
            assertTrue(index.find(StarterRecipeMaps.MIXER, List.of(filled, fruit), List.of(),
                StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
            assertTrue(index.find(StarterRecipeMaps.MIXER, List.of(chocolateFilled, fruit), List.of(),
                StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
        }
        assertTrue(new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(dough)))
            .find(StarterRecipeMaps.MIXER, List.of(dough, raisins), List.of(), StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
    }

    private static RecipeItemStack item(int metadata, String sourceName) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + metadata), 1,
            Set.of(FoodCropRuleCatalog.tag(sourceName)), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
