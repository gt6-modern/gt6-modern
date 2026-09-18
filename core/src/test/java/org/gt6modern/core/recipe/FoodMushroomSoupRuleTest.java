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

class FoodMushroomSoupRuleTest {
    @Test
    void realRedAndBrownMushroomsMakeSoupButBrownDoesNotRegisterASelfPair() {
        // LoaderItemData504/505 register both mushrooms; Food518 excludes brown before Food519.
        var red = mushroom("red_mushroom");
        var brown = mushroom("brown_mushroom");
        var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(red, brown)));
        var recipe = index.find(StarterRecipeMaps.MIXER, List.of(red, brown), List.of(),
            StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
        assertTrue(recipe.itemOutputs().isEmpty());
        assertEquals(1, recipe.fluidOutputs().size());
        assertEquals(org.gt6modern.core.fluid.FluidId.gt6Modern("mushroomsoup"),
            recipe.fluidOutputs().getFirst().fluidId());
        assertEquals(1000, recipe.fluidOutputs().getFirst().amountMb());
        assertEquals(16, recipe.durationTicks());
        assertTrue(index.find(StarterRecipeMaps.MIXER, List.of(brown, brown), List.of(),
            StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
        assertTrue(index.find(StarterRecipeMaps.MIXER, List.of(red), List.of(),
            StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
    }

    private static RecipeItemStack mushroom(String path) {
        return new RecipeItemStack(NamespacedId.parse("minecraft:" + path), 1,
            Set.of(FoodCropRuleCatalog.tag("listAllmushroom")), Map.of(), RecipeComponentPatch.EMPTY,
            Optional.empty());
    }
}
