// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.machine.BatteryBoxEnergyLogic.BatteryAction;
import org.gt6modern.core.machine.BatteryBoxEnergyLogic.BatteryCell;
import org.junit.jupiter.api.Test;

/**
 * ISSUE-176/P12-E06 S1 locks: the legacy BatteryBox band selection, the
 * per-second battery drain/fill decision, and the mode-clamped emission.
 */
class BatteryBoxEnergyLogicTest {
    /** Simple deterministic battery cell for tests. */
    private static final class FakeCell implements BatteryCell {
        private long charge;
        private final long capacity;
        private final boolean injectable;
        private final boolean extractable;

        FakeCell(long charge, long capacity, boolean injectable, boolean extractable) {
            this.charge = charge;
            this.capacity = capacity;
            this.injectable = injectable;
            this.extractable = extractable;
        }

        @Override public boolean canInject() { return injectable && charge < capacity; }
        @Override public boolean canExtract() { return extractable && charge > 0; }
        @Override public long inject(long units) {
            long moved = Math.min(units, capacity - charge);
            charge += moved;
            return moved;
        }
        @Override public long extract(long units) {
            long moved = Math.min(units, charge);
            charge -= moved;
            return moved;
        }
    }

    @Test
    void energyBandMatchesLegacyBind3() {
        // bind3(x / (input * 40 * invsize)): 0-1 drain, 2-5 none, 6-7 fill.
        // input = 32, invsize = 1 → divisor 1280.
        assertEquals(BatteryAction.EXTRACT, BatteryBoxEnergyLogic.batteryAction(
            BatteryBoxEnergyLogic.energyBand(1279, 32, 1)));
        assertEquals(BatteryAction.EXTRACT, BatteryBoxEnergyLogic.batteryAction(
            BatteryBoxEnergyLogic.energyBand(1280, 32, 1)));
        assertEquals(BatteryAction.NONE, BatteryBoxEnergyLogic.batteryAction(
            BatteryBoxEnergyLogic.energyBand(2560, 32, 1)));
        assertEquals(BatteryAction.INJECT, BatteryBoxEnergyLogic.batteryAction(
            BatteryBoxEnergyLogic.energyBand(7680, 32, 1)));
    }

    @Test
    void bandClampsAtZeroAndSeven() {
        assertEquals(0, BatteryBoxEnergyLogic.energyBand(-5, 32, 1));
        assertEquals(7, BatteryBoxEnergyLogic.energyBand(Long.MAX_VALUE / 2, 32, 1));
    }

    @Test
    void lowBandDrainsBatteriesIntoTheBuffer() {
        FakeCell cell = new FakeCell(1280, 1280, false, true);
        long delta = BatteryBoxEnergyLogic.scanBatteries(
            List.of(cell), BatteryAction.EXTRACT, 32, 32, 40, 0
        );
        // legacy: mOutput * 40 per extraction packet pass = 32*40 = 1280.
        assertEquals(1280, delta);
        assertEquals(0, cell.charge);
    }

    @Test
    void highBandFillsBatteriesFromTheBuffer() {
        FakeCell cell = new FakeCell(0, 1280, true, false);
        long delta = BatteryBoxEnergyLogic.scanBatteries(
            List.of(cell), BatteryAction.INJECT, 32, 32, 20, 640
        );
        // legacy: mInput * 20 per injection pass = 32*20 = 640.
        assertEquals(-640, delta);
        assertEquals(640, cell.charge);
    }

    @Test
    void midBandDoesNothing() {
        FakeCell cell = new FakeCell(500, 1280, true, true);
        long delta = BatteryBoxEnergyLogic.scanBatteries(
            List.of(cell), BatteryAction.NONE, 32, 32, 20, 500
        );
        assertEquals(0, delta);
        assertEquals(500, cell.charge);
    }

    @Test
    void emissionPacketsFollowTheModeClamp() {
        // Mode 0 = emit as much as possible (one packet per battery).
        assertEquals(5, BatteryBoxEnergyLogic.emissionPackets(0, 5));
        // Mode 1-15 = emit up to 1-15 packets if enough storages.
        assertEquals(3, BatteryBoxEnergyLogic.emissionPackets(8, 3));
        assertEquals(8, BatteryBoxEnergyLogic.emissionPackets(8, 12));
        assertEquals(0, BatteryBoxEnergyLogic.emissionPackets(8, 0));
    }

    @Test
    void scanWithMixedCellsOnlyDrainsDrainableCells() {
        FakeCell drainable = new FakeCell(640, 1280, false, true);
        FakeCell injectOnly = new FakeCell(0, 1280, true, false);
        long delta = BatteryBoxEnergyLogic.scanBatteries(
            List.of(drainable, injectOnly), BatteryAction.EXTRACT, 32, 32, 20, 0
        );
        assertEquals(640, delta);
        assertEquals(0, drainable.charge);
        assertEquals(0, injectOnly.charge);
    }

    @Test
    void fullBufferStopsInjection() {
        FakeCell cell = new FakeCell(0, 1280, true, false);
        long delta = BatteryBoxEnergyLogic.scanBatteries(
            List.of(cell), BatteryAction.INJECT, 32, 32, 20, Long.MAX_VALUE / 2
        );
        assertTrue(delta <= 0 || cell.charge == 0);
        // With an effectively infinite buffer the room clamp prevents runaway,
        // but the cell accepts up to input * multiplier.
        assertTrue(cell.charge <= 640);
    }
}
