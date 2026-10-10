// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.transport.CatalogItemPipeState.Snapshot;
import org.junit.jupiter.api.Test;

class B04ItemPipeProgressProjectionTest {

    @Test
    void freshWindowReportsZeroProgressAndFullMaximum() {
        CatalogItemPipeState state = new CatalogItemPipeState(2);
        assertEquals(new SensorReading(0L, 128L), state.progressReading(0));
    }

    @Test
    void partialConsumptionScalesBySixtyFour() {
        CatalogItemPipeState state = new CatalogItemPipeState(4);
        assertEquals(new SensorReading(0L, 256L), state.progressReading(0));
        assertEquals(true, state.recordTransfer(0));
        assertEquals(new SensorReading(64L, 256L), state.progressReading(0));
        assertEquals(true, state.recordTransfer(0));
        assertEquals(new SensorReading(128L, 256L), state.progressReading(0));
        assertEquals(true, state.recordTransfer(0));
        assertEquals(new SensorReading(192L, 256L), state.progressReading(0));
    }

    @Test
    void fullWindowReportsValueEqualToMaximum() {
        CatalogItemPipeState state = new CatalogItemPipeState(2);
        assertEquals(true, state.recordTransfer(0));
        assertEquals(true, state.recordTransfer(0));
        assertEquals(new SensorReading(128L, 128L), state.progressReading(0));
    }

    @Test
    void rejectedOverflowDoesNotChangeProjection() {
        CatalogItemPipeState state = new CatalogItemPipeState(1);
        assertEquals(true, state.recordTransfer(0));
        assertEquals(new SensorReading(64L, 64L), state.progressReading(0));
        assertEquals(false, state.recordTransfer(0));
        assertEquals(new SensorReading(64L, 64L), state.progressReading(0));
        assertEquals(false, state.recordTransfer(0));
        assertEquals(new SensorReading(64L, 64L), state.progressReading(0));
    }

    @Test
    void lazyOldCurrentAndFutureWindowsReportCorrectly() {
        CatalogItemPipeState state = new CatalogItemPipeState(3);
        // no window established yet: every window looks fresh
        assertEquals(new SensorReading(0L, 192L), state.progressReading(0));
        assertEquals(new SensorReading(0L, 192L), state.progressReading(1000));
        // establish window 0 and consume one
        assertEquals(true, state.recordTransfer(0));
        assertEquals(new SensorReading(64L, 192L), state.progressReading(0));
        // same current window at a later tick
        assertEquals(new SensorReading(64L, 192L), state.progressReading(19));
        // future window is fresh
        assertEquals(new SensorReading(0L, 192L), state.progressReading(20));
        assertEquals(new SensorReading(0L, 192L), state.progressReading(123456));
        // establish window 20 with a successful charge
        assertEquals(true, state.recordTransfer(20));
        assertEquals(new SensorReading(64L, 192L), state.progressReading(20));
        assertEquals(new SensorReading(64L, 192L), state.progressReading(39));
        // prior window 0 has expired: not the tracked window, reads fresh
        assertEquals(new SensorReading(0L, 192L), state.progressReading(0));
        assertEquals(new SensorReading(0L, 192L), state.progressReading(-20));
    }

    @Test
    void negativeGameTimesUseFloorDivWindows() {
        CatalogItemPipeState state = new CatalogItemPipeState(2);
        // window of -1 is floorDiv(-1,20) = -1
        assertEquals(true, state.recordTransfer(-1));
        assertEquals(new SensorReading(64L, 128L), state.progressReading(-1));
        assertEquals(new SensorReading(64L, 128L), state.progressReading(-20));
        // -21 belongs to window -2, a different fresh window
        assertEquals(new SensorReading(0L, 128L), state.progressReading(-21));
        // -1 is still its own window
        assertEquals(new SensorReading(64L, 128L), state.progressReading(-1));
    }

    @Test
    void longExtremeGameTimesDoNotOverflow() {
        CatalogItemPipeState state = new CatalogItemPipeState(2);
        assertEquals(new SensorReading(0L, 128L), state.progressReading(Long.MAX_VALUE));
        assertEquals(true, state.recordTransfer(Long.MAX_VALUE));
        assertEquals(new SensorReading(64L, 128L), state.progressReading(Long.MAX_VALUE));
        assertEquals(new SensorReading(0L, 128L), state.progressReading(Long.MIN_VALUE));
        assertEquals(true, state.recordTransfer(Long.MIN_VALUE));
        assertEquals(new SensorReading(64L, 128L), state.progressReading(Long.MIN_VALUE));
    }

    @Test
    void progressReadingIsPureOverNontrivialSnapshot() {
        CatalogItemPipeState state = new CatalogItemPipeState(4);
        state.recordInput(AttachmentSide.UP, true);
        state.finishAttempt(false);
        state.recordInput(AttachmentSide.WEST, true);
        state.recordTransfer(0);
        state.cycleSideConfiguration(AttachmentSide.NORTH);
        state.cycleSideConfiguration(AttachmentSide.NORTH);
        Snapshot before = state.snapshot();
        SensorReading first = state.progressReading(0);
        SensorReading second = state.progressReading(0);
        SensorReading future = state.progressReading(100000);
        assertEquals(first, second);
        assertEquals(new SensorReading(64L, 256L), first);
        assertEquals(new SensorReading(0L, 256L), future);
        assertEquals(before, state.snapshot());
        assertEquals(new SensorReading(64L, 256L), state.progressReading(0));
    }

    @Test
    void integerMaxCapacityScalesWithoutOverflow() {
        CatalogItemPipeState state = new CatalogItemPipeState(Integer.MAX_VALUE);
        assertEquals(new SensorReading(0L, 137438953408L), state.progressReading(0));
        // use restore to avoid a huge loop
        state.restore(new Snapshot(0L, Integer.MAX_VALUE, null, null, 0, 0));
        assertEquals(new SensorReading(137438953408L, 137438953408L), state.progressReading(0));
        assertEquals(false, state.recordTransfer(0));
        assertEquals(new SensorReading(137438953408L, 137438953408L), state.progressReading(0));
    }
}
