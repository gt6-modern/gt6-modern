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
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodDoughRuleCatalog} (zero test references): the Food139-152
 * item-listener dough rows, driven through the real registration path. */
class FoodDoughRuleCatalogTest {
    private static Map<RecipeId, UniversalProcessingRecipe> run(String tagName) {
        var stack = new RecipeItemStack(NamespacedId.parse("gt6modern:custom_dough_item"), 1,
                Set.of(FoodCropRuleCatalog.tag(tagName)), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodDoughRuleCatalog.append(List.of(stack), recipes, sources);
        return recipes;
    }

    private static UniversalProcessingRecipe at(Map<RecipeId, UniversalProcessingRecipe> recipes, String marker) {
        return recipes.entrySet().stream().filter(entry -> entry.getKey().value().path().contains(marker))
                .map(Map.Entry::getValue).findFirst()
                .orElseThrow(() -> new AssertionError("missing dough row " + marker));
    }

    @Test
    void doughIsDrivenIntoTheRollingMillRing() {
        var recipes = run("foodDough");
        assertFalse(recipes.isEmpty());
        UniversalProcessingRecipe rolling = at(recipes, "f05_food_l139");
        assertEquals(StarterRecipeMaps.ROLLING_MILL, rolling.recipeMapId());
        assertEquals(1, rolling.itemInputs().size());
        assertEquals(1, rolling.itemOutputs().size());
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_4000"),
                rolling.itemOutputs().get(0).itemId());
        assertEquals(1L, rolling.itemOutputs().get(0).itemCount());
        assertEquals(List.of(10000), rolling.outputChances());
        assertEquals(16L, rolling.durationTicks());
        assertEquals(16L, rolling.energy().unitsPerTick());
    }

    @Test
    void pressRowsCarryTheirPhysicalMoldAndStackSize() {
        var recipes = run("foodDough");
        UniversalProcessingRecipe press2 = at(recipes, "f05_food_l147");
        assertEquals(StarterRecipeMaps.PRESS, press2.recipeMapId());
        assertEquals(2, press2.itemInputs().size(), "two dough plus one physical mold");
        assertEquals(32L, press2.durationTicks());
        assertEquals(2L, press2.itemInputs().get(0).itemCount(), "two dough units");
        assertEquals(new RecipeItemSelector.Item(NamespacedId.parse(
                "gt6modern:standalone_multi_item_technological_10802"), Map.of()),
                press2.itemInputs().get(1).selector(), "physical mold 10802");
        assertEquals(0L, press2.itemInputs().get(1).itemCount(), "the mold is not consumed");
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_6000"),
                press2.itemOutputs().get(0).itemId());
        assertEquals(16L, press2.energy().unitsPerTick());
    }

    @Test
    void otherDoughNameIsNotDrivenByTheDoughTag() {
        var sugarDoughRecipes = run("foodSugarDough");
        assertTrue(sugarDoughRecipes.keySet().stream()
                .noneMatch(id -> id.value().path().contains("f05_food_l139")),
                "foodSugarDough must not trigger the plain dough rolling-mill row");
    }
}
