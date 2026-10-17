// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.recipe.RecipeId;

/** Immutable persistent state for the shared basic-processing lifecycle. */
public record BasicProcessingSnapshot(
    ProcessingPhase phase,
    Optional<RecipeId> selectedRecipeId,
    int batchCount,
    List<MaterialFormStack> pendingItemOutputs,
    List<FluidVolume> pendingFluidOutputs,
    long progressTicks,
    long durationTicks,
    long energyUnitsPerTick
) {
    public BasicProcessingSnapshot {
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(selectedRecipeId, "selectedRecipeId");
        pendingItemOutputs = copy("pending item outputs", pendingItemOutputs);
        pendingFluidOutputs = copy("pending fluid outputs", pendingFluidOutputs);

        if (phase == ProcessingPhase.IDLE) {
            if (selectedRecipeId.isPresent() || batchCount != 0
                || !pendingItemOutputs.isEmpty() || !pendingFluidOutputs.isEmpty()
                || progressTicks != 0 || durationTicks != 0 || energyUnitsPerTick != 0) {
                throw new IllegalArgumentException("Idle basic-processing state must be empty");
            }
        } else {
            if (phase != ProcessingPhase.PROCESSING && phase != ProcessingPhase.OUTPUT_BLOCKED) {
                throw new IllegalArgumentException("Unsupported basic-processing phase: " + phase);
            }
            if (selectedRecipeId.isEmpty() || batchCount <= 0) {
                throw new IllegalArgumentException(
                    "Active basic-processing state requires a recipe and batch"
                );
            }
            if (durationTicks <= 0 || progressTicks < 0 || progressTicks > durationTicks
                || energyUnitsPerTick < 0) {
                throw new IllegalArgumentException("Invalid basic-processing progress or energy rate");
            }
            if (phase == ProcessingPhase.PROCESSING && progressTicks >= durationTicks) {
                throw new IllegalArgumentException("Processing state must be below its duration");
            }
            if (phase == ProcessingPhase.OUTPUT_BLOCKED && progressTicks != durationTicks) {
                throw new IllegalArgumentException("Blocked output state must be at full progress");
            }
        }
    }

    public static BasicProcessingSnapshot idle() {
        return new BasicProcessingSnapshot(
            ProcessingPhase.IDLE,
            Optional.empty(),
            0,
            List.of(),
            List.of(),
            0,
            0,
            0
        );
    }

    /**
     * Projects the retained task without advancing it or inferring completion.
     * Processing (including a pause) uses ticks; blocked output uses final modern
     * work, or advancement units when the stored energy rate is zero. A real
     * completion pulse belongs to the world host, not this persistent snapshot.
     *
     * @return the phase reading, or empty when blocked positive-rate work cannot
     *     be represented as a long
     */
    public Optional<SensorReading> progressReading() {
        if (phase == ProcessingPhase.IDLE) {
            return Optional.of(new SensorReading(0, 1));
        }
        if (phase == ProcessingPhase.PROCESSING) {
            return Optional.of(new SensorReading(progressTicks, durationTicks));
        }
        if (energyUnitsPerTick > Long.MAX_VALUE / durationTicks) {
            return Optional.empty();
        }
        long work = energyUnitsPerTick > 0
            ? durationTicks * energyUnitsPerTick : durationTicks;
        return Optional.of(new SensorReading(work, work));
    }

    private static <T> List<T> copy(String name, List<T> values) {
        Objects.requireNonNull(values, name);
        if (values.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(name + " must not contain null");
        }
        return List.copyOf(values);
    }
}
