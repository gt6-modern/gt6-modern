// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import org.gt6modern.core.recipe.RecipeItemAllocation;
import org.gt6modern.core.recipe.RecipeItemStack;

/** Universal item transaction plus the existing basic-machine work/fluid state. */
public record UniversalProcessingPlan(BasicProcessingPlan work,
        List<RecipeItemAllocation> itemAllocations, List<RecipeItemStack> pendingItems) {
    public UniversalProcessingPlan {
        java.util.Objects.requireNonNull(work);
        itemAllocations = List.copyOf(itemAllocations);
        pendingItems = List.copyOf(pendingItems);
    }
}
