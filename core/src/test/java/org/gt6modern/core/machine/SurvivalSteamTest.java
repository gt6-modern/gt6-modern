// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class SurvivalSteamTest {
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({
        "1100,16,5000", "1101,20,4500", "1102,24,7500", "1103,16,10000",
        "1104,32,7000", "1105,112,8500", "1106,96,8500", "1107,128,10000",
        "1108,128,9000", "1109,256,10000", "1110,96,9000", "1111,24,8000",
        "1112,28,9000", "1150,64,5000", "1151,80,4500", "1152,96,7500",
        "1153,64,10000", "1154,128,7000", "1155,448,8500", "1156,384,8500",
        "1157,512,10000", "1158,512,9000", "1159,1024,10000", "1160,384,9000",
        "1161,96,8000", "1162,112,9000", "1199,16,2500"})
    void solidFamilyConsumesPaidFuelAndEmitsOwnRate(int id, int rate, int efficiency) {
        var box = new SolidBurningBox(id);
        assertTrue(SolidBurningBox.supports(id));
        assertEquals(rate, box.rate());
        assertEquals(efficiency, box.efficiency());
        assertEquals(0, box.tick(true).heat());
        box.ignite();
        assertEquals(0, box.tick(true).heat());
        assertEquals(0, box.snapshot().heat());
        assertEquals(1, box.insert("gt6modern:coal", "vanilla_coal", 1, false));
        box.ignite();
        assertEquals(0, box.tick(false).heat());
        assertEquals(1, box.snapshot().fuelCount());
        box.ignite();
        assertEquals(0, box.tick(true).heat());
        assertEquals(0, box.snapshot().fuelCount());
        assertEquals(40000L * efficiency / 10000, box.snapshot().heat());
        var restored = new SolidBurningBox(id);
        restored.restore(box.snapshot());
        assertEquals(rate, restored.tick(true).heat());
        assertEquals(40000L * efficiency / 10000 - rate, restored.snapshot().heat());
        assertEquals(0, restored.snapshot().fuelCount());
    }

    @Test void unrelatedCatalogIdsAreNotSolidBoxes() {
        for (int id : new int[]{1099, 1113, 1149, 1163, 1198, 1200, 1202})
            assertFalse(SolidBurningBox.supports(id));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"1102,5625", "1199,1875"})
    void vanillaPlankPaysExactHeatAndTinyAsh(int id, long expectedHeat) {
        var box = new SolidBurningBox(id);
        assertEquals(1, box.insert("gt6modern:wood", "vanilla_oak_planks", 1, false));
        box.ignite();
        assertEquals(0, box.tick(true).heat());
        assertEquals(expectedHeat, box.snapshot().heat());
        assertEquals(0, box.snapshot().fuelCount());
        assertEquals("gt6modern:ashes", box.snapshot().pendingMaterial());
        assertEquals("tiny_dust", box.snapshot().pendingForm());
        assertEquals(1, box.snapshot().pendingAsh());
    }
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {1102, 1199})
    void pendingPlankAshBlocksFurtherConsumptionUntilRoomExists(int id) {
        var box = new SolidBurningBox(id);
        box.restore(new SolidBurningBox.Snapshot(3, "gt6modern:wood", "vanilla_oak_planks", 1,
            "gt6modern:ashes", "tiny_dust", 64, "gt6modern:ashes", "tiny_dust", 1, 0, true));
        box.tick(true);
        assertEquals(1, box.snapshot().fuelCount());
        assertEquals(1, box.snapshot().pendingAsh());
        assertEquals(64, box.snapshot().ashCount());
        assertEquals(1, box.extractAsh(1, false));
        box.ignite(); box.tick(true);
        assertEquals(0, box.snapshot().fuelCount());
        assertEquals(64, box.snapshot().ashCount());
        assertEquals(1, box.snapshot().pendingAsh());
        assertThrows(IllegalArgumentException.class, () -> box.insert("gt6modern:wood", "vanilla_crimson_planks", 1, false));
        assertThrows(IllegalArgumentException.class, () -> new SolidBurningBox.Snapshot(3,
            "gt6modern:coal", "vanilla_oak_planks", 1, null, null, 0, null, null, 0, 0, false));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {1102, 1199})
    void matchingAshFormsRespectWholeStackCapacityAndClearIdentityAfterExtraction(int id) {
        for (String form : new String[]{"tiny_dust", "dust_small", "dust"}) {
            var box = new SolidBurningBox(id);
            box.restore(new SolidBurningBox.Snapshot(3, "gt6modern:coal", "dust", 1,
                "gt6modern:dark_ashes", form, 63, "gt6modern:dark_ashes", form, 2, 24, true));
            box.tick(true);
            assertEquals(63, box.snapshot().ashCount()); assertEquals(2, box.snapshot().pendingAsh());
            var before = box.snapshot(); assertEquals(1, box.extractAsh(1, true)); assertEquals(before, box.snapshot());
            assertEquals(1, box.extractAsh(1, false)); box.ignite(); box.tick(true);
            assertEquals(64, box.snapshot().ashCount()); assertEquals(form, box.snapshot().ashForm());
            assertEquals(64, box.extractAsh(64, false));
            assertNull(box.snapshot().ashMaterial()); assertNull(box.snapshot().ashForm());
        }
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"1102, 1", "1102, 64", "1199, 1", "1199, 64"})
    void differentFuelFormsCannotMergeOrRetagRejectedInventory(int id, int count) {
        for (String storedForm : new String[]{"dust_tiny", "vanilla_coal"}) {
            String offeredForm = storedForm.equals("dust_tiny") ? "vanilla_coal" : "dust_tiny";
            var box = new SolidBurningBox(id);
            assertEquals(count, box.insert("gt6modern:coal", storedForm, count, false));
            var before = box.snapshot();
            assertEquals(0, box.insert("gt6modern:coal", offeredForm, 1, true));
            assertEquals(before, box.snapshot());
            assertEquals(0, box.insert("gt6modern:coal", offeredForm, 1, false));
            assertEquals(before, box.snapshot(), "rejected insertion must preserve exact form");
            var restored = new SolidBurningBox(id);
            restored.restore(box.snapshot());
            assertEquals(storedForm, restored.snapshot().fuelForm());
            assertEquals(count, restored.extractFuel(64, true));
            assertEquals(before, restored.snapshot());
            assertEquals(count, restored.extractFuel(64, false));
            assertEquals(0, restored.snapshot().fuelCount());
            assertEquals(1, restored.insert("gt6modern:coal", offeredForm, 1, false));
            assertEquals(offeredForm, restored.snapshot().fuelForm());
        }
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {1102, 1199})
    void identicalFuelFormsStillStackToCapacityWithoutChangingRejectedState(int id) {
        var box = new SolidBurningBox(id);
        assertEquals(63, box.insert("gt6modern:coal", "dust_tiny", 63, false));
        var before = box.snapshot();
        assertEquals(1, box.insert("gt6modern:coal", "dust_tiny", 2, true));
        assertEquals(before, box.snapshot());
        assertEquals(1, box.insert("gt6modern:coal", "dust_tiny", 2, false));
        var full = box.snapshot();
        assertEquals(0, box.insert("gt6modern:coal", "dust_tiny", 1, false));
        assertEquals(full, box.snapshot());
        assertEquals(64, box.extractFuel(64, false));
    }

    @Test void brick1199UsesQuarterFurnaceFuelAndSixteenHuWithPaidAsh() {
        var box = new SolidBurningBox(1199);
        box.insert("gt6modern:coal", "dust", 1, false);
        box.ignite();
        assertEquals(0, box.tick(true).heat());
        assertEquals(10000, box.snapshot().heat());
        assertEquals(1, box.snapshot().pendingAsh());
        assertEquals(16, box.tick(true).heat());
        assertEquals(9984, box.snapshot().heat());
        var restored = new SolidBurningBox(1199); restored.restore(box.snapshot());
        assertEquals(box.tick(true), restored.tick(true));
        assertEquals(box.snapshot(), restored.snapshot());
    }

    @Test void brick1199LeavesPendingAshWhenWholeStackCannotFit() {
        var box = new SolidBurningBox(1199);
        box.restore(new SolidBurningBox.Snapshot(3, "gt6modern:coal", "dust", 1,
            "gt6modern:dark_ashes", "dust_small", 63, "gt6modern:dark_ashes", "dust_small", 2, 16, true));
        assertEquals(16, box.tick(true).heat());
        assertEquals(63, box.snapshot().ashCount());
        assertEquals(2, box.snapshot().pendingAsh());
        assertEquals(1, box.snapshot().fuelCount());
    }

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
        box.insert("gt6modern:coal", "dust", 2, false);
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
        assertEquals(64, box.insert("gt6modern:charcoal", "dust", 64, true));
        assertEquals(empty, box.snapshot());
        box.insert("gt6modern:charcoal", "dust", 64, false);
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
        box.restore(new SolidBurningBox.Snapshot(3, "gt6modern:coal", "dust", 1,
            "gt6modern:dark_ashes", "dust_small", 64, "gt6modern:dark_ashes", "dust_small", 1, 24, true));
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

    @Test void reviewedRowsScaleHeatWithLegacyBurnTimes() {
        SolidBurningBox box = new SolidBurningBox();
        box.insert("gt6modern:lignite", "dust", 1, false); // 800 burn ticks -> 15,000.
        box.ignite();
        assertEquals(0, box.tick(true).heat());
        assertEquals(15000, box.snapshot().heat());
        assertEquals(1, box.snapshot().pendingAsh()); // lignite leaves one small dark ash.
        SolidBurningBox coke = new SolidBurningBox();
        coke.insert("gt6modern:coal_coke", "dust", 1, false); // 3200 burn ticks -> 60,000.
        coke.ignite();
        assertEquals(0, coke.tick(true).heat());
        assertEquals(60000, coke.snapshot().heat());
        assertEquals(1, coke.snapshot().pendingAsh()); // tiny dark ash.
        SolidBurningBox bituminous = new SolidBurningBox();
        bituminous.insert("gt6modern:peat_bituminous", "dust", 1, false); // 2400 ticks -> 45,000.
        bituminous.ignite();
        assertEquals(0, bituminous.tick(true).heat());
        assertEquals(45000, bituminous.snapshot().heat());
        assertEquals(0, bituminous.snapshot().pendingAsh());
        assertNull(bituminous.snapshot().pendingMaterial()); // PeatBituminous burns to nothing.
    }

    @Test void snapshotsStayStrictAndMixedMaterialsAreRejected() {
        SolidBurningBox box = new SolidBurningBox();
        assertThrows(IllegalArgumentException.class,
            () -> box.insert("gt6modern:copper", "dust", 1, false)); // not a burning material.
        box.insert("gt6modern:coal", "dust", 1, false);
        assertEquals(0, box.insert("gt6modern:charcoal", "dust", 1, true)); // no mixed fuel stacks.
        assertThrows(IllegalArgumentException.class,
            () -> box.restore(new SolidBurningBox.Snapshot(1, "gt6modern:coal", "dust", 1,
                null, null, 0, null, null, 0, 0, false))); // schema 1 is gone.
        assertThrows(IllegalArgumentException.class,
            () -> box.restore(new SolidBurningBox.Snapshot(3, null, null, 0, "gt6modern:ashes", "dust_small", 0,
                null, null, 0, 0, false))); // zero-count material.
        assertThrows(IllegalArgumentException.class,
            () -> box.restore(new SolidBurningBox.Snapshot(3, "gt6modern:coal", null, 1,
                null, null, 0, null, null, 0, 0, false))); // form must ride with the material.
        SolidBurningBox blocks = new SolidBurningBox();
        blocks.insert("gt6modern:coal", "block_dust", 2, false);
        assertEquals(2, blocks.extractFuel(64, false));
        assertNull(blocks.snapshot().fuelMaterial());
        assertNull(blocks.snapshot().fuelForm()); // the form leaves with the last item.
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
