// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class SteamBoilerFamilyTest {
    static IntStream identities() {
        return IntStream.concat(IntStream.rangeClosed(1200, 1212), IntStream.rangeClosed(1250, 1262));
    }

    @ParameterizedTest @MethodSource("identities")
    void allIdentitiesUseSourceRatesAndTheirOwnConversionCapacity(int id) {
        int[] ordinary = {32, 40, 48, 32, 64, 192, 224, 256, 256, 224, 48, 56, 512};
        int output = ordinary[id >= 1250 ? id - 1250 : id - 1200] * (id >= 1250 ? 4 : 1);
        var boiler = new SteamBoiler(id);
        assertTrue(SteamBoiler.supports(id));
        assertEquals(id, boiler.legacyId());
        assertEquals(output, boiler.outputPerTick());
        assertEquals(output * 10000L, boiler.capacity());
        assertEquals(output * 10000 / 2560, boiler.conversionLimit());
        assertEquals(id, boiler.snapshot().legacyId());
        boiler.fillWater(4000, true, false);
        boiler.receiveHeat(320000, false);
        boiler.tick(false);
        int converted = Math.min(4000, output * 10000 / 2560);
        assertEquals(4000 - converted, boiler.snapshot().water());
        assertEquals(320000 - converted * 80L, boiler.snapshot().heat());
        assertEquals(converted * 160L, boiler.snapshot().steam());
        assertEquals(127, boiler.snapshot().cooldown());
    }

    @ParameterizedTest @MethodSource("identities")
    void pressureBoundariesAndDeliveriesConserveEveryVariant(int id) {
        var boiler = new SteamBoiler(id);
        long half = boiler.capacity() / 2, threeQuarters = boiler.capacity() * 3 / 4;
        boiler.restore(state(id, 0, 0, false, half, 10000, 128));
        assertEquals(0, boiler.offeredSteam());
        boiler.restore(state(id, 0, 0, false, half + 1, 10000, 128));
        assertEquals(1, boiler.offeredSteam());
        boiler.deliverSteam(1);
        assertEquals(half, boiler.snapshot().steam());
        boiler.restore(state(id, 0, 0, false, threeQuarters, 10000, 128));
        assertEquals(boiler.outputPerTick(), boiler.offeredSteam());
        boiler.restore(state(id, 0, 0, false, threeQuarters + 1, 10000, 128));
        assertEquals(boiler.outputPerTick() * 2L, boiler.offeredSteam());
        var before = boiler.snapshot();
        assertThrows(IllegalArgumentException.class, () -> boiler.deliverSteam(-1));
        assertThrows(IllegalArgumentException.class, () -> boiler.deliverSteam(boiler.offeredSteam() + 1));
        assertEquals(before, boiler.snapshot());
        boiler.deliverSteam(boiler.offeredSteam());
        assertEquals(threeQuarters + 1 - boiler.outputPerTick() * 2L, boiler.snapshot().steam());
    }

    @ParameterizedTest @MethodSource("identities")
    void coolingAndCalcificationRetainLegacyOrderAndBounds(int id) {
        var boiler = new SteamBoiler(id);
        boiler.restore(state(id, 100000, 0, false, 200000, 10000, 1));
        boiler.tick(false);
        assertEquals(100000, boiler.snapshot().heat());
        assertEquals(0, boiler.snapshot().cooldown());
        boiler.tick(false);
        assertEquals(100000 - boiler.outputPerTick() * 32L, boiler.snapshot().heat());
        assertEquals(200000 - boiler.outputPerTick() * 64L, boiler.snapshot().steam());
        assertEquals(0, boiler.snapshot().cooldown());
        boiler.restore(state(id, 1, 0, false, 1, 10000, 0));
        boiler.tick(false);
        assertEquals(0, boiler.snapshot().heat());
        assertEquals(0, boiler.snapshot().steam());
        assertEquals(128, boiler.snapshot().cooldown());
        for (boolean distilled : new boolean[]{false, true}) {
            boiler.restore(state(id, 160, 3, distilled, 0, 5001, 128));
            boiler.tick(true);
            assertEquals(distilled ? 5001 : 5000, boiler.snapshot().efficiency());
            assertEquals(160, boiler.snapshot().steam());
            assertEquals(1, boiler.snapshot().water());
        }
        boiler.restore(state(id, 160, 2, false, 0, 10000, 128));
        boiler.tick(true);
        assertEquals(10000, boiler.snapshot().efficiency(), "last water does not calcify");
        boiler.restore(state(id, 160, 3, false, 0, 10000, 128));
        boiler.tick(true);
        assertEquals(9998, boiler.snapshot().efficiency());
        assertEquals(319, boiler.snapshot().steam());
    }

    @ParameterizedTest @MethodSource("identities")
    void waterAndHeatSimulationDoNotMutateOrMix(int id) {
        var boiler = new SteamBoiler(id);
        var empty = boiler.snapshot();
        assertEquals(4000, boiler.fillWater(5000, true, true));
        assertTrue(boiler.receiveHeat(80, true));
        assertEquals(empty, boiler.snapshot());
        assertEquals(0, boiler.fillWater(0, false, false));
        assertEquals(4000, boiler.fillWater(5000, true, false));
        assertEquals(0, boiler.fillWater(1, false, false));
        assertFalse(boiler.receiveHeat(0, false));
        assertFalse(boiler.receiveHeat(-1, false));
        boiler.restore(state(id, 1, 4000, true, 0, 10000, 0));
        assertFalse(boiler.receiveHeat(Long.MAX_VALUE, false));
        assertEquals(1, boiler.snapshot().heat());
        assertTrue(boiler.receiveHeat(79, false));
        assertEquals(32, boiler.snapshot().cooldown());
        boiler.tick(false);
        assertEquals(3999, boiler.snapshot().water());
        assertEquals(160, boiler.snapshot().steam());
    }

    @ParameterizedTest @MethodSource("identities")
    void hazardsAndLiveOvershootRemainBoundedByIdentity(int id) {
        var boiler = new SteamBoiler(id);
        long capacity = boiler.capacity();
        boiler.restore(state(id, capacity, 0, false, 0, 10000, 128));
        assertFalse(boiler.explosive());
        boiler.receiveHeat(1, false);
        assertTrue(boiler.explosive());
        boiler.restore(state(id, 320000, 4000, true, capacity - 1, 10000, 128));
        boiler.tick(false);
        assertEquals(capacity - 1 + Math.min(4000, boiler.conversionLimit()) * 160L, boiler.snapshot().steam());
        assertTrue(boiler.explosive());
        var full = boiler.snapshot();
        boiler.tick(true);
        assertEquals(full, boiler.snapshot(), "restored full pressure is checked before conversion");
        long breakPoint = (capacity * 4 + 29) / 30;
        boiler.restore(state(id, 0, 0, false, breakPoint - 1, 10000, 128));
        assertFalse(boiler.pressurizedBreak());
        boiler.restore(state(id, 0, 0, false, breakPoint, 10000, 128));
        assertTrue(boiler.pressurizedBreak());
        boiler.restore(state(id, 0, 0, false, capacity, 10000, 128));
        assertEquals(31, boiler.barometer());
        assertEquals((float)Math.max(1, Math.sqrt(capacity) / 100), boiler.explosionPower());
        assertEquals(10.0f, boiler.contactDamage());
        boiler.restore(state(id, 2000, 0, false, 0, 10000, 128));
        assertEquals(0.0f, boiler.contactDamage());
        assertEquals(0, boiler.barometer());
        boiler.receiveHeat(1, false);
        assertEquals(1.0005f, boiler.contactDamage());
    }

    @ParameterizedTest @MethodSource("identities")
    void snapshotValidationAndRestoreAreAtomicAndIdentityBound(int id) {
        var boiler = new SteamBoiler(id);
        var empty = boiler.snapshot();
        int other = id == 1200 ? 1250 : 1200;
        assertThrows(IllegalArgumentException.class, () -> boiler.restore(new SteamBoiler(other).snapshot()));
        assertThrows(NullPointerException.class, () -> boiler.restore(null));
        long maximum = boiler.capacity() + Math.min(4000, boiler.conversionLimit()) * 160L;
        assertThrows(IllegalArgumentException.class, () -> state(id, 0, 0, false, maximum + 1, 10000, 128));
        assertThrows(IllegalArgumentException.class, () -> state(id, -1, 0, false, 0, 10000, 128));
        assertThrows(IllegalArgumentException.class, () -> state(id, 0, 4001, false, 0, 10000, 128));
        assertThrows(IllegalArgumentException.class, () -> state(id, 0, 0, false, -1, 10000, 128));
        assertThrows(IllegalArgumentException.class, () -> state(id, 0, 0, false, 0, 4999, 128));
        assertThrows(IllegalArgumentException.class, () -> state(id, 0, 0, false, 0, 10001, 128));
        assertThrows(IllegalArgumentException.class, () -> state(id, 0, 0, false, 0, 10000, -1));
        assertThrows(IllegalArgumentException.class, () -> state(id, 0, 0, false, 0, 10000, 129));
        assertEquals(empty, boiler.snapshot());
        var restored = new SteamBoiler(id);
        restored.restore(state(id, 80, 1, true, maximum, 5000, 32));
        assertEquals(maximum, restored.snapshot().steam());
        assertTrue(restored.explosive());
    }

    @Test void bronzePublicConstructorContractAndUnsupportedIdentitiesStayStrict() {
        var boiler = new SteamBoiler();
        assertEquals(1202, boiler.legacyId());
        var old = new SteamBoiler.Snapshot(1, 80, 1, false, 509920, 10000, 128);
        boiler.restore(old);
        assertEquals(old, boiler.snapshot());
        assertThrows(IllegalArgumentException.class, () -> new SteamBoiler.Snapshot(2, 0, 0, false, 0, 10000, 128));
        assertThrows(IllegalArgumentException.class, () -> new SteamBoiler.Snapshot(1, 0, 0, false, 509921, 10000, 128));
        for (int id : new int[]{-1, 1199, 1213, 1249, 1263, Integer.MAX_VALUE}) {
            assertFalse(SteamBoiler.supports(id));
            assertThrows(IllegalArgumentException.class, () -> new SteamBoiler(id));
            assertThrows(IllegalArgumentException.class, () -> state(id, 0, 0, false, 0, 10000, 128));
        }
    }

    private static SteamBoiler.Snapshot state(int id, long heat, int water, boolean distilled,
                                              long steam, int efficiency, int cooldown) {
        return new SteamBoiler.Snapshot(1, id, heat, water, distilled, steam, efficiency, cooldown);
    }
}
