// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.bee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Core contract of the Bumblelyzer runtime: the legacy dynamic recipe branches
 * (scanning: 10 mB honey + 1 tiny paper plate + 64 ticks @ 16 units/tick; pass-through:
 * 1 tick @ 16 units/tick, no consumption) and the busy/stall lifecycle.
 */
final class BumblelyzerRuntimeTest {

    private static BumbleItemState bee(boolean scanned) {
        return new BumbleItemState(0, BumbleMeta.DRONE, scanned);
    }

    @Test
    void scanPlanConsumesHoneyAndPlateOverSixtyFourTicks() {
        BumblelyzerRuntime runtime = new BumblelyzerRuntime();
        Optional<BumblelyzerRuntime.StartPlan> plan = runtime.tryStart(bee(false), 1000, 5);
        assertTrue(plan.isPresent(), "unscanned bee must resolve the scanning branch");
        BumblelyzerRuntime.StartPlan start = plan.orElseThrow();
        assertEquals(0, start.output().speciesId());
        assertTrue(start.output().scanned(), "scanning output is the scanned twin");
        assertEquals(64, start.durationTicks(), "legacy scan duration");
        assertEquals(16, start.energyPerTick(), "legacy scan energy rate");
        assertEquals(10, start.honeyMbToConsume(), "legacy honey cost");
        assertEquals(1, start.platesToConsume(), "legacy tiny paper plate cost");
        assertTrue(runtime.idle(), "tryStart alone must not start the job");
    }

    @Test
    void scanBranchRejectsWhenHoneyOrPlateIsMissing() {
        BumblelyzerRuntime runtime = new BumblelyzerRuntime();
        assertTrue(runtime.tryStart(bee(false), 9, 5).isEmpty(), "10 mB honey required");
        assertTrue(runtime.tryStart(bee(false), 1000, 0).isEmpty(), "one plate required");
    }

    @Test
    void passThroughBranchNeedsNoResourcesAndRunsOneTick() {
        BumblelyzerRuntime runtime = new BumblelyzerRuntime();
        Optional<BumblelyzerRuntime.StartPlan> plan = runtime.tryStart(bee(true), 0, 0);
        assertTrue(plan.isPresent(), "scanned bee always passes through");
        BumblelyzerRuntime.StartPlan start = plan.orElseThrow();
        assertEquals(1, start.durationTicks(), "legacy pass-through duration");
        assertEquals(0, start.honeyMbToConsume(), "pass-through consumes no honey");
        assertEquals(0, start.platesToConsume(), "pass-through consumes no plates");
        assertEquals(16, start.energyPerTick(), "pass-through still draws energy");
    }

    @Test
    void busyRuntimeRefusesNewJobs() {
        BumblelyzerRuntime runtime = new BumblelyzerRuntime();
        BumblelyzerRuntime.StartPlan plan = runtime.tryStart(bee(false), 100, 1).orElseThrow();
        runtime.begin(plan);
        assertFalse(runtime.idle());
        assertTrue(runtime.tryStart(bee(false), 100, 1).isEmpty(), "busy machine accepts nothing");
        assertEquals(64, runtime.remainingTicks(), "countdown untouched");
    }

    @Test
    void poweredTicksCountDownAndCompletionReportsOnce() {
        BumblelyzerRuntime runtime = new BumblelyzerRuntime();
        runtime.begin(runtime.tryStart(bee(false), 100, 1).orElseThrow());
        for (int i = 0; i < 63; i++) {
            assertEquals(BumblelyzerRuntime.TickEvent.RUNNING, runtime.tick(true));
        }
        assertEquals(1, runtime.remainingTicks());
        assertEquals(BumblelyzerRuntime.TickEvent.COMPLETED, runtime.tick(true));
        assertTrue(runtime.idle(), "completed job resets the runtime");
        assertNull(runtime.activePlan());
        assertEquals(BumblelyzerRuntime.TickEvent.IDLE, runtime.tick(true),
            "COMPLETED fires exactly once");
    }

    @Test
    void unpoweredTickStallsInsteadOfProgressing() {
        BumblelyzerRuntime runtime = new BumblelyzerRuntime();
        runtime.begin(runtime.tryStart(bee(false), 100, 1).orElseThrow());
        for (int i = 0; i < 10; i++) {
            assertEquals(BumblelyzerRuntime.TickEvent.RUNNING, runtime.tick(false));
        }
        assertEquals(64, runtime.remainingTicks(), "unpowered ticks never advance");
    }

    @Test
    void passThroughCompletesOnTheFirstPoweredTick() {
        BumblelyzerRuntime runtime = new BumblelyzerRuntime();
        BumblelyzerRuntime.StartPlan plan = runtime.tryStart(bee(true), 0, 0).orElseThrow();
        runtime.begin(plan);
        assertEquals(BumblelyzerRuntime.TickEvent.COMPLETED, runtime.tick(true));
        assertTrue(runtime.idle());
        assertEquals(BumblelyzerRuntime.TickEvent.IDLE, runtime.tick(true));
        assertEquals(bee(true), plan.output(), "pass-through output equals the input");
    }
}
