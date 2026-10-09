// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.sensor;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Behavior locks for the B04 sensor panel averaging/hex/snapshot core. */
class B04SensorPanelStateTest {

    @Test void averagingStartsZeroFilledAndAveragesAllEntries() {
        SensorState state = new SensorState(SensorMode.DISPLAY, 0);
        state.setAveragingLength(4);
        assertEquals(4, state.averagingLength());
        assertArrayEquals(new int[4], state.averagingValues());
        // write 8 -> index 1, ring {0,8,0,0}, average = 8/4 = 2
        state.tick(8, 100);
        assertArrayEquals(new int[] {0, 8, 0, 0}, state.averagingValues());
        assertEquals(1, state.averagingIndex());
        assertEquals(2, state.currentValue());
        assertEquals(2, state.displayed());
    }

    @Test void ringWrapsOverwritingOldest() {
        SensorState state = new SensorState(SensorMode.SCALE, 100);
        state.setAveragingLength(3);
        state.tick(30, 100);
        state.tick(60, 100);
        state.tick(90, 100);
        assertArrayEquals(new int[] {90, 30, 60}, state.averagingValues());
        assertEquals(0, state.averagingIndex());
        assertEquals(60, state.currentValue());
        // next write overwrites slot 1 (value 30)
        state.tick(120, 100);
        assertArrayEquals(new int[] {90, 120, 60}, state.averagingValues());
    }

    @Test void resizeSaturatesBoundsAndNormalizesIndex() {
        SensorState state = new SensorState(SensorMode.DISPLAY, 0);
        state.setAveragingLength(10);
        state.tick(1, 0);
        state.tick(2, 0);
        state.tick(3, 0);
        assertEquals(3, state.averagingIndex());
        state.setAveragingLength(2);
        assertEquals(2, state.averagingLength());
        assertEquals(1, state.averagingIndex());
        assertArrayEquals(new int[] {0, 0}, state.averagingValues());
        state.setAveragingLength(0);
        assertEquals(1, state.averagingLength());
        state.setAveragingLength(100000);
        assertEquals(32767, state.averagingLength());
    }

    @Test void resizeDoesNotRecomputeOutputsImmediately() {
        SensorState state = new SensorState(SensorMode.DISPLAY, 0);
        state.setAveragingLength(2);
        state.tick(100, 100);
        assertEquals(50, state.displayed());
        state.setAveragingLength(1);
        assertEquals(50, state.displayed());
    }

    @Test void signedValuesSaturateToIntRange() {
        SensorState state = new SensorState(SensorMode.DISPLAY, 0);
        state.tick(5_000_000_000L, 9_000_000_000L);
        assertEquals(Integer.MAX_VALUE, state.currentValue());
        assertEquals(Integer.MAX_VALUE, state.currentMax());
        state.tick(-5_000_000_000L, -9_000_000_000L);
        assertEquals(Integer.MIN_VALUE, state.currentValue());
        assertEquals(Integer.MIN_VALUE, state.currentMax());
    }

    @Test void averageUsesJavaIntegerDivisionIncludingNegatives() {
        SensorState state = new SensorState(SensorMode.DISPLAY, 0);
        state.setAveragingLength(2);
        // ring {0,-5} -> sum -5 -> -5/2 = -2 (Java integer division truncation)
        state.tick(-5, 0);
        assertEquals(-2, state.currentValue());
    }

    @Test void maxIsLatestSampleNotAveraged() {
        SensorState state = new SensorState(SensorMode.DISPLAY, 0);
        state.setAveragingLength(4);
        state.tick(10, 1000);
        state.tick(20, 40);
        assertEquals(40, state.currentMax());
        // ring {0,10,20,0} -> sum 30 / 4 = 7
        assertEquals(7, state.currentValue());
    }

    @Test void comparisonsUseAveragedValueNotRawSample() {
        SensorState state = new SensorState(SensorMode.GREATER, 50);
        state.setAveragingLength(2);
        // average = (0+100)/2 = 50, not greater
        state.tick(100, 0);
        assertEquals(0, state.redstone());
        // average = (100+60)/2 = 80 > 50
        state.tick(60, 0);
        assertEquals(80, state.currentValue());
        assertEquals(15, state.redstone());
    }

    @Test void cycleModeKeepsHexDropsRedstoneAndChangesDisplayNextTick() {
        SensorState state = new SensorState(SensorMode.FULL, 0);
        state.toggleHexadecimal();
        state.tick(5, 5);
        assertEquals(15, state.redstone());
        state.cycleMode();
        assertTrue(state.hexadecimal());
        assertEquals(SensorMode.NOT_FULL, state.mode());
        assertEquals(0, state.redstone());
        // FULL/NOT_FULL display the set point, which is 0
        state.tick(5, 10);
        assertEquals(0, state.displayed());
    }

    @Test void decimalAdjustmentsUseStepsAndClamp() {
        SensorState state = new SensorState(SensorMode.GREATER, 0);
        state.adjustSetPoint(100);
        assertEquals(100, state.setPoint());
        state.adjustSetPoint(10);
        assertEquals(110, state.setPoint());
        state.adjustSetPoint(1);
        assertEquals(111, state.setPoint());
        state.adjustSetPoint(-10);
        assertEquals(101, state.setPoint());
        state.adjustSetPoint(-1);
        assertEquals(100, state.setPoint());
        state.adjustSetPoint(-1000);
        assertEquals(0, state.setPoint());
        state.adjustSetPoint(100000);
        assertEquals(9999, state.setPoint());
    }

