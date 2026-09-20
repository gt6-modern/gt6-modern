// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidTag;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.FluidProcessingRecipe;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.StarterRecipeMaps;

/** Food source fluid-family loops, using actual registered catalog identities. */
public final class FoodFluidRuleCatalog {
    private static final List<FluidId> WATERS = List.of(FluidId.parse("minecraft:water"),
        FluidId.gt6Modern("potion_mineralwater"), FluidId.gt6Modern("distilled_water"),
        FluidId.gt6Modern("spectral_dew"));
    private static final List<FluidProcessingRecipe> RECIPES = build();
    private static final Map<RecipeId, FoodRecipeSource> SOURCES = sourceBindings();

    private FoodFluidRuleCatalog() {}

    public static List<FluidProcessingRecipe> all() { return RECIPES; }
    public static Map<RecipeId, FoodRecipeSource> sources() { return SOURCES; }
    /** FL689 source order, including vanilla water outside the GT fluid catalog. */
    public static List<FluidId> waters() { return WATERS; }

    private static List<FluidProcessingRecipe> build() {
        var recipes = new ArrayList<FluidProcessingRecipe>();
        for (var water : WATERS) {
            String suffix = water.toString().replace(':', '_');
            recipes.add(new FluidProcessingRecipe(RecipeId.gt6Modern("injector/f05_food_l601_" + suffix),
                StarterRecipeMaps.INJECTOR, 0,
                List.of(new FluidVolume(water, 250), volume("carbon_dioxide", 250)),
                List.of(volume("soda", 250)), 16,
                new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16)));
            // L603 is inside the same four-water loop: retain each source callback registration.
            recipes.add(new FluidProcessingRecipe(RecipeId.gt6Modern("injector/f05_food_l603_" + suffix),
                StarterRecipeMaps.INJECTOR, 0,
                List.of(volume("potion_mineralwater", 250), volume("carbon_dioxide", 250)),
                List.of(volume("mineralsoda", 250)), 16,
                new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16)));
        }
        recipes.add(new FluidProcessingRecipe(RecipeId.gt6Modern("distillery/f05_food_l567_maplesap"),
            StarterRecipeMaps.DISTILLERY, 0, List.of(volume("maplesap", 125)),
            List.of(volume("maplesyrup", 50), volume("distilled_water", 50)), 80,
            new EnergyRequirement(StarterEnergyTypes.HEAT, 16)));
        // Source CS1541 is a HashSet, so its undefined iteration is represented by stable catalog order.
        for (var entry : CompleteFluidCatalog.loadDefault().entries()) {
            if (!entry.definition().tags().contains(FluidTag.gt6Modern("legacy/fruit_juice"))) continue;
            String suffix = entry.id().toString().replace(':', '_');
            recipes.add(new FluidProcessingRecipe(RecipeId.gt6Modern("mixer/f05_fruit_" + suffix),
                StarterRecipeMaps.MIXER, 0, List.of(volume("ice", 125), new FluidVolume(entry.id(), 125)),
                List.of(volume("fruitsmoothie", 250)), 16,
                new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16)));
            recipes.add(new FluidProcessingRecipe(RecipeId.gt6Modern("cryo_mixer/f05_tea_" + suffix),
                StarterRecipeMaps.CRYO_MIXER, 0, List.of(new FluidVolume(entry.id(), 125), volume("sweettea", 125)),
                List.of(volume("icetea", 250)), 16,
                new EnergyRequirement(StarterEnergyTypes.CRYO, 16)));
        }
        return List.copyOf(recipes);
    }

    private static FluidVolume volume(String path, long amount) {
        FluidId id = FluidId.gt6Modern(path);
        CompleteFluidCatalog.loadDefault().get(id).orElseThrow();
        return new FluidVolume(id, amount);
    }

    private static Map<RecipeId, FoodRecipeSource> sourceBindings() {
        var sources = new java.util.LinkedHashMap<RecipeId, FoodRecipeSource>();
        for (var recipe : RECIPES) {
            if (recipe.id().toString().contains("_l567_")) {
                sources.put(recipe.id(), new FoodRecipeSource(
                    "recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-567-c19-addrecipe1-923871ce9367cbea",
                    "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java",
                    "567", "RM.Distillery.addRecipe1", FoodRecipeSource.PINNED_COMMIT));
                continue;
            }
            if (recipe.recipeMapId().equals(StarterRecipeMaps.INJECTOR)) {
                boolean mineral = recipe.id().toString().contains("_l603_");
                sources.put(recipe.id(), new FoodRecipeSource(mineral
                    ? "recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-603-c19-addrecipe0-f99abbdefd0ad609"
                    : "recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-601-c19-addrecipe0-5efc42e728df123f",
                    "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java",
                    mineral ? "603" : "601", "RM.Injector.addRecipe0", FoodRecipeSource.PINNED_COMMIT));
                continue;
            }
            boolean cryo = recipe.recipeMapId().equals(StarterRecipeMaps.CRYO_MIXER);
            sources.put(recipe.id(), new FoodRecipeSource(cryo
                ? "recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-829-c23-addrecipe0-7dcaa5b97420bec8"
                : "recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-828-c23-addrecipe0-df31688b6bb4f5b8",
                "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java",
                cryo ? "829" : "828", cryo ? "RM.CryoMixer.addRecipe0" : "RM.Mixer.addRecipe0",
                FoodRecipeSource.PINNED_COMMIT));
        }
        return java.util.Collections.unmodifiableMap(sources);
    }
}
