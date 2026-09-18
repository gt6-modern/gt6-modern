// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.RecipeMapId;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Direct Food L656-737 rules with solid outputs or reusable material inputs. */
final class FoodPostFluidMaterialRuleCatalog {
    private static final String FILE = "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java";
    private static final Map<RecipeId, FoodRecipeSource> SOURCES = new java.util.LinkedHashMap<>();
    private static final List<UniversalProcessingRecipe> RECIPES = build();

    private FoodPostFluidMaterialRuleCatalog() {}

    static List<UniversalProcessingRecipe> all() { return RECIPES; }
    static Map<RecipeId, FoodRecipeSource> sources() {
        return java.util.Collections.unmodifiableMap(SOURCES);
    }

    private static List<UniversalProcessingRecipe> build() {
        var recipes = new ArrayList<UniversalProcessingRecipe>();
        add(recipes, 656, "9c1820de9497c800", "addRecipe0", StarterRecipeMaps.DRYING,
            StarterEnergyTypes.HEAT, 16, 200, List.of(), List.of(material("sugar", "dust", 1)),
            List.of(fluid("maplesap", 250)), List.of(fluid("distilled_water", 100)), "base");
        add(recipes, 657, "5e5c80501f807bb3", "addRecipe0", StarterRecipeMaps.DRYING,
            StarterEnergyTypes.HEAT, 16, 100, List.of(), List.of(material("sugar", "dust", 1)),
            List.of(fluid("reedwater", 200)), List.of(fluid("distilled_water", 50)), "base");
        add(recipes, 664, "66fcfd935da19767", "addRecipe0", StarterRecipeMaps.CENTRIFUGE,
            StarterEnergyTypes.KINETIC_ROTATION, 16, 64, List.of(), List.of(item(32117, 1)),
            List.of(fluid("grcmilk_cream", 250)), List.of(), "base");

        var treatedStick = material("wood_treated", "stick", 1);
        addCream(recipes, 666, "bf6bd8729672c47e", treatedStick, "soymilk", 50, "grcmilk_cream", 50, 16);
        addCream(recipes, 667, "b4eec25a0178a946", treatedStick, "milk", 50, "grcmilk_cream", 50, 16);
        addCream(recipes, 668, "f311f2403a0e6a4f", treatedStick, "grcmilk_milk", 50, "grcmilk_cream", 50, 16);
        addCream(recipes, 669, "38dccba8ed4ad0c9", treatedStick, "coconutmilk", 50, "coconutcream", 50, 16);
        add(recipes, 670, "33b4f35e12cb7b8e", "addRecipe1", StarterRecipeMaps.MIXER,
            StarterEnergyTypes.ELECTRICITY, 16, 64, List.of(ingredient(treatedStick, 0)), List.of(item(32117, 1)),
            List.of(fluid("grcmilk_cream", 250)), List.of(), "base");

        add(recipes, 692, "653e8fea2dfc7d2b", "addRecipe0", StarterRecipeMaps.COAGULATOR,
            StarterEnergyTypes.ELECTRICITY, 0, 256, List.of(), List.of(item("minecraft:slime_ball", 1)),
            List.of(fluid("slime", 250)), List.of(), "base");
        addCoagulation(recipes, 694, "e8d8820240b68125", "milk", 1000, item(1000, 1));
        addCoagulation(recipes, 695, "acb35e6e9e7e48ec", "grcmilk_milk", 1000, item(1000, 1));
        addCoagulation(recipes, 696, "1b475a2074b97886", "soymilk", 250, material("tofu", "dust", 1));

        String[] families = {"meat_raw", "fish_raw", "meat_rotten", "fish_rotten"};
        int[] lines = {720, 721, 722, 723};
        String[] hashes = {"51285d74a285ea22", "04492dc5b08e681c", "833ddc0163d6b4ea", "ab1401418273cb30"};
        for (var flour : RuleMaterialProfiles.members("FlourGrains")) {
            FoodMaterialItems.resolve(flour.materialId(), "dust", 1).ifPresent(dust -> {
                for (int index = 0; index < families.length; index++) {
                    add(recipes, lines[index], hashes[index], "addRecipe2", StarterRecipeMaps.MIXER,
                        StarterEnergyTypes.ELECTRICITY, 16, 16,
                        List.of(ingredient(dust, 1), ingredient(material(families[index], "dust", 1), 1)),
                        List.of(material(families[index], "ingot", 1)), List.of(), List.of(),
                        flour.materialId().value().path() + "_" + families[index]);
                }
            });
        }
        add(recipes, 725, "3a742f902938a9d8", "addRecipe1", StarterRecipeMaps.MIXER,
            StarterEnergyTypes.ELECTRICITY, 16, 16, List.of(ingredient(material("abyssal_oat", "dust", 1), 1)),
            List.of(item(32006, 1)), List.of(fluid("hellderberryjuice", 100)), List.of(), "base");

        addButter(recipes, 729, "af02d18a197b47c6", "dust", 9, 9, 144);
        addButter(recipes, 730, "5b99471b0cbf9dbd", "dust_small", 2, 2, 32);
        addButter(recipes, 731, "5343442529919824", "dust_tiny", 1, 1, 16);
        addChocolate(recipes, 733, "00c9639851e07c38", "dust", 1, "dust", 1, "dust", 2);
        addChocolate(recipes, 734, "6c8b24ed7f13faa7", "gem_chipped", 4, "dust", 1, "dust", 2);
        addChocolate(recipes, 735, "91a9c23d68021107", "dust_small", 1, "dust_small", 1, "dust_small", 2);
        addChocolate(recipes, 736, "733ac4dcb9a58b4b", "gem_chipped", 1, "dust_small", 1, "dust_small", 2);
        addChocolate(recipes, 737, "6e079453df4db5e5", "dust_tiny", 1, "dust_tiny", 1, "dust_tiny", 2);
        return List.copyOf(recipes);
    }

