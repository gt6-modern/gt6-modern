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

/** Direct coverage for {@link FoodCropMillingRuleCatalog} (zero test references): the crop
 * mortarize listeners, exercised through the rice pair. One `cropRice`-tagged registration drives
 * the L161 mortar/shredder pair out of the eight calls; the other rows need their own registrations. */
class FoodCropMillingRuleCatalogTest {
    private static RecipeItemStack registration(String itemPath, Set<NamespacedId> extraTags) {
        var tags = new java.util.TreeSet<>(extraTags);
        tags.add(FoodCropRuleCatalog.tag("cropRice"));
        return new RecipeItemStack(NamespacedId.parse("gt6modern:" + itemPath), 1, tags, Map.of(),
                RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static Map<RecipeId, UniversalProcessingRecipe> run(RecipeItemStack stack) {
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodCropMillingRuleCatalog.append(List.of(stack), recipes, sources);
        return recipes;
    }

    @Test
    void riceCropProducesAMortarAndShredderPair() {
        var recipes = run(registration("crop_rice_item", Set.of()));
        assertEquals(2, recipes.size(), "one crop row yields the mortar and shredder pair");
        long mortars = recipes.values().stream()
                .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.MORTAR)).count();
        long shredders = recipes.values().stream()
                .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.SHREDDER)).count();
        assertEquals(1, mortars);
        assertEquals(1, shredders);
    }

    @Test
    void pairKeepsLineDurationKineticsAndBothOutputs() {
        var recipes = run(registration("crop_rice_item", Set.of()));
        for (UniversalProcessingRecipe recipe : recipes.values()) {
            assertTrue(recipe.id().value().path().contains("f05_crop_l161_"), recipe.id().value().path());
            assertEquals(1, recipe.itemInputs().size());
            assertEquals(64L, recipe.durationTicks());
            assertEquals(16L, recipe.energy().unitsPerTick());
            assertEquals(2, recipe.itemOutputs().size(), "dust plus the 12000 grass byproduct");
            assertEquals(List.of(10000, 10000), recipe.outputChances());
            assertTrue(recipe.itemOutputs().stream().anyMatch(output ->
                    output.itemId().equals(NamespacedId.parse(
                        "gt6modern:standalone_multi_item_food_12000"))),
                    "missing grass byproduct");
        }
    }

    @Test
    void dustTaggedRegistrationIsSkippedByTheGuard() {
        var recipes = run(registration("crop_rice_dust", Set.of(NamespacedId.parse("gt6modern:forms/dust"))));
        assertEquals(0, recipes.size(), "the dust guard must not mortarize dust inputs");
    }
}
