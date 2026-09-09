// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.recipe.rule.FoodMaterialRuleCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class FoodMaterialFamilyRuleTest {
    @Test
    void spoilagePreservesAllFourMeatFishFamiliesAndSevenSourceFormDurations() {
        var index = new UniversalRecipeIndex(FoodMaterialRuleCatalog.all());
        String[] forms = {"dust_tiny", "dust_small", "dust", "nugget", "chunk_gt", "billet", "ingot"};
        long[] ticks = {16, 36, 144, 16, 36, 96, 144};
        for (String material : List.of("meat_raw", "meat_cooked", "fish_raw", "fish_cooked")) {
            for (int form = 0; form < forms.length; form++) {
                var match = index.find(StarterRecipeMaps.FERMENTER,
                    List.of(item(material, forms[form])), List.of(), StarterEnergyTypes.HEAT, 16);
                assertTrue(match.isPresent(), material + "/" + forms[form] + " spoilage is missing");
                var recipe = match.orElseThrow().recipe();
                assertEquals(ticks[form], recipe.durationTicks());
                assertEquals(NamespacedId.parse("gt6modern:form_" + forms[form]),
                    recipe.itemOutputs().getFirst().itemId());
                String rotten = material.startsWith("meat") ? "meat_rotten" : "fish_rotten";
                assertEquals("\"gt6modern:" + rotten + "\"", recipe.itemOutputs().getFirst()
                    .componentPatch().added().get(NamespacedId.parse("gt6modern:material_id")));
            }
        }
    }

    @Test
    void compressionPairsTheThreeDeclaredPrefixesAcrossEightFoodMaterials() {
        var index = new UniversalRecipeIndex(FoodMaterialRuleCatalog.all());
        String[] inputs = {"dust_tiny", "dust_small", "dust"};
        String[] outputs = {"nugget", "chunk_gt", "ingot"};
        for (String material : List.of("meat_rotten", "meat_raw", "meat_cooked", "fish_rotten",
                "fish_raw", "fish_cooked", "soylent_green", "tofu")) {
            for (int form = 0; form < inputs.length; form++) {
                var match = index.find(StarterRecipeMaps.COMPRESSOR,
                    List.of(item(material, inputs[form])), List.of(), StarterEnergyTypes.KINETIC_PUSH, 16);
                assertTrue(match.isPresent(), material + "/" + inputs[form] + " compression is missing");
                assertEquals(16, match.orElseThrow().recipe().durationTicks());
                assertEquals(NamespacedId.parse("gt6modern:form_" + outputs[form]),
                    match.orElseThrow().recipe().itemOutputs().getFirst().itemId());
            }
        }
    }

    private static RecipeItemStack item(String material, String form) {
        return new RecipeItemStack(NamespacedId.parse("gt6modern:form_" + form), 1, Set.of(),
            Map.of(NamespacedId.parse("gt6modern:material_id"), "\"gt6modern:" + material + "\""),
            RecipeComponentPatch.EMPTY, Optional.empty());
    }
}
