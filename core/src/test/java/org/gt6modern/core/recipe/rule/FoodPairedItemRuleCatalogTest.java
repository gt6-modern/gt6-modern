// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodPairedItemRuleCatalog} (zero test references): the three source
 * TwoNames item recipes. Both registered names are required, so each configured pair is driven with
 * both names present and with either name alone. */
class FoodPairedItemRuleCatalogTest {

    private static void assertInput(UniversalProcessingRecipe recipe, int index, String itemId,
            long count, Map<NamespacedId, String> components, String what) {
        var selector = recipe.itemInputs().get(index).selector();
        assertTrue(selector instanceof RecipeItemSelector.Item, what);
        var item = (RecipeItemSelector.Item) selector;
        assertEquals(NamespacedId.parse(itemId), item.itemId(), what);
        assertEquals(count, recipe.itemInputs().get(index).itemCount(), what);
        assertEquals(components, item.components(), what);
    }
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
    void everyFoodPairCarriesItsExactTuple() {
        assertFoodPair("f05_paired_food_l255", "standalone_multi_item_food_32004");
        assertFoodPair("f05_paired_food_l259", "standalone_multi_item_food_32005");
    }

    private static void assertFoodPair(String marker, String outputPath) {
        var recipes = run("Food", "foodSugarDough",
            marker.endsWith("l255") ? "foodRaisins" : "foodChocolateraisins");
        var recipe = at(recipes, marker);
        String where = marker;
        assertEquals(StarterRecipeMaps.MIXER, recipe.recipeMapId(), where);
        assertEquals(2, recipe.itemInputs().size(), where);
        assertEquals(NamespacedId.parse("gt6modern:custom_pair_item_0"),
            ((org.gt6modern.core.recipe.RecipeItemSelector.Item)
                recipe.itemInputs().get(0).selector()).itemId(), where + " first input");
        assertEquals(NamespacedId.parse("gt6modern:custom_pair_item_1"),
            ((org.gt6modern.core.recipe.RecipeItemSelector.Item)
                recipe.itemInputs().get(1).selector()).itemId(), where + " second input");
        assertEquals(1L, recipe.itemInputs().get(0).itemCount(), where);
        assertEquals(1L, recipe.itemInputs().get(1).itemCount(), where);
        assertEquals(1, recipe.itemOutputs().size(), where);
        assertEquals(NamespacedId.parse("gt6modern:" + outputPath),
            recipe.itemOutputs().get(0).itemId(), where + " output");
        assertEquals(1L, recipe.itemOutputs().get(0).itemCount(), where + " output count");
        assertEquals(List.of(10000), recipe.outputChances(), where);
        assertEquals(16L, recipe.durationTicks(), where);
        assertEquals(StarterEnergyTypes.ELECTRICITY, recipe.energy().energyType(), where);
        assertEquals(16L, recipe.energy().unitsPerTick(), where);
    }

    @Test
    void cropsFlowerPairCarriesItsExactTuple() {
        var recipe = at(run("Crops", "flowerCerublossom", "flowerDesertNova"), "f05_paired_crops_l49");
        assertEquals(StarterRecipeMaps.MIXER, recipe.recipeMapId());
        assertEquals(4, recipe.itemInputs().size(), "two flowers plus arcane ash and vinteum dust");
        // Loader_Recipes_Crops.java:48-49: both flowers, one Arcane Ash dust, one Vinteum dust.
        assertInput(recipe, 0, "gt6modern:custom_pair_item_0", 1L, Map.of(), "first flower");
        assertInput(recipe, 1, "gt6modern:custom_pair_item_1", 1L, Map.of(), "second flower");
        assertInput(recipe, 2, "gt6modern:form_dust", 1L,
            Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:arcane_ashes\""),
            "arcane ash dust");
        assertInput(recipe, 3, "gt6modern:form_dust", 1L,
            Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:vinteum\""),
            "vinteum dust");
        assertTrue(recipe.fluidInputs().isEmpty(), "the crop pair consumes no fluid");
        assertTrue(recipe.fluidOutputs().isEmpty(), "the crop pair produces no fluid");
        assertEquals(1, recipe.itemOutputs().size());
        var output = recipe.itemOutputs().get(0);
        // Literal identity, not FoodMaterialItems.resolve(...): production uses the same resolver,
        // so re-resolving here could not catch a wrong output.
        assertEquals(NamespacedId.parse("gt6modern:form_dust"), output.itemId());
        assertEquals(Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:vinteum_purified\""),
            output.components());
        assertEquals(1L, output.itemCount());
        assertEquals(List.of(10000), recipe.outputChances());
        assertEquals(16L, recipe.durationTicks());
        assertEquals(16L, recipe.energy().unitsPerTick());
    }

    @Test
    void aSingleNameNeverPairs() {
        assertEquals(0, run("Food", "foodSugarDough").size(), "first name alone must not pair");
        assertEquals(0, run("Food", "foodRaisins").size(), "second name alone must not pair");
        assertEquals(0, run("Food", "foodChocolateraisins").size(),
            "L259 second name alone must not pair either");
        assertEquals(0, run("Crops", "flowerCerublossom").size());
        assertEquals(0, run("Crops", "flowerDesertNova").size());
    }
}
