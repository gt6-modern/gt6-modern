// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import java.util.Objects;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.recipe.RecipeId;

/** One fully planned processing transaction whose probability outputs are already fixed. */
public record BasicProcessingPlan(
    RecipeId recipeId,
    int batchCount,
    List<MaterialFormStack> consumedItemInputs,
    List<FluidVolume> consumedFluidInputs,
    List<MaterialFormStack> pendingItemOutputs,
    List<FluidVolume> pendingFluidOutputs,
    long durationTicks,
    long energyUnitsPerTick,
    boolean needsEmptyOutput
) {
    public BasicProcessingPlan {
        Objects.requireNonNull(recipeId, "recipeId");
        consumedItemInputs = copy("consumed item inputs", consumedItemInputs);
        consumedFluidInputs = copy("consumed fluid inputs", consumedFluidInputs);
        pendingItemOutputs = copy("pending item outputs", pendingItemOutputs);
        pendingFluidOutputs = copy("pending fluid outputs", pendingFluidOutputs);
        if (batchCount <= 0) {
            throw new IllegalArgumentException("Batch count must be positive");
        }
        if (durationTicks <= 0 || energyUnitsPerTick < 0) {
            throw new IllegalArgumentException("Invalid processing duration or energy rate");
        }
    }

    private static <T> List<T> copy(String name, List<T> values) {
        Objects.requireNonNull(values, name);
        if (values.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(name + " must not contain null");
        }
        return List.copyOf(values);
    }
}
