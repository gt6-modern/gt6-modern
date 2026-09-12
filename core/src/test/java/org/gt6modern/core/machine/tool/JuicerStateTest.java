// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidTankSnapshot;
import org.gt6modern.core.fluid.FluidVolume;
import org.junit.jupiter.api.Test;

class JuicerStateTest {
    private static final FluidId WATER = FluidId.parse("minecraft:water");
    private static final FluidId JUICE = FluidId.parse("gt6modern:juice");
    private static JuicerState.Output output(FluidId fluid, long amount) {
        return new JuicerState.Output(new FluidVolume(fluid, amount), 300, false);
    }

    @Test void emptyTankAcceptsFirstBatchEvenForHotLightOrEmptyOutputRecipes() {
        // MultiTileEntityJuicer.canOutput checks its restrictions only when the tank has fluid.
        var state = new JuicerState(1);
        var outputs = List.of(new JuicerState.Output(new FluidVolume(JUICE, 250), 2000, true));
        assertTrue(state.canOutput(outputs, true, 1800));
        assertTrue(state.produce(outputs, true, 1800).processed());
        assertEquals(250, state.storedAmount(JUICE));
        assertFalse(state.canOutput(outputs, false, 1800));
    }

    @Test void occupiedTankPreservesExactOneBucketPreflightThreshold() {
        var state = new JuicerState(1);
        assertTrue(state.produce(List.of(output(JUICE, 999)), false, 1800).processed());
        assertTrue(state.canOutput(List.of(output(JUICE, 250)), false, 1800));
        assertTrue(state.produce(List.of(output(JUICE, 250)), false, 1800).processed());
        assertEquals(1249, state.storedAmount(JUICE));
        assertFalse(state.canOutput(List.of(output(JUICE, 250)), false, 1800));
        state.drain(JUICE, 249, false);
        assertEquals(1000, state.storedAmount(JUICE));
        assertFalse(state.canOutput(List.of(output(JUICE, 250)), false, 1800));
    }

    @Test void outputAboveOneBucketUsesOnePlusOutputAmountThreshold() {
        var state = new JuicerState(1);
        state.produce(List.of(output(JUICE, 1500)), false, 1800);
        assertTrue(state.canOutput(List.of(output(JUICE, 1500)), false, 1800));
        state.produce(List.of(output(JUICE, 1)), false, 1800); // already above the small-output threshold
        assertEquals(1500, state.storedAmount(JUICE));
        state.produce(List.of(output(JUICE, 1500)), false, 1800);
        assertEquals(3000, state.storedAmount(JUICE));
        assertFalse(state.canOutput(List.of(output(JUICE, 1500)), false, 1800));
    }

    @Test void occupiedOutputRejectsWrongFluidEmptyRequirementHotBoundaryAndLightFluid() {
        var state = new JuicerState(1);
        state.produce(List.of(output(JUICE, 10)), false, 1800);
        assertFalse(state.canOutput(List.of(output(WATER, 1)), false, 1800));
        assertFalse(state.canOutput(List.of(output(JUICE, 1)), true, 1800));
        assertFalse(state.canOutput(List.of(new JuicerState.Output(new FluidVolume(JUICE, 1), 1700, false)), false, 1800));
        assertTrue(state.canOutput(List.of(new JuicerState.Output(new FluidVolume(JUICE, 1), 1699, false)), false, 1800));
        assertFalse(state.canOutput(List.of(new JuicerState.Output(new FluidVolume(JUICE, 1), 300, true)), false, 1800));
        assertEquals(10, state.storedAmount(JUICE));
    }

    @Test void sourceCapacityOverflowTruncatesFirstBatchAndAccountsDiscard() {
        var state = new JuicerState(1);
        var result = state.produce(List.of(output(JUICE, 1_000_250)), false, 1800);
        assertTrue(result.processed());
        assertEquals(250, result.discardedMb());
        assertEquals(1_000_000, state.storedAmount(JUICE));
        assertEquals(1_000_250, state.storedAmount(JUICE) + result.discardedMb());
    }

