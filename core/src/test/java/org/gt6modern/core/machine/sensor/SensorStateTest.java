// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.sensor;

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
}