    @Test void hexAdjustmentsUseUnsignedShortBounds() {
        SensorState state = new SensorState(SensorMode.GREATER, 0);
        state.toggleHexadecimal();
        state.adjustSetPoint(256);
        assertEquals(256, state.setPoint());
        state.adjustSetPoint(16);
        assertEquals(272, state.setPoint());
        state.adjustSetPoint(1);
        assertEquals(273, state.setPoint());
        state.adjustSetPoint(-16);
        assertEquals(257, state.setPoint());
        state.adjustSetPoint(-1);
        assertEquals(256, state.setPoint());
        state.adjustSetPoint(-300);
        assertEquals(0, state.setPoint());
        state.adjustSetPoint(70000);
        assertEquals(65535, state.setPoint());
    }

    @Test void toggledHexDoesNotTruncateSetPointUntilDecimalEdit() {
        SensorState state = new SensorState(SensorMode.GREATER, 9999);
        state.toggleHexadecimal();
        state.adjustSetPoint(1000);
        assertEquals(10999, state.setPoint());
        state.toggleHexadecimal();
        assertEquals(10999, state.setPoint());
        // decrement first, then clamp: 10999 - 1 = 10998 -> clamped 9999
        state.adjustSetPoint(-1);
        assertEquals(9999, state.setPoint());
        // setSetPoint clamps immediately under the decimal bound
        state.setSetPoint(10999);
        assertEquals(9999, state.setPoint());
    }

    @Test void hexSetPointPreservedThroughToggleUntilDecimalSet() {
        SensorState state = new SensorState(SensorMode.GREATER, 0);
        state.toggleHexadecimal();
        state.adjustSetPoint(50000);
        assertEquals(50000, state.setPoint());
        state.toggleHexadecimal();
        assertEquals(50000, state.setPoint());
        state.setSetPoint(50000);
        assertEquals(9999, state.setPoint());
    }

    @Test void snapshotsDefensivelyCopyRingAndRestoreResumes() {
        SensorState state = new SensorState(SensorMode.SCALE, 100);
        state.setAveragingLength(3);
        state.tick(10, 0);
        state.tick(20, 0);
        SensorState.Snapshot snap = state.snapshot();
        int[] first = snap.averagingValues();
        int[] second = snap.averagingValues();
        assertArrayEquals(first, second);
        // mutating an accessor result must not affect the snapshot
        first[0] = 999;
        assertArrayEquals(second, snap.averagingValues());

        SensorState restored = SensorState.restore(snap);
        assertEquals(state.mode(), restored.mode());
        assertEquals(state.setPoint(), restored.setPoint());
        assertEquals(state.averagingIndex(), restored.averagingIndex());
        assertArrayEquals(state.averagingValues(), restored.averagingValues());

        // resume ring exactly: next write hits same slot as the original
        state.tick(30, 0);
        restored.tick(30, 0);
        assertArrayEquals(state.averagingValues(), restored.averagingValues());
        assertEquals(state.currentValue(), restored.currentValue());
    }

    @Test void snapshotCopiesInputArrayOnConstruct() {
        int[] input = new int[] {1, 2, 3};
        SensorState.Snapshot snap = new SensorState.Snapshot(
            SensorMode.DISPLAY, false, 0, 0, 0, 0, 0, 0, input);
        input[0] = 99;
        assertEquals(1, snap.averagingValues()[0]);
    }

    @Test void restoreRejectsInvalidState() {
        SensorState base = new SensorState(SensorMode.DISPLAY, 0);
        SensorState.Snapshot valid = base.snapshot();

        assertThrows(IllegalArgumentException.class, () -> SensorState.restore(
            new SensorState.Snapshot(SensorMode.DISPLAY, false, 70000, 0, 0, 0, 0, 0, new int[] {0})));
        assertThrows(IllegalArgumentException.class, () -> SensorState.restore(
            new SensorState.Snapshot(SensorMode.DISPLAY, false, 0, 16, 0, 0, 0, 0, new int[] {0})));
        assertThrows(IllegalArgumentException.class, () -> SensorState.restore(
            new SensorState.Snapshot(SensorMode.DISPLAY, false, 0, 0, 70000, 0, 0, 0, new int[] {0})));
        assertThrows(IllegalArgumentException.class, () -> SensorState.restore(
            new SensorState.Snapshot(SensorMode.DISPLAY, false, 0, 0, 0, 0, 0, 0, new int[0])));
        assertThrows(IllegalArgumentException.class, () -> SensorState.restore(
            new SensorState.Snapshot(SensorMode.DISPLAY, false, 0, 0, 0, 0, 0, 3, new int[] {0, 0, 0})));
        assertThrows(IllegalArgumentException.class, () -> SensorState.restore(
            new SensorState.Snapshot(SensorMode.DISPLAY, false, 0, 0, 0, 0, 0, -1, new int[] {0})));
        assertThrows(IllegalArgumentException.class, () -> SensorState.restore(
            new SensorState.Snapshot(SensorMode.DISPLAY, false, -1, 0, 0, 0, 0, 0, new int[] {0})));

        // valid round-trips without error
        assertEquals(SensorMode.DISPLAY, SensorState.restore(valid).mode());
    }

    @Test void resetClearsEverything() {
        SensorState state = new SensorState(SensorMode.SCALE, 500);
        state.toggleHexadecimal();
        state.setAveragingLength(5);
        state.tick(100, 200);
        state.reset();
        assertEquals(SensorMode.DISPLAY, state.mode());
        assertFalse(state.hexadecimal());
        assertEquals(0, state.setPoint());
        assertEquals(0, state.redstone());
        assertEquals(0, state.displayed());
        assertEquals(0, state.currentValue());
        assertEquals(0, state.currentMax());
        assertEquals(1, state.averagingLength());
        assertEquals(0, state.averagingIndex());
        assertArrayEquals(new int[] {0}, state.averagingValues());
    }
}
