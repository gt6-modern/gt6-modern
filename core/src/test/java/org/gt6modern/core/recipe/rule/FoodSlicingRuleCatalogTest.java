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

/** Direct coverage for {@link FoodSlicingRuleCatalog} (zero test references): the Food/Crops
 * slicers, exercised through the potato rows. One `cropPotato`-tagged registration drives the
 * L807/L808 pair out of the sixteen calls; the other rows need their own registrations. */
class FoodSlicingRuleCatalogTest {
    private static RecipeItemStack potatoRegistration() {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:crop_potato_item"), 1,
                Set.of(FoodCropRuleCatalog.tag("cropPotato")), Map.of(),
                RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static Map<String, UniversalProcessingRecipe> run(String loader) {
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodSlicingRuleCatalog.append(loader, List.of(potatoRegistration()), recipes, sources);
        Map<String, UniversalProcessingRecipe> byPath = new LinkedHashMap<>();
        for (var entry : recipes.entrySet()) {
            byPath.put(entry.getKey().value().path(), entry.getValue());
        }
        return byPath;
    }

    private static UniversalProcessingRecipe at(Map<String, UniversalProcessingRecipe> byPath, String marker) {
        return byPath.entrySet().stream()
                .filter(entry -> entry.getKey().contains(marker))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing slicer row " + marker));
    }

    @Test
    void loaderFiltersTheRows() {
        assertEquals(0, run("Food").size(), "potato rows belong to the Crops loader");
        assertEquals(2, run("Crops").size(), "potato has a L807 and a L808 slicer call");
    }

    @Test
    void potatoRowsKeepMoldOutputCountAndKinetics() {
        Map<String, UniversalProcessingRecipe> crops = run("Crops");
        UniversalProcessingRecipe l807 = at(crops, "_l807_");
        assertEquals(StarterRecipeMaps.SLICER, l807.recipeMapId());
        assertEquals(16L, l807.durationTicks());
        assertEquals(16L, l807.energy().unitsPerTick());
        assertEquals(2, l807.itemInputs().size(), "crop plus physical nonconsuming mold");
        assertEquals(1, l807.itemOutputs().size());
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_9000"),
                l807.itemOutputs().get(0).itemId());
        assertEquals(1L, l807.itemOutputs().get(0).itemCount());
        assertEquals(List.of(10000), l807.outputChances());

        UniversalProcessingRecipe l808 = at(crops, "_l808_");
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_8000"),
                l808.itemOutputs().get(0).itemId());
        assertEquals(1L, l808.itemOutputs().get(0).itemCount());
    }

    @Test
    void everyRecipeIdNamesItsLoaderRowAndActualItem() {
        for (String id : run("Crops").keySet()) {
            assertTrue(id.startsWith("slicer/f05_crops_l"), id);
            assertTrue(id.contains("crop_potato"), id);
        }
    }
}
