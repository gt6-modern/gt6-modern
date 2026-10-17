// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.sensor;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Behavior locks for the legacy sensor runtime state (pinned legacy 3703e403). */
class SensorStateTest {
    @Test void tickReportsRedstoneTransitions() {
        SensorState state = new SensorState(SensorMode.GREATER, 10);
        assertTrue(state.tick(11, 0), "crossing above the set point must change output");
        assertEquals(15, state.redstone());
        assertFalse(state.tick(12, 0), "steady state must not re-signal");
        assertTrue(state.tick(9, 0));
        assertEquals(0, state.redstone());
    }

    @Test void cycleModeResetsRedstoneLikeLegacyScrewdriver() {
        SensorState state = new SensorState(SensorMode.FULL, 0);
        state.tick(5, 5);
        assertEquals(15, state.redstone());
        state.cycleMode();
        assertEquals(SensorMode.NOT_FULL, state.mode());
        assertEquals(0, state.redstone());
    }

    @Test void setPointIsClampedToLegacyPanelBounds() {
        SensorState state = new SensorState(SensorMode.GREATER, 50000);
        assertEquals(9999, state.setPoint());
        state.setSetPoint(-1);
        assertEquals(0, state.setPoint());
    }

    @Test void defaultStateIsDisplayWithNoRedstone() {
        SensorState state = new SensorState();
        assertEquals(SensorMode.DISPLAY, state.mode());
        assertEquals(0, state.redstone());
        assertFalse(state.tick(4096, 8192));
        assertEquals(0, state.redstone());
        assertEquals(4096, state.displayed());
    }

    @Test void constructorPreservesLegacyDecimalClamp() {
        SensorState state = new SensorState(SensorMode.SCALE, 12345);
        assertEquals(9999, state.setPoint());
    }

    @Test void tickReportsTrueOnlyOnRedstoneChange() {
        SensorState state = new SensorState(SensorMode.DISPLAY, 0);
        assertFalse(state.tick(1, 0), "DISPLAY always emits 0, so no transition");
        assertFalse(state.tick(2, 0));
        assertEquals(0, state.redstone());
    }

    @Test void clearRedstoneOutputPreservesAllMeasurementsDisplayAndConfiguration() {
        SensorState state = new SensorState(SensorMode.PERCENT, 7);
        state.toggleHexadecimal();
        state.setSetPoint(50_000);
        state.setAveragingLength(3);
        state.tick(30, 60);
        state.tick(60, 60);
        assertEquals(8, state.redstone());
        assertEquals(50, state.displayed());
        SensorState.Snapshot before = state.snapshot();

        state.clearRedstoneOutput();
        state.clearRedstoneOutput();

        assertEquals(0, state.redstone());
        assertEquals(before.mode(), state.mode());
        assertEquals(before.hexadecimal(), state.hexadecimal());
        assertEquals(before.setPoint(), state.setPoint());
        assertEquals(before.displayed(), state.displayed());
        assertEquals(before.currentValue(), state.currentValue());
        assertEquals(before.currentMax(), state.currentMax());
        assertEquals(before.averagingIndex(), state.averagingIndex());
        assertEquals(before.averagingValues().length, state.averagingLength());
        assertArrayEquals(before.averagingValues(), state.averagingValues());

        assertTrue(state.tick(90, 120));
        assertEquals(0, state.averagingIndex());
        assertArrayEquals(new int[] {90, 30, 60}, state.averagingValues());
        assertEquals(60, state.currentValue());
        assertEquals(120, state.currentMax());
        assertEquals(50, state.displayed());
        assertEquals(8, state.redstone());
        assertEquals(SensorMode.PERCENT, state.mode());
        assertTrue(state.hexadecimal());
        assertEquals(50_000, state.setPoint());
    }

    @Test void clearDoesNotInsertAZeroSampleOrChangeFullModeAndValidSaturation() {
        SensorState state = new SensorState(SensorMode.FULL, 9);
        state.setAveragingLength(2);
        state.tick(Long.MAX_VALUE, Long.MAX_VALUE);
        state.tick(Long.MAX_VALUE, Long.MAX_VALUE);
        assertEquals(15, state.redstone());

        state.clearRedstoneOutput();

        assertEquals(0, state.redstone());
        assertEquals(0, state.averagingIndex());
        assertArrayEquals(new int[] {Integer.MAX_VALUE, Integer.MAX_VALUE}, state.averagingValues());
        assertEquals(Integer.MAX_VALUE, state.currentValue());
        assertEquals(Integer.MAX_VALUE, state.currentMax());
        assertEquals(9, state.displayed());
        assertEquals(SensorMode.FULL, state.mode());
        assertTrue(state.tick(Long.MAX_VALUE, Long.MAX_VALUE));
        assertEquals(15, state.redstone());
        assertEquals(1, state.averagingIndex());
        assertFalse(state.tick(Long.MAX_VALUE, Long.MAX_VALUE));
    }
}
