// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodBaleUnpackingRuleTest {
    @Test
    void everyOwnedBaleVarietyUnpacksToItsOwnNineSourceCrops() {
        // Crops89/100/111/123/169/185/219/235 and RM233-236.
        String[] names = {"baleRye", "baleOats", "baleBarley", "baleRice",
            "baleGrass", "baleGrassDry", "baleGrassMoldy", "baleGrassRotten"};
        int[] outputs = {12004, 12005, 12006, 12007, 12000, 12001, 12002, 12003};
        var inputs = new java.util.ArrayList<RecipeItemStack>();
        for (int index = 0; index < names.length; index++) {
            var components = Map.of(NamespacedId.parse("minecraft:block_state"),
                "{\"variant\":\"" + (index % 4) + "\"}");
            inputs.add(new RecipeItemStack(NamespacedId.parse(index < 4 ? "gt6modern:bale_crop" : "gt6modern:bale_grass"),
                1, Set.of(FoodCropRuleCatalog.tag(names[index])), components,
                new RecipeComponentPatch(components, Set.of()), Optional.empty()));
        }
        var recipes = new UniversalRecipeIndex(FoodCropRuleCatalog.expand(inputs));
        for (int index = 0; index < names.length; index++) {
            var recipe = recipes.find(StarterRecipeMaps.UNBOXINATOR, List.of(inputs.get(index)), List.of(),
                StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
            assertEquals(16, recipe.durationTicks());
            assertEquals(1, recipe.itemOutputs().size());
            assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + outputs[index]),
                recipe.itemOutputs().getFirst().itemId());
            assertEquals(9, recipe.itemOutputs().getFirst().itemCount());
        }
    }
}
