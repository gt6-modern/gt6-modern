// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.StarterProcessingRecipes;
import org.junit.jupiter.api.Test;

class BasicProcessingRuntimeTest {
    private static final MaterialFormStack INPUT = StarterProcessingRecipes.COPPER_ORE.input();
    private static final MaterialFormStack OUTPUT =
        StarterProcessingRecipes.COPPER_ORE.outputs().getFirst();

    @Test
    void pausesWithoutEnergyThenBlocksAndCompletesBufferedOutputsExactlyOnce() {
        BasicProcessingRuntime runtime = new BasicProcessingRuntime();
        runtime.start(plan(2, 8));

        BasicProcessingTickResult paused = runtime.tick(false, true);
        assertEquals(ProcessingTickEvent.PAUSED, paused.event());
        assertEquals(0, paused.state().progressTicks());

        assertEquals(ProcessingTickEvent.PROGRESSED, runtime.tick(true, true).event());
        BasicProcessingTickResult blocked = runtime.tick(true, false);
        assertEquals(ProcessingTickEvent.OUTPUT_BLOCKED, blocked.event());
        assertEquals(List.of(), blocked.completedItemOutputs());
        assertEquals(List.of(), blocked.completedFluidOutputs());

        BasicProcessingRuntime restored = BasicProcessingRuntime.restore(blocked.state());
        BasicProcessingTickResult completed = restored.tick(false, true);
        assertEquals(ProcessingTickEvent.COMPLETED, completed.event());
        assertEquals(List.of(stack(OUTPUT, 2)), completed.completedItemOutputs());
        assertEquals(List.of(new FluidVolume(StarterFluids.DISTILLED_WATER, 250)),
            completed.completedFluidOutputs());
        assertEquals(ProcessingPhase.IDLE, completed.state().phase());

        BasicProcessingTickResult idle = restored.tick(true, true);
        assertEquals(ProcessingTickEvent.IDLE, idle.event());
        assertEquals(List.of(), idle.completedItemOutputs());
        assertEquals(List.of(), idle.completedFluidOutputs());
    }

    @Test
    void restoredActiveSnapshotContinuesWithoutStartingOrConsumingAgain() {
        BasicProcessingRuntime original = new BasicProcessingRuntime();
        original.start(plan(3, 4));
        original.tick(true, true);

        BasicProcessingSnapshot saved = original.state();
        BasicProcessingRuntime restored = BasicProcessingRuntime.restore(saved);

        assertThrows(IllegalStateException.class, () -> restored.start(plan(3, 4)));
        assertEquals(1, restored.state().progressTicks());
        assertEquals(ProcessingTickEvent.PROGRESSED, restored.tick(true, true).event());
        assertEquals(ProcessingTickEvent.COMPLETED, restored.tick(true, true).event());
    }

    @Test
    void permitsACompletedRecipeWhoseChanceOutputsAllFailed() {
        BasicProcessingPlan emptyOutputPlan = new BasicProcessingPlan(
            RecipeId.gt6Modern("test/no_output"),
            1,
            List.of(stack(INPUT, 1)),
            List.of(),
            List.of(),
            List.of(),
            1,
            0,
            false
        );
        BasicProcessingRuntime runtime = new BasicProcessingRuntime();
        runtime.start(emptyOutputPlan);

        BasicProcessingTickResult completed = runtime.tick(true, true);

        assertEquals(ProcessingTickEvent.COMPLETED, completed.event());
        assertEquals(List.of(), completed.completedItemOutputs());
        assertEquals(List.of(), completed.completedFluidOutputs());
    }

    private static BasicProcessingPlan plan(long duration, long energyRate) {
        return new BasicProcessingPlan(
            RecipeId.gt6Modern("test/runtime"),
            2,
            List.of(stack(INPUT, 2)),
            List.of(new FluidVolume(StarterFluids.STEAM, 500)),
            List.of(stack(OUTPUT, 2)),
            List.of(new FluidVolume(StarterFluids.DISTILLED_WATER, 250)),
            duration,
            energyRate,
            false
        );
    }

    private static MaterialFormStack stack(MaterialFormStack template, long count) {
        return new MaterialFormStack(template.variant(), count);
    }
}
