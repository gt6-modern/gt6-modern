// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.ProcessingRecipe;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeItemInput;
import org.gt6modern.core.recipe.StarterProcessingRecipes;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.junit.jupiter.api.Test;

/** D130's phase-aware projection, independent of the world-host completion pulse. */
class B04BasicProcessingProgressProjectionTest {
    private static final RecipeId RECIPE = RecipeId.gt6Modern("test/progress_projection");
    private static final MaterialFormStack INPUT = StarterProcessingRecipes.COPPER_ORE.input();
    private static final MaterialFormStack OUTPUT =
        StarterProcessingRecipes.COPPER_ORE.outputs().getFirst();
    private static final FluidVolume FLUID_OUTPUT =
        new FluidVolume(StarterFluids.DISTILLED_WATER, 250);

    @Test
    void idleAndActuallyCompletedSnapshotsDoNotInferACompletionPulse() {
        assertReading(BasicProcessingSnapshot.idle(), 0, 1);
        BasicProcessingRuntime runtime = BasicProcessingRuntime.restore(
            active(ProcessingPhase.PROCESSING, 0, 1, 8)
        );

        BasicProcessingTickResult completed = runtime.tick(true, true);

        assertEquals(ProcessingTickEvent.COMPLETED, completed.event());
        assertReading(completed.state(), 0, 1);
        assertReading(runtime.state(), 0, 1);
    }

    @Test
    void processingAndEnergyShortagePauseKeepStoredTickUnits() {
        BasicProcessingSnapshot snapshot = active(ProcessingPhase.PROCESSING, 3, 10, 8);
        BasicProcessingRuntime runtime = BasicProcessingRuntime.restore(snapshot);
        assertReading(snapshot, 3, 10);

        BasicProcessingTickResult paused = runtime.tick(false, true);

        assertEquals(ProcessingTickEvent.PAUSED, paused.event());
        assertSame(snapshot, paused.state());
        assertReading(paused.state(), 3, 10);
        assertSame(snapshot, runtime.state());
    }

    @Test
    void emptyPendingOutputsDoNotTurnAnActiveSnapshotIntoCompletion() {
        BasicProcessingSnapshot snapshot = new BasicProcessingSnapshot(
            ProcessingPhase.PROCESSING, Optional.of(RECIPE), 1,
            List.of(), List.of(), 2, 5, 8
        );

        assertReading(snapshot, 2, 5);
        assertEquals(ProcessingPhase.PROCESSING, snapshot.phase());
    }

    @Test
    void blockedPositiveRateUsesFinalWorkWithoutConsumingRetainedOutputs() {
        BasicProcessingSnapshot snapshot = active(ProcessingPhase.OUTPUT_BLOCKED, 10, 10, 8);
        BasicProcessingRuntime runtime = BasicProcessingRuntime.restore(snapshot);

        assertReading(runtime.state(), 80, 80);
        assertReading(runtime.state(), 80, 80);
        assertSame(snapshot, runtime.state());
        assertEquals(Optional.of(RECIPE), snapshot.selectedRecipeId());
        assertEquals(1, snapshot.batchCount());
        assertEquals(List.of(OUTPUT), snapshot.pendingItemOutputs());
        assertEquals(List.of(FLUID_OUTPUT), snapshot.pendingFluidOutputs());
        assertEquals(10, snapshot.progressTicks());
        assertEquals(10, snapshot.durationTicks());
        assertEquals(8, snapshot.energyUnitsPerTick());

        BasicProcessingTickResult completed = runtime.tick(false, true);
        assertEquals(ProcessingTickEvent.COMPLETED, completed.event());
        assertEquals(List.of(OUTPUT), completed.completedItemOutputs());
        assertEquals(List.of(FLUID_OUTPUT), completed.completedFluidOutputs());
        assertTrue(runtime.tick(false, true).completedItemOutputs().isEmpty());
        assertTrue(runtime.tick(false, true).completedFluidOutputs().isEmpty());
    }

