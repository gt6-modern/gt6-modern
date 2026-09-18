// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.*;
import org.gt6modern.core.registry.NamespacedId;

/** All 51 source calls in Other53-105, including both three-prefix loops. */
public final class CompoundMixingRuleDefinitions {
    public static final String LEGACY_SOURCE = "src/main/java/gregtech/loaders/c/Loader_Recipes_Other.java";
    public static final String LEGACY_COMMIT = FormingRuleCatalog.LEGACY_COMMIT;
    private record Alloy(String first, String second, int outputCompound, int inputCompound) {}
    private static final List<Alloy> ALLOYS = List.of(
        new Alloy("copper", "tin", 0, -1), new Alloy("copper", "zinc", 1, -1),
        new Alloy("copper", "arsenic", 3, -1), new Alloy("arsenic_copper", "tin", 4, 3),
        new Alloy("bronze", "arsenic", 4, 0), new Alloy("brass", "bismuth", 2, 1));
    private static final List<String> SMALL_FORMS = List.of("dust_tiny", "nugget", "scrap_gt");
    private static final List<UniversalProcessingRecipe> RULES = definitions();
    private CompoundMixingRuleDefinitions() {}
    public static List<UniversalProcessingRecipe> all() { return RULES; }

    private static List<UniversalProcessingRecipe> definitions() {
        var recipes = new ArrayList<UniversalProcessingRecipe>();
        for (int index = 0; index < ALLOYS.size(); index++) {
            var alloy = ALLOYS.get(index);
            if (index < 3) {
                add(recipes, 53 + index, "", material("dust", alloy.first(), 3), material("dust", alloy.second(), 1),
                    alloy.outputCompound(), 36, 64);
                add(recipes, 62 + index, "", material("dust_small", alloy.first(), 3), material("dust_small", alloy.second(), 1),
                    alloy.outputCompound(), 9, 16);
            } else {
                int pair = index - 3;
                add(recipes, 56 + pair * 2, "", material("dust", alloy.first(), 4), material("dust", alloy.second(), 1),
                    alloy.outputCompound(), 45, 80);
                add(recipes, 57 + pair * 2, "", Optional.of(compound(alloy.inputCompound(), 36)), material("dust", alloy.second(), 1),
                    alloy.outputCompound(), 45, 80);
                add(recipes, 65 + pair * 2, "", material("dust_small", alloy.first(), 16), material("dust_small", alloy.second(), 4),
                    alloy.outputCompound(), 45, 80);
                add(recipes, 66 + pair * 2, "", Optional.of(compound(alloy.inputCompound(), 36)), material("dust_small", alloy.second(), 4),
                    alloy.outputCompound(), 45, 80);
            }
        }
        for (String first : SMALL_FORMS) {
            String suffix = "/" + first;
            for (int index = 0; index < ALLOYS.size(); index++) {
                var alloy = ALLOYS.get(index);
                boolean basic = index < 3;
                add(recipes, 72 + index, suffix, material(first, alloy.first(), basic ? 27 : 36), material("dust", alloy.second(), 1),
                    alloy.outputCompound(), basic ? 36 : 45, basic ? 64 : 80);
                add(recipes, 78 + index, suffix, material(first, alloy.first(), basic ? 27 : 36), material("dust_small", alloy.second(), 4),
                    alloy.outputCompound(), basic ? 36 : 45, basic ? 64 : 80);
                add(recipes, 84 + index, suffix, material("dust", alloy.first(), basic ? 1 : 4), material(first, alloy.second(), basic ? 3 : 9),
                    alloy.outputCompound(), basic ? 12 : 45, basic ? 22 : 80);
                add(recipes, 90 + index, suffix, material("dust_small", alloy.first(), basic ? 4 : 16), material(first, alloy.second(), basic ? 3 : 9),
                    alloy.outputCompound(), basic ? 12 : 45, basic ? 22 : 80);
                if (!basic) add(recipes, 96 + index - 3, suffix, Optional.of(compound(alloy.inputCompound(), 4)),
                    material(first, alloy.second(), 1), alloy.outputCompound(), 5, 10);
            }
            for (String second : SMALL_FORMS) {
                for (int index = 0; index < ALLOYS.size(); index++) {
                    var alloy = ALLOYS.get(index);
                    boolean basic = index < 3;
                    add(recipes, 100 + index, suffix + "/" + second, material(first, alloy.first(), basic ? 3 : 4),
                        material(second, alloy.second(), 1), alloy.outputCompound(), basic ? 4 : 5, basic ? 8 : 10);
                }
            }
        }
        // Recipe IDs identify each source call even though construction above groups equal ratios.
        recipes.sort(java.util.Comparator.comparing(UniversalProcessingRecipe::id));
        return List.copyOf(recipes);
    }

    private static Optional<RecipeItemStack> material(String form, String material, long count) {
        return CatalogRecipeFormResolver.resolve(MaterialId.gt6Modern(material), form, count);
    }
    private static RecipeItemStack compound(int meta, long count) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:standalone_multi_item_random_tools_" + meta), count,
            Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }
    private static RecipeIngredient ingredient(RecipeItemStack stack) {
        return new RecipeIngredient(new RecipeItemSelector.Item(stack.itemId(), stack.components()), stack.itemCount());
    }
    private static void add(List<UniversalProcessingRecipe> recipes, int line, String suffix,
                            Optional<RecipeItemStack> first, Optional<RecipeItemStack> second,
                            int output, long count, long ticks) {
        if (first.isEmpty() || second.isEmpty()) return; // Legacy rejects unavailable prefix/material stacks.
        recipes.add(new UniversalProcessingRecipe(RecipeId.gt6Modern("f04/other/source_"
                + String.format(java.util.Locale.ROOT, "%04d", line) + suffix), RecipeMapId.gt6Modern("mixer"),
            List.of(ingredient(first.orElseThrow()), ingredient(second.orElseThrow())), List.of(compound(output, count)),
            List.of(10000), List.of(), List.of(), ticks, new EnergyRequirement(StarterEnergyTypes.KINETIC_ROTATION, 16),
            0, new RecipeFlags(false, true, true)));
    }
}

