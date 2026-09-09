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
        synchronized (ProcessingRecipePublication.LOCK) { return state.recipes(); }
    }

    public FluidRecipeIndex index() {
        synchronized (ProcessingRecipePublication.LOCK) { return state.index(); }
    }

    void replace(Collection<FluidProcessingRecipe> recipes) {
        publish(prepare(recipes));
    }

    static State prepare(Collection<FluidProcessingRecipe> recipes) {
        List<FluidProcessingRecipe> sorted = recipes.stream()
            .sorted(Comparator.comparing(FluidProcessingRecipe::id))
            .toList();
        return new State(sorted, new FluidRecipeIndex(sorted));
    }

    void publish(State prepared) {
        synchronized (ProcessingRecipePublication.LOCK) { state = prepared; }
    }

    record State(List<FluidProcessingRecipe> recipes, FluidRecipeIndex index) {
    }
}
