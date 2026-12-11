// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodCropRemainingDirectRuleCatalog} (zero test references): the
 * remaining direct Crops registrations after the helper/extraction catalogs. */
class FoodCropRemainingDirectRuleCatalogTest {
    private static Map<RecipeId, UniversalProcessingRecipe> run(String legacyName) {
        var stack = new RecipeItemStack(NamespacedId.parse("gt6modern:custom_remaining_item"), 1,
                Set.of(FoodCropRuleCatalog.tag(legacyName)), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodCropRemainingDirectRuleCatalog.append(List.of(stack), recipes, sources);
        return recipes;
    }

    private static UniversalProcessingRecipe at(Map<RecipeId, UniversalProcessingRecipe> recipes, String marker) {
        return recipes.entrySet().stream().filter(entry -> entry.getKey().value().path().contains(marker))
                .map(Map.Entry::getValue).findFirst()
                .orElseThrow(() -> new AssertionError("missing row " + marker));
    }

    @Test
    void baleGrassDryingRowIsPinned() {
        var bale = at(run("baleGrass"), "f05_crop_l121");
        assertEquals(StarterRecipeMaps.DRYING, bale.recipeMapId());
        assertEquals(1, bale.itemInputs().size());
        assertTrue(bale.itemInputs().get(0).selector() instanceof RecipeItemSelector.Item);
        assertEquals(NamespacedId.parse("gt6modern:custom_remaining_item"),
            ((RecipeItemSelector.Item) bale.itemInputs().get(0).selector()).itemId());
        assertEquals(1L, bale.itemInputs().get(0).itemCount(), "one bale per drying");
        assertEquals(1, bale.itemOutputs().size());
        assertEquals(NamespacedId.parse("gt6modern:bale_grass"), bale.itemOutputs().get(0).itemId());
        assertEquals(Map.of(NamespacedId.parse("minecraft:block_state"), "{\"variant\":\"1\"}"),
                bale.itemOutputs().get(0).components());
        assertEquals(List.of(10000), bale.outputChances());
        assertEquals(1, bale.fluidOutputs().size());
        assertEquals(FluidId.gt6Modern("distilled_water"), bale.fluidOutputs().get(0).fluidId());
        assertEquals(180L, bale.fluidOutputs().get(0).amountMb());
        assertEquals(360L, bale.durationTicks());
        assertEquals(StarterEnergyTypes.HEAT, bale.energy().energyType(), "drying runs on heat");
        assertEquals(16L, bale.energy().unitsPerTick());
    }

    @Test
    void itemGrassDryingRowIsPinned() {
        var grass = at(run("itemGrass"), "f05_crop_l138");
        assertEquals(StarterRecipeMaps.DRYING, grass.recipeMapId());
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_12001"),
                grass.itemOutputs().get(0).itemId());
        assertEquals(List.of(10000), grass.outputChances());
        assertEquals(FluidId.gt6Modern("distilled_water"), grass.fluidOutputs().get(0).fluidId());
        assertEquals(20L, grass.fluidOutputs().get(0).amountMb());
        assertEquals(40L, grass.durationTicks());
        assertEquals(1, grass.itemInputs().size());
        assertEquals(1L, grass.itemInputs().get(0).itemCount(), "one item per drying");
        assertEquals(NamespacedId.parse("gt6modern:custom_remaining_item"),
            ((RecipeItemSelector.Item) grass.itemInputs().get(0).selector()).itemId());
        assertEquals(StarterEnergyTypes.HEAT, grass.energy().energyType(),
            "the 16 HU/t requirement is the heat family");
        assertEquals(16L, grass.energy().unitsPerTick());
    }

    @Test
    void unrelatedTagDoesNotTriggerTheDryingRows() {
        var recipes = run("cropRice");
        for (String marker : List.of("f05_crop_l121", "f05_crop_l138")) {
            assertTrue(recipes.keySet().stream().noneMatch(id -> id.value().path().contains(marker)),
                    "cropRice must not trigger either direct drying row: " + marker);
        }
    }
}
