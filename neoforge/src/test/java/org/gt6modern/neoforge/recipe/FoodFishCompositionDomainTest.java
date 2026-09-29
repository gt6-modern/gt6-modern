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
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodFishCompositionDomainTest {
    static {
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void vanillaFishOilAmountsAndPufferHalfDustFollowBothMachineBranches() {
        FoodProcessingDomain.register();
        var index = UniversalProcessingRecipeManager.instance().index(
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
        String[] items = {"cod", "salmon", "tropical_fish", "pufferfish"};
        long[] squeezedOil = {2000, 4000, 1000, 1000};
        for (int fish = 0; fish < items.length; fish++) {
            var input = new RecipeItemStack(NamespacedId.parse("minecraft:" + items[fish]), 1,
                Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
            for (boolean juicer : List.of(false, true)) {
                var map = juicer ? StarterRecipeMaps.JUICER : StarterRecipeMaps.SQUEEZER;
                var recipe = index.find(map, List.of(input), List.of(),
                    StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow().recipe();
                assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("fish_oil"),
                    juicer ? squeezedOil[fish] / 2 : squeezedOil[fish])), recipe.fluidOutputs());
                assertEquals(NamespacedId.parse(fish == 3
                    ? "gt6modern:form_dust_small" : "gt6modern:form_dust"),
                    recipe.itemOutputs().getFirst().itemId());
                assertEquals(fish == 3 ? 2 : 1, recipe.itemOutputs().getFirst().itemCount());
                assertTrue(index.find(map, List.of(input), List.of(),
                    StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
            }
        }
    }

    @Test
    void codOilAndSolidByproductFollowOrderedActualItemComposition() {
        // LoaderItemData L2597: FishRaw 2U, Bone U9, FishOil 2U.
        // Food L408-412 halves FishRaw, does not replace it with Bone;
        // Loader_Fluids L586 binds FishOil 1000 mB/U, not molten-metal 144.
        FoodProcessingDomain.register();
        var index = UniversalProcessingRecipeManager.instance().index(
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
        var cod = new RecipeItemStack(NamespacedId.parse("minecraft:cod"), 1,
            Set.of(NamespacedId.parse("gt6modern:legacy_oredict/list_allfishraw")),
            Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        var match = index.find(StarterRecipeMaps.SQUEEZER, List.of(cod),
            List.of(), StarterEnergyTypes.KINETIC_PUSH, 16);
        assertTrue(match.isPresent(), "Actual cod composition has no food oil-processing recipe");
        var recipe = match.orElseThrow().recipe();
        assertEquals(32, recipe.durationTicks());
        assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("fish_oil"), 2000)),
            recipe.fluidOutputs());
        assertEquals(1, recipe.itemOutputs().size());
        assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
        assertEquals(NamespacedId.parse("gt6modern:form_dust"),
            recipe.itemOutputs().getFirst().itemId());
        assertEquals("\"gt6modern:fish_raw\"", recipe.itemOutputs().getFirst()
            .componentPatch().added().get(NamespacedId.parse("gt6modern:material_id")));
    }
}
