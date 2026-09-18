// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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

/** Direct Food L555 and L559-565/L576-599 material-plus-fluid rules. */
public final class FoodDirectMaterialFluidRuleCatalog {
    private static final String FILE = "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java";
    private static final List<FluidId> WATERS = FoodFluidRuleCatalog.waters();
    private static final Map<RecipeId, FoodRecipeSource> SOURCES = new java.util.LinkedHashMap<>();
    private static final List<UniversalProcessingRecipe> RECIPES = build();

    private FoodDirectMaterialFluidRuleCatalog() {}

    public static List<UniversalProcessingRecipe> all() { return RECIPES; }
    public static Map<RecipeId, FoodRecipeSource> sources() {
        return java.util.Collections.unmodifiableMap(SOURCES);
    }

    private static List<UniversalProcessingRecipe> build() {
        var recipes = new ArrayList<UniversalProcessingRecipe>();
        add(recipes, 555, "335f281cbbbc9e94", StarterRecipeMaps.MIXER, 0,
            itemInputs(material("milk", "dust", 1)), List.of(),
            List.of(fluid("soda", 500)), List.of(fluid("spoiledmilk", 1000)), 16, 16);

        addDistillation(recipes, 559, "61f50af8cb5e5ef1", "royaljelly", 10,
            "distilled_water", 1, material("sugar", "dust", 1), 16);
        addDistillation(recipes, 560, "d26669e4eca80644", "for_honey", 100,
            "distilled_water", 10, material("sugar", "dust_small", 2), 16);
        addDistillation(recipes, 561, "38a8a6e0ce3484ed", "grc_honey", 100,
            "distilled_water", 10, material("sugar", "dust_small", 2), 16);
        addDistillation(recipes, 562, "c152ff84db4b7ccb", "honey", 100,
            "distilled_water", 10, material("sugar", "dust_small", 2), 16);
        addDistillation(recipes, 563, "cd43e6e7e4afdffb", "honeydew", 100,
            "distilled_water", 10, material("sugar", "dust", 1), 16);
        addDistillation(recipes, 564, "2f9ff3fea02f36e2", "reedwater", 100,
            "distilled_water", 50, material("sugar", "dust", 1), 80);
        addDistillation(recipes, 565, "636bff615b2f3b8a", "beetjuice", 100,
            "distilled_water", 50, material("sugar", "dust", 1), 80);

        addSingle(recipes, 576, "4498f7741532f201", StarterRecipeMaps.DISTILLERY,
            material("chili", "dust", 1), "potion_hotsauce", 750,
            "potion_diabolosauce", 750, 128, 16);
        addSingle(recipes, 577, "60bbe73a23fb9005", StarterRecipeMaps.DISTILLERY,
            material("chili", "dust", 1), "potion_diabolosauce", 750,
            "potion_diablosauce", 750, 128, 64);
        addSingle(recipes, 578, "8372b09f44919273", StarterRecipeMaps.DISTILLERY,
            material("gunpowder", "dust", 1), "potion_diablosauce", 250,
            "potion_diablosauce_strong", 250, 128, 64);
        addSingle(recipes, 579, "5d01597198b8c635", StarterRecipeMaps.DISTILLERY,
            material("gunpowder", "dust", 1), "potion_lemonade", 250,
            "potion_cavejohnsonsgrenadejuice", 250, 128, 64);

        for (FluidId water : WATERS) {
            String suffix = water.toString().replace(':', '_');
            addWater(recipes, 582, "d1215b402af84f9c", suffix, StarterRecipeMaps.DISTILLERY,
                material("coffee", "dust", 1), water, 750, "potion_darkcoffee", 750, 48);
            addWater(recipes, 583, "b795d0cfe32b6fc5", suffix, StarterRecipeMaps.DISTILLERY,
                material("coffee", "dust_tiny", 3), water, 250, "potion_darkcoffee", 250, 16);
            for (var flour : RuleMaterialProfiles.members("Flour")) {
                FoodMaterialItems.resolve(flour.materialId(), "dust", 1).ifPresent(dust ->
                    add(recipes, 586, "43f1358996a7a062", StarterRecipeMaps.MIXER, 0,
                        itemInputs(dust), List.of(item("gt6modern:standalone_multi_item_food_32000", 2)),
                        List.of(new FluidVolume(water, 250)), List.of(), 16, 16,
                        suffix + "_" + flour.materialId().toString().replace(':', '_')));
            }
            addWater(recipes, 588, "b7e1edc154c5e131", suffix, StarterRecipeMaps.MIXER,
                material("milk", "dust", 1), water, 500, "milk", 1000, 16);
            addWater(recipes, 589, "d3f7340d4cb1ffdf", suffix, StarterRecipeMaps.MIXER,
                material("honey", "dust", 1), water, 500, "for_honey", 1000, 16);
            addWater(recipes, 590, "53158603b0573b35", suffix, StarterRecipeMaps.MIXER,
                material("honeydew", "dust", 1), water, 500, "honeydew", 1000, 16);
            addWater(recipes, 592, "f609a547c0e28315", suffix, StarterRecipeMaps.MIXER,
                material("tea", "dust_tiny", 1), water, 750, "tea", 750, 16);
            addWater(recipes, 593, "27848b7409a63d94", suffix, StarterRecipeMaps.MIXER,
                material("tea", "dust_small", 1), water, 1687, "tea", 1687, 36);
            addWater(recipes, 594, "6167300a9e94a4a2", suffix, StarterRecipeMaps.MIXER,
                material("tea", "dust", 1), water, 6750, "tea", 6750, 144);
            addWater(recipes, 596, "e77fe9fbac3f5945", suffix, StarterRecipeMaps.INJECTOR,
                material("magnesium", "dust", 1), water, 1000, "potion_mineralwater", 1000, 16);
            addWater(recipes, 597, "f37a36a1f402deb0", suffix, StarterRecipeMaps.INJECTOR,
                material("calcium", "dust", 1), water, 1000, "potion_mineralwater", 1000, 16);
            addWater(recipes, 598, "189beba6af63a459", suffix, StarterRecipeMaps.INJECTOR,
                material("ambrosium", "dust_tiny", 1), water, 1000, "holy_water", 1000, 16);
            addWater(recipes, 599, "7a18e3a26f8e22ed", suffix, StarterRecipeMaps.INJECTOR,
                material("holystone", "dust", 1), water, 1000, "holy_water", 1000, 16);
        }
        return List.copyOf(recipes);
    }

