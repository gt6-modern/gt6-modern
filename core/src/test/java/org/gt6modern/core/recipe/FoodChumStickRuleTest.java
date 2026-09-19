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

class FoodChumStickRuleTest {
    @Test
    void chumPairsWithEveryAvailableWoodStickButRejectsMeatSubstitute() {
        // Food247 is nested inside ANY.Wood and the enclosing substitute guard.
        var chum = item("example:chum", "foodChum");
        var substitute = item("example:soy_chum", "foodChum", "listAllmeatsubstitute");
        // MT.Wood itself intentionally lacks the short-stick form in the
        // reviewed catalog; ANY.Wood includes concrete woodnormal members.
        var stick = material("applewood", "stick");
        var recipe = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(chum)))
            .find(StarterRecipeMaps.BOXINATOR, List.of(chum, stick), List.of(),
                StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_10010"),
            recipe.itemOutputs().getFirst().itemId());
        assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
        assertEquals(16, recipe.durationTicks());
        assertTrue(new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(substitute)))
            .find(StarterRecipeMaps.BOXINATOR, List.of(substitute, stick), List.of(),
                StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
    }

    private static RecipeItemStack item(String id, String... names) {
        return new RecipeItemStack(NamespacedId.parse(id), 1,
            java.util.Arrays.stream(names).map(FoodCropRuleCatalog::tag)
                .collect(java.util.stream.Collectors.toSet()),
            Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static RecipeItemStack material(String material, String form) {
        var identity = Map.of(NamespacedId.parse("gt6modern:material_id"),
            "\"gt6modern:" + material + "\"");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + form), 1,
            Set.of(), identity, new RecipeComponentPatch(identity, Set.of()), Optional.empty());
    }
}