    @Test
    void positiveTuRateRemainsThePlannersStoredRate() {
        BasicProcessingPlan plan = plannedTask(true, 4, 3, 10_000);
        assertEquals(3, plan.energyUnitsPerTick());
        BasicProcessingRuntime runtime = new BasicProcessingRuntime();
        runtime.start(plan);

        assertReading(runtime.tick(true, false).state(), 1, 4);
        runtime.tick(true, false);
        runtime.tick(true, false);
        BasicProcessingTickResult blocked = runtime.tick(true, false);

        assertEquals(ProcessingTickEvent.OUTPUT_BLOCKED, blocked.event());
        assertReading(blocked.state(), 12, 12);
    }

    @Test
    void zeroRateUsesOneModernAdvancementUnitPerProgressTickIncludingTu() {
        for (boolean timeUnit : List.of(false, true)) {
            BasicProcessingPlan plan = plannedTask(timeUnit, 3, 0, 10_000);
            BasicProcessingRuntime runtime = new BasicProcessingRuntime();
            runtime.start(plan);

            assertReading(runtime.state(), 0, 3);
            assertReading(runtime.tick(true, false).state(), 1, 3);
            assertReading(runtime.tick(false, false).state(), 1, 3);
            assertReading(runtime.tick(true, false).state(), 2, 3);
            BasicProcessingTickResult blocked = runtime.tick(true, false);
            assertEquals(ProcessingTickEvent.OUTPUT_BLOCKED, blocked.event());
            assertReading(blocked.state(), 3, 3);
        }
    }

    @Test
    void roundedModernDurationIsAuthoritativeRatherThanReconstructedLegacyWork() {
        BasicProcessingPlan plan = plannedTask(false, 1, 3, 6_000);
        assertEquals(2, plan.durationTicks());
        assertEquals(3, plan.energyUnitsPerTick());
        BasicProcessingRuntime runtime = new BasicProcessingRuntime();
        runtime.start(plan);

        assertReading(runtime.tick(true, false).state(), 1, 2);
        BasicProcessingTickResult blocked = runtime.tick(true, false);

        assertEquals(ProcessingTickEvent.OUTPUT_BLOCKED, blocked.event());
        // Legacy rounds total work to 5; modern rounds duration first, giving 6.
        assertReading(blocked.state(), 6, 6);
    }

    @Test
    void exactLongMaximumAndBothMultiplicationBoundariesAreRepresentable() {
        assertReading(active(ProcessingPhase.OUTPUT_BLOCKED, 1, 1, Long.MAX_VALUE),
            Long.MAX_VALUE, Long.MAX_VALUE);
        assertReading(active(ProcessingPhase.OUTPUT_BLOCKED, Long.MAX_VALUE, Long.MAX_VALUE, 1),
            Long.MAX_VALUE, Long.MAX_VALUE);
        assertReading(active(ProcessingPhase.OUTPUT_BLOCKED, 7, 7, Long.MAX_VALUE / 7),
            Long.MAX_VALUE, Long.MAX_VALUE);
        assertReading(active(ProcessingPhase.OUTPUT_BLOCKED, 2, 2, Long.MAX_VALUE / 2),
            Long.MAX_VALUE - 1, Long.MAX_VALUE - 1);
        assertReading(active(ProcessingPhase.OUTPUT_BLOCKED, Long.MAX_VALUE, Long.MAX_VALUE, 0),
            Long.MAX_VALUE, Long.MAX_VALUE);
    }

    @Test
    void firstUnrepresentableBlockedProductsAreAbsentWithoutChangingTheDomain() {
        BasicProcessingSnapshot byRate = active(
            ProcessingPhase.OUTPUT_BLOCKED, 2, 2, Long.MAX_VALUE / 2 + 1
        );
        long firstDuration = Long.MAX_VALUE / 2 + 1;
        BasicProcessingSnapshot byDuration = active(
            ProcessingPhase.OUTPUT_BLOCKED, firstDuration, firstDuration, 2
        );

        assertEquals(Optional.empty(), byRate.progressReading());
        assertEquals(Optional.empty(), byDuration.progressReading());
        assertEquals(Optional.empty(), active(
            ProcessingPhase.OUTPUT_BLOCKED, Long.MAX_VALUE, Long.MAX_VALUE, Long.MAX_VALUE
        ).progressReading());
        assertEquals(Long.MAX_VALUE / 2 + 1, byRate.energyUnitsPerTick());
        assertEquals(firstDuration, byDuration.durationTicks());
    }