    @Test void multipleOutputsPreflightBeforeAnyTankChangesAndKeepSlotIdentity() {
        var state = new JuicerState(2);
        state.produce(Arrays.asList(null, output(WATER, 1000)), false, 1800);
        var before = state.snapshot();
        assertFalse(state.produce(List.of(output(JUICE, 50), output(WATER, 10)), false, 1800).processed());
        assertEquals(before, state.snapshot());
        assertEquals(Optional.empty(), state.contents(0));
        assertEquals(Optional.of(new FluidVolume(WATER, 1000)), state.contents(1));
        assertEquals(Optional.of(WATER), state.displayFluid());
    }

    @Test void plungerTrashesAtMostOneBucketFromFirstNonemptyTankAndSimulationDoesNotDrain() {
        var state = new JuicerState(2);
        state.produce(List.of(output(JUICE, 1500), output(WATER, 250)), false, 1800);
        var before = state.snapshot();
        assertEquals(1000, state.plunge(true));
        assertEquals(before, state.snapshot());
        assertEquals(1000, state.plunge(false));
        assertEquals(500, state.storedAmount(JUICE));
        assertEquals(250, state.storedAmount(WATER));
        assertEquals(500, state.plunge(false));
        assertEquals(Optional.of(WATER), state.displayFluid());
        assertEquals(250, state.plunge(false));
        assertEquals(0, state.plunge(false));
        assertEquals(Optional.empty(), state.displayFluid());
    }

    @Test void unspecificDrainRotatesEveryTwentyServerTicksWhileTypedDrainMatchesFluid() {
        var state = new JuicerState(2);
        state.produce(List.of(output(JUICE, 200), output(WATER, 300)), false, 1800);
        var before = state.snapshot();
        assertEquals(Optional.of(new FluidVolume(JUICE, 100)), state.drainAny(100, 19, true));
        assertEquals(Optional.of(new FluidVolume(WATER, 100)), state.drainAny(100, 20, true));
        assertEquals(before, state.snapshot());
        assertEquals(Optional.of(new FluidVolume(WATER, 300)), state.drain(WATER, 500, false));
        assertEquals(Optional.of(new FluidVolume(JUICE, 200)), state.drainAny(500, 20, false));
        assertEquals(Optional.empty(), state.drainAny(500, 40, false));
    }

    @Test void snapshotRoundTripRetainsEveryOutputWithoutRepeatingProduction() {
        var original = new JuicerState(2);
        original.produce(List.of(output(JUICE, 200), output(WATER, 300)), false, 1800);
        var restored = new JuicerState(2);
        restored.restore(original.snapshot());
        assertEquals(original.snapshot(), restored.snapshot());
        assertEquals(200, restored.storedAmount(JUICE));
        assertEquals(300, restored.storedAmount(WATER));
        restored.plunge(false);
        assertEquals(200, original.storedAmount(JUICE));
    }

    @Test void invalidSnapshotFailsBeforeReplacingAnyTank() {
        var state = new JuicerState(2);
        state.produce(List.of(output(JUICE, 200), output(WATER, 300)), false, 1800);
        var before = state.snapshot();
        assertThrows(IllegalArgumentException.class, () -> state.restore(new JuicerState.Snapshot(2, before.tanks())));
        assertThrows(IllegalArgumentException.class, () -> state.restore(new JuicerState.Snapshot(1, List.of(FluidTankSnapshot.empty()))));
        assertThrows(IllegalArgumentException.class, () -> state.restore(new JuicerState.Snapshot(1, List.of(
            FluidTankSnapshot.empty(), FluidTankSnapshot.of(new FluidVolume(WATER, 1_000_001))))));
        assertEquals(before, state.snapshot());
    }
}
