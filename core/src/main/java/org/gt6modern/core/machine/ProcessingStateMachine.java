// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.recipe.ProcessingRecipe;

/**
 * Pure-core lifecycle for one non-parallel processing machine.
 *
 * <p>The platform owns inventory transactions. It preflights storage, calls {@link #tryStart}, and
 * commits the declared recipe input in the same server-thread operation. It may accept a
 * {@link ProcessingTickEvent#COMPLETED} result only after a matching output-capacity preflight. An
 * active snapshot owns its buffered outputs, so restoring it never consumes the recipe input a
 * second time.</p>
 */
public final class ProcessingStateMachine {
    private ProcessingStateSnapshot state;

    public ProcessingStateMachine() {
        state = ProcessingStateSnapshot.idle();
    }

    private ProcessingStateMachine(ProcessingStateSnapshot state) {
        this.state = Objects.requireNonNull(state, "state");
    }

    public static ProcessingStateMachine restore(ProcessingStateSnapshot snapshot) {
        return new ProcessingStateMachine(snapshot);
    }

    public ProcessingStateSnapshot state() {
        return state;
    }

    /** Replaces the current state with a previously validated persistent snapshot. */
    public void restoreState(ProcessingStateSnapshot snapshot) {
        state = Objects.requireNonNull(snapshot, "snapshot");
    }

    /** Starts only when the supplied semantic storage snapshot contains the recipe input. */
    public boolean tryStart(ProcessingRecipe recipe, MaterialFormStack availableInput) {
        Objects.requireNonNull(recipe, "recipe");
        Objects.requireNonNull(availableInput, "availableInput");
        if (state.phase() != ProcessingPhase.IDLE) {
            throw new IllegalStateException("Cannot start a recipe while processing is active");
        }
        if (!availableInput.variant().equals(recipe.input().variant())
            || availableInput.itemCount() < recipe.input().itemCount()) {
            return false;
        }
        state = new ProcessingStateSnapshot(
            ProcessingPhase.PROCESSING,
            Optional.of(recipe.id()),
            recipe.outputs(),
            0,
            recipe.durationTicks()
        );
        return true;
    }

    /**
     * Advances at most one tick. Completion outputs are returned exactly once when capacity was
     * preflighted; otherwise the full-progress state remains explicitly blocked.
     */
    public ProcessingTickResult tick(boolean workAvailable, boolean outputsFit) {
        if (state.phase() == ProcessingPhase.IDLE) {
            return result(ProcessingTickEvent.IDLE, List.of());
        }
        if (!workAvailable) {
            return result(ProcessingTickEvent.PAUSED, List.of());
        }

        if (state.phase() == ProcessingPhase.OUTPUT_BLOCKED) {
            return outputsFit ? complete() : result(ProcessingTickEvent.OUTPUT_BLOCKED, List.of());
        }

        long nextProgress = state.progressTicks() + 1;
        if (nextProgress < state.durationTicks()) {
            state = new ProcessingStateSnapshot(
                ProcessingPhase.PROCESSING,
                state.selectedRecipeId(),
                state.pendingOutputs(),
                nextProgress,
                state.durationTicks()
            );
            return result(ProcessingTickEvent.PROGRESSED, List.of());
        }

        state = new ProcessingStateSnapshot(
            ProcessingPhase.OUTPUT_BLOCKED,
            state.selectedRecipeId(),
            state.pendingOutputs(),
            state.durationTicks(),
            state.durationTicks()
        );
        return outputsFit ? complete() : result(ProcessingTickEvent.OUTPUT_BLOCKED, List.of());
    }

    private ProcessingTickResult complete() {
        List<MaterialFormStack> completedOutputs = state.pendingOutputs();
        state = ProcessingStateSnapshot.idle();
        return result(ProcessingTickEvent.COMPLETED, completedOutputs);
    }

    private ProcessingTickResult result(
        ProcessingTickEvent event,
        List<MaterialFormStack> completedOutputs
    ) {
        return new ProcessingTickResult(event, state, completedOutputs);
    }
}
