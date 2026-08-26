// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.recipe.ProcessingRecipe;

/**
 * Pure-core lifecycle for one processing machine.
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
        return tryStart(recipe, availableInput, 1);
    }

    /** Starts one bounded batch, scaling only work and buffered deterministic outputs. */
    public boolean tryStart(ProcessingRecipe recipe, MaterialFormStack availableInput, int batchCount) {
        Objects.requireNonNull(recipe, "recipe");
        Objects.requireNonNull(availableInput, "availableInput");
        if (state.phase() != ProcessingPhase.IDLE) {
            throw new IllegalStateException("Cannot start a recipe while processing is active");
        }
        if (batchCount <= 0) {
            throw new IllegalArgumentException("Batch count must be positive");
        }
        long requiredInput = Math.multiplyExact(recipe.input().itemCount(), batchCount);
        if (!availableInput.variant().equals(recipe.input().variant())
            || availableInput.itemCount() < requiredInput) {
            return false;
        }
        List<MaterialFormStack> outputs = recipe.outputs().stream()
            .map(output -> new MaterialFormStack(
                output.variant(), Math.multiplyExact(output.itemCount(), batchCount)
            ))
            .toList();
        state = new ProcessingStateSnapshot(
            ProcessingPhase.PROCESSING,
            Optional.of(recipe.id()),
            outputs,
            0,
            Math.multiplyExact(recipe.durationTicks(), batchCount)
        );
        return true;
    }

    /**
     * Advances at most one tick. Completion outputs are returned exactly once when capacity was
     * preflighted; otherwise the full-progress state remains explicitly blocked.
     */
    public ProcessingTickResult tick(boolean workAvailable, boolean outputsFit) {
        return tick(workAvailable, outputsFit, true);
    }

    /**
     * Advances one tick and, once work is complete, requires the caller's explicit completion
     * signal before exposing buffered outputs.
     */
    public ProcessingTickResult tick(
        boolean workAvailable,
        boolean outputsFit,
        boolean completionAllowed
    ) {
        if (state.phase() == ProcessingPhase.IDLE) {
            return result(ProcessingTickEvent.IDLE, List.of());
        }
        if (!workAvailable) {
            return result(ProcessingTickEvent.PAUSED, List.of());
        }

        if (state.phase() == ProcessingPhase.AWAITING_COMPLETION) {
            if (!completionAllowed) {
                return result(ProcessingTickEvent.PAUSED, List.of());
            }
            return outputsFit ? complete() : blockOutput();
        }
        if (state.phase() == ProcessingPhase.OUTPUT_BLOCKED) {
            return outputsFit && completionAllowed
                ? complete()
                : result(ProcessingTickEvent.OUTPUT_BLOCKED, List.of());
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
            ProcessingPhase.AWAITING_COMPLETION,
            state.selectedRecipeId(),
            state.pendingOutputs(),
            state.durationTicks(),
            state.durationTicks()
        );
        if (!completionAllowed) {
            return result(ProcessingTickEvent.PAUSED, List.of());
        }
        return outputsFit ? complete() : blockOutput();
    }

    private ProcessingTickResult blockOutput() {
        state = new ProcessingStateSnapshot(
            ProcessingPhase.OUTPUT_BLOCKED,
            state.selectedRecipeId(), state.pendingOutputs(), state.progressTicks(), state.durationTicks()
        );
        return result(ProcessingTickEvent.OUTPUT_BLOCKED, List.of());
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
