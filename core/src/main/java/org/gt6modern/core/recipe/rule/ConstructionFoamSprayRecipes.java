// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Pinned MultiItemRandomTools255/263/280/281/289/291 canner acquisition. */
public final class ConstructionFoamSprayRecipes {
    public static final String LEGACY_SOURCE = "src/main/java/gregtech/items/MultiItemRandomTools.java";
    private static final String PREFIX = "gt6modern:standalone_multi_item_random_tools_";
    private static final List<String> COLORS = List.of("black", "red", "green", "brown", "blue", "purple",
        "cyan", "lightgray", "gray", "pink", "lime", "yellow", "lightblue", "magenta", "orange", "white");
    private static final List<UniversalProcessingRecipe> ALL = definitions();

    private ConstructionFoamSprayRecipes() {}
    public static List<UniversalProcessingRecipe> all() { return ALL; }

    private static List<UniversalProcessingRecipe> definitions() {
        var recipes = new ArrayList<UniversalProcessingRecipe>();
        for (int color = 0; color < COLORS.size(); color++) {
            // Loader_Fluids124/125 builds each DYED_C_FOAMS stack with 100 mB; multiply by 256.
            add(recipes, "foam/" + COLORS.get(color), List.of(emptyCan()), 1100 + color * 2,
                List.of(fluid("cfoam." + COLORS.get(color), 25_600)));
            add(recipes, "owned/" + COLORS.get(color), List.of(emptyCan()), 1132 + color * 2,
                List.of(fluid("cfoam.owned." + COLORS.get(color), 25_600)));
        }
        for (String acid : List.of("sulfuricacid", "nitricacid")) {
            var entry = CompleteFluidCatalog.loadDefault().resolveLegacyName(acid).orElseThrow();
            add(recipes, "remover/" + acid, List.of(emptyCan()), 1196,
                List.of(new FluidVolume(entry.id(), Math.multiplyExact(16, entry.amountPerMaterialUnitMb()))));
        }
        for (String sand : List.of("sand", "red_sand")) {
            add(recipes, "hardener/" + sand, List.of(input("minecraft:" + sand, 7), emptyCan()), 1198, List.of());
        }
        for (var silica : RuleMaterialProfiles.members("SiO2")) {
            for (String form : List.of("dust", "block_dust")) {
                long count = form.equals("dust") ? 63 : 7;
                CatalogRecipeFormResolver.resolve(silica.materialId(), form, count).ifPresent(stack -> {
                    RecipeItemSelector selector = stack.components().isEmpty()
                        ? new RecipeItemSelector.Item(stack.itemId(), Map.of())
                        : new RecipeItemSelector.CatalogMaterial(silica.materialId(), form);
                    add(recipes, "hardener/" + silica.materialId().value().path() + "/" + form,
                        List.of(new RecipeIngredient(selector, count), emptyCan()), 1198, List.of());
                });
            }
        }
        return List.copyOf(recipes);
    }

    private static void add(List<UniversalProcessingRecipe> recipes, String suffix,
            List<RecipeIngredient> inputs, int output, List<FluidVolume> fluids) {
        recipes.add(new UniversalProcessingRecipe(RecipeId.gt6Modern("b04/foam_spray/" + suffix),
            StarterRecipeMaps.CANNER, inputs, List.of(new RecipeItemStack(NamespacedId.parse(PREFIX + output),
                1, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty())), null, fluids, List.of(),
            256, new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0, new RecipeFlags(false, true, true)));
    }
    private static RecipeIngredient emptyCan() { return input(PREFIX + 999, 1); }
    private static RecipeIngredient input(String id, long count) {
        return new RecipeIngredient(new RecipeItemSelector.Item(NamespacedId.parse(id), Map.of()), count);
    }
    private static FluidVolume fluid(String legacyName, long amount) {
        return new FluidVolume(CompleteFluidCatalog.loadDefault().resolveLegacyName(legacyName).orElseThrow().id(), amount);
    }
}
