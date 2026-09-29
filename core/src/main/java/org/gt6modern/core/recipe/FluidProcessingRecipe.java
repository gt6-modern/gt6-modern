// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.form.MaterialFormStack;

/**
 * Immutable fluid-driven recipe model for the reviewed fluid-processing batches.
 *
 * <p>P12-F03: fluid recipes may now also declare guaranteed-or-chance item
 * outputs, which lets fluid-input/fluid+item-output rows such as the Drying
 * and Centrifuge sluice-juice families migrate without touching
 * {@link ProcessingRecipe}'s consumed-primary-item contract.</p>
 */
public record FluidProcessingRecipe(
    RecipeId id,
    RecipeMapId recipeMapId,
    int selector,
    List<FluidVolume> fluidInputs,
    List<FluidVolume> fluidOutputs,
    List<MaterialFormStack> itemOutputs,
    List<Integer> itemOutputChances,
    long durationTicks,
    EnergyRequirement requiredEnergy
) {
    /** Legacy fluid-only surface: no item outputs, everything guaranteed. */
    public FluidProcessingRecipe(
        RecipeId id,
        RecipeMapId recipeMapId,
        int selector,
        List<FluidVolume> fluidInputs,
        List<FluidVolume> fluidOutputs,
        long durationTicks,
        EnergyRequirement requiredEnergy
    ) {
        this(
            id,
            recipeMapId,
            selector,
            fluidInputs,
            fluidOutputs,
            List.of(),
            List.of(),
            durationTicks,
            requiredEnergy
        );
    }

    public FluidProcessingRecipe {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(recipeMapId, "recipeMapId");
        itemOutputs = List.copyOf(Objects.requireNonNull(itemOutputs, "itemOutputs"));
        fluidInputs = copyAndValidate("input", fluidInputs, false);
        fluidOutputs = copyAndValidate("output", fluidOutputs, !itemOutputs.isEmpty());
        Objects.requireNonNull(requiredEnergy, "requiredEnergy");
        if (selector < 0) {
            throw new IllegalArgumentException("Recipe selector must not be negative");
        }
        if (durationTicks <= 0) {
            throw new IllegalArgumentException("Processing duration must be positive");
        }
        if (itemOutputChances == null) {
            itemOutputChances = List.of();
        }
        itemOutputChances = List.copyOf(itemOutputChances);
        if (itemOutputChances.size() != itemOutputs.size()) {
            throw new IllegalArgumentException(
                "Item output chance count must match item output count: "
                    + itemOutputChances.size() + " != " + itemOutputs.size()
            );
        }
        for (int chance : itemOutputChances) {
            if (chance < 0 || chance > ProcessingRecipe.MAX_CHANCE_BASIS_POINTS) {
                throw new IllegalArgumentException(
                    "Item output chance must be within [0, 10000] basis points: " + chance
                );
            }
        }
    }

    public int itemOutputChanceBasisPoints(int index) {
        Integer chance = itemOutputChances.get(index);
        return chance == null ? ProcessingRecipe.FULL_CHANCE : chance;
    }

    private static List<FluidVolume> copyAndValidate(
        String kind, List<FluidVolume> volumes, boolean allowEmpty
    ) {
        List<FluidVolume> copied = List.copyOf(Objects.requireNonNull(volumes, kind));
        if (copied.isEmpty() && !allowEmpty) {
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
