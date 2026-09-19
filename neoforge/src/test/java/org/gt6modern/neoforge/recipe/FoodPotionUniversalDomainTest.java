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
import net.minecraft.world.item.Items;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodPotionUniversalDomainTest {
    static {
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void registeredNetherWartReachesPotionDistillationWithoutAMaterialAlias() {
        // Potions L35: actual vanilla wart + 750 distilled water -> 750 awkward.
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var index = UniversalProcessingRecipeManager.instance().index(registries);
        var wart = new RecipeItemStack(
            NamespacedId.parse(BuiltInRegistries.ITEM.getKey(Items.NETHER_WART).toString()),
            1, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        var water = new FluidVolume(FluidId.gt6Modern("distilled_water"), 750);
        var match = index.find(StarterRecipeMaps.DISTILLERY, List.of(wart),
            List.of(water), StarterEnergyTypes.HEAT, 16);
        assertTrue(match.isPresent(), "Nether wart item-to-fluid recipe absent from production index");
        var result = match.orElseThrow();
        assertEquals(48, result.recipe().durationTicks());
        assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("potion_awkward"), 750)),
            result.recipe().fluidOutputs());
        assertTrue(result.recipe().itemOutputs().isEmpty());
        assertEquals(1, result.itemAllocations().getFirst().consumedCount());
        assertEquals(0, result.itemAllocations().getFirst().slotIndex());
        assertTrue(index.find(StarterRecipeMaps.DISTILLERY, List.of(wart),
            List.of(new FluidVolume(water.fluidId(), 749)), StarterEnergyTypes.HEAT, 16).isEmpty());
        assertTrue(index.find(StarterRecipeMaps.DISTILLERY, List.of(wart),
            List.of(water), StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
    }
}
