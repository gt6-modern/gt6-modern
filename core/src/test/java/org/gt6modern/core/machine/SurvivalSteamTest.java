// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class SurvivalSteamTest {
    @Test void restoredOverpressureIsAHazardInsteadOfAnOverflowingConversion() {
        SteamBoiler boiler = new SteamBoiler();
        boiler.restore(new SteamBoiler.Snapshot(1, 80, 1, false, 509920, 10000, 128));
        assertDoesNotThrow(() -> boiler.tick(false));
        assertTrue(boiler.explosive());
        assertEquals(1, boiler.snapshot().water());
        assertEquals(509920, boiler.snapshot().steam());
    }
    @Test void fuelRequiresIgnitionAndSpendsHeatWithoutReceiver() {
        SolidBurningBox box = new SolidBurningBox();
        assertEquals(0, box.tick(true).heat());
        box.insert(SolidBurningBox.Fuel.COAL, 2, false);
        assertEquals(0, box.tick(true).heat());
        box.ignite();
        assertEquals(0, box.tick(true).heat());
        assertEquals(1, box.snapshot().fuelCount());
        assertEquals(30000, box.snapshot().heat()); // 1600 ticks * 25 GU * 75%.
        assertEquals(24, box.tick(true).heat());
        assertEquals(29976, box.snapshot().heat());
        SolidBurningBox restored = new SolidBurningBox();
        restored.restore(box.snapshot());
        assertEquals(box.tick(true), restored.tick(true));
        assertEquals(box.snapshot(), restored.snapshot());
    }

    @Test void ashAndAirBlockRefuelingAndSimulationDoesNotMutate() {
        SolidBurningBox box = new SolidBurningBox();
        var empty = box.snapshot();
        assertEquals(64, box.insert(SolidBurningBox.Fuel.CHARCOAL, 64, true));
        assertEquals(empty, box.snapshot());
        box.insert(SolidBurningBox.Fuel.CHARCOAL, 64, false);
        box.ignite();
        box.tick(false);
        assertEquals(64, box.snapshot().fuelCount());
        assertFalse(box.snapshot().burning());
        box.ignite();
        box.tick(true);
        assertEquals(63, box.snapshot().fuelCount());
        assertEquals(1, box.snapshot().pendingAsh()); // MT.Charcoal: U/4 -> one small ash dust.
        for (int i = 0; i < 1250; i++) box.tick(true);
        assertEquals(1, box.snapshot().ashCount());
        assertEquals(62, box.snapshot().fuelCount());
    }

    @Test void boilerConservesWaterAndUsesPressureBoundaries() {
        SteamBoiler boiler = new SteamBoiler();
        assertEquals(4000, boiler.fillWater(5000, false, true));
        assertEquals(0, boiler.snapshot().water());
        boiler.fillWater(4000, true, false);
        boiler.receiveHeat(80, true);
        assertEquals(0, boiler.snapshot().heat());
        boiler.receiveHeat(80, false);
        boiler.tick(false);
        assertEquals(3999, boiler.snapshot().water());
        assertEquals(160, boiler.snapshot().steam());
        assertEquals(0, boiler.snapshot().heat());
        assertEquals(0, boiler.offeredSteam());
        boiler.restore(new SteamBoiler.Snapshot(1, 0, 0, true, 240001, 10000, 128));
        assertEquals(1, boiler.offeredSteam());
        boiler.restore(new SteamBoiler.Snapshot(1, 0, 0, true, 360000, 10000, 128));
        assertEquals(48, boiler.offeredSteam());
        boiler.restore(new SteamBoiler.Snapshot(1, 0, 0, true, 360001, 10000, 128));
        assertEquals(96, boiler.offeredSteam());
    }

    @Test void fullOrDifferentAshStackStopsNextFuelButDoesNotRecoverSpentHeat() {
        SolidBurningBox box = new SolidBurningBox();
        box.restore(new SolidBurningBox.Snapshot(1, SolidBurningBox.Fuel.COAL, 1,
            SolidBurningBox.Fuel.COAL, 64, SolidBurningBox.Fuel.COAL, 1, 24, true));
        assertEquals(24, box.tick(true).heat());
        assertEquals(1, box.snapshot().fuelCount());
        assertEquals(1, box.snapshot().pendingAsh());
        assertEquals(0, box.snapshot().heat());
        assertFalse(box.snapshot().burning());
        box.extractAsh(64, false);
        box.ignite();
        box.tick(true);
        assertEquals(0, box.snapshot().fuelCount());
        assertEquals(1, box.snapshot().ashCount());
        assertEquals(30000, box.snapshot().heat());
    }

    @Test void boilerCoolingCalcificationAndHazardsMatchSource() {
        SteamBoiler boiler = new SteamBoiler();
        boiler.restore(new SteamBoiler.Snapshot(1, 0, 0, false, 63999, 10000, 128));
        assertFalse(boiler.pressurizedBreak());
        boiler.restore(new SteamBoiler.Snapshot(1, 0, 0, false, 64000, 10000, 128));
        assertTrue(boiler.pressurizedBreak()); // UT.Code.scale is 1 + value*30/capacity.
        boiler.restore(new SteamBoiler.Snapshot(1, 2000, 0, false, 4000, 10000, 0));
        boiler.tick(false);
        assertEquals(464, boiler.snapshot().heat());
        assertEquals(928, boiler.snapshot().steam());
        boiler.restore(new SteamBoiler.Snapshot(1, 160, 3, false, 0, 10000, 128));
        boiler.tick(true);
        assertEquals(9998, boiler.snapshot().efficiency());
        assertEquals(319, boiler.snapshot().steam());
        boiler.restore(new SteamBoiler.Snapshot(1, 480001, 0, false, 0, 10000, 128));
        boiler.tick(false);
        assertTrue(boiler.explosive());
        boiler.restore(new SteamBoiler.Snapshot(1, 0, 0, false, 480000, 10000, 128));
        assertTrue(boiler.explosive());
        assertTrue(boiler.pressurizedBreak());
        assertEquals(10.0f, boiler.contactDamage());
        SteamBoiler restored = new SteamBoiler();
        restored.restore(boiler.snapshot());
        assertEquals(boiler.snapshot(), restored.snapshot());
        assertThrows(IllegalArgumentException.class,
            () -> restored.restore(new SteamBoiler.Snapshot(2, 0, 0, false, 0, 10000, 128)));
        assertEquals(boiler.snapshot(), restored.snapshot());
    }
}
