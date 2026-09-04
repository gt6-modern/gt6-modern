// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import java.util.Objects;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.form.MaterialFormStack;

/** State plus one-shot item and fluid outputs from one shared processing tick. */
public record BasicProcessingTickResult(
    ProcessingTickEvent event,
    BasicProcessingSnapshot state,
    List<MaterialFormStack> completedItemOutputs,
    List<FluidVolume> completedFluidOutputs
) {
    public BasicProcessingTickResult {
        Objects.requireNonNull(event, "event");
        Objects.requireNonNull(state, "state");
        completedItemOutputs = copy("completed item outputs", completedItemOutputs);
        completedFluidOutputs = copy("completed fluid outputs", completedFluidOutputs);
        boolean hasOutputs = !completedItemOutputs.isEmpty() || !completedFluidOutputs.isEmpty();
        if (event == ProcessingTickEvent.COMPLETED) {
            if (state.phase() != ProcessingPhase.IDLE) {
                throw new IllegalArgumentException("Completion must become idle");
            }
        } else if (hasOutputs) {
            throw new IllegalArgumentException("Only completion may emit outputs");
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
