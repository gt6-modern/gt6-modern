// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.*;
import org.junit.jupiter.api.Test;

class B04BarrelProgressTest {
    private static final FluidId INPUT = FluidId.gt6Modern("juice");
    private static final FluidId OUTPUT = FluidId.gt6Modern("wine");

    private static FluidProcessingRecipe recipe(long duration, long rate) {
        return new FluidProcessingRecipe(RecipeId.gt6Modern("b04_fixture"),
            RecipeMapId.gt6Modern("fermenter"), 0,
            List.of(new FluidVolume(INPUT, 100)), List.of(new FluidVolume(OUTPUT, 80)),
            duration, new EnergyRequirement(EnergyTypeId.gt6Modern("eu"), rate));
    }

    private static FluidProcessingRecipe recipe() { return recipe(2, 3); }

    private static FluidProcessingRecipe unitRecipe(long duration, long rate) {
        return new FluidProcessingRecipe(RecipeId.gt6Modern("b04_unit"),
            RecipeMapId.gt6Modern("fermenter"), 0,
            List.of(new FluidVolume(INPUT, 1)), List.of(new FluidVolume(OUTPUT, 1)),
            duration, new EnergyRequirement(EnergyTypeId.gt6Modern("eu"), rate));
    }

    @Test
    void initialClockIsZeroZero() {
        var state = new BarrelOperatingState(true);
        assertEquals(0, state.sealedTicks());
        assertEquals(0, state.maximumTicks());
        assertFalse(state.completedLastTick());
        assertEquals(new BarrelOperatingState.Snapshot(0, 0), state.snapshot());
    }

    @Test
    void discoveryIsZeroThenNineScaledWorkTicksThenFullTick() {
        var state = new BarrelOperatingState(true);
        state.softHammer(true);
        assertTrue(state.sealed());
        var contents = new FluidVolume(INPUT, 150);
        // discovery tick: max = ceil(6 * 150 / 100) = 9, clock stays 0.
        assertTrue(state.tick(recipe(), contents, false, false).isEmpty());
        assertEquals(0, state.sealedTicks());
        assertEquals(9, state.maximumTicks());
        for (int tick = 0; tick < 9; tick++) {
            assertTrue(state.tick(recipe(), contents, false, false).isEmpty());
            assertEquals(tick + 1, state.sealedTicks());
            assertEquals(9, state.maximumTicks());
        }
        assertEquals(9, state.sealedTicks());
        assertEquals(9, state.maximumTicks());
        assertFalse(state.completedLastTick());
        assertEquals(new FluidVolume(OUTPUT, 120),
            state.tick(recipe(), contents, false, false).orElseThrow());
        assertTrue(state.completedLastTick());
        assertTrue(state.sealed());
        assertEquals(0, state.sealedTicks());
        assertEquals(0, state.maximumTicks());
    }

    @Test
    void zeroYieldCompletionResetsWithoutSynthesizedProgress() {
        var state = new BarrelOperatingState(true);
        state.softHammer(true);
        var contents = new FluidVolume(INPUT, 1);
        assertTrue(state.tick(recipe(), contents, false, false).isEmpty());
        assertTrue(state.tick(recipe(), contents, false, false).isEmpty());
        assertTrue(state.tick(recipe(), contents, false, false).isEmpty());
        assertTrue(state.completedLastTick());
        assertEquals(0, state.sealedTicks());
        assertEquals(0, state.maximumTicks());
        assertTrue(state.sealed());
    }

    @Test
    void savedProgressExposesClockAndRecalculatesAfterDiscovery() {
        var state = new BarrelOperatingState(true);
        state.restore(new BarrelOperatingState.Snapshot(3, 7));
        assertTrue(state.sealed());
        assertEquals(7, state.sealedTicks());
        assertEquals(0, state.maximumTicks());
        assertFalse(state.completedLastTick());
        var contents = new FluidVolume(INPUT, 150);
        // first tick discovers max = ceil(6 * 150 / 100) = 9, clock stays 7.
        assertTrue(state.tick(recipe(), contents, false, false).isEmpty());
        assertEquals(7, state.sealedTicks());
        assertEquals(9, state.maximumTicks());
        // now selected: increment to 8/9.
        assertTrue(state.tick(recipe(), contents, false, false).isEmpty());
        assertEquals(8, state.sealedTicks());
        assertEquals(9, state.maximumTicks());
    }

