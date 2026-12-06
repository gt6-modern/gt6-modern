// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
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
 * TwoNames item recipes. Both registered names are required, so each configured pair is driven with
 * both names present and with either name alone. */
class FoodPairedItemRuleCatalogTest {
    private static RecipeItemStack registration(int index, String legacyName) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:custom_pair_item_" + index), 1,
                Set.of(FoodCropRuleCatalog.tag(legacyName)), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static Map<RecipeId, UniversalProcessingRecipe> run(String loader, String... legacyNames) {
        var stacks = new ArrayList<RecipeItemStack>();
        for (int index = 0; index < legacyNames.length; index++) {
            stacks.add(registration(index, legacyNames[index]));
        }
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodPairedItemRuleCatalog.append(loader, stacks, recipes, sources);
        return recipes;
    }

    private static UniversalProcessingRecipe at(Map<RecipeId, UniversalProcessingRecipe> recipes, String marker) {
        return recipes.entrySet().stream().filter(entry -> entry.getKey().value().path().contains(marker))
                .map(Map.Entry::getValue).findFirst()
                .orElseThrow(() -> new AssertionError("missing paired row " + marker));
    }

    @Test
    void bothFoodNamesMakeTheirPair() {
        var doughRaisins = at(run("Food", "foodSugarDough", "foodRaisins"), "f05_paired_food_l255");
        assertEquals(StarterRecipeMaps.MIXER, doughRaisins.recipeMapId());
        assertEquals(2, doughRaisins.itemInputs().size());
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_32004"),
                doughRaisins.itemOutputs().get(0).itemId());

        var doughChocolate = at(run("Food", "foodSugarDough", "foodChocolateraisins"),
                "f05_paired_food_l259");
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_32005"),
                doughChocolate.itemOutputs().get(0).itemId());
    }

    @Test
    void cropsFlowerPairIsDriven() {
        var recipes = run("Crops", "flowerCerublossom", "flowerDesertNova");
        assertFalse(recipes.isEmpty(), "both Crops names together must pair");
        at(recipes, "f05_paired_crops_l49");
    }

    @Test
    void aSingleNameNeverPairs() {
        assertEquals(0, run("Food", "foodSugarDough").size(), "first name alone must not pair");
        assertEquals(0, run("Food", "foodRaisins").size(), "second name alone must not pair");
        assertEquals(0, run("Crops", "flowerCerublossom").size());
        assertEquals(0, run("Crops", "flowerDesertNova").size());
    }
}