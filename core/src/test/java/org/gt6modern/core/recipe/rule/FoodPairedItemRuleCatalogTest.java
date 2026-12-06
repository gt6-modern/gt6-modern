// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

/** Direct coverage for {@link FoodPairedItemRuleCatalog} (zero test references): the three source
 * TwoNames item recipes. Both registered names are required, so one tagged stack per name drives a
 * recipe through the real `listenTwo` path. */
class FoodPairedItemRuleCatalogTest {
    private static RecipeItemStack registration(String itemPath, String legacyName) {
        return new RecipeItemStack(NamespacedId.parse(itemPath), 1,
                Set.of(FoodCropRuleCatalog.tag(legacyName)), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static Map<RecipeId, UniversalProcessingRecipe> run(String loader) {
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodPairedItemRuleCatalog.append(loader,
                List.of(registration("gt6modern:custom_dough_item", "foodSugarDough"),
                        registration("gt6modern:custom_raisins_item", "foodRaisins")),
                recipes, sources);
        return recipes;
    }

    @Test
    void sugarDoughAndRaisinsMakeAFoodMixerRecipe() {
        var recipes = run("Food");
        assertFalse(recipes.isEmpty(), "the two names must pair into a recipe");
        for (var recipe : recipes.values()) {
            assertEquals(StarterRecipeMaps.MIXER, recipe.recipeMapId());
            assertEquals(2, recipe.itemInputs().size());
            assertEquals(1, recipe.itemOutputs().size());
            assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_32004"),
                    recipe.itemOutputs().get(0).itemId());
            assertEquals(1L, recipe.itemOutputs().get(0).itemCount());
            assertEquals(List.of(10000), recipe.outputChances());
            assertEquals(16L, recipe.durationTicks());
            assertEquals(16L, recipe.energy().unitsPerTick());
            assertTrue(recipe.id().value().path().contains("f05_paired_food_l255_event_"),
                    recipe.id().value().path());
        }
    }

    @Test
    void rowsAreFilteredByLoader() {
        assertEquals(0, run("Crops").size(), "the sugar-dough pair belongs to the Food loader");
    }
}
