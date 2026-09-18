// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.CatalogRecipeFormResolver;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.core.recipe.rule.VanillaExplosivePressRuleDefinitions;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class VanillaExplosivePressConsumptionTest {
    private record Expected(int line, MaterialId groupMaterial, RecipeItemStack first,
                            RecipeItemStack second, RecipeItemStack output, long ticks) {}

    @Test
    void glowstoneAndSilicaLoopsPreserveEveryReachableDustMatrix() {
        var expected = expected();
        assertFalse(expected.isEmpty(), "The reviewed catalog must expose at least one source group member");
        var recipes = VanillaExplosivePressRuleDefinitions.all();
        assertEquals(expected.size(), recipes.size(), "Every source row expands only when both exact material forms exist");

        for (var tuple : expected) {
            String suffix = "/" + tuple.groupMaterial().value().path();
            var recipe = recipes.stream().filter(value -> value.id().toString().contains("source_"
                    + String.format(java.util.Locale.ROOT, "%04d", tuple.line())) && value.id().toString().endsWith(suffix))
                .findFirst().orElseThrow();
            assertEquals(StarterRecipeMaps.PRESS, recipe.recipeMapId());
            assertEquals(1, recipe.selector(), "ST.tag(1) is the Press selector, not a consumed catalyst slot");
            assertEquals(List.of(ingredient(tuple.first()), ingredient(tuple.second())), recipe.itemInputs());
            assertEquals(List.of(tuple.output()), recipe.itemOutputs());
            assertEquals(List.of(10000), recipe.outputChances());
            assertEquals(tuple.ticks(), recipe.durationTicks());
            assertEquals(new EnergyRequirement(StarterEnergyTypes.KINETIC_PUSH, 16), recipe.energy());
            assertEquals(new RecipeFlags(false, true, true), recipe.flags());
        }
    }

    private static List<Expected> expected() {
        var result = new ArrayList<Expected>();
        var redstone = material("MT.Redstone");
        for (var member : RuleMaterialProfiles.members("Glowstone")) {
            add(result, 777, member.materialId(), form(redstone, "block_dust", 4),
                form(member.materialId(), "block_dust", 4), item("minecraft:redstone_lamp", 9), 144);
            String[] groupForms = {"dust", "dust_small", "dust_tiny"};
            long[] counts = {4, 16, 36};
            int line = 778;
            for (int group = 0; group < 3; group++) for (long redstoneCount : counts)
                add(result, line++, member.materialId(), inputForm(redstone, "dust", redstoneCount),
                    inputForm(member.materialId(), groupForms[group], counts[group]), item("minecraft:redstone_lamp", 1), 16);
        }
        var gunpowder = material("MT.Gunpowder");
        for (var member : RuleMaterialProfiles.members("SiO2")) {
            add(result, 789, member.materialId(), form(gunpowder, "block_dust", 4),
                form(member.materialId(), "block_dust", 4), item("minecraft:tnt", 9), 144);
            String[] forms = {"dust", "dust_small", "dust_tiny"};
            long[] counts = {4, 16, 36};
            int line = 790;
            for (int group = 0; group < 3; group++) for (int powder = 0; powder < 3; powder++)
                add(result, line++, member.materialId(), inputForm(gunpowder, forms[powder], counts[powder]),
                    form(member.materialId(), forms[group], counts[group]), item("minecraft:tnt", 1), 16);
        }
        return List.copyOf(result);
    }

    private static void add(List<Expected> result, int line, MaterialId group, Optional<RecipeItemStack> first,
                            Optional<RecipeItemStack> second, RecipeItemStack output, long ticks) {
        if (first.isPresent() && second.isPresent()) result.add(new Expected(line, group,
            first.orElseThrow(), second.orElseThrow(), output, ticks));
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
