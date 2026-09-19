// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.rule.FoodItemRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodSlicerItemRuleTest {
    @Test
    void cheeseAndBoiledEggRequireRealUnconsumedFlatMold() {
        // Food130/297 and native Slicer1525: EU, one actual food + zero-count flat mold.
        // Omitting the mold or consuming it must fail the consumer contract below.
        var mold = item("gt6modern:standalone_multi_item_technological_10901", Set.of());
        String[] inputIds = {"gt6modern:standalone_multi_item_food_1000", "gt6modern:standalone_multi_item_food_1060"};
        String[] tags = {"food_cheese", "food_boiledegg"};
        String[] outputs = {"gt6modern:standalone_multi_item_food_1001", "gt6modern:standalone_multi_item_food_1072"};
        for (int row = 0; row < inputIds.length; row++) {
            var food = item(inputIds[row], Set.of(NamespacedId.parse("gt6modern:legacy_oredict/" + tags[row])));
            var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(food)));
            var match = index.find(StarterRecipeMaps.SLICER, List.of(food, mold), List.of(),
                StarterEnergyTypes.ELECTRICITY, 16).orElseThrow();
            assertEquals(NamespacedId.parse(outputs[row]), match.recipe().itemOutputs().getFirst().itemId());
            assertEquals(4, match.recipe().itemOutputs().getFirst().itemCount());
            assertEquals(16, match.recipe().durationTicks());
            assertEquals(0, match.recipe().itemInputs().get(1).itemCount());
            assertTrue(index.find(StarterRecipeMaps.SLICER, List.of(food), List.of(),
                StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
        }
    }

    private static RecipeItemStack item(String id, Set<NamespacedId> tags) {
        return new RecipeItemStack(NamespacedId.parse(id), 1, tags, Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