    private static void addCream(List<UniversalProcessingRecipe> recipes, int line, String hash,
            RecipeItemStack stick, String input, long inputAmount, String output, long outputAmount, long ticks) {
        add(recipes, line, hash, "addRecipe1", StarterRecipeMaps.MIXER, StarterEnergyTypes.ELECTRICITY,
            16, ticks, List.of(ingredient(stick, 0)), List.of(), List.of(fluid(input, inputAmount)),
            List.of(fluid(output, outputAmount)), "base");
    }

    private static void addCoagulation(List<UniversalProcessingRecipe> recipes, int line, String hash,
            String input, long amount, RecipeItemStack output) {
        add(recipes, line, hash, "addRecipe0", StarterRecipeMaps.COAGULATOR, StarterEnergyTypes.ELECTRICITY,
            0, 1024, List.of(), List.of(output), List.of(fluid(input, amount)), List.of(), "base");
    }

    private static void addButter(List<UniversalProcessingRecipe> recipes, int line, String hash,
            String form, long butter, long output, long ticks) {
        add(recipes, line, hash, "addRecipe2", StarterRecipeMaps.MIXER, StarterEnergyTypes.ELECTRICITY,
            16, ticks, List.of(ingredient(material("salt", form, 1), 1), ingredient(item(32117, butter), butter)),
            List.of(item(32119, output)), List.of(), List.of(), "base");
    }

    private static void addChocolate(List<UniversalProcessingRecipe> recipes, int line, String hash,
            String sugarForm, long sugarCount, String cocoaForm, long cocoaCount,
            String outputForm, long outputCount) {
        add(recipes, line, hash, "addRecipe2", StarterRecipeMaps.MIXER, StarterEnergyTypes.ELECTRICITY,
            16, 16, List.of(ingredient(material("sugar", sugarForm, sugarCount), sugarCount),
                ingredient(material("cocoa", cocoaForm, cocoaCount), cocoaCount)),
            List.of(material("chocolate", outputForm, outputCount)), List.of(), List.of(), "base");
    }

    private static void add(List<UniversalProcessingRecipe> recipes, int line, String hash, String operation,
            RecipeMapId map, EnergyTypeId energyType, long energy, long ticks,
            List<RecipeIngredient> inputs, List<RecipeItemStack> outputs,
            List<FluidVolume> fluidInputs, List<FluidVolume> fluidOutputs, String suffix) {
        RecipeId id = RecipeId.gt6Modern(map.value().path() + "/f05_food_l" + line + "_" + suffix);
        recipes.add(new UniversalProcessingRecipe(id, map, inputs, outputs,
            outputs.isEmpty() ? List.of() : java.util.Collections.nCopies(outputs.size(), 10000),
            fluidInputs, fluidOutputs, ticks, new EnergyRequirement(energyType, energy), 0,
            new RecipeFlags(false, true, true)));
        SOURCES.put(id, new FoodRecipeSource(
            "recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-" + line
                + "-c23-" + operation.toLowerCase(java.util.Locale.ROOT) + "-" + hash,
            FILE, Integer.toString(line), "RM." + owner(map.value().path()) + "." + operation,
            FoodRecipeSource.PINNED_COMMIT));
    }

    private static RecipeIngredient ingredient(RecipeItemStack stack, long count) {
        return new RecipeIngredient(FoodMaterialItems.selector(stack), count);
    }
    private static RecipeItemStack material(String material, String form, long count) {
        return FoodMaterialItems.resolve(MaterialId.gt6Modern(material), form, count).orElseThrow();
    }
    private static RecipeItemStack item(int metadata, long count) {
        return item("gt6modern:standalone_multi_item_food_" + metadata, count);
    }
    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, java.util.Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, java.util.Optional.empty());
    }
    private static FluidVolume fluid(String id, long amount) {
        return new FluidVolume(FluidId.gt6Modern(id), amount);
    }
    private static String owner(String map) {
        var result = new StringBuilder();
        boolean upper = true;
        for (char character : map.toCharArray()) {
            if (character == '_') { upper = true; continue; }
            result.append(upper ? Character.toUpperCase(character) : character);
            upper = false;
        }
        return result.toString();
    }
}
