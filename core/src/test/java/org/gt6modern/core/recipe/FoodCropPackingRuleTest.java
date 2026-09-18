// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodCropPackingRuleTest {
    @Test
    void ricePackingRetainsBaleVarietyAndLogicalNineSelectorWithoutASecondPhysicalItem() {
        // Crops163/RM253-257: nine rice, two machine maps, only Boxinator has ST.tag(9).
        var rice = rice(9);
        var index = new UniversalRecipeIndex(FoodCropRuleCatalog.expand(List.of(rice(1))));
        for (boolean boxinator : List.of(false, true)) {
            var map = boxinator ? StarterRecipeMaps.BOXINATOR : StarterRecipeMaps.COMPRESSOR;
            var energy = boxinator ? StarterEnergyTypes.ELECTRICITY : StarterEnergyTypes.KINETIC_PUSH;
            var recipe = index.find(map, boxinator ? 9 : 0, List.of(rice), List.of(), energy, 16)
                .orElseThrow().recipe();
            assertEquals(16, recipe.durationTicks());
            assertEquals(1, recipe.itemInputs().size());
            assertEquals(NamespacedId.parse("gt6modern:bale_crop"), recipe.itemOutputs().getFirst().itemId());
            assertEquals("{\"variant\":\"3\"}", recipe.itemOutputs().getFirst().componentPatch().added()
                .get(NamespacedId.parse("minecraft:block_state")));
            assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
            assertTrue(index.find(map, boxinator ? 9 : 0, List.of(rice(8)), List.of(), energy, 16).isEmpty());
        }
        assertTrue(index.find(StarterRecipeMaps.BOXINATOR, 0, List.of(rice), List.of(),
            StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
    }

    private static RecipeItemStack rice(int count) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_food_12007"), count,
            Set.of(NamespacedId.parse("gt6modern:legacy_oredict/crop_rice")), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
