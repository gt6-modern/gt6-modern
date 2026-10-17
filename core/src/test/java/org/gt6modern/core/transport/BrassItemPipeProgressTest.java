// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.gt6modern.core.machine.sensor.SensorReading;
import org.junit.jupiter.api.Test;

class BrassItemPipeProgressTest {
    @Test
    void scalesTransferCountAndCapacityThroughoutTheMatchingWindow() {
        assertEquals(new SensorReading(0, 64), BrassItemPipeProgress.reading(2, 0, 1, 40));
        assertEquals(new SensorReading(64, 64), BrassItemPipeProgress.reading(2, 1, 1, 40));
        assertEquals(new SensorReading(64, 64), BrassItemPipeProgress.reading(2, 1, 1, 59));
    }

    @Test
    void nonmatchingWindowsReadZeroWithoutChangingTheSuppliedSnapshot() {
        assertEquals(new SensorReading(0, 64), BrassItemPipeProgress.reading(2, 1, 1, 39));
        assertEquals(new SensorReading(0, 64), BrassItemPipeProgress.reading(2, 1, 1, 60));
        assertEquals(new SensorReading(64, 64), BrassItemPipeProgress.reading(2, 1, 1, 40));
    }

    @Test
    void usesFloorDivisionForNegativeGameTime() {
        assertEquals(new SensorReading(64, 64), BrassItemPipeProgress.reading(-1, 1, 1, -20));
        assertEquals(new SensorReading(64, 64), BrassItemPipeProgress.reading(-1, 1, 1, -1));
        assertEquals(new SensorReading(0, 64), BrassItemPipeProgress.reading(-1, 1, 1, -21));
        assertEquals(new SensorReading(0, 64), BrassItemPipeProgress.reading(-1, 1, 1, 0));
    }

    @Test
    void multipliesInLongPrecision() {
        long scaled = Integer.MAX_VALUE * 64L;
        assertEquals(new SensorReading(scaled, scaled),
            BrassItemPipeProgress.reading(2, Integer.MAX_VALUE, Integer.MAX_VALUE, 40));
    }
}
