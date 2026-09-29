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
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodCanningListenerDomainTest {
    static {
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void chumListenerRetainsItsOwnCanFamilyAndExcludesMeatSubstitutes() {
        // Food244 is a separate listener, not a crop fruit helper. Generalizing rotten
        // detection over this fixed CANS_CHUM call incorrectly produces the rotten family.
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var chum = stack("gt6modern:standalone_multi_item_food_10000", "food_chum");
        var substitute = new RecipeItemStack(chum.itemId(), 1,
            Set.of(tag("food_chum"), tag("list_allmeatsubstitute")), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        var can = stack("gt6modern:standalone_multi_item_random_tools_998");
        try {
            FoodProcessingDomain.refreshCropRegistrations(List.of(chum), registries);
            var recipe = UniversalProcessingRecipeManager.instance().index(registries)
                .find(StarterRecipeMaps.CANNER, List.of(chum, can), List.of(), StarterEnergyTypes.ELECTRICITY, 16)
                .orElseThrow().recipe();
            assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_cans_72"), recipe.itemOutputs().getFirst().itemId());
            assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
            assertEquals("\"{\\\"translate\\\":\\\"item.gt6modern.canned_food.spam\\\"}\"",
                recipe.itemOutputs().getFirst().componentPatch().added().get(NamespacedId.parse("minecraft:custom_name")));
            FoodProcessingDomain.refreshCropRegistrations(List.of(substitute), registries);
            assertTrue(UniversalProcessingRecipeManager.instance().index(registries)
                .find(StarterRecipeMaps.CANNER, List.of(substitute, can), List.of(), StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
        } finally {
            FoodProcessingDomain.refreshCropRegistrations(List.of(), registries);
        }
    }

    private static RecipeItemStack stack(String id, String... names) {
        return new RecipeItemStack(NamespacedId.parse(id), 1,
            java.util.Arrays.stream(names).map(FoodCanningListenerDomainTest::tag).collect(java.util.stream.Collectors.toSet()),
            Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static NamespacedId tag(String path) { return NamespacedId.parse("gt6modern:legacy_oredict/" + path); }
}
