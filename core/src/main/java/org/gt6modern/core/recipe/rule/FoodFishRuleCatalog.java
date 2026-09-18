// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;

/** Source Food L400-413, with actual vanilla item-data bindings from LoaderItemData. */
public final class FoodFishRuleCatalog {
    private static final List<UniversalProcessingRecipe> RECIPES = build();
    private static final Map<RecipeId, FoodRecipeSource> SOURCES = sourceBindings();

    private FoodFishRuleCatalog() {}

    public static List<UniversalProcessingRecipe> all() {
        return RECIPES;
    }

    public static Map<RecipeId, FoodRecipeSource> sources() {
        return SOURCES;
    }

    private static Map<RecipeId, FoodRecipeSource> sourceBindings() {
        var sources = new java.util.LinkedHashMap<RecipeId, FoodRecipeSource>();
        for (var recipe : RECIPES) {
            boolean juicer = recipe.recipeMapId().equals(StarterRecipeMaps.JUICER);
            sources.put(recipe.id(), new FoodRecipeSource(juicer
                ? "recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-413-c16-addrecipe1-f341e980e678210d"
                : "recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-412-c16-addrecipe1-b06114b1808641b9",
                "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java",
                juicer ? "413" : "412", juicer ? "RM.Juicer.addRecipe1" : "RM.Squeezer.addRecipe1",
                FoodRecipeSource.PINNED_COMMIT));
        }
        return java.util.Collections.unmodifiableMap(sources);
    }

    private static List<UniversalProcessingRecipe> build() {
        var recipes = new ArrayList<UniversalProcessingRecipe>();
        for (var entry : FoodFishComposition.vanilla().entrySet()) {
            var yield = FoodFishComposition.evaluate(entry.getValue());
            var solid = yield.solid();
            var output = RecipeMaterialOutputs.dust(solid.material(), solid.amount(),
                FoodMaterialItems::resolve).orElseThrow();
            for (boolean juicer : List.of(false, true)) {
                long oilUnits = juicer ? yield.oil().units() / 2 : yield.oil().units();
                long oilMb = oilUnits * 1000 / MaterialAmount.UNITS_PER_WHOLE;
                String map = juicer ? "juicer" : "squeezer";
                recipes.add(new UniversalProcessingRecipe(
                    RecipeId.parse("gt6modern:" + map + "/f05_fish_" + entry.getKey().path()),
                    juicer ? StarterRecipeMaps.JUICER : StarterRecipeMaps.SQUEEZER,
                    List.of(new RecipeIngredient(new RecipeItemSelector.Item(entry.getKey(), Map.of()), 1)),
                    List.of(output), List.of(10000), List.of(),
                    List.of(new FluidVolume(FluidId.gt6Modern("fish_oil"), oilMb)),
                    32, new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), 0,
                    new RecipeFlags(false, true, true)));
            }
        }
        return List.copyOf(recipes);
    }
}
