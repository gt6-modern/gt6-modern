// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodCropPublicationDomainTest {
    static {
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void existingRopeMachineItemIsTheActualSelectorTenLoomOutput() {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        FoodProcessingDomain.register();
        var hemp = new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_food_130"),
            4, Set.of(FoodCropRuleCatalog.tag("cropHemp")), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
        try {
            FoodProcessingDomain.refreshCropRegistrations(List.of(hemp), registries);
            var recipe = UniversalProcessingRecipeManager.instance().index(registries).find(
                StarterRecipeMaps.LOOM, 10, List.of(hemp), List.of(),
                StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
            var output = recipe.itemOutputs().getFirst();
            assertEquals(NamespacedId.parse("gt6modern:machine/placeable/32011"), output.itemId());
            assertEquals(1, output.itemCount());
            var actual = new ItemStackRecipeAdapter().toMinecraftOutput(output, registries);
            assertFalse(actual.isEmpty());
            assertEquals(ResourceLocation.parse("gt6modern:machine/placeable/32011"),
                BuiltInRegistries.ITEM.getKey(actual.getItem()));
        } finally {
            FoodProcessingDomain.refreshCropRegistrations(List.of(), registries);
        }
    }

    @Test
    void actualConsumerTracksAddedRemovedAndReplayedCropRegistrations() {
        // A supplier captured once or an append-only reload leaves stale recipes here.
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        FoodProcessingDomain.register();
        var candleberry = candleberry(Map.of());
        try {
            FoodProcessingDomain.refreshCropRegistrations(List.of(candleberry), registries);
            var index = UniversalProcessingRecipeManager.instance().index(registries);
            var recipe = index.find(StarterRecipeMaps.JUICER, List.of(candleberry), List.of(),
                StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow().recipe();
            assertEquals(NamespacedId.parse("gt6modern:form_dust_small"),
                recipe.itemOutputs().getFirst().itemId());
            assertEquals(4, recipe.itemOutputs().getFirst().itemCount());
            assertTrue(recipe.fluidOutputs().isEmpty());
            FoodProcessingDomain.refreshCropRegistrations(List.of(), registries);
            assertTrue(UniversalProcessingRecipeManager.instance().index(registries)
                .find(StarterRecipeMaps.JUICER, List.of(candleberry), List.of(),
                    StarterEnergyTypes.KINETIC_PUSH, 16).isEmpty());
            FoodProcessingDomain.refreshCropRegistrations(List.of(candleberry), registries);
            assertTrue(UniversalProcessingRecipeManager.instance().index(registries)
                .find(StarterRecipeMaps.JUICER, List.of(candleberry), List.of(),
                    StarterEnergyTypes.KINETIC_PUSH, 16).isPresent());
        } finally {
            FoodProcessingDomain.refreshCropRegistrations(List.of(), registries);
        }
    }

    @Test
    void invalidComponentRefreshCannotReplacePreviouslyUsableCropSnapshot() {
        // Publishing before registry-aware validation would poison the live consumer index.
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        FoodProcessingDomain.register();
        var valid = candleberry(Map.of());
        var invalid = candleberry(Map.of(NamespacedId.parse("gt6modern:unknown_food_component"), "1"));
        try {
            FoodProcessingDomain.refreshCropRegistrations(List.of(valid), registries);
            assertThrows(RuntimeException.class,
                () -> FoodProcessingDomain.refreshCropRegistrations(List.of(invalid), registries));
            assertTrue(UniversalProcessingRecipeManager.instance().index(registries)
                .find(StarterRecipeMaps.JUICER, List.of(valid), List.of(),
                    StarterEnergyTypes.KINETIC_PUSH, 16).isPresent());
        } finally {
            FoodProcessingDomain.refreshCropRegistrations(List.of(), registries);
        }
    }

    private static RecipeItemStack candleberry(Map<NamespacedId, String> components) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_food_130"),
            1, Set.of(NamespacedId.parse("gt6modern:legacy_oredict/crop_candleberry")),
            components, RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
