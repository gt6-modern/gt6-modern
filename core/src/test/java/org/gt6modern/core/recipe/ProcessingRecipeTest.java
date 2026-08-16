// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.StarterMaterials;
import org.junit.jupiter.api.Test;

class ProcessingRecipeTest {
    private static final MaterialFormStack IRON_ORE = new MaterialFormStack(
        new MaterialFormVariant(StarterMaterials.IRON, StarterMaterialForms.ORE),
        1
    );
    private static final MaterialFormStack IRON_CRUSHED = new MaterialFormStack(
        new MaterialFormVariant(StarterMaterials.IRON, StarterMaterialForms.CRUSHED),
        2
    );

    @Test
    void representsTheInspectedCrusherRecipeWithoutMinecraftTypes() {
        ProcessingRecipe recipe = recipe(List.of(IRON_CRUSHED), 384, 16);

        assertEquals(RecipeId.gt6Modern("crusher/iron_ore"), recipe.id());
        assertEquals(StarterRecipeMaps.CRUSHER, recipe.recipeMapId());
        assertEquals(IRON_ORE, recipe.input());
        assertEquals(List.of(IRON_CRUSHED), recipe.outputs());
        assertEquals(384, recipe.durationTicks());
        assertEquals(16, recipe.requiredPower().unitsPerTick());
    }

    @Test
    void defensivelyCopiesOutputs() {
        List<MaterialFormStack> outputs = new ArrayList<>();
        outputs.add(IRON_CRUSHED);

        ProcessingRecipe recipe = recipe(outputs, 384, 16);
        outputs.clear();

        assertEquals(List.of(IRON_CRUSHED), recipe.outputs());
        assertThrows(UnsupportedOperationException.class, () -> recipe.outputs().clear());
    }

    @Test
    void rejectsMalformedRecipes() {
        assertThrows(NullPointerException.class, () -> new ProcessingRecipe(
            null, StarterRecipeMaps.CRUSHER, IRON_ORE, List.of(IRON_CRUSHED), 384,
            new KineticPowerRequirement(16)
        ));
        assertThrows(IllegalArgumentException.class, () -> recipe(List.of(), 384, 16));
        assertThrows(NullPointerException.class, () -> recipe(null, 384, 16));
        assertThrows(IllegalArgumentException.class, () -> recipe(List.of(IRON_CRUSHED), 0, 16));
        assertThrows(IllegalArgumentException.class, () -> recipe(List.of(IRON_CRUSHED), 384, 0));
    }

    private static ProcessingRecipe recipe(
        List<MaterialFormStack> outputs,
        long duration,
        long kineticPower
    ) {
        return new ProcessingRecipe(
            RecipeId.gt6Modern("crusher/iron_ore"),
            StarterRecipeMaps.CRUSHER,
            IRON_ORE,
            outputs,
            duration,
            new KineticPowerRequirement(kineticPower)
        );
    }
}
