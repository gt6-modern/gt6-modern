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

class FoodEggItemRuleTest {
    @Test
    void eggSeparationKeepsThreeActualOutputsAndDoesNotInventSqueezerRoute() {
        // Food314-315: output order white/yolk/shell; absent Birb shell falls back to bone meal.
        // Wrong map reuse, dropping the shell, or converting the item to a fake material breaks this.
        var egg = new RecipeItemStack(NamespacedId.parse("minecraft:egg"), 1,
            Set.of(NamespacedId.parse("gt6modern:legacy_oredict/item_egg")), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
        var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(egg)));
        for (boolean centrifugal : List.of(false, true)) {
            var recipe = index.find(centrifugal ? StarterRecipeMaps.CENTRIFUGE : StarterRecipeMaps.JUICER,
                List.of(egg), List.of(), centrifugal ? StarterEnergyTypes.KINETIC_ROTATION
                    : StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow().recipe();
            assertEquals(List.of(NamespacedId.parse("gt6modern:standalone_multi_item_food_1074"),
                NamespacedId.parse("gt6modern:standalone_multi_item_food_1073"),
                NamespacedId.parse("minecraft:bone_meal")),
                recipe.itemOutputs().stream().map(RecipeItemStack::itemId).toList());
            assertEquals(List.of(1L, 1L, 1L),
                recipe.itemOutputs().stream().map(RecipeItemStack::itemCount).toList());
            assertEquals(centrifugal ? 64 : 16, recipe.durationTicks());
            assertTrue(recipe.fluidInputs().isEmpty());
            assertTrue(recipe.fluidOutputs().isEmpty());
        }
        assertTrue(index.find(StarterRecipeMaps.SQUEEZER, List.of(egg), List.of(),
            StarterEnergyTypes.KINETIC_PUSH, 16).isEmpty());
    }

    @Test
    void vanillaEggKeepsGeothermalBathAndSteamAutoclaveBranches() {
        // Food312-313 are the clean-install boiling branches. Optional hot-water
        // aliases remain deferred, but geothermal water and steam are present.
        var egg = new RecipeItemStack(NamespacedId.parse("minecraft:egg"), 1,
            Set.of(FoodCropRuleCatalog.tag("itemEgg")), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
        var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(egg)));
        var bath = index.find(StarterRecipeMaps.BATH, List.of(egg),
            List.of(new FluidVolume(FluidId.gt6Modern("watergeothermal"), 100)),
            StarterEnergyTypes.ELECTRICITY, 0).orElseThrow().recipe();
        assertEquals(List.of(new FluidVolume(FluidId.parse("minecraft:water"), 100)), bath.fluidOutputs());
        assertEquals(List.of(NamespacedId.parse("gt6modern:standalone_multi_item_food_1060"),
            NamespacedId.parse("minecraft:bone_meal")),
            bath.itemOutputs().stream().map(RecipeItemStack::itemId).toList());
        assertEquals(128, bath.durationTicks());

        var autoclave = index.find(StarterRecipeMaps.AUTOCLAVE, List.of(egg),
            List.of(new FluidVolume(FluidId.gt6Modern("steam"), 800)),
            StarterEnergyTypes.ELECTRICITY, 0).orElseThrow().recipe();
        assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("distilled_water"), 5)),
            autoclave.fluidOutputs());
        assertEquals(bath.itemOutputs(), autoclave.itemOutputs());
        assertEquals(128, autoclave.durationTicks());
    }
}
