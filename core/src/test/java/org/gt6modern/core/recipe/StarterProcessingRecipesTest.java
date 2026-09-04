// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.BedrockOreMaterials;
import org.gt6modern.core.material.LargeVeinMaterials;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.StarterMaterials;
import org.junit.jupiter.api.Test;

class StarterProcessingRecipesTest {
    @Test
    void completeStarterCrusherSetMatchesLegacyRatiosDurationsAndPower() {
        assertEquals(
            List.of(
                RecipeId.gt6Modern("crusher/bauxite_ore"),
                RecipeId.gt6Modern("crusher/copper_ore"),
                RecipeId.gt6Modern("crusher/gold_ore"),
                RecipeId.gt6Modern("crusher/ilmenite_ore"),
                RecipeId.gt6Modern("crusher/iron_ore"),
                RecipeId.gt6Modern("crusher/oil_shale_ore"),
                RecipeId.gt6Modern("crusher/rutile_ore"),
                RecipeId.gt6Modern("crusher/tin_ore")
            ),
            StarterProcessingRecipes.all().stream()
                .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.CRUSHER))
                .map(ProcessingRecipe::id)
                .toList()
        );

        assertRecipe(
            StarterProcessingRecipes.COPPER_ORE,
            StarterMaterials.COPPER,
            List.of(stack(StarterMaterials.COPPER, StarterMaterialForms.CRUSHED, 2)),
            List.of(ProcessingRecipe.FULL_CHANCE),
            128
        );
        assertRecipe(
            StarterProcessingRecipes.GOLD_ORE,
            StarterMaterials.GOLD,
            List.of(
                stack(StarterMaterials.GOLD, StarterMaterialForms.CRUSHED, 2),
                stack(LargeVeinMaterials.CINNABAR, StarterMaterialForms.GEM, 1)
            ),
            List.of(ProcessingRecipe.FULL_CHANCE, 500),
            384
        );
        assertRecipe(
            StarterProcessingRecipes.IRON_ORE,
            StarterMaterials.IRON,
            List.of(stack(BedrockOreMaterials.HEMATITE, StarterMaterialForms.CRUSHED, 6)),
            List.of(ProcessingRecipe.FULL_CHANCE),
            1152
        );
        assertRecipe(
            StarterProcessingRecipes.TIN_ORE,
            StarterMaterials.TIN,
            List.of(stack(StarterMaterials.TIN, StarterMaterialForms.CRUSHED, 2)),
            List.of(ProcessingRecipe.FULL_CHANCE),
            128
        );
    }

    @Test
    void everyStarterInputRunsThroughTheCoreIndex() {
        RecipeIndex index = new RecipeIndex(StarterProcessingRecipes.all());

        for (ProcessingRecipe expected : StarterProcessingRecipes.all().stream()
                .filter(recipe -> recipe.recipeMapId().equals(StarterRecipeMaps.CRUSHER))
                .toList()) {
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
        Material inputMaterial,
        List<MaterialFormStack> outputs,
        List<Integer> outputChances,
        long duration
    ) {
        assertEquals(StarterRecipeMaps.CRUSHER, recipe.recipeMapId());
        assertEquals(stack(inputMaterial, StarterMaterialForms.ORE, 1), recipe.input());
        assertEquals(outputs, recipe.outputs());
        assertEquals(outputChances, recipe.outputChances());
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