    @Test
    void restoreClearsMaximumAndCompletionLatch() {
        var progressed = new BarrelOperatingState(true);
        progressed.softHammer(true);
        var contents = new FluidVolume(INPUT, 1);
        progressed.tick(recipe(), contents, false, false);
        progressed.tick(recipe(), contents, false, false);
        progressed.tick(recipe(), contents, false, false);
        assertTrue(progressed.completedLastTick());
        progressed.restore(new BarrelOperatingState.Snapshot(2, 0));
        assertFalse(progressed.completedLastTick());
        assertEquals(0, progressed.sealedTicks());
        assertEquals(0, progressed.maximumTicks());

        var state = new BarrelOperatingState(true);
        state.restore(new BarrelOperatingState.Snapshot(3, 7));
        assertEquals(7, state.sealedTicks());
        state.tick(recipe(), new FluidVolume(INPUT, 150), false, false);
        assertEquals(7, state.sealedTicks());
        assertEquals(9, state.maximumTicks());

        state.restore(new BarrelOperatingState.Snapshot(2, 0));
        assertEquals(0, state.sealedTicks());
        assertEquals(0, state.maximumTicks());
        assertFalse(state.completedLastTick());
    }

    @Test
    void invalidRecipeAndGasResetToZeroZero() {
        var state = new BarrelOperatingState(true);
        state.restore(new BarrelOperatingState.Snapshot(2, 5));
        var contents = new FluidVolume(INPUT, 150);
        assertTrue(state.tick(null, contents, false, false).isEmpty());
        assertEquals(0, state.sealedTicks());
        assertEquals(0, state.maximumTicks());
        state.restore(new BarrelOperatingState.Snapshot(2, 5));
        assertTrue(state.tick(recipe(), contents, true, false).isEmpty());
        assertEquals(0, state.sealedTicks());
        assertEquals(0, state.maximumTicks());
        state.restore(new BarrelOperatingState.Snapshot(2, 5));
        assertTrue(state.tick(recipe(), contents, false, true).isEmpty());
        assertEquals(0, state.sealedTicks());
        assertEquals(0, state.maximumTicks());
    }

    @Test
    void softHammerSealUnsealAndEmptyResetClocks() {
        var state = new BarrelOperatingState(true);
        state.softHammer(true);
        assertTrue(state.sealed());
        assertEquals(0, state.sealedTicks());
        assertEquals(0, state.maximumTicks());
        state.restore(new BarrelOperatingState.Snapshot(2, 7));
        state.tick(recipe(), new FluidVolume(INPUT, 150), false, false);
        assertEquals(7, state.sealedTicks());
        assertEquals(9, state.maximumTicks());
        state.softHammer(true);
        assertFalse(state.sealed());
        assertEquals(0, state.sealedTicks());
        assertEquals(0, state.maximumTicks());
        state.restore(new BarrelOperatingState.Snapshot(3, 7));
        state.tick(recipe(), new FluidVolume(INPUT, 150), false, false);
        assertEquals(7, state.sealedTicks());
        assertEquals(9, state.maximumTicks());
        state.softHammer(false);
        assertEquals(2, state.snapshot().mode());
        assertEquals(0, state.sealedTicks());
        assertEquals(0, state.maximumTicks());
        assertFalse(state.automaticOutput());
    }

    @Test
    void automaticOutputToggleDoesNotChangeClocks() {
        var state = new BarrelOperatingState(true);
        state.restore(new BarrelOperatingState.Snapshot(2, 7));
        state.tick(recipe(), new FluidVolume(INPUT, 150), false, false);
        assertEquals(7, state.sealedTicks());
        assertEquals(9, state.maximumTicks());
        state.toggleAutomaticOutput();
        assertTrue(state.automaticOutput());
        assertEquals(7, state.sealedTicks());
        assertEquals(9, state.maximumTicks());
        state.toggleAutomaticOutput();
        assertFalse(state.automaticOutput());
        assertEquals(7, state.sealedTicks());
        assertEquals(9, state.maximumTicks());
    }

    @Test
    void nonDivisibleCeilingMaxIsSeven() {
        var state = new BarrelOperatingState(true);
        state.softHammer(true);
        var contents = new FluidVolume(INPUT, 101);
        assertTrue(state.tick(recipe(), contents, false, false).isEmpty());
        assertEquals(0, state.sealedTicks());
        assertEquals(7, state.maximumTicks());
    }

