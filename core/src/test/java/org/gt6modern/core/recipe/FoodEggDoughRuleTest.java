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

class FoodEggDoughRuleTest {
    @Test
    void scrambledEggAndFlourMakeEggDoughButSubstituteDoesNot() {
        // Food322 iterates ANY.Flour for each non-substitute scrambled egg.
        var egg = item("example:scrambled_egg", "foodScrambledegg");
        var substitute = item("example:tofu_scramble", "foodScrambledegg", "listAllmeatsubstitute");
        var flour = material("wheat", "dust");
        var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(egg, flour)));
        var recipe = index.find(StarterRecipeMaps.MIXER, List.of(egg, flour), List.of(),
            StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_32003"),
            recipe.itemOutputs().getFirst().itemId());
        assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
        assertEquals(16, recipe.durationTicks());
        assertTrue(new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(substitute, flour)))
            .find(StarterRecipeMaps.MIXER, List.of(substitute, flour), List.of(),
                StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
    }

    private static RecipeItemStack item(String id, String... names) {
        return new RecipeItemStack(NamespacedId.parse(id), 1,
            java.util.Arrays.stream(names).map(FoodCropRuleCatalog::tag)
                .collect(java.util.stream.Collectors.toSet()),
            Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static RecipeItemStack material(String material, String form) {
        var components = Map.of(NamespacedId.parse("gt6modern:material_id"),
            "\"gt6modern:" + material + "\"");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + form), 1,
            Set.of(), components, new RecipeComponentPatch(components, Set.of()), Optional.empty());
    }
}
