// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.recipe.rule.FoodItemRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodIceCreamMixingRuleTest {
    @Test
    void sourceChumMakesFourIceCreamsAndRejectsSubstituteOrShortBase() {
        // Food245 consumes ice cream4 + chum1, not4 chum; the enclosing meat guard applies.
        var chum = item(10000, 1, "foodChum");
        var substitute = item(10000, 1, "foodChum", "listAllmeatsubstitute");
        var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(chum)));
        var recipe = index.find(StarterRecipeMaps.MIXER, List.of(item(13000, 4), chum), List.of(),
            StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_13029"), recipe.itemOutputs().getFirst().itemId());
        assertEquals(4, recipe.itemOutputs().getFirst().itemCount());
        assertEquals(16, recipe.durationTicks());
        assertTrue(index.find(StarterRecipeMaps.MIXER, List.of(item(13000, 3), chum), List.of(),
            StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
        assertTrue(new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(substitute)))
            .find(StarterRecipeMaps.MIXER, List.of(item(13000, 4), substitute), List.of(),
                StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
    }

    @Test
    void raisinsAndBaconRetainTheirDistinctOneServingOutputs() {
        // Food156/231, actual MultiItemFood61/1113 and13002/13021.
        var ingredients = List.of(item(61, 1, "foodRaisins"), item(1113, 1, "foodBaconcooked"));
        int[] outputs = {13002, 13021};
        var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(ingredients));
        for (int slot = 0; slot < ingredients.size(); slot++) {
            var recipe = index.find(StarterRecipeMaps.MIXER, List.of(item(13000, 1), ingredients.get(slot)), List.of(),
                StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
            assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + outputs[slot]),
                recipe.itemOutputs().getFirst().itemId());
            assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
            assertEquals(16, recipe.durationTicks());
        }
    }

    @Test
    void caramelListenerKeepsItsOwnIceCreamRecipe() {
        // Food189 is a second recipe on the same source listener that records
        // the FoodsGT overlay.  Migrating the tracker entry must not drop the
        // actual Mixer recipe.
        var caramel = item(80, 1, "foodCaramel");
        var recipe = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(caramel)))
            .find(StarterRecipeMaps.MIXER, List.of(item(13000, 1), caramel), List.of(),
                StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_13006"),
            recipe.itemOutputs().getFirst().itemId());
        assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
        assertEquals(16, recipe.durationTicks());
    }

    @Test
    void raisinsListenerKeepsChocolateBathAlongsideIceCream() {
        // Food155 consumes molten Chocolate U/4 = 250 mB from the catalog's
        // 1000 mB-per-material-unit association and emits the actual
        // chocolate-raisin item.  Food156's already migrated Mixer route is a
        // separate callback consequence and cannot stand in for this recipe.
        var raisins = item(61, 1, "foodRaisins");
        var recipe = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(raisins)))
            .find(StarterRecipeMaps.BATH, List.of(raisins),
                List.of(new FluidVolume(FluidId.gt6Modern("molten_chocolate"), 250)),
                StarterEnergyTypes.ELECTRICITY, 0).orElseThrow().recipe();
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_72"),
            recipe.itemOutputs().getFirst().itemId());
        assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
        assertEquals(16, recipe.durationTicks());
        assertTrue(recipe.fluidOutputs().isEmpty());
    }

    private static RecipeItemStack item(int metadata, int count, String... names) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + metadata), count,
            java.util.Arrays.stream(names).map(FoodCropRuleCatalog::tag).collect(java.util.stream.Collectors.toSet()),
            Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
