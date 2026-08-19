// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.List;
import org.gt6modern.core.recipe.generated.GeneratedReviewedProcessingRecipes;

/** The first provenance-audited GT6 Crusher processing set. */
public final class StarterProcessingRecipes {
    private static final List<ProcessingRecipe> ALL = GeneratedReviewedProcessingRecipes.all();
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