    private static void addDistillation(List<UniversalProcessingRecipe> recipes, int line, String hash,
            String input, long inputAmount, String output, long outputAmount,
            RecipeItemStack solid, long ticks) {
        add(recipes, line, hash, StarterRecipeMaps.DISTILLERY, 0, List.of(), List.of(solid),
            List.of(fluid(input, inputAmount)), List.of(fluid(output, outputAmount)), ticks, 16);
    }

    private static void addSingle(List<UniversalProcessingRecipe> recipes, int line, String hash,
            RecipeMapId map, RecipeItemStack solid, String input, long inputAmount,
            String output, long outputAmount, long ticks, long energy) {
        add(recipes, line, hash, map, 0, itemInputs(solid), List.of(),
            List.of(fluid(input, inputAmount)), List.of(fluid(output, outputAmount)), ticks, energy);
    }

    private static void addWater(List<UniversalProcessingRecipe> recipes, int line, String hash,
            String suffix, RecipeMapId map, RecipeItemStack solid, FluidId water, long inputAmount,
            String output, long outputAmount, long ticks) {
        add(recipes, line, hash, map, 0, itemInputs(solid), List.of(),
            List.of(new FluidVolume(water, inputAmount)), List.of(fluid(output, outputAmount)),
            ticks, 16, suffix);
    }

    private static void add(List<UniversalProcessingRecipe> recipes, int line, String hash,
            RecipeMapId map, int selector, List<RecipeIngredient> inputs, List<RecipeItemStack> outputs,
            List<FluidVolume> fluidInputs, List<FluidVolume> fluidOutputs, long ticks, long energy) {
        add(recipes, line, hash, map, selector, inputs, outputs, fluidInputs, fluidOutputs,
            ticks, energy, "base");
    }

    private static void add(List<UniversalProcessingRecipe> recipes, int line, String hash,
            RecipeMapId map, int selector, List<RecipeIngredient> inputs, List<RecipeItemStack> outputs,
            List<FluidVolume> fluidInputs, List<FluidVolume> fluidOutputs, long ticks, long energy,
            String suffix) {
        String mapName = map.value().path();
        RecipeId id = RecipeId.gt6Modern(mapName + "/f05_food_l" + line + "_" + suffix);
        recipes.add(new UniversalProcessingRecipe(id, map, inputs, outputs,
            outputs.isEmpty() ? List.of() : java.util.Collections.nCopies(outputs.size(), 10000),
            fluidInputs, fluidOutputs, ticks,
            new EnergyRequirement(map.equals(StarterRecipeMaps.DISTILLERY)
                ? StarterEnergyTypes.HEAT : StarterEnergyTypes.ELECTRICITY, energy),
            selector, new RecipeFlags(false, true, true)));
        SOURCES.put(id, new FoodRecipeSource(
            "recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-" + line
                + "-c23-addrecipe1-" + hash,
            FILE, Integer.toString(line), "RM." + owner(mapName) + ".addRecipe1",
            FoodRecipeSource.PINNED_COMMIT));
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

    private static List<RecipeIngredient> itemInputs(RecipeItemStack stack) {
        return List.of(new RecipeIngredient(FoodMaterialItems.selector(stack), stack.itemCount()));
    }
    private static RecipeItemStack material(String material, String form, long count) {
        return FoodMaterialItems.resolve(MaterialId.gt6Modern(material), form, count).orElseThrow();
    }
    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, java.util.Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, java.util.Optional.empty());
    }
    private static FluidVolume fluid(String id, long amount) {
        return new FluidVolume(FluidId.parse(id.contains(":") ? id : "gt6modern:" + id), amount);
    }
}
