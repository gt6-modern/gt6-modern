// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.List;
import org.gt6modern.core.form.MaterialForm;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.Material;
import org.gt6modern.core.material.StarterMaterials;

/** The first provenance-audited GT6 Crusher processing set. */
public final class StarterProcessingRecipes {
    public static final ProcessingRecipe COPPER_ORE = crusherOre(
        StarterMaterials.COPPER,
        StarterMaterialForms.CRUSHED,
        128
    );
    public static final ProcessingRecipe IRON_ORE = crusherOre(
        StarterMaterials.IRON,
        StarterMaterialForms.DUST,
        384
    );
    public static final ProcessingRecipe GOLD_ORE = crusherOre(
        StarterMaterials.GOLD,
        StarterMaterialForms.CRUSHED,
        384
    );
    public static final ProcessingRecipe TIN_ORE = crusherOre(
        StarterMaterials.TIN,
        StarterMaterialForms.CRUSHED,
        128
    );

    private static final List<ProcessingRecipe> ALL = List.of(
        COPPER_ORE,
        GOLD_ORE,
        IRON_ORE,
        TIN_ORE
    );

    private StarterProcessingRecipes() {
    }

    public static List<ProcessingRecipe> all() {
        return ALL;
    }

    private static ProcessingRecipe crusherOre(
        Material material,
        MaterialForm outputForm,
        long durationTicks
    ) {
        String materialPath = material.id().value().path();
        return new ProcessingRecipe(
            RecipeId.gt6Modern("crusher/" + materialPath + "_ore"),
            StarterRecipeMaps.CRUSHER,
            stack(material, StarterMaterialForms.ORE, 1),
            List.of(stack(material, outputForm, 2)),
            durationTicks,
            new KineticPowerRequirement(16)
        );
    }

    private static MaterialFormStack stack(Material material, MaterialForm form, long count) {
        return new MaterialFormStack(new MaterialFormVariant(material, form), count);
    }
}
