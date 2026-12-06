// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodCropExtractionFallbackRuleCatalog} (zero test references): the
 * Crops extraction, fallback and distillation routes, driven through the real registration path. */
class FoodCropExtractionFallbackRuleCatalogTest {
    private static Map<RecipeId, UniversalProcessingRecipe> run(String legacyName) {
        var stack = new RecipeItemStack(NamespacedId.parse("gt6modern:custom_crop_item"), 1,
                Set.of(FoodCropRuleCatalog.tag(legacyName)), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodCropExtractionFallbackRuleCatalog.append(List.of(stack), recipes, sources);
        return recipes;
    }

    private static UniversalProcessingRecipe at(Map<RecipeId, UniversalProcessingRecipe> recipes, String marker) {
        return recipes.entrySet().stream().filter(entry -> entry.getKey().value().path().contains(marker))
                .map(Map.Entry::getValue).findFirst()
                .orElseThrow(() -> new AssertionError("missing row " + marker));
    }

    @Test
    void flaxYieldsTheSqueezerAndJuicerExtractionPair() {
        var recipes = run("cropFlax");
        assertEquals(2, recipes.size());
        UniversalProcessingRecipe squeezer = at(recipes, "f05_crop_l318");
        UniversalProcessingRecipe juicer = at(recipes, "f05_crop_l319");
        assertEquals(StarterRecipeMaps.SQUEEZER, squeezer.recipeMapId());
        assertEquals(StarterRecipeMaps.JUICER, juicer.recipeMapId());
        assertEquals(FluidId.gt6Modern("lubricant"), squeezer.fluidOutputs().get(0).fluidId());
        assertEquals(30L, squeezer.fluidOutputs().get(0).amountMb());
        assertEquals(20L, juicer.fluidOutputs().get(0).amountMb());
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_12100"),
                squeezer.itemOutputs().get(0).itemId());
        assertEquals(List.of(3000), squeezer.outputChances());
        assertEquals(List.of(4000), juicer.outputChances());
        assertEquals(16L, squeezer.durationTicks());
        assertEquals(16L, squeezer.energy().unitsPerTick());
    }

    @Test
    void ivyAddsTheUnconditionalDistillationRoute() {
        var recipes = run("cropIvy");
        assertEquals(3, recipes.size(), "squeezer, juicer and distillation");
        UniversalProcessingRecipe distillation = at(recipes, "f05_crop_l338");
        assertEquals(StarterRecipeMaps.DISTILLERY, distillation.recipeMapId());
        assertEquals(1, distillation.fluidInputs().size());
        assertEquals(FluidId.gt6Modern("potion_awkward"), distillation.fluidInputs().get(0).fluidId());
        assertEquals(750L, distillation.fluidInputs().get(0).amountMb());
        assertEquals(FluidId.gt6Modern("potion_poison"), distillation.fluidOutputs().get(0).fluidId());
        assertEquals(48L, distillation.durationTicks());
    }

    @Test
    void unrelatedTagDoesNotTriggerTheseRoutes() {
        var recipes = run("cropRice");
        for (String marker : List.of("f05_crop_l318", "f05_crop_l319", "f05_crop_l338")) {
            assertTrue(recipes.keySet().stream().noneMatch(id -> id.value().path().contains(marker)),
                    "cropRice must not trigger any of the flax/ivy routes: " + marker);
        }
    }
}
