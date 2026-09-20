// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.recipe.*;
import org.junit.jupiter.api.Test;

class BarrelOperatingStateTest {
    private static final FluidId INPUT = FluidId.gt6Modern("juice");
    private static final FluidId OUTPUT = FluidId.gt6Modern("wine");
    private static FluidProcessingRecipe recipe() {
        return new FluidProcessingRecipe(RecipeId.gt6Modern("barrel_fixture"),
            RecipeMapId.gt6Modern("fermenter"), 0,
            List.of(new FluidVolume(INPUT, 100)), List.of(new FluidVolume(OUTPUT, 80)),
            2, new EnergyRequirement(EnergyTypeId.gt6Modern("eu"), 3));
    }
    @Test
    void sourceClockDiscoversThenWaitsScaledWorkThenTransformsAndStaysSealed() {
        var state = new BarrelOperatingState(true);
        state.softHammer(true);
        assertTrue(state.sealed());
        var contents = new FluidVolume(INPUT, 150);
        assertTrue(state.tick(recipe(), contents, false, false).isEmpty());
        assertEquals(0, state.snapshot().sealedTicks());
        for (int tick = 0; tick < 9; tick++) {
            assertTrue(state.tick(recipe(), contents, false, false).isEmpty());
        }
        assertEquals(9, state.snapshot().sealedTicks());
        assertEquals(new FluidVolume(OUTPUT, 120),
            state.tick(recipe(), contents, false, false).orElseThrow());
        assertTrue(state.sealed());
        assertEquals(0, state.snapshot().sealedTicks());
    }
    @Test
    void completedZeroYieldIsDistinguishedFromWaitingAndRejectedInputs() {
        var state = new BarrelOperatingState(true);
        state.softHammer(true);
        var contents = new FluidVolume(INPUT, 1);
        // ceil(6 * 1 / 100) = one work tick; floor(80 * 1 / 100) = zero output.
        assertTrue(state.tick(recipe(), contents, false, false).isEmpty());
        assertFalse(state.completedLastTick());
        assertTrue(state.tick(recipe(), contents, false, false).isEmpty());
        assertFalse(state.completedLastTick());
        assertTrue(state.tick(recipe(), contents, false, false).isEmpty());
        assertTrue(state.completedLastTick());
        assertTrue(state.sealed());
        assertTrue(state.tick(null, contents, false, false).isEmpty());
        assertFalse(state.completedLastTick());
    }
    @Test
    void savedProgressRecalculatesRecipeAndGasCannotFerment() {
        var state = new BarrelOperatingState(true);
        state.restore(new BarrelOperatingState.Snapshot(3, 7));
        var contents = new FluidVolume(INPUT, 150);
        assertTrue(state.tick(recipe(), contents, false, false).isEmpty());
        assertEquals(7, state.snapshot().sealedTicks());
        assertTrue(state.tick(recipe(), contents, true, false).isEmpty());
        assertEquals(0, state.snapshot().sealedTicks());
        assertThrows(IllegalArgumentException.class,
            () -> state.restore(new BarrelOperatingState.Snapshot(4, 0)));
    }
    @Test
    void logisticsCannotSealAndEmptySoftHammerClearsAutoOutputButPreservesSealBit() {
        var logistics = new BarrelOperatingState(false);
        logistics.softHammer(true);
        assertFalse(logistics.sealed());
        logistics.toggleAutomaticOutput();
        assertTrue(logistics.automaticOutput());
        logistics.softHammer(false);
        assertFalse(logistics.automaticOutput());
        var ordinary = new BarrelOperatingState(true);
        ordinary.restore(new BarrelOperatingState.Snapshot(3, 5));
        ordinary.softHammer(false);
        assertEquals(new BarrelOperatingState.Snapshot(2, 0), ordinary.snapshot());
    }
}
