// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;

/** Immutable fluid-only recipe model introduced for the inspected GT6 Mixer alloy case. */
public record FluidProcessingRecipe(
    RecipeId id,
    RecipeMapId recipeMapId,
    int selector,
    List<FluidVolume> fluidInputs,
    List<FluidVolume> fluidOutputs,
    long durationTicks,
    EnergyRequirement requiredEnergy
) {
    public FluidProcessingRecipe {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(recipeMapId, "recipeMapId");
        fluidInputs = copyAndValidate("input", fluidInputs);
        fluidOutputs = copyAndValidate("output", fluidOutputs);
        Objects.requireNonNull(requiredEnergy, "requiredEnergy");
        if (selector < 0) {
            throw new IllegalArgumentException("Recipe selector must not be negative");
        }
        if (durationTicks <= 0) {
            throw new IllegalArgumentException("Processing duration must be positive");
        }
    }

    private static List<FluidVolume> copyAndValidate(String kind, List<FluidVolume> volumes) {
        List<FluidVolume> copied = List.copyOf(Objects.requireNonNull(volumes, kind));
        if (copied.isEmpty()) {
            throw new IllegalArgumentException("Fluid recipe must have at least one " + kind);
        }
        Set<FluidId> ids = new HashSet<>();
        for (FluidVolume volume : copied) {
            if (!ids.add(volume.fluidId())) {
                throw new IllegalArgumentException(
                    "Duplicate fluid " + kind + " identity: " + volume.fluidId()
                );
            }
        }
        return copied;
    }
}
