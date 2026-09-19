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
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodCropSlicingRuleTest {
    @Test
    void appleQuarterMoldAndTwoPotatoMoldsSelectDifferentActualProducts() {
        // Crops477/807/808: choosing only by map+food ignores the distinct physical molds.
        var apple = item("gt6modern:standalone_multi_item_food_210", "crop_apple_green");
        var potato = item("minecraft:potato", "crop_potato");
        var index = new UniversalRecipeIndex(FoodCropRuleCatalog.expand(List.of(apple, potato)));
        var quarter = item("gt6modern:standalone_multi_item_technological_10907", null);
        var flat = item("gt6modern:standalone_multi_item_technological_10901", null);
        var grid = item("gt6modern:standalone_multi_item_technological_10902", null);
        var appleRecipe = index.find(StarterRecipeMaps.SLICER, List.of(apple, quarter), List.of(),
            StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_211"), appleRecipe.itemOutputs().getFirst().itemId());
        assertEquals(4, appleRecipe.itemOutputs().getFirst().itemCount());
        assertEquals(0, appleRecipe.itemInputs().get(1).itemCount());
        assertTrue(index.find(StarterRecipeMaps.SLICER, List.of(apple, flat), List.of(),
            StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
        var chips = index.find(StarterRecipeMaps.SLICER, List.of(potato, flat), List.of(),
            StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
        var fries = index.find(StarterRecipeMaps.SLICER, List.of(potato, grid), List.of(),
            StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_9000"), chips.itemOutputs().getFirst().itemId());
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_8000"), fries.itemOutputs().getFirst().itemId());
        assertEquals(1, chips.itemOutputs().getFirst().itemCount());
        assertEquals(1, fries.itemOutputs().getFirst().itemCount());
    }

    private static RecipeItemStack item(String id, String tag) {
        return new RecipeItemStack(NamespacedId.parse(id), 1, tag == null ? Set.of()
            : Set.of(NamespacedId.parse("gt6modern:legacy_oredict/" + tag)),
            Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
