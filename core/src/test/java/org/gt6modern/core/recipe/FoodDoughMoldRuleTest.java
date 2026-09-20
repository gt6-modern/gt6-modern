// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.rule.FoodItemRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodDoughMoldRuleTest {
    @Test
    void fiveFoodMoldsPreserveSourceDoughCountsAndRemainUnconsumed() {
        // Food146-149/152: collapsing the molds, consuming templates, or taking only
        // one dough for a loaf breaks the actual Press matcher contract.
        int[] molds = {10801, 10802, 10803, 10805, 10804};
        int[] amounts = {1, 2, 3, 4, 4};
        int[] outputs = {5000, 6000, 7000, 14000, 3000};
        int[] ticks = {16, 32, 48, 64, 64};
        for (int row = 0; row < molds.length; row++) {
            String foodTag = row == 4 ? "food_sugar_dough" : "food_dough";
            var dough = stack("standalone_multi_item_food_" + (row == 4 ? 32001 : 32000),
                amounts[row], Set.of(NamespacedId.parse("gt6modern:legacy_oredict/" + foodTag)));
            var mold = stack("standalone_multi_item_technological_" + molds[row], 1, Set.of());
            var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(dough)));
            var recipe = index.find(StarterRecipeMaps.PRESS, List.of(dough, mold), List.of(),
                StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow().recipe();
            assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + outputs[row]),
                recipe.itemOutputs().getFirst().itemId());
            assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
            assertEquals(amounts[row], recipe.itemInputs().getFirst().itemCount());
            assertEquals(0, recipe.itemInputs().get(1).itemCount());
            assertEquals(ticks[row], recipe.durationTicks());
            assertTrue(index.find(StarterRecipeMaps.PRESS, List.of(dough), List.of(),
                StarterEnergyTypes.KINETIC_PUSH, 16).isEmpty());
        }
    }

    private static RecipeItemStack stack(String path, int count, Set<NamespacedId> tags) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:" + path), count, tags,
            Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
