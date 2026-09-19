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

class FoodFishListenerRuleTest {
    @Test
    void unboundRawFishUsesTheSourceFallbackOnBothMachineBranches() {
        // Food400-413: a fish without OreDictItemData falls back to FishRaw1U
        // plus FishOil1U.  Squeezer keeps the full oil amount while Juicer
        // halves only the oil; both retain the solid fallback.
        var fish = item("example:raw_fish", "listAllfishraw");
        var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(fish)));
        for (boolean juicer : List.of(false, true)) {
            var recipe = index.find(juicer ? StarterRecipeMaps.JUICER : StarterRecipeMaps.SQUEEZER,
                List.of(fish), List.of(), StarterEnergyTypes.KINETIC_PUSH, 16)
                .orElseThrow().recipe();
            assertEquals(32, recipe.durationTicks());
            assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("fish_oil"), juicer ? 500 : 1000)),
                recipe.fluidOutputs());
            assertEquals(1, recipe.itemOutputs().size());
            assertEquals(NamespacedId.parse("gt6modern:form_dust"), recipe.itemOutputs().getFirst().itemId());
            assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
            assertEquals("\"gt6modern:fish_raw\"", recipe.itemOutputs().getFirst().componentPatch().added()
                .get(NamespacedId.parse("gt6modern:material_id")));
        }
    }

    @Test
    void meatSubstituteNeverGetsTheFishOilFallback() {
        var substitute = item("example:tofu_fish", "listAllfishraw", "listAllmeatsubstitute");
        var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(substitute)));
        assertTrue(index.find(StarterRecipeMaps.SQUEEZER, List.of(substitute), List.of(),
            StarterEnergyTypes.KINETIC_PUSH, 16).isEmpty());
        assertTrue(index.find(StarterRecipeMaps.JUICER, List.of(substitute), List.of(),
            StarterEnergyTypes.KINETIC_PUSH, 16).isEmpty());
    }

    private static RecipeItemStack item(String id, String... names) {
        return new RecipeItemStack(NamespacedId.parse(id), 1,
            java.util.Arrays.stream(names).map(FoodCropRuleCatalog::tag)
                .collect(java.util.stream.Collectors.toSet()),
            Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
