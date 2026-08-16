// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.RecipeIndex;

/** Atomically published processing recipes rebuilt by each server data reload. */
public final class ProcessingRecipeManager {
    private static final ProcessingRecipeManager INSTANCE = new ProcessingRecipeManager();

    private volatile State state = new State(List.of(), new RecipeIndex(List.of()));

    public static ProcessingRecipeManager instance() {
        return INSTANCE;
    }

    public List<ProcessingRecipe> recipes() {
        return state.recipes();
    }

    public RecipeIndex index() {
        return state.index();
    }

    void replace(Collection<ProcessingRecipe> recipes) {
        List<ProcessingRecipe> sorted = recipes.stream()
            .sorted(Comparator.comparing(ProcessingRecipe::id))
            .toList();
        state = new State(sorted, new RecipeIndex(sorted));
    }

    private record State(List<ProcessingRecipe> recipes, RecipeIndex index) {
    }
}
