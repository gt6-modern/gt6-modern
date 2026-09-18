// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodCropFlowerExtractionRuleTest {
    @Test
    void cerublossomKeepsBlueFlowerDyeAmountsAndPlantRemainChances() {
        // Crops52-53: DYE_FLUIDS_FLOWER entries are one material L=144 mB;
        // the Squeezer doubles it and keeps the distinct 2000/3000 chances.
        var flower = item("example:cerublossom", "flowerCerublossom");
        var index = new UniversalRecipeIndex(FoodCropRuleCatalog.expand(List.of(flower)));
        assertFlower(index, flower, StarterRecipeMaps.SQUEEZER, "dye_flower_blue", 288, 2000);
        assertFlower(index, flower, StarterRecipeMaps.JUICER, "dye_flower_blue", 144, 3000);
    }

    @Test
    void shimmerleafKeepsMercuryUnitAndPlantRemainChances() {
        // Crops69-70: MT.Hg.liquid(U,F) is one material unit = 144 mB.
        var flower = item("example:shimmerleaf", "flowerShimmerleaf");
        var index = new UniversalRecipeIndex(FoodCropRuleCatalog.expand(List.of(flower)));
        assertFlower(index, flower, StarterRecipeMaps.SQUEEZER, "mercury", 144, 2000);
        assertFlower(index, flower, StarterRecipeMaps.JUICER, "mercury", 144, 3000);
    }

    private static void assertFlower(UniversalRecipeIndex index, RecipeItemStack input,
            RecipeMapId map, String fluid, long amount, int chance) {
        var recipe = index.find(map, List.of(input), List.of(),
            StarterEnergyTypes.KINETIC_PUSH, 16).orElseThrow().recipe();
        assertEquals(16, recipe.durationTicks());
        assertEquals(List.of(new FluidVolume(FluidId.gt6Modern(fluid), amount)), recipe.fluidOutputs());
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_12100"),
            recipe.itemOutputs().getFirst().itemId());
        assertEquals(List.of(chance), recipe.outputChances());
    }

    private static RecipeItemStack item(String id, String sourceName) {
        return new RecipeItemStack(NamespacedId.parse(id), 1,
            Set.of(FoodCropRuleCatalog.tag(sourceName)), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
