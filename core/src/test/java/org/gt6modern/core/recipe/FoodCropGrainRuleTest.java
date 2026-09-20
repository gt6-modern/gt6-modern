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
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodCropGrainRuleTest {
    @Test
    void actualRiceReplaysAllFourWatersForMashAndReturnsDryGrassWhenDried() {
        var rice = new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_food_12007"),
            1, Set.of(NamespacedId.parse("gt6modern:legacy_oredict/crop_rice")),
            Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        var index = new UniversalRecipeIndex(FoodCropRuleCatalog.expand(List.of(rice)));
        for (String water : List.of("minecraft:water", "gt6modern:potion_mineralwater",
                "gt6modern:distilled_water", "gt6modern:spectral_dew")) {
            var match = index.find(StarterRecipeMaps.MIXER, List.of(rice),
                List.of(new FluidVolume(FluidId.parse(water), 250)), StarterEnergyTypes.ELECTRICITY, 16);
            assertTrue(match.isPresent(), "Crops160 rice mash source water missing: " + water);
            assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("ricewater"), 250)),
                match.orElseThrow().recipe().fluidOutputs());
        }
        var dried = index.find(StarterRecipeMaps.DRYING, List.of(rice), List.of(),
            StarterEnergyTypes.HEAT, 16).orElseThrow().recipe();
        assertEquals(40, dried.durationTicks());
        assertEquals(List.of(new FluidVolume(FluidId.gt6Modern("distilled_water"), 20)), dried.fluidOutputs());
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_12001"),
            dried.itemOutputs().getFirst().itemId());
    }
}
