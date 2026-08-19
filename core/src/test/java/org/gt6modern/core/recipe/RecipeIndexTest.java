// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.form.MaterialForm;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.StarterMaterials;
import org.junit.jupiter.api.Test;

class RecipeIndexTest {
    private static final RecipeMapId OTHER_MAP = RecipeMapId.gt6Modern("other");

    @Test
    void findsCorrectRecipeWithoutScanningUnrelatedBuckets() {
        ProcessingRecipe iron = recipe("crusher/iron", StarterMaterials.IRON,
            StarterMaterialForms.ORE, 1, 16);
        ProcessingRecipe copper = recipe("crusher/copper", StarterMaterials.COPPER,
            StarterMaterialForms.ORE, 1, 16);
        ProcessingRecipe otherMap = new ProcessingRecipe(
            RecipeId.gt6Modern("other/iron"), OTHER_MAP, iron.input(), iron.outputs(), 32,
            new KineticPowerRequirement(16)
        );
        RecipeIndex index = new RecipeIndex(List.of(copper, otherMap, iron));

        assertEquals(iron, index.find(StarterRecipeMaps.CRUSHER, iron.input(), 16).orElseThrow());
        assertEquals(iron, index.findById(iron.id()).orElseThrow());
        assertTrue(index.findById(RecipeId.gt6Modern("missing")).isEmpty());
        assertEquals(1, index.candidateCount(StarterRecipeMaps.CRUSHER, iron.input()));
        assertEquals(3, index.size());
    }

    @Test
    void rejectsInsufficientItemsOrPower() {
        ProcessingRecipe recipe = recipe("crusher/two_iron", StarterMaterials.IRON,
            StarterMaterialForms.ORE, 2, 16);
        RecipeIndex index = new RecipeIndex(List.of(recipe));

        assertTrue(index.find(StarterRecipeMaps.CRUSHER,
            stack(StarterMaterials.IRON, StarterMaterialForms.ORE, 1), 16).isEmpty());
        assertTrue(index.find(StarterRecipeMaps.CRUSHER,
            stack(StarterMaterials.IRON, StarterMaterialForms.ORE, 2), 15).isEmpty());
        assertEquals(recipe, index.find(StarterRecipeMaps.CRUSHER,
            stack(StarterMaterials.IRON, StarterMaterialForms.ORE, 2), 16).orElseThrow());
        assertThrows(IllegalArgumentException.class, () -> index.find(
            StarterRecipeMaps.CRUSHER, recipe.input(), -1
        ));
    }

    @Test
    void wrongMaterialOrFormDoesNotMatch() {
        ProcessingRecipe ironOre = recipe("crusher/iron", StarterMaterials.IRON,
            StarterMaterialForms.ORE, 1, 16);
        RecipeIndex index = new RecipeIndex(List.of(ironOre));

        assertTrue(index.find(StarterRecipeMaps.CRUSHER,
            stack(StarterMaterials.COPPER, StarterMaterialForms.ORE, 1), 16).isEmpty());
        assertTrue(index.find(StarterRecipeMaps.CRUSHER,
            stack(StarterMaterials.IRON, StarterMaterialForms.CRUSHED, 1), 16).isEmpty());
    }

    @Test
    void equivalentSemanticIdentityMatchesAsACommonTagAdapterWouldProduce() {
        ProcessingRecipe ironOre = recipe("crusher/iron", StarterMaterials.IRON,
            StarterMaterialForms.ORE, 1, 16);
        Material equivalentIron = new Material(
            StarterMaterials.IRON.id(),
            StarterMaterials.IRON.kind(),
            StarterMaterials.IRON.elementStats(),
            StarterMaterials.IRON.thermalProperties(),
            StarterMaterials.IRON.solidColor(),
            StarterMaterials.IRON.tags(),
            StarterMaterials.IRON.components()
        );
        RecipeIndex index = new RecipeIndex(List.of(ironOre));

        MaterialFormStack taggedEquivalent = stack(equivalentIron, StarterMaterialForms.ORE, 1);
        assertEquals(ironOre, index.find(
            StarterRecipeMaps.CRUSHER, taggedEquivalent, 16
        ).orElseThrow());
    }

    @Test
    void ambiguousCandidatesUseLowestStableRecipeId() {
        ProcessingRecipe zRecipe = recipe("crusher/z_variant", StarterMaterials.IRON,
            StarterMaterialForms.ORE, 1, 16);
        ProcessingRecipe aRecipe = recipe("crusher/a_variant", StarterMaterials.IRON,
            StarterMaterialForms.ORE, 1, 16);

        RecipeIndex forward = new RecipeIndex(List.of(zRecipe, aRecipe));
        RecipeIndex reverse = new RecipeIndex(List.of(aRecipe, zRecipe));

        assertEquals(aRecipe, forward.find(
            StarterRecipeMaps.CRUSHER, aRecipe.input(), 16
        ).orElseThrow());
        assertEquals(aRecipe, reverse.find(
            StarterRecipeMaps.CRUSHER, aRecipe.input(), 16
        ).orElseThrow());
    }

    @Test
    void duplicateRecipeIdsAreRejected() {
        ProcessingRecipe recipe = recipe("crusher/iron", StarterMaterials.IRON,
            StarterMaterialForms.ORE, 1, 16);
        IllegalArgumentException failure = assertThrows(
            IllegalArgumentException.class,
            () -> new RecipeIndex(List.of(recipe, recipe))
        );
        assertEquals("Duplicate recipe ID: gt6modern:crusher/iron", failure.getMessage());
    }

    private static ProcessingRecipe recipe(
        String path,
        Material material,
        MaterialForm form,
        long inputCount,
        long power
    ) {
        return new ProcessingRecipe(
            RecipeId.gt6Modern(path),
            StarterRecipeMaps.CRUSHER,
            stack(material, form, inputCount),
            List.of(stack(material, StarterMaterialForms.CRUSHED, 2)),
            128,
            new KineticPowerRequirement(power)
        );
    }

    private static MaterialFormStack stack(Material material, MaterialForm form, long count) {
        return new MaterialFormStack(new MaterialFormVariant(material, form), count);
    }
}