    @Test
    void zeroRateWorkKeepsUnitMinimumOfOne() {
        var state = new BarrelOperatingState(true);
        state.softHammer(true);
        var contents = new FluidVolume(INPUT, 150);
        // work = max(1, 2 * 0) = 1; total = 1 * 150 = 150; max = ceil(150/100) = 2.
        assertTrue(state.tick(recipe(2, 0), contents, false, false).isEmpty());
        assertEquals(0, state.sealedTicks());
        assertEquals(2, state.maximumTicks());
        assertTrue(state.tick(recipe(2, 0), contents, false, false).isEmpty());
        assertEquals(1, state.sealedTicks());
        assertEquals(2, state.maximumTicks());
    }

    @Test
    void maximumLongValidProgressReadsExactThenNextTickResets() {
        var state = new BarrelOperatingState(true);
        state.restore(new BarrelOperatingState.Snapshot(2, Long.MAX_VALUE));
        assertEquals(Long.MAX_VALUE, state.sealedTicks());
        assertEquals(0, state.maximumTicks());
        var contents = new FluidVolume(INPUT, 1);
        var unit = unitRecipe(Long.MAX_VALUE, 1);
        // discovery: max = ceil(max(1, MAX * 1) * 1 / 1) = Long.MAX_VALUE; clock stays MAX.
        assertTrue(state.tick(unit, contents, false, false).isEmpty());
        assertEquals(Long.MAX_VALUE, state.sealedTicks());
        assertEquals(Long.MAX_VALUE, state.maximumTicks());
        // clock == max: completes next tick and resets progress.
        assertEquals(new FluidVolume(OUTPUT, 1),
            state.tick(unit, contents, false, false).orElseThrow());
        assertTrue(state.completedLastTick());
        assertEquals(0, state.sealedTicks());
        assertEquals(0, state.maximumTicks());
    }

    @Test
    void overflowResetsToZeroZero() {
        var state = new BarrelOperatingState(true);
        state.softHammer(true);
        var contents = new FluidVolume(INPUT, Long.MAX_VALUE);
        // total = multiplyExact(6, MAX) overflows.
        assertTrue(state.tick(recipe(), contents, false, false).isEmpty());
        assertEquals(0, state.sealedTicks());
        assertEquals(0, state.maximumTicks());
    }

    @Test
    void logisticsCannotSealAndStaysZero() {
        var state = new BarrelOperatingState(false);
        state.softHammer(true);
        assertFalse(state.sealed());
        assertEquals(0, state.sealedTicks());
        assertEquals(0, state.maximumTicks());
    }

    @Test
    void gettersPreserveActiveStateAndCompletionLatchLikeControlTwin() {
        var state = new BarrelOperatingState(true);
        var control = new BarrelOperatingState(true);
        state.softHammer(true);
        control.softHammer(true);
        var contents = new FluidVolume(INPUT, 1);
        state.tick(recipe(), contents, false, false);
        control.tick(recipe(), contents, false, false);
        // active state: repeated getters must not mutate anything.
        var beforeSnapshot = state.snapshot();
        var beforeMax = state.maximumTicks();
        var beforeLatch = state.completedLastTick();
        for (int read = 0; read < 3; read++) {
            assertEquals(0, state.sealedTicks());
            assertEquals(beforeMax, state.maximumTicks());
            assertFalse(state.completedLastTick());
        }
        assertEquals(beforeSnapshot, state.snapshot());
        assertEquals(beforeMax, state.maximumTicks());
        assertEquals(beforeLatch, state.completedLastTick());
        state.tick(recipe(), contents, false, false);
        control.tick(recipe(), contents, false, false);
        // completion tick: reading the latch repeatedly must not clear it.
        state.tick(recipe(), contents, false, false);
        control.tick(recipe(), contents, false, false);
        assertTrue(state.completedLastTick());
        assertTrue(state.completedLastTick());
        assertTrue(state.completedLastTick());
        assertTrue(control.completedLastTick());
        assertEquals(new BarrelOperatingState.Snapshot(2, 0), state.snapshot());
        assertEquals(0, state.sealedTicks());
        assertEquals(0, state.maximumTicks());
        assertEquals(state.snapshot(), control.snapshot());
        assertEquals(state.maximumTicks(), control.maximumTicks());
        // downstream executions remain identical after getter reads.
        var stateOut = state.tick(recipe(), new FluidVolume(INPUT, 150), false, false);
        var controlOut = control.tick(recipe(), new FluidVolume(INPUT, 150), false, false);
        assertEquals(controlOut, stateOut);
        assertEquals(state.snapshot(), control.snapshot());
        assertEquals(state.maximumTicks(), control.maximumTicks());
        assertEquals(state.completedLastTick(), control.completedLastTick());
    }
}
