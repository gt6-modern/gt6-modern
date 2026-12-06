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

/** Direct coverage for {@link FoodCropSeedRuleCatalog} (zero test references): the Crops L258-304
 * seed Squeezer/Juicer listeners, driven through the real registration path. */
class FoodCropSeedRuleCatalogTest {
    private static RecipeItemStack registration(String itemPath, String legacyName, NamespacedId... extraTags) {
        var tags = new java.util.TreeSet<NamespacedId>(List.of(extraTags));
        tags.add(FoodCropRuleCatalog.tag(legacyName));
        return new RecipeItemStack(NamespacedId.parse("gt6modern:" + itemPath), 1, tags, Map.of(),
                RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static Map<RecipeId, UniversalProcessingRecipe> run(RecipeItemStack stack) {
        Map<RecipeId, UniversalProcessingRecipe> recipes = new LinkedHashMap<>();
        Map<RecipeId, FoodRecipeSource> sources = new LinkedHashMap<>();
        FoodCropSeedRuleCatalog.append(List.of(stack), recipes, sources);
        return recipes;
    }

    private static UniversalProcessingRecipe onMap(Map<RecipeId, UniversalProcessingRecipe> recipes,
            org.gt6modern.core.recipe.RecipeMapId map) {
        return recipes.values().stream().filter(recipe -> recipe.recipeMapId().equals(map))
                .findFirst().orElseThrow(() -> new AssertionError("missing " + map));
    }

    @Test
    void riceSeedProducesSqueezerAndJuicerWithSeedOil() {
        var recipes = run(registration("seed_rice_item", "seedRice"));
        assertEquals(2, recipes.size());
        for (var recipe : recipes.values()) {
            assertEquals(1, recipe.itemInputs().size());
            assertTrue(recipe.itemOutputs().isEmpty(), "no remains on the plain rice row");
            assertTrue(recipe.outputChances().isEmpty());
            assertEquals(1, recipe.fluidOutputs().size());
            assertEquals(FluidId.gt6Modern("seed_oil"), recipe.fluidOutputs().get(0).fluidId());
            assertEquals(40L, recipe.fluidOutputs().get(0).amountMb());
            assertEquals(16L, recipe.durationTicks());
            assertEquals(16L, recipe.energy().unitsPerTick());
        }
        assertTrue(recipes.keySet().stream().anyMatch(id -> id.value().path().contains("f05_crop_l268_")));
        assertTrue(recipes.keySet().stream().anyMatch(id -> id.value().path().contains("f05_crop_l269_")));
    }

    @Test
    void canolaSeedCarriesRemainsAndPerMachineChances() {
        var recipes = run(registration("seed_canola_item", "seedCanola"));
        assertEquals(2, recipes.size());
        var squeezer = onMap(recipes, StarterRecipeMaps.SQUEEZER);
        var juicer = onMap(recipes, StarterRecipeMaps.JUICER);
        assertEquals(List.of(3000), squeezer.outputChances());
        assertEquals(List.of(4000), juicer.outputChances());
        assertEquals(NamespacedId.parse("gt6modern:standalone_multi_item_food_12100"),
                squeezer.itemOutputs().get(0).itemId());
        assertEquals(1L, squeezer.itemOutputs().get(0).itemCount());
        assertEquals(FluidId.gt6Modern("lubricant"), squeezer.fluidOutputs().get(0).fluidId());
        assertEquals(7L, squeezer.fluidOutputs().get(0).amountMb());
        assertEquals(6L, juicer.fluidOutputs().get(0).amountMb());
    }

    @Test
    void dustTaggedSeedIsSkipped() {
        var recipes = run(registration("seed_rice_dust", "seedRice", NamespacedId.parse("gt6modern:forms/dust")));
        assertEquals(0, recipes.size());
    }
}
