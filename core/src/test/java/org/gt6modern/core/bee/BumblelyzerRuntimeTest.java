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
    void parallelBatchIsCappedByLegacyLimitVoltageAndResources() {
        BumblelyzerRuntime runtime = new BumblelyzerRuntime();
        BumblelyzerRuntime.StartPlan full = runtime
            .tryStart(bee(false), 100, 10_000, 100, 100, 8192).orElseThrow();
        assertEquals(64, full.parallelCount(), "legacy NBT_PARALLEL = 64");
        assertEquals(64 * 16, full.energyPerTick(), "per-tick energy scales with copies");
        assertEquals(64 * 10, full.honeyMbToConsume());
        assertEquals(64, full.platesToConsume());
        assertEquals(64, full.durationTicks(), "parallel copies keep the recipe duration");

        BumblelyzerRuntime.StartPlan tierOne = runtime
            .tryStart(bee(false), 100, 10_000, 100, 100, 32).orElseThrow();
        assertEquals(2, tierOne.parallelCount(), "legacy mInput / mEUt caps tier 1 at 2");
        assertEquals(32, tierOne.energyPerTick());
        assertEquals(20, tierOne.honeyMbToConsume());
        assertEquals(2, tierOne.platesToConsume());

        assertEquals(32, runtime.tryStart(bee(false), 100, 10_000, 100, 100, 512)
            .orElseThrow().parallelCount(), "tier 3 voltage gate allows 32 copies");
        assertEquals(64, runtime.tryStart(bee(false), 100, 10_000, 100, 100, 2048)
            .orElseThrow().parallelCount(), "tier 4 voltage gate reaches the 64 parallel cap");

        assertEquals(37, runtime.tryStart(bee(false), 100, 370, 100, 100, 8192)
            .orElseThrow().parallelCount(), "honey limits copies");
        assertEquals(5, runtime.tryStart(bee(false), 100, 10_000, 5, 100, 8192)
            .orElseThrow().parallelCount(), "plates limit copies");
        assertEquals(3, runtime.tryStart(bee(false), 3, 10_000, 100, 100, 8192)
            .orElseThrow().parallelCount(), "bees limit copies");
        assertEquals(7, runtime.tryStart(bee(false), 100, 10_000, 100, 7, 8192)
            .orElseThrow().parallelCount(), "output room limits copies");
        assertTrue(runtime.tryStart(bee(false), 100, 9, 100, 100, 8192).isEmpty(),
            "less than one copy of honey refuses the scan");
        assertTrue(runtime.tryStart(bee(false), 100, 10_000, 100, 0, 8192).isEmpty(),
            "no output room refuses the run");
        assertTrue(runtime.tryStart(bee(false), 0, 10_000, 100, 100, 8192).isEmpty(),
            "no bees refuses the run");
    }

    @Test
    void passThroughBatchScalesEnergyAndCountWithoutConsumingResources() {
        BumblelyzerRuntime runtime = new BumblelyzerRuntime();
        BumblelyzerRuntime.StartPlan plan = runtime
            .tryStart(bee(true), 100, 0, 0, 100, 128).orElseThrow();
        assertEquals(8, plan.parallelCount(), "tier 2 voltage gate caps at 8");
        assertEquals(8 * 16, plan.energyPerTick());
        assertEquals(0, plan.honeyMbToConsume());
        assertEquals(0, plan.platesToConsume());
        assertEquals(1, plan.durationTicks());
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
