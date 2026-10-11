// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.sensor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/** Behavior locks for the legacy sensor mode switch (pinned legacy 3703e403). */
class SensorRedstoneLogicTest {
    private static SensorRedstoneLogic.SensorSignal compute(SensorMode mode, long set, long v, long max) {
        return SensorRedstoneLogic.compute(mode, set, v, max);
    }

    @Test void displayShowsValueWithoutRedstone() {
        var signal = compute(SensorMode.DISPLAY, 0, 1234, 4000);
        assertEquals(0, signal.redstone());
        assertEquals(1234, signal.displayed());
    }

    @Test void displayTruncatesToUnsignedShort() {
        assertEquals(16959, compute(SensorMode.DISPLAY, 0, 999999, 0).displayed());
        assertEquals(65531, compute(SensorMode.DISPLAY, 0, -5, 0).displayed());
    }

    @Test void clampedModesDisplaySetPoint() {
        assertEquals(100, compute(SensorMode.GREATER, 100, 101, 0).displayed());
        assertEquals(100, compute(SensorMode.SCALE, 100, 50, 0).displayed());
        assertEquals(100, compute(SensorMode.FULL, 100, 200, 200).displayed());
    }

    @Test void setPointClampedToUnsignedShort() {
        assertEquals(65535, compute(SensorMode.EQUAL, 70000, 70000, 0).displayed());
        assertEquals(15, compute(SensorMode.EQUAL, 70000, 65535, 0).redstone());
    }

    @Test void greaterMatchesLegacyBoundary() {
        assertEquals(15, compute(SensorMode.GREATER, 100, 101, 0).redstone());
        assertEquals(0, compute(SensorMode.GREATER, 100, 100, 0).redstone());
        assertEquals(0, compute(SensorMode.GREATER, 100, 99, 0).redstone());
    }

    @Test void equalMatchesLegacyBoundary() {
        assertEquals(15, compute(SensorMode.EQUAL, 100, 100, 0).redstone());
        assertEquals(0, compute(SensorMode.EQUAL, 100, 101, 0).redstone());
        assertEquals(0, compute(SensorMode.EQUAL, 100, 99, 0).redstone());
    }

    @Test void smallerMatchesLegacyBoundary() {
        assertEquals(15, compute(SensorMode.SMALLER, 100, 99, 0).redstone());
        assertEquals(0, compute(SensorMode.SMALLER, 100, 100, 0).redstone());
        assertEquals(0, compute(SensorMode.SMALLER, 100, 101, 0).redstone());
    }

    @Test void scaleMatchesLegacyScaleFunction() {
        // UT.Code.scale: 0 at <=0, 15 at >=max, else 1 + value*14/max.
        assertEquals(0, compute(SensorMode.SCALE, 100, 0, 0).redstone());
        assertEquals(0, compute(SensorMode.SCALE, 100, -3, 0).redstone());
        assertEquals(15, compute(SensorMode.SCALE, 100, 100, 0).redstone());
        assertEquals(15, compute(SensorMode.SCALE, 100, 500, 0).redstone());
        // 50/100 -> 1 + 50*14/100 = 1 + 7 = 8
        assertEquals(8, compute(SensorMode.SCALE, 100, 50, 0).redstone());
        // 1 + 99*14/100 = 1 + 13 = 14 (integer division)
        assertEquals(14, compute(SensorMode.SCALE, 100, 99, 0).redstone());
    }

    @Test void percentUsesValueOverMax() {
        // percent = 100*50/200 = 25; redstone = scale(25,100,15) = 1 + 25*14/100 = 4.
        var signal = compute(SensorMode.PERCENT, 0, 50, 200);
        assertEquals(25, signal.displayed());
        assertEquals(4, signal.redstone());
        // Empty (max <= 0) shows 0 percent.
        var empty = compute(SensorMode.PERCENT, 0, 10, 0);
        assertEquals(0, empty.displayed());
        assertEquals(0, empty.redstone());
        // 100% -> 15.
        assertEquals(15, compute(SensorMode.PERCENT, 0, 200, 200).redstone());
    }

    @Test void fullAndNotFullAreInclusiveComplements() {
        assertEquals(15, compute(SensorMode.FULL, 0, 200, 200).redstone());
        assertEquals(0, compute(SensorMode.FULL, 0, 199, 200).redstone());
        assertEquals(0, compute(SensorMode.NOT_FULL, 0, 200, 200).redstone());
        assertEquals(15, compute(SensorMode.NOT_FULL, 0, 199, 200).redstone());
    }

    @Test void scaleHelperMatchesLegacyUtCode() {
        assertEquals(0, SensorRedstoneLogic.scale(0, 100, 15));
        assertEquals(15, SensorRedstoneLogic.scale(100, 100, 15));
        assertEquals(1, SensorRedstoneLogic.scale(1, 100, 15));
        assertEquals(15, SensorRedstoneLogic.scale(50, 0, 15)); // value >= max(0) → full scale
    }

    @Test void modeCycleMatchesLegacyScrewdriverOrder() {
        assertSame(SensorMode.PERCENT, SensorMode.DISPLAY.next());
        assertSame(SensorMode.DISPLAY, SensorMode.NOT_FULL.next());
        assertSame(SensorMode.DISPLAY, SensorMode.ofLegacyByte(0));
        assertSame(SensorMode.NOT_FULL, SensorMode.ofLegacyByte(7));
        assertSame(SensorMode.DISPLAY, SensorMode.ofLegacyByte(8));
    }
}
