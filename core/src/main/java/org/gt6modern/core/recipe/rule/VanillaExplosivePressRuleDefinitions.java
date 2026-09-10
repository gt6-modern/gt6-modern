// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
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

/** Vanilla L776-798 explosive Press family; implementation follows its focused behavior RED. */
public final class VanillaExplosivePressRuleDefinitions {
    public static final String LEGACY_SOURCE = "src/main/java/gregtech/loaders/c/Loader_Recipes_Vanilla.java";
    public static final String LEGACY_COMMIT = FormingRuleCatalog.LEGACY_COMMIT;

    private VanillaExplosivePressRuleDefinitions() {}

    private static final List<UniversalProcessingRecipe> RULES = definitions();

    public static List<UniversalProcessingRecipe> all() {
        return RULES;
    }

    private static List<UniversalProcessingRecipe> definitions() {
        var result = new ArrayList<UniversalProcessingRecipe>();
        var redstone = material("MT.Redstone");
        for (var member : RuleMaterialProfiles.members("Glowstone")) {
            add(result, 777, member.materialId(), form(redstone, "block_dust", 4),
                form(member.materialId(), "block_dust", 4), item("minecraft:redstone_lamp", 9), 144);
            String[] groupForms = {"dust", "dust_small", "dust_tiny"};
            long[] counts = {4, 16, 36};
            int line = 778;
            for (int group = 0; group < groupForms.length; group++) {
                for (long redstoneCount : counts) {
                    add(result, line++, member.materialId(), inputForm(redstone, "dust", redstoneCount),
                        inputForm(member.materialId(), groupForms[group], counts[group]),
                        item("minecraft:redstone_lamp", 1), 16);
                }
            }
        }
        var gunpowder = material("MT.Gunpowder");
        for (var member : RuleMaterialProfiles.members("SiO2")) {
            add(result, 789, member.materialId(), form(gunpowder, "block_dust", 4),
                form(member.materialId(), "block_dust", 4), item("minecraft:tnt", 9), 144);
            String[] forms = {"dust", "dust_small", "dust_tiny"};
            long[] counts = {4, 16, 36};
            int line = 790;
            for (int group = 0; group < forms.length; group++) {
                for (int powder = 0; powder < forms.length; powder++) {
                    add(result, line++, member.materialId(), inputForm(gunpowder, forms[powder], counts[powder]),
                        form(member.materialId(), forms[group], counts[group]), item("minecraft:tnt", 1), 16);
                }
            }
        }
        return List.copyOf(result);
    }

    private static void add(List<UniversalProcessingRecipe> result, int line, MaterialId member,
                            Optional<RecipeItemStack> first, Optional<RecipeItemStack> second,
                            RecipeItemStack output, long ticks) {
        if (first.isEmpty() || second.isEmpty()) return;
        result.add(new UniversalProcessingRecipe(RecipeId.gt6Modern("f04/vanilla/source_"
                + String.format(java.util.Locale.ROOT, "%04d", line) + "/" + member.value().path()),
            StarterRecipeMaps.PRESS, List.of(ingredient(first.orElseThrow()), ingredient(second.orElseThrow())),
            List.of(output), List.of(10000), List.of(), List.of(), ticks,
            new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), 0,
            new RecipeFlags(false, true, true), 1));
    }

    private static MaterialId material(String symbol) {
        return MaterialCatalog.loadDefault().resolveLegacySymbol(symbol).orElseThrow().id();
    }

    private static Optional<RecipeItemStack> form(MaterialId material, String form, long count) {
        return CatalogRecipeFormResolver.resolve(material, form, count);
    }

    private static Optional<RecipeItemStack> inputForm(MaterialId material, String form, long count) {
        if (!form.equals("dust")) return form(material, form, count);
        if (material.equals(material("MT.Redstone"))) return Optional.of(item("minecraft:redstone", count));
        if (material.equals(material("MT.Gunpowder"))) return Optional.of(item("minecraft:gunpowder", count));
        if (material.equals(material("MT.Glowstone"))) return Optional.of(item("minecraft:glowstone_dust", count));
        return form(material, form, count);
    }

    private static RecipeIngredient ingredient(RecipeItemStack stack) {
        return new RecipeIngredient(new RecipeItemSelector.Item(stack.itemId(), stack.components()), stack.itemCount());
    }

    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }
}

