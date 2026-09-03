// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.form.MaterialFormStack;

/** Pure lifecycle for shared basic-processing machines after platform input commit. */
public final class BasicProcessingRuntime {
    private BasicProcessingSnapshot state;

    public BasicProcessingRuntime() {
        state = BasicProcessingSnapshot.idle();
    }

    private BasicProcessingRuntime(BasicProcessingSnapshot state) {
        this.state = Objects.requireNonNull(state, "state");
    }

    public static BasicProcessingRuntime restore(BasicProcessingSnapshot snapshot) {
        return new BasicProcessingRuntime(snapshot);
    }

    public BasicProcessingSnapshot state() {
        return state;
    }

    public void restoreState(BasicProcessingSnapshot snapshot) {
        state = Objects.requireNonNull(snapshot, "snapshot");
    }

    /** Starts a plan only after the caller atomically commits the plan's declared inputs. */
    public void start(BasicProcessingPlan plan) {
        Objects.requireNonNull(plan, "plan");
        if (state.phase() != ProcessingPhase.IDLE) {
            throw new IllegalStateException("Cannot start while basic processing is active");
        }
        state = new BasicProcessingSnapshot(
            ProcessingPhase.PROCESSING,
            Optional.of(plan.recipeId()),
            plan.batchCount(),
            plan.pendingItemOutputs(),
            plan.pendingFluidOutputs(),
            0,
            plan.durationTicks(),
            plan.energyUnitsPerTick()
        );
    }

    /** Advances at most one work tick and exposes buffered outputs exactly once. */
    public BasicProcessingTickResult tick(boolean workAvailable, boolean outputsFit) {
        if (state.phase() == ProcessingPhase.IDLE) {
            return result(ProcessingTickEvent.IDLE, List.of(), List.of());
        }
        if (state.phase() == ProcessingPhase.OUTPUT_BLOCKED) {
            return outputsFit
                ? complete()
                : result(ProcessingTickEvent.OUTPUT_BLOCKED, List.of(), List.of());
        }
        if (!workAvailable) {
            return result(ProcessingTickEvent.PAUSED, List.of(), List.of());
        }

        long nextProgress = Math.addExact(state.progressTicks(), 1);
        if (nextProgress < state.durationTicks()) {
            state = new BasicProcessingSnapshot(
                ProcessingPhase.PROCESSING,
                state.selectedRecipeId(),
                state.batchCount(),
                state.pendingItemOutputs(),
                state.pendingFluidOutputs(),
                nextProgress,
                state.durationTicks(),
                state.energyUnitsPerTick()
            );
            return result(ProcessingTickEvent.PROGRESSED, List.of(), List.of());
        }
        if (outputsFit) {
            return complete();
        }
        state = new BasicProcessingSnapshot(
            ProcessingPhase.OUTPUT_BLOCKED,
            state.selectedRecipeId(),
            state.batchCount(),
            state.pendingItemOutputs(),
            state.pendingFluidOutputs(),
            state.durationTicks(),
            state.durationTicks(),
            state.energyUnitsPerTick()
        );
        return result(ProcessingTickEvent.OUTPUT_BLOCKED, List.of(), List.of());
    }

    private BasicProcessingTickResult complete() {
        var itemOutputs = state.pendingItemOutputs();
        var fluidOutputs = state.pendingFluidOutputs();
        state = BasicProcessingSnapshot.idle();
        return result(ProcessingTickEvent.COMPLETED, itemOutputs, fluidOutputs);
    }

    private BasicProcessingTickResult result(
        ProcessingTickEvent event,
        List<MaterialFormStack> itemOutputs,
        List<FluidVolume> fluidOutputs
    ) {
        return new BasicProcessingTickResult(event, state, itemOutputs, fluidOutputs);
    }
}
