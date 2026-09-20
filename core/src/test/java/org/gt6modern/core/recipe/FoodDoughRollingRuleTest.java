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

class FoodDoughRollingRuleTest {
    @Test
    void actualDoughRollsIntoFlatDoughWithRotationalPower() {
        // Food139, MultiItemFood583/640, native RollingMill1349: this must not
        // become an electric recipe or require an invented dough material form.
        var dough = new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_food_32000"),
            1, Set.of(NamespacedId.parse("gt6modern:legacy_oredict/food_dough")),
            Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(dough)));
        var recipe = index.find(StarterRecipeMaps.ROLLING_MILL, List.of(dough), List.of(),
            StarterEnergyTypes.KINETIC_ROTATION, 16).orElseThrow().recipe();
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_4000"),
            recipe.itemOutputs().getFirst().itemId());
        assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
        assertEquals(1, recipe.itemInputs().getFirst().itemCount());
        assertEquals(16, recipe.durationTicks());
        assertTrue(index.find(StarterRecipeMaps.ROLLING_MILL, List.of(dough), List.of(),
            StarterEnergyTypes.KINETIC_ROTATION, 15).isEmpty());
    }
}
