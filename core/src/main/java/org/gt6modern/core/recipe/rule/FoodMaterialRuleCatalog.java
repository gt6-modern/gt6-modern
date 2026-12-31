// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;

/** Food L52-91: source prefix/material food forming and spoilage families. */
public final class FoodMaterialRuleCatalog {
    private static final String FILE = "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java";
    private static final Map<RecipeId, FoodRecipeSource> SOURCES = new java.util.LinkedHashMap<>();
    private static final List<UniversalProcessingRecipe> RECIPES = build();
    private FoodMaterialRuleCatalog() {}

    public static List<UniversalProcessingRecipe> all() {
        return RECIPES;
    }

    public static Map<RecipeId, FoodRecipeSource> sources() {
        return java.util.Collections.unmodifiableMap(SOURCES);
    }

    private static List<UniversalProcessingRecipe> build() {
        var recipes = new ArrayList<UniversalProcessingRecipe>();
        String[] inputs = {"dust_tiny", "dust_small", "dust"};
        String[] outputs = {"nugget", "chunk_gt", "ingot"};
        // Food L56 declares prefix outer, then material inner; unavailable source forms do not register.
        for (int prefix = 0; prefix < inputs.length; prefix++) {
            for (String material : List.of("meat_rotten", "meat_raw", "meat_cooked", "fish_rotten",
                    "fish_raw", "fish_cooked", "soylent_green", "tofu")) {
                add(recipes, StarterRecipeMaps.COMPRESSOR, material, material, inputs[prefix], outputs[prefix],
                    16, 57, "f0aed86ddb50b603");
            }
        }
        String[] materials = {"meat_raw", "meat_cooked", "fish_raw", "fish_cooked"};
        String[] forms = {"dust_tiny", "dust_small", "dust", "nugget", "chunk_gt", "billet", "ingot"};
        long[] durations = {16, 36, 144, 16, 36, 96, 144};
        int[] starts = {61, 68, 76, 83};
        String[][] hashes = {
            {"619dda2be1fc4e94", "5facc2357fcfdce4", "287f2e96524307f5", "07fd5f0dc88be948", "9aaf3d8f489b975b", "ed0649a1b808aa8a", "5fd3df3048ca6046"},
            {"4604c80c5b64479c", "fe9177f1bc3db4fa", "9e72ee9b2f90fb14", "d8b9601378d1ace3", "5f225b2dc0d14a0c", "300057673f464915", "5e22fb8627d28220"},
            {"2125508ca81b79b3", "9328eb584755ca64", "413fdefa59650f7b", "fb7891142297443f", "eab620b452625241", "cbd6e9de3b4ee56c", "63d6b1406332e1ee"},
            {"59ab521aa8cd4077", "5f175c5dd48283cb", "97fbb8907c0eee2e", "4544cfda1e16d705", "196f23ea98a68bb1", "b5384f2c56291e20", "26e0ff1ae553e6bf"}
        };
        for (int material = 0; material < materials.length; material++) {
            for (int form = 0; form < forms.length; form++) {
                add(recipes, StarterRecipeMaps.FERMENTER, materials[material], material < 2 ? "meat_rotten" : "fish_rotten",
                    forms[form], forms[form], durations[form], starts[material] + form, hashes[material][form]);
            }
        }
        recipes.addAll(FoodMaterialDrinkRuleCatalog.all());
        SOURCES.putAll(FoodMaterialDrinkRuleCatalog.sources());
        recipes.addAll(FoodDirectMaterialFluidRuleCatalog.all());
        SOURCES.putAll(FoodDirectMaterialFluidRuleCatalog.sources());
        recipes.addAll(FoodPostFluidMaterialRuleCatalog.all());
        SOURCES.putAll(FoodPostFluidMaterialRuleCatalog.sources());
        recipes.addAll(CombProcessingRuleCatalog.all());
        SOURCES.putAll(CombProcessingRuleCatalog.sources());
        recipes.addAll(FoodOrganicReplicationRuleCatalog.all());
        SOURCES.putAll(FoodOrganicReplicationRuleCatalog.sources());
        return List.copyOf(recipes);
    }

    private static void add(List<UniversalProcessingRecipe> recipes, RecipeMapId map, String inputMaterial,
            String outputMaterial, String inputForm, String outputForm, long ticks, int line, String hash) {
        var input = FoodMaterialItems.resolve(MaterialId.gt6Modern(inputMaterial), inputForm, 1);
        var output = FoodMaterialItems.resolve(MaterialId.gt6Modern(outputMaterial), outputForm, 1);
        if (input.isEmpty() || output.isEmpty()) return;
        boolean compress = map.equals(StarterRecipeMaps.COMPRESSOR);
        RecipeId id = RecipeId.gt6Modern((compress ? "compressor" : "fermenter") + "/f05_food_" + inputMaterial + "_" + inputForm);
        recipes.add(new UniversalProcessingRecipe(id, map,
            List.of(new RecipeIngredient(FoodMaterialItems.selector(input.orElseThrow()), 1)),
            List.of(output.orElseThrow()), List.of(10000), List.of(), List.of(), ticks,
            new EnergyRequirement(compress ? StarterEnergyTypes.KINETIC_PUSH : StarterEnergyTypes.HEAT, 16),
            0, new RecipeFlags(false, true, true)));
        SOURCES.put(id, new FoodRecipeSource("recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-"
            + line + (compress ? "-c17-addrecipe1-" : "-c15-addrecipe1-") + hash,
            FILE, Integer.toString(line), compress ? "RM.Compressor.addRecipe1" : "RM.Fermenter.addRecipe1",
            FoodRecipeSource.PINNED_COMMIT));
    }
}
