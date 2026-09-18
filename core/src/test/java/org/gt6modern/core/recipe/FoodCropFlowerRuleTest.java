// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.recipe.rule.FoodMaterialItems;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodCropFlowerRuleTest {
    @Test
    void sourceTwoFlowerListenerRequiresBothActualFlowersAndBothDusts() {
        // Crops49: the two-name listener emits a four-item recipe, not an either-tag recipe.
        // Both flowers are GT's existing source items; no external Ars Magica item is invented.
        var blue = flower(12010, "flower_cerublossom");
        var yellow = flower(12011, "flower_desert_nova");
        var ash = FoodMaterialItems.resolve(MaterialId.gt6Modern("arcane_ashes"), "dust", 1).orElseThrow();
        var vinteum = FoodMaterialItems.resolve(MaterialId.gt6Modern("vinteum"), "dust", 1).orElseThrow();
        var index = new UniversalRecipeIndex(FoodCropRuleCatalog.expand(List.of(blue, yellow)));
        var recipe = index.find(StarterRecipeMaps.MIXER, List.of(blue, yellow, ash, vinteum), List.of(),
            StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
        assertEquals(16, recipe.durationTicks());
        assertEquals(4, recipe.itemInputs().size());
        assertEquals("\"gt6modern:vinteum_purified\"", recipe.itemOutputs().getFirst().components()
            .get(NamespacedId.parse("gt6modern:material_id")));
        assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
        assertTrue(index.find(StarterRecipeMaps.MIXER, List.of(blue, ash, vinteum), List.of(),
            StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
        assertTrue(new UniversalRecipeIndex(FoodCropRuleCatalog.expand(List.of(blue)))
            .find(StarterRecipeMaps.MIXER, List.of(blue, yellow, ash, vinteum), List.of(),
                StarterEnergyTypes.ELECTRICITY, 16).isEmpty());
    }

    @Test
    void cinderpearlKeepsAllFourBlazePowderMachineRoutes() {
        // Crops62-65: the same concrete flower reaches four distinct maps.
        // The optional IC2 extractor helper is not used as a replacement.
        var flower = flower(12012, "flower_cinderpearl");
        var index = new UniversalRecipeIndex(FoodCropRuleCatalog.expand(List.of(flower)));
        for (var map : List.of(StarterRecipeMaps.SQUEEZER, StarterRecipeMaps.JUICER,
                StarterRecipeMaps.SHREDDER, StarterRecipeMaps.MORTAR)) {
            var energy = map.equals(StarterRecipeMaps.SHREDDER)
                ? StarterEnergyTypes.KINETIC_ROTATION : StarterEnergyTypes.KINETIC_PUSH;
            var recipe = index.find(map, List.of(flower), List.of(), energy, 16).orElseThrow().recipe();
            assertEquals(16, recipe.durationTicks());
            assertEquals(NamespacedId.parse("minecraft:blaze_powder"), recipe.itemOutputs().getFirst().itemId());
            assertEquals(1, recipe.itemOutputs().getFirst().itemCount());
            assertTrue(recipe.fluidOutputs().isEmpty());
        }
    }

    private static RecipeItemStack flower(int id, String tag) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_food_" + id), 1,
            Set.of(NamespacedId.parse("gt6modern:legacy_oredict/" + tag)), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
