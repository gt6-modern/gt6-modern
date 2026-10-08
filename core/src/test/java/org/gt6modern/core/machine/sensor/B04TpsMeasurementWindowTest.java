// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.sensor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Pure tests for {@link TpsMeasurementWindow}. All timing is controlled via
 * explicit millisecond arguments; no Thread.sleep and no reliance on the real
 * wall clock.
 */
class B04TpsMeasurementWindowTest {

    @Test
    void freshInstanceStartsAt2000BeforeFirstSample() {
        TpsMeasurementWindow window = new TpsMeasurementWindow(0L);
        assertEquals(2000L, window.value());
        assertEquals(new SensorReading(2000L, 2000L), window.reading());
    }

    @Test
    void valueOnlyUpdatesEvery20LoadedTicks() {
        TpsMeasurementWindow window = new TpsMeasurementWindow(0L);
        for (int i = 1; i <= 19; i++) {
            window.onLoadedTick(1000L * i);
            assertEquals(2000L, window.value(),
                "value must not change before the 20th loaded tick");
        }
        window.onLoadedTick(20_000L);
        // delta = 20_000 - 0 = 20_000; 2_000_000 / 20_000 = 100
        assertEquals(100L, window.value(), "20th tick samples using delta since construction");
    }

    @Test
    void slowerPositiveWindowProducesLowerValue() {
        TpsMeasurementWindow window = new TpsMeasurementWindow(0L);
        for (int i = 0; i < 20; i++) window.onLoadedTick(0L);
        // delta = 0 -> fallback, sanity
        assertEquals(2000L, window.value());

        TpsMeasurementWindow slow = new TpsMeasurementWindow(0L);
        for (int i = 1; i <= 20; i++) slow.onLoadedTick(1000L * i);
        // delta = 20_000 -> 2_000_000 / 20_000 = 100
        assertEquals(100L, slow.value());
    }

    @Test
    void fasterPositiveWindowIsNotCappedAt2000() {
        TpsMeasurementWindow window = new TpsMeasurementWindow(0L);
        for (int i = 1; i <= 20; i++) window.onLoadedTick(10L * i);
        // delta = 200 -> 2_000_000 / 200 = 10_000, above the reported max and NOT clamped
        assertEquals(10_000L, window.value());
        assertEquals(10_000L, window.reading().value());
        assertEquals(2000L, window.reading().max());
        assertTrue(window.value() > 2000L, "fast positive samples must not be capped");
    }

    @Test
    void zeroDeltaFallsBackTo2000() {
        TpsMeasurementWindow window = new TpsMeasurementWindow(5000L);
        for (int i = 0; i < 20; i++) window.onLoadedTick(5000L);
        assertEquals(2000L, window.value());
    }

    @Test
    void negativeDeltaFallsBackTo2000() {
        TpsMeasurementWindow window = new TpsMeasurementWindow(5000L);
        for (int i = 0; i < 20; i++) window.onLoadedTick(4000L);
        assertEquals(2000L, window.value());
    }

    @Test
    void fortyTicksProducesTwoSamples() {
        TpsMeasurementWindow window = new TpsMeasurementWindow(0L);
        for (int i = 1; i <= 40; i++) window.onLoadedTick(500L * i);
        assertEquals(40L, window.loadedTicks());
        // second sample: delta = (500*40) - (500*20) = 10_000 -> 2_000_000 / 10_000 = 200
        assertEquals(200L, window.value());
    }

    @Test
    void sameInstanceGapIsIncludedInNextSample() {
        TpsMeasurementWindow window = new TpsMeasurementWindow(0L);
        // First sample at 20 loaded ticks 1000ms apart.
        for (int i = 1; i <= 20; i++) window.onLoadedTick(1000L * i);
        assertEquals(100L, window.value());
        // No calls during a long unloaded gap; the window is NOT re-anchored.
        // Next 20 loaded ticks are 1000ms apart starting well after the gap.
        long base = 1_000_000L;
        for (int i = 1; i <= 20; i++) window.onLoadedTick(base + 1000L * i);
        // delta = (base + 20_000) - 20_000 = base = 1_000_000 -> 2_000_000 / 1_000_000 = 2
        assertEquals(2L, window.value(), "the unloaded gap must be included in the next delta");
    }

    @Test
    void newInstanceAfterGapStartsFreshAt2000() {
        TpsMeasurementWindow oldWindow = new TpsMeasurementWindow(0L);
        for (int i = 1; i <= 20; i++) oldWindow.onLoadedTick(10L * i);
        assertTrue(oldWindow.value() > 2000L);

        // A fresh BE after a long gap constructs a NEW window: anchored at the new
        // wall clock, value 2000, counter 0, and does not inherit the old reading.
        TpsMeasurementWindow fresh = new TpsMeasurementWindow(9_999_999L);
        assertEquals(2000L, fresh.value());
        assertEquals(0L, fresh.loadedTicks());
    }
}
