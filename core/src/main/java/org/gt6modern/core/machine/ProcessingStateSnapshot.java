// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.recipe.RecipeId;

/** Immutable semantic state that can be retained across interruption or platform reload. */
public record ProcessingStateSnapshot(
    ProcessingPhase phase,
    Optional<RecipeId> selectedRecipeId,
    List<MaterialFormStack> pendingOutputs,
    long progressTicks,
    long durationTicks
) {
    public ProcessingStateSnapshot {
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(selectedRecipeId, "selectedRecipeId");
        Objects.requireNonNull(pendingOutputs, "pendingOutputs");
        pendingOutputs = List.copyOf(pendingOutputs);
        if (pendingOutputs.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Pending outputs must not contain null");
        }

        if (phase == ProcessingPhase.IDLE) {
            if (selectedRecipeId.isPresent() || !pendingOutputs.isEmpty()
                || progressTicks != 0 || durationTicks != 0) {
                throw new IllegalArgumentException("Idle processing state must be empty");
            }
        } else {
            if (selectedRecipeId.isEmpty()) {
                throw new IllegalArgumentException("Active processing state requires a recipe ID");
            }
            if (pendingOutputs.isEmpty()) {
                throw new IllegalArgumentException("Active processing state requires pending outputs");
            }
            if (durationTicks <= 0 || progressTicks < 0 || progressTicks > durationTicks) {
                throw new IllegalArgumentException("Invalid processing progress");
            }
            if (phase == ProcessingPhase.PROCESSING && progressTicks >= durationTicks) {
                throw new IllegalArgumentException("Processing state must be below its duration");
            }
            if ((phase == ProcessingPhase.OUTPUT_BLOCKED || phase == ProcessingPhase.AWAITING_COMPLETION)
                && progressTicks != durationTicks) {
                throw new IllegalArgumentException("Completed processing state must be at full progress");
            }
        }
    }

    public static ProcessingStateSnapshot idle() {
        return new ProcessingStateSnapshot(
            ProcessingPhase.IDLE,
            Optional.empty(),
            List.of(),
            0,
            0
        );
    }
}
