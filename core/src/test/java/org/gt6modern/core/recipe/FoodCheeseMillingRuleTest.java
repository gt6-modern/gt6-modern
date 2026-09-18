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

class FoodCheeseMillingRuleTest {
    @Test
    void cheeseMillingPreservesHalfYieldInMortarAndRejectsDustBasedInputs() {
        // Food132/133: shredder returns one whole material unit; mortar returns U/2.
        // Unlike crop milling, these direct calls take16 ticks and have no grass output.
        var tags = Set.of(NamespacedId.parse("gt6modern:legacy_oredict/food_cheese"));
        var cheese = new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_food_1000"),
            1, tags, Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        var identity = Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:cheese\"");
        var dust = new RecipeItemStack(NamespacedId.parse("gt6modern:form_dust_small"), 1,
            tags, identity, new RecipeComponentPatch(identity, Set.of()), Optional.empty());
        var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(cheese, dust)));
        for (boolean shredder : List.of(false, true)) {
            var map = shredder ? StarterRecipeMaps.SHREDDER : StarterRecipeMaps.MORTAR;
            var energy = shredder ? StarterEnergyTypes.KINETIC_ROTATION : StarterEnergyTypes.KINETIC_PUSH;
            var recipe = index.find(map, List.of(cheese), List.of(), energy, 16).orElseThrow().recipe();
            assertEquals(16, recipe.durationTicks());
            assertEquals(1, recipe.itemOutputs().size());
            assertEquals(NamespacedId.parse(shredder ? "gt6modern:form_dust" : "gt6modern:form_dust_small"),
                recipe.itemOutputs().getFirst().itemId());
            assertEquals(shredder ? 1 : 2, recipe.itemOutputs().getFirst().itemCount());
            assertEquals("\"gt6modern:cheese\"", recipe.itemOutputs().getFirst().components()
                .get(NamespacedId.parse("gt6modern:material_id")));
            assertTrue(index.find(map, List.of(dust), List.of(), energy, 16).isEmpty());
        }
    }
}
