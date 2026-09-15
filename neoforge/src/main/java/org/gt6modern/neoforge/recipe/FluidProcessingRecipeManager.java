// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.recipe;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import org.gt6modern.core.recipe.FluidProcessingRecipe;
import org.gt6modern.core.recipe.FluidRecipeIndex;

/** Atomically published fluid recipe state rebuilt by server data reload. */
public final class FluidProcessingRecipeManager {
    private static final FluidProcessingRecipeManager INSTANCE =
        new FluidProcessingRecipeManager();

    private volatile State state = new State(List.of(), new FluidRecipeIndex(List.of()));

    public static FluidProcessingRecipeManager instance() {
        return INSTANCE;
    }

    public List<FluidProcessingRecipe> recipes() {
        return state.recipes();
    }

    public FluidRecipeIndex index() {
        return state.index();
    }

    void replace(Collection<FluidProcessingRecipe> recipes) {
        List<FluidProcessingRecipe> sorted = recipes.stream()
            .sorted(Comparator.comparing(FluidProcessingRecipe::id))
            .toList();
        state = new State(sorted, new FluidRecipeIndex(sorted));
    }

    private record State(List<FluidProcessingRecipe> recipes, FluidRecipeIndex index) {
    }
}
