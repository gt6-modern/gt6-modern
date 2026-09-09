// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.rule.FoodItemRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodIngredableEligibilityTest {
    @Test
    void actualVanillaContainersAreRejectedButRawFoodIsAccepted() {
        assertFalse(FoodProcessingDomain.ingredable(new ItemStack(Items.WATER_BUCKET)));
        assertFalse(FoodProcessingDomain.ingredable(new ItemStack(Items.MILK_BUCKET)));
        assertTrue(FoodProcessingDomain.ingredable(new ItemStack(Items.BEEF)));
        assertTrue(FoodProcessingDomain.ingredable(new ItemStack(Items.COD)));
    }

    @Test
    void scanDecorationAddsOnlyTheTransientPreparationTag() {
        var resolved = new RecipeItemStack(NamespacedId.parse("minecraft:water_bucket"), 1,
            Set.of(NamespacedId.parse("gt6modern:legacy_oredict/item_tar")), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
        var marked = FoodProcessingDomain.markIngredableEligibility(
            new ItemStack(Items.WATER_BUCKET), resolved);
        assertTrue(marked.tags().contains(FoodItemRuleCatalog.nonIngredableTag()));
        assertTrue(marked.components().isEmpty());
        assertTrue(marked.componentPatch().equals(RecipeComponentPatch.EMPTY));

        var food = FoodProcessingDomain.markIngredableEligibility(new ItemStack(Items.BEEF), resolved);
        assertFalse(food.tags().contains(FoodItemRuleCatalog.nonIngredableTag()));
    }
}
