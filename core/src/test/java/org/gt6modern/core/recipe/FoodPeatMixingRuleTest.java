// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.rule.FoodCropRuleCatalog;
import org.gt6modern.core.recipe.rule.FoodItemRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodPeatMixingRuleTest {
    @Test
    void propolisAndResinKeepBothAshPeatBranches() {
        // Food523-524 iterate ANY.Ash for both listAllpropolis and itemResin.
        for (String sourceName : List.of("listAllpropolis", "itemResin")) {
            var binder = item("example:" + sourceName.toLowerCase(java.util.Locale.ROOT), sourceName);
            var ash = material("ashes", "dust", 1);
            var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(binder)));
            var doubleIngot = index.find(StarterRecipeMaps.MIXER,
                List.of(material("peat", "ingot", 2), material("ashes", "dust", 2), binder), List.of(),
                StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
            assertMaterial(doubleIngot.itemOutputs().getFirst(), "peat_bituminous", "ingot_double", 1);
            var dust = index.find(StarterRecipeMaps.MIXER,
                List.of(material("peat", "dust", 1), ash, binder), List.of(),
                StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
            assertMaterial(dust.itemOutputs().getFirst(), "peat_bituminous", "dust", 1);
        }
    }

    @Test
    void tarKeepsBothDirectPeatBranches() {
        // Food529-530 have no ash input and the dust branch emits two items.
        var tar = item("example:tar", "itemTar");
        var index = new UniversalRecipeIndex(FoodItemRuleCatalog.expand(List.of(tar)));
        var ingot = index.find(StarterRecipeMaps.MIXER,
            List.of(material("peat", "ingot", 1), tar), List.of(),
            StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
        assertMaterial(ingot.itemOutputs().getFirst(), "peat_bituminous", "ingot_double", 1);
        var dust = index.find(StarterRecipeMaps.MIXER,
            List.of(material("peat", "dust", 1), tar), List.of(),
            StarterEnergyTypes.ELECTRICITY, 16).orElseThrow().recipe();
        assertMaterial(dust.itemOutputs().getFirst(), "peat_bituminous", "dust", 2);
    }

    private static void assertMaterial(RecipeItemStack stack, String material, String form, long count) {
        assertEquals(NamespacedId.parse("gt6modern:form_" + form), stack.itemId());
        assertEquals(count, stack.itemCount());
        assertEquals("\"gt6modern:" + material + "\"", stack.componentPatch().added()
            .get(NamespacedId.parse("gt6modern:material_id")));
    }

    private static RecipeItemStack item(String id, String sourceName) {
        return new RecipeItemStack(NamespacedId.parse(id), 1,
            Set.of(FoodCropRuleCatalog.tag(sourceName)), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static RecipeItemStack material(String material, String form, long count) {
        var identity = Map.of(NamespacedId.parse("gt6modern:material_id"),
            "\"gt6modern:" + material + "\"");
        return new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + form), count,
            Set.of(), identity, new RecipeComponentPatch(identity, Set.of()), Optional.empty());
    }
}
