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

/** Direct coverage for {@link FoodFlowerRuleCatalog} (zero test references): the Crops flower
 * machine routes beyond the paired-flower rule, driven through the real registration listeners. */
class FoodFlowerRuleCatalogTest {
    private static Map<RecipeId, UniversalProcessingRecipe> run(String legacyName) {
        var stack = new RecipeItemStack(NamespacedId.parse("gt6modern:custom_flower_item"), 1,
                Set.of(FoodCropRuleCatalog.tag(legacyName)), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodFlowerRuleCatalog.append(List.of(stack), recipes, sources);
        return recipes;
    }

    @Test
    void cinderpearlFeedsFourMachineRoutes() {
        var recipes = run("flowerCinderpearl");
        assertEquals(4, recipes.size(), "squeezer, juicer, shredder and mortar");
        long squeezers = recipes.values().stream()
                .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.SQUEEZER)).count();
        long juicers = recipes.values().stream()
                .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.JUICER)).count();
        long shredders = recipes.values().stream()
                .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.SHREDDER)).count();
        long mortars = recipes.values().stream()
                .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.MORTAR)).count();
        assertEquals(1, squeezers);
        assertEquals(1, juicers);
        assertEquals(1, shredders);
        assertEquals(1, mortars);
    }

    @Test
    void eachCinderpearlRouteYieldsOneBlazePowder() {
        for (var recipe : run("flowerCinderpearl").values()) {
            assertEquals(1, recipe.itemInputs().size());
            assertEquals(1, recipe.itemOutputs().size());
            assertEquals(NamespacedId.parse("minecraft:blaze_powder"),
                    recipe.itemOutputs().get(0).itemId());
            assertEquals(1L, recipe.itemOutputs().get(0).itemCount());
            assertEquals(List.of(10000), recipe.outputChances());
            assertEquals(16L, recipe.durationTicks());
            assertEquals(16L, recipe.energy().unitsPerTick());
            assertTrue(recipe.id().value().path().contains("f05_crops_l"), recipe.id().value().path());
        }
    }

    @Test
    void cerublossomDoesNotTriggerTheCinderpearlRoutes() {
        var recipes = run("flowerCerublossom");
        for (String marker : List.of("f05_crops_l62", "f05_crops_l63", "f05_crops_l64", "f05_crops_l65")) {
            assertTrue(recipes.keySet().stream()
                            .noneMatch(id -> id.value().path().contains(marker)),
                    "no cinderpearl route may fire for another flower: " + marker);
        }
    }
}
