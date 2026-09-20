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

class FoodRibBathRuleTest {
    @Test
    void cookedRibUsesExactBarbecueSauceBathAndRejectsSubstitute() {
        // Food430 is an additional callback consequence after canning/tracker setup.
        var rib = item("example:cooked_rib", "listAllribcooked");
        var substitute = item("example:soy_rib", "listAllribcooked", "listAllmeatsubstitute");
        var fluids = List.of(new FluidVolume(FluidId.gt6Modern("bbqsauce"), 250));
        var recipe = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(rib)))
            .find(StarterRecipeMaps.BATH, List.of(rib), fluids,
                StarterEnergyTypes.ELECTRICITY, 0).orElseThrow().recipe();
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_1202"),
            recipe.itemOutputs().getFirst().itemId());
        assertEquals(16, recipe.durationTicks());
        assertTrue(new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(substitute)))
            .find(StarterRecipeMaps.BATH, List.of(substitute), fluids,
                StarterEnergyTypes.ELECTRICITY, 0).isEmpty());
    }

    private static RecipeItemStack item(String id, String... names) {
        return new RecipeItemStack(NamespacedId.parse(id), 1,
            java.util.Arrays.stream(names).map(FoodCropRuleCatalog::tag)
                .collect(java.util.stream.Collectors.toSet()),
            Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
