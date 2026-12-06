// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodCropPackingRuleCatalog} (zero test references): the twenty Crops
 * compact/unpack calls, driven through the real registration listeners. */
class FoodCropPackingRuleCatalogTest {
    private static RecipeItemStack registration(String itemPath, String legacyName, NamespacedId... extraTags) {
        var tags = new java.util.HashSet<NamespacedId>(List.of(extraTags));
        tags.add(FoodCropRuleCatalog.tag(legacyName));
        return new RecipeItemStack(NamespacedId.parse(itemPath), 1, tags, Map.of(),
                RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static Map<RecipeId, UniversalProcessingRecipe> run(RecipeItemStack stack) {
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodCropPackingRuleCatalog.append(List.of(stack), recipes, sources);
        return recipes;
    }

    private static UniversalProcessingRecipe onMap(Map<RecipeId, UniversalProcessingRecipe> recipes, RecipeMapId map) {
        return recipes.values().stream().filter(recipe -> recipe.recipeMapId().equals(map))
                .findFirst().orElseThrow(() -> new AssertionError("missing " + map));
    }

    @Test
    void packingProducesBoxinatorAndCompressorWithBaleOutput() {
        var recipes = run(registration("gt6modern:crop_rice_item", "cropRice"));
        assertEquals(2, recipes.size(), "a pack row feeds both Boxinator and Compressor");
        for (var recipe : recipes.values()) {
            assertEquals(1, recipe.itemOutputs().size());
            assertEquals(NamespacedId.parse("gt6modern:bale_crop"), recipe.itemOutputs().get(0).itemId());
            assertEquals(1L, recipe.itemOutputs().get(0).itemCount());
            assertEquals(Map.of(NamespacedId.parse("minecraft:block_state"), "{\"variant\":\"3\"}"),
                    recipe.itemOutputs().get(0).components());
            assertEquals(List.of(10000), recipe.outputChances());
            assertEquals(16L, recipe.durationTicks());
            assertEquals(16L, recipe.energy().unitsPerTick());
            assertTrue(recipe.id().value().path().contains("f05_crop_l163_"), recipe.id().value().path());
        }
        assertEquals(9, onMap(recipes, StarterRecipeMaps.BOXINATOR).selector());
        assertEquals(0, onMap(recipes, StarterRecipeMaps.COMPRESSOR).selector());
    }

    @Test
    void unpackingProducesOnlyUnboxinatorWithNineFood() {
        var recipes = run(registration("gt6modern:bale_grass", "baleGrass"));
        assertEquals(1, recipes.size());
        var recipe = onMap(recipes, StarterRecipeMaps.UNBOXINATOR);
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_12000"),
                recipe.itemOutputs().get(0).itemId());
        assertEquals(9L, recipe.itemOutputs().get(0).itemCount());
        assertEquals(0, recipe.selector());
        assertEquals(16L, recipe.durationTicks());
    }

    @Test
    void dustTaggedPackingInputsAreSkipped() {
        var recipes = run(registration("gt6modern:crop_rice_dust", "cropRice",
                NamespacedId.parse("gt6modern:forms/dust")));
        assertEquals(0, recipes.size());
    }
}
