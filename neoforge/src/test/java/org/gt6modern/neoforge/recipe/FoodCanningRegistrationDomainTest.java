// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodCanningRegistrationDomainTest {
    static {
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void rottenFleshUsesNutritionHalfTierAndPreservesNamedCanAndContainerContract() {
        FoodProcessingDomain.register();
        var index = UniversalProcessingRecipeManager.instance().index(
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
        var food = item("minecraft:rotten_flesh");
        var can = item("gt6modern:standalone_multi_item_random_tools_998");
        var match = index.find(StarterRecipeMaps.CANNER, List.of(food, can), List.of(),
            StarterEnergyTypes.ELECTRICITY, 16);
        assertTrue(match.isPresent(), "Food L41 real canning registration is missing");
        var recipe = match.orElseThrow().recipe();
        assertEquals(16, recipe.durationTicks());
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_cans_12"),
            recipe.itemOutputs().getFirst().itemId());
        assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
        assertEquals("\"{\\\"translate\\\":\\\"item.gt6modern.canned_food.meat\\\"}\"", recipe.itemOutputs().getFirst().componentPatch().added()
            .get(NamespacedId.parse("minecraft:custom_name")));
        assertTrue(recipe.itemInputs().getFirst().returnContainer());
        assertTrue(index.find(StarterRecipeMaps.CANNER, List.of(food), List.of(),
            StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
    }

    private static RecipeItemStack item(String id) {
        return new RecipeItemStack(NamespacedId.parse(id), 1, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
