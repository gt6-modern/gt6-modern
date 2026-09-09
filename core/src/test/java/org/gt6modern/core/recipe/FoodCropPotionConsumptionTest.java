// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialForm;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.ChemistryMaterials;
import org.gt6modern.core.recipe.generated.GeneratedReviewedGeneralizedRecipes;
import org.junit.jupiter.api.Test;

/** Source-derived behavior fixtures for P12-F05, independent of generated row counts. */
class FoodCropPotionConsumptionTest {
    @Test
    void everyArsenicFormAndPotionBaseUsesItsSourceRatio() {
        RecipeIndex index = new RecipeIndex(GeneratedReviewedGeneralizedRecipes.all());
        MaterialForm[] forms = {StarterMaterialForms.DUST,
            StarterMaterialForms.SMALL_DUST, StarterMaterialForms.TINY_DUST};
        long[] counts = {1, 4, 9};
        String[] inputs = {"distilled_water", "potion_mundane", "potion_awkward", "potion_thick"};
        String[] outputs = {"potion_damage", "potion_damage", "potion_poison", "potion_damage_strong"};
        for (int form = 0; form < forms.length; form++) {
            var stack = new MaterialFormStack(
                new MaterialFormVariant(ChemistryMaterials.ARSENIC, forms[form]), counts[form]);
            for (int base = 0; base < inputs.length; base++) {
                long amount = base == 3 ? 250 : 750;
                var found = index.find(StarterRecipeMaps.DISTILLERY, List.of(stack),
                    List.of(volume(inputs[base], amount)), 16);
                assertTrue(found.isPresent(), "Missing Potions L61-64: " + forms[form].id() + "/" + inputs[base]);
                var recipe = found.orElseThrow();
                assertEquals(List.of(volume(outputs[base], amount)), recipe.fluidOutputs());
                assertEquals(base == 3 ? 16 : 48, recipe.durationTicks());
                assertEquals(List.of(RecipeItemInput.of(stack)), recipe.itemInputs());
                assertTrue(recipe.outputs().isEmpty());
            }
        }
    }

    @Test
    void distilleryMatchesArsenicAndAwkwardPotionWithoutInventingAnItemOutput() {
        // Loader_Recipes_Potions.java:60,63 @3703e403: dust As x1 + awkward750
        // -> poison750, 48 ticks. A missing item-to-fluid registration, an incorrect
        // input amount, or a fabricated solid byproduct must break this test.
        RecipeIndex index = new RecipeIndex(GeneratedReviewedGeneralizedRecipes.all());
        MaterialFormStack arsenic = new MaterialFormStack(
            new MaterialFormVariant(ChemistryMaterials.ARSENIC, StarterMaterialForms.DUST), 1);
        List<FluidVolume> fluids = List.of(volume("potion_awkward", 750));

        var match = index.find(StarterRecipeMaps.DISTILLERY, List.of(arsenic), fluids, 16);
        assertTrue(match.isPresent(),
            "Pinned Potions L63 must match actual arsenic dust plus 750 mB awkward potion");
        ProcessingRecipe recipe = match.orElseThrow();
        assertEquals(48, recipe.durationTicks());
        assertEquals(List.of(RecipeItemInput.of(arsenic)), recipe.itemInputs());
        assertEquals(fluids, recipe.fluidInputs());
        assertEquals(List.of(volume("potion_poison", 750)), recipe.fluidOutputs());
        assertTrue(recipe.outputs().isEmpty(), "Legacy ZL_IS creates no item byproduct");
        assertTrue(index.find(StarterRecipeMaps.DISTILLERY, List.of(arsenic),
            List.of(volume("potion_awkward", 749)), 16).isEmpty());
        assertTrue(index.find(StarterRecipeMaps.DISTILLERY, List.of(arsenic), fluids, 15)
            .isEmpty());
    }

    private static FluidVolume volume(String path, long amount) {
        return new FluidVolume(FluidId.gt6Modern(path), amount);
    }
}
