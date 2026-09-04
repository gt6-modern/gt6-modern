// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.List;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.form.StarterMaterialForms;
import org.gt6modern.core.material.StarterMaterials;
import org.gt6modern.core.recipe.generated.GeneratedReviewedProcessingRecipes;
import org.gt6modern.core.recipe.ore.OreProcessingRuleCatalog;
import org.gt6modern.core.recipe.ore.generated.GeneratedReviewedOreProcessingProfiles;

/** The first provenance-audited GT6 Crusher processing set. */
public final class StarterProcessingRecipes {
    private static final List<ProcessingRecipe> ALL = OreProcessingRuleCatalog.expand(
        GeneratedReviewedOreProcessingProfiles.all(),
        GeneratedReviewedProcessingRecipes.all(),
        StarterMaterials.createRegistry(),
        StarterMaterialForms.createRegistry(),
        CompleteContentCatalog.loadDefault(),
        CompleteFluidCatalog.loadDefault()
    );
    public static final ProcessingRecipe COPPER_ORE = require("crusher/copper_ore");
    public static final ProcessingRecipe GOLD_ORE = require("crusher/gold_ore");
    public static final ProcessingRecipe IRON_ORE = require("crusher/iron_ore");
    public static final ProcessingRecipe TIN_ORE = require("crusher/tin_ore");

    private StarterProcessingRecipes() {
    }

    public static List<ProcessingRecipe> all() {
        return ALL;
    }

    private static ProcessingRecipe require(String path) {
        RecipeId id = RecipeId.gt6Modern(path);
        return ALL.stream().filter(recipe -> recipe.id().equals(id)).findFirst()
            .orElseThrow(() -> new IllegalStateException("Missing generated recipe: " + id));
    }
}