    @Test
    void processingDoesNotMultiplyTheFutureBlockedWork() {
        assertReading(active(
            ProcessingPhase.PROCESSING, Long.MAX_VALUE - 1, Long.MAX_VALUE, Long.MAX_VALUE
        ), Long.MAX_VALUE - 1, Long.MAX_VALUE);
        assertReading(active(ProcessingPhase.PROCESSING, 1, 2, Long.MAX_VALUE / 2 + 1), 1, 2);
    }

    @Test
    void unavailableTelemetryLeavesTheTaskRestorableAndCompletesOutputsExactlyOnce() {
        BasicProcessingSnapshot snapshot = active(
            ProcessingPhase.OUTPUT_BLOCKED, 2, 2, Long.MAX_VALUE / 2 + 1
        );
        BasicProcessingRuntime runtime = BasicProcessingRuntime.restore(snapshot);

        assertEquals(Optional.empty(), runtime.state().progressReading());
        assertEquals(Optional.empty(), runtime.state().progressReading());
        assertSame(snapshot, runtime.state());
        assertEquals(ProcessingTickEvent.OUTPUT_BLOCKED, runtime.tick(false, false).event());
        assertSame(snapshot, runtime.state());

        BasicProcessingTickResult completed = runtime.tick(false, true);
        assertEquals(ProcessingTickEvent.COMPLETED, completed.event());
        assertEquals(List.of(OUTPUT), completed.completedItemOutputs());
        assertEquals(List.of(FLUID_OUTPUT), completed.completedFluidOutputs());
        assertReading(runtime.state(), 0, 1);
        BasicProcessingTickResult idle = runtime.tick(true, true);
        assertEquals(ProcessingTickEvent.IDLE, idle.event());
        assertTrue(idle.completedItemOutputs().isEmpty());
        assertTrue(idle.completedFluidOutputs().isEmpty());
    }

    private static BasicProcessingSnapshot active(
        ProcessingPhase phase, long progress, long duration, long rate
    ) {
        return new BasicProcessingSnapshot(
            phase, Optional.of(RECIPE), 1, List.of(OUTPUT), List.of(FLUID_OUTPUT),
            progress, duration, rate
        );
    }

    private static BasicProcessingPlan plannedTask(
        boolean timeUnit, long duration, long rate, long efficiency
    ) {
        EnergyTypeId energyType = timeUnit
            ? EnergyTypeId.gt6Modern("tu") : StarterEnergyTypes.KINETIC_PUSH;
        BasicProcessingConfig config = new BasicProcessingConfig(
            StarterRecipeMaps.CRUSHER, energyType, 1, 4, 8,
            efficiency, 1, false, timeUnit
        );
        ProcessingRecipe recipe = ProcessingRecipe.generalized(
            RECIPE, StarterRecipeMaps.CRUSHER,
            List.of(new RecipeItemInput(INPUT.variant(), INPUT.itemCount())),
            List.of(OUTPUT), List.of(10_000), List.of(), List.of(FLUID_OUTPUT),
            duration, new EnergyRequirement(energyType, rate), 0, RecipeFlags.LEGACY_DEFAULTS
        );
        return BasicProcessingPlanner.plan(
            config, recipe, List.of(INPUT), List.of(), 1, bound -> 0
        );
    }

    private static void assertReading(BasicProcessingSnapshot snapshot, long value, long max) {
        assertEquals(Optional.of(new SensorReading(value, max)), snapshot.progressReading());
    }
}
