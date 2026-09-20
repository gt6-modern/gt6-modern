// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.List;
import org.gt6modern.core.fluid.FluidVolume;

public record UniversalRecipeMatch(UniversalProcessingRecipe recipe,
    List<RecipeItemAllocation> itemAllocations, List<FluidVolume> consumedFluids) {
    public UniversalRecipeMatch {
        java.util.Objects.requireNonNull(recipe, "recipe");
        itemAllocations = List.copyOf(itemAllocations);
        consumedFluids = List.copyOf(consumedFluids);
    }
}
