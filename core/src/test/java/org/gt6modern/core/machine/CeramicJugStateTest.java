// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.gt6modern.core.fluid.FluidId;
import org.junit.jupiter.api.Test;

class CeramicJugStateTest {
    private static CeramicJugFluid liquid(String id, long amount) {
        return new CeramicJugFluid(FluidId.parse(id), amount, CeramicJugFluid.Phase.LIQUID,
            false, false, false, false, 300, "none");
    }

    @Test void identityCapacitySimulationAndNoMixingAreExact() {
        CeramicJugState jug = new CeramicJugState();
        assertEquals("gt6modern:machine/fluid_tank/32740", CeramicJugState.MACHINE_ID.toString());
        assertTrue(jug.allowsTapFillFromTop(true));
        assertFalse(jug.allowsTapFillFromTop(false));
        assertTrue(jug.canFillWithRain());
        assertTrue(jug.canWaterCrops());
        assertTrue(jug.canPickUpSourceFluids());
        assertTrue(jug.canDrinkFromTop(true));
        assertFalse(jug.canDrinkFromTop(false));
        assertEquals(16, jug.maxStackSize(16));
        CeramicJugFluid water = liquid("minecraft:water", 1_500);
        assertEquals(1_500, jug.insert(water, true));
        assertTrue(jug.contents().isEmpty());
        assertEquals(1_500, jug.insert(water, false));
        assertEquals(500, jug.insert(liquid("minecraft:water", 1_000), false));
        assertEquals(0, jug.insert(liquid("minecraft:lava", 1), false));
        assertEquals(2_000, jug.contents().orElseThrow().amountMb());
        assertEquals(600, jug.extract(liquid("minecraft:water", 600), true));
        assertEquals(2_000, jug.contents().orElseThrow().amountMb());
        assertEquals(1, jug.maxStackSize(16));
        assertFalse(jug.drink(water, false, true, false));
        assertTrue(jug.drink(water, true, true, true));
        assertEquals(2_000, jug.contents().orElseThrow().amountMb());
        assertTrue(jug.drink(water, true, true, false));
        assertEquals(1_750, jug.contents().orElseThrow().amountMb());
    }

    @Test void proofTemperatureAndComponentIdentityFailuresDoNotMutate() {
        CeramicJugState jug = new CeramicJugState();
        CeramicJugFluid water = liquid("minecraft:water", 1_000);
        assertEquals(1_000, jug.insert(water, false));
        assertEquals(0, jug.insert(new CeramicJugFluid(FluidId.parse("minecraft:water"), 1,
            CeramicJugFluid.Phase.GAS, false, false, false, false, 300, "none"), false));
        assertEquals(0, jug.insert(new CeramicJugFluid(FluidId.parse("minecraft:water"), 1,
            CeramicJugFluid.Phase.LIQUID, true, false, false, false, 300, "none"), false));
        assertEquals(0, jug.insert(new CeramicJugFluid(FluidId.parse("minecraft:water"), 1,
            CeramicJugFluid.Phase.LIQUID, false, false, false, false, 2_001, "none"), false));
        assertEquals(0, jug.extract(new CeramicJugFluid(FluidId.parse("minecraft:water"), 1,
            CeramicJugFluid.Phase.LIQUID, false, false, false, false, 300, "named"), false));
        assertEquals(1_000, jug.contents().orElseThrow().amountMb());
        assertEquals(0, jug.insert(new CeramicJugFluid(FluidId.parse("minecraft:water"), 1,
            CeramicJugFluid.Phase.LIQUID, false, false, false, false, 300, "named"), false));
    }

    @Test void restoreIsVersionedAndFailClosedWithoutLoss() {
        CeramicJugState jug = new CeramicJugState();
        jug.insert(liquid("minecraft:water", 1_000), false);
        assertThrows(IllegalArgumentException.class, () -> jug.restore(
            new CeramicJugSnapshot(2, java.util.Optional.of(liquid("minecraft:water", 1)))));
        assertEquals(1_000, jug.contents().orElseThrow().amountMb());
        assertThrows(IllegalArgumentException.class, () -> jug.restore(new CeramicJugSnapshot(1,
            java.util.Optional.of(liquid("minecraft:water", 2_001)))));
        assertEquals(1_000, jug.contents().orElseThrow().amountMb());
    }
}
