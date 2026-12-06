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
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodIngredientMillingRuleCatalog} (zero test references): the
 * Food125/126 ingredient shredder+mortar pair and its full dust-based prefix guard. */
class FoodIngredientMillingRuleCatalogTest {
    private static RecipeItemStack registration(String itemId, String tagName, NamespacedId... extraTags) {
        var tags = new java.util.HashSet<NamespacedId>(List.of(extraTags));
        tags.add(FoodCropRuleCatalog.tag(tagName));
        return new RecipeItemStack(NamespacedId.parse(itemId), 1,
                tags, Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static Map<RecipeId, UniversalProcessingRecipe> run(RecipeItemStack stack) {
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodIngredientMillingRuleCatalog.append(List.of(stack), recipes, sources);
        return recipes;
    }

    @Test
    void vanillaIngredientProducesShredderAndMortar() {
        var recipes = run(registration("gt6modern:custom_vanilla_item", "foodVanilla"));
        assertEquals(2, recipes.size(), "one ingredient row yields the shredder and mortar pair");
        long shredders = recipes.values().stream()
                .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.SHREDDER)).count();
        long mortars = recipes.values().stream()
                .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.MORTAR)).count();
        assertEquals(1, shredders);
        assertEquals(1, mortars);
        for (var recipe : recipes.values()) {
            assertEquals(1, recipe.itemInputs().size());
            assertEquals(1, recipe.itemOutputs().size());
            assertEquals("gt6modern", recipe.itemOutputs().get(0).itemId().namespace());
            assertEquals(List.of(10000), recipe.outputChances());
            assertEquals(16L, recipe.durationTicks());
            assertEquals(16L, recipe.energy().unitsPerTick());
        }
        assertTrue(recipes.keySet().stream().anyMatch(id -> id.value().path().contains("f05_food_l125_")));
        assertTrue(recipes.keySet().stream().anyMatch(id -> id.value().path().contains("f05_food_l126_")));
    }

    @Test
    void nativeDustIsSkipped() {
        var recipes = run(registration("minecraft:gunpowder", "foodVanilla"));
        assertEquals(0, recipes.size(), "native dusts must not be milled by the ingredient handler");
    }

    @Test
    void dustShapedInputsAreSkipped() {
        assertEquals(0, run(registration("gt6modern:form_dust", "foodVanilla")).size(),
                "a gt6modern:form_dust item must not be milled by the ingredient handler");
        assertEquals(0, run(registration("gt6modern:custom_dust_tagged", "foodVanilla",
                NamespacedId.parse("gt6modern:forms/dust"))).size(),
                "a gt6modern:forms/dust tag must not be milled by the ingredient handler");
    }
}