// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.StarterMaterials;
import org.junit.jupiter.api.Test;

class StarterProcessingRecipesTest {
    @Test
    void completeStarterCrusherSetMatchesLegacyRatiosDurationsAndPower() {
        assertEquals(
            List.of(
                RecipeId.gt6Modern("crusher/copper_ore"),
                RecipeId.gt6Modern("crusher/gold_ore"),
                RecipeId.gt6Modern("crusher/iron_ore"),
                RecipeId.gt6Modern("crusher/tin_ore")
            ),
            StarterProcessingRecipes.all().stream().map(ProcessingRecipe::id).toList()
        );

        assertRecipe(
            StarterProcessingRecipes.COPPER_ORE,
            StarterMaterials.COPPER,
            StarterMaterialForms.CRUSHED,
            128
        );
        assertRecipe(
            StarterProcessingRecipes.GOLD_ORE,
            StarterMaterials.GOLD,
            StarterMaterialForms.CRUSHED,
            384
        );
        assertRecipe(
            StarterProcessingRecipes.IRON_ORE,
            StarterMaterials.IRON,
            StarterMaterialForms.DUST,
            384
        );
        assertRecipe(
            StarterProcessingRecipes.TIN_ORE,
            StarterMaterials.TIN,
            StarterMaterialForms.CRUSHED,
            128
        );
    }

    @Test
    void everyStarterInputRunsThroughTheCoreIndex() {
        RecipeIndex index = new RecipeIndex(StarterProcessingRecipes.all());

        for (ProcessingRecipe expected : StarterProcessingRecipes.all()) {
            assertEquals(expected, index.find(
                StarterRecipeMaps.CRUSHER,
                expected.input(),
                16
            ).orElseThrow());
        }
        assertFalse(index.find(
            StarterRecipeMaps.CRUSHER,
            stack(StarterMaterials.BRONZE, StarterMaterialForms.DUST, 1),
            16
        ).isPresent());
    }

    private static void assertRecipe(
        ProcessingRecipe recipe,
        Material material,
        org.gt6modern.core.form.MaterialForm outputForm,
        long duration
    ) {
        assertEquals(StarterRecipeMaps.CRUSHER, recipe.recipeMapId());
        assertEquals(stack(material, StarterMaterialForms.ORE, 1), recipe.input());
        assertEquals(List.of(stack(material, outputForm, 2)), recipe.outputs());
        assertEquals(duration, recipe.durationTicks());
        assertEquals(16, recipe.requiredPower().unitsPerTick());
    }

    private static MaterialFormStack stack(
        Material material,
        org.gt6modern.core.form.MaterialForm form,
        long count
    ) {
        return new MaterialFormStack(new MaterialFormVariant(material, form), count);
    }
}
