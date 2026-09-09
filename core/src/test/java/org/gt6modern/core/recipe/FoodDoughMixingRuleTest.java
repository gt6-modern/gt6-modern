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

class FoodDoughMixingRuleTest {
    @Test
    void fourSourceSweetenersSelectTheirActualDoughProductsAndCounts() {
        // Food140-143: sugar's vanilla dust override and its four chipped gems are
        // different physical inputs; cocoa and chocolate share a form item but not material_id.
        var dough = item("gt6modern:standalone_multi_item_food_32000", 1,
            Set.of(NamespacedId.parse("gt6modern:legacy_oredict/food_dough")), Map.of());
        var additions = List.of(
            item("gt6modern:form_gem_chipped", 4, Set.of(), material("sugar")),
            item("minecraft:sugar", 1, Set.of(), Map.of()),
            item("gt6modern:form_dust", 1, Set.of(), material("cocoa")),
            item("gt6modern:form_dust", 1, Set.of(), material("chocolate")));
        int[] outputs = {32001, 32001, 32002, 32002};
        int[] counts = {2, 2, 1, 2};
        var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(dough)));
        for (int row = 0; row < additions.size(); row++) {
            var recipe = index.find(StarterRecipeMaps.MIXER, List.of(dough, additions.get(row)), List.of(),
                StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
            assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + outputs[row]),
                recipe.itemOutputs().getFirst().itemId());
            assertEquals(counts[row], recipe.itemOutputs().getFirst().itemCount());
            assertEquals(16, recipe.durationTicks());
        }
        assertTrue(index.find(StarterRecipeMaps.MIXER, List.of(dough,
            item("gt6modern:form_gem_chipped", 3, Set.of(), material("sugar"))), List.of(),
            StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
    }

    private static Map<NamespacedId, String> material(String path) {
        return Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:" + path + "\"");
    }

    private static RecipeItemStack item(String id, int count, Set<NamespacedId> tags,
            Map<NamespacedId, String> components) {
        return new RecipeItemStack(NamespacedId.parse(id), count, tags, components,
            new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }
}
