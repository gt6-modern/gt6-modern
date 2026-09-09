// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodCropBiomassRuleTest {
    @Test
    void riceBiomassUsesPerItemDivisionAndSpecialGoldenJuiceYields() {
        // Crops162 supplies size9; RM688-699 consumes one and divides source amounts/duration.
        // Treating size9 as the consumed count, ignoring golden exceptions, or selecting
        // fallback biomass despite Loader_Fluids84's base ic2biomass registration breaks this.
        var rice = new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_food_12007"),
            1, Set.of(NamespacedId.parse("gt6modern:legacy_oredict/crop_rice")),
            Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        var index = new UniversalRecipeIndex(FoodCropRuleCatalog.expand(List.of(rice)));
        String[] fluids = {"minecraft:water", "gt6modern:potion_idunsapplejuice",
            "gt6modern:potion_goldenapplejuice", "gt6modern:goldencarrotjuice"};
        int[] outputAmounts = {120, 23400, 3240, 720};
        int[] ticks = {28, 7, 7, 7};
        for (int row = 0; row < fluids.length; row++) {
            var fluid = FluidId.parse(fluids[row]);
            var recipe = index.find(StarterRecipeMaps.FERMENTER, List.of(rice),
                List.of(new FluidVolume(fluid, 120)), StarterEnergyTypes.HEAT, 16).orElseThrow().recipe();
            assertEquals(1, recipe.itemInputs().getFirst().itemCount());
            assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("ic2biomass"), outputAmounts[row])), recipe.fluidOutputs());
            assertEquals(ticks[row], recipe.durationTicks());
            assertTrue(recipe.itemOutputs().isEmpty());
            assertTrue(index.find(StarterRecipeMaps.FERMENTER, List.of(rice),
                List.of(new FluidVolume(fluid, 119)), StarterEnergyTypes.HEAT, 16).isEmpty());
        }
    }
}
