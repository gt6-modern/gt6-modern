// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;

import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.junit.jupiter.api.Test;

class MeasuringPotStateTest {
    @Test
    void legacyHitBandsAndSneakingStepsClampAtBothEnds() {
        MeasuringPotState pot = new MeasuringPotState();
        pot.adjustFromHit(true, false, 7.0 / 16.0, false);
        assertEquals(1_000, pot.limitMb());
        pot.setLimit(500);
        assertEquals(550, pot.adjustFromHit(true, false, 7.0 / 16.0, false));
        assertEquals(560, pot.adjustFromHit(true, false, 5.0 / 16.0, false));
        assertEquals(550, pot.adjustFromHit(true, false, 3.0 / 16.0, false));
        assertEquals(500, pot.adjustFromHit(true, false, 2.0 / 16.0, false));
        assertEquals(505, pot.adjustFromHit(true, false, 7.0 / 16.0, true));
        assertEquals(506, pot.adjustFromHit(true, false, 5.0 / 16.0, true));
        assertEquals(505, pot.adjustFromHit(true, false, 3.0 / 16.0, true));
        assertEquals(500, pot.adjustFromHit(true, false, 2.0 / 16.0, true));
        pot.setLimit(-1);
        assertEquals(1, pot.limitMb());
    }

    @Test
    void verticalAndHeldInteractionsAreSemanticNoops() {
        MeasuringPotState pot = new MeasuringPotState();
        assertEquals(1_000, pot.adjustFromHit(false, false, 1, false));
        assertEquals(1_000, pot.adjustFromHit(true, true, 1, false));
    }

    @Test
    void loweringBelowContentsDoesNotLoseFluidAndBlocksFurtherInsertion() {
        MeasuringPotState pot = new MeasuringPotState();
        FluidVolume water = new FluidVolume(StarterFluids.WATER, 900);
        assertEquals(900, pot.insert(water, false));
        pot.setLimit(100);
        assertEquals(900, pot.contents().orElseThrow().amountMb());
        assertEquals(0, pot.insert(new FluidVolume(StarterFluids.WATER, 1), false));
        assertEquals(800, pot.extract(StarterFluids.WATER, 800, false));
        assertEquals(0, pot.insert(new FluidVolume(StarterFluids.WATER, 1), false));
        assertEquals(100, pot.extract(StarterFluids.WATER, 100, false));
        assertEquals(100, pot.insert(new FluidVolume(StarterFluids.WATER, 200), false));
    }

    @Test
    void rejectsMixingAndKeepsSimulationEqualToExecution() {
        MeasuringPotState pot = new MeasuringPotState();
        assertEquals(400, pot.insert(new FluidVolume(StarterFluids.WATER, 400), true));
        assertTrue(pot.contents().isEmpty());
        assertEquals(400, pot.insert(new FluidVolume(StarterFluids.WATER, 400), false));
        assertEquals(0, pot.insert(new FluidVolume(StarterFluids.STEAM, 1), true));
        assertEquals(400, pot.extract(StarterFluids.WATER, 500, true));
        assertEquals(400, pot.extract(StarterFluids.WATER, 500, false));
    }

    @Test
    void snapshotRoundTripAndMalformedSnapshotsDoNotPartiallyMutate() {
        MeasuringPotState pot = new MeasuringPotState();
        pot.insert(new FluidVolume(StarterFluids.WATER, 800), false);
        pot.setLimit(100);
        MeasuringPotSnapshot saved = pot.snapshot();
        MeasuringPotState restored = new MeasuringPotState();
        restored.restore(saved);
        assertEquals(saved, restored.snapshot());
        assertThrows(IllegalArgumentException.class, () -> restored.restore(
            new MeasuringPotSnapshot(2, 100, saved.contents())
        ));
        assertEquals(saved, restored.snapshot());
        assertThrows(IllegalArgumentException.class, () -> restored.restore(
            new MeasuringPotSnapshot(1, 100, java.util.Optional.of(new FluidVolume(StarterFluids.WATER, 1_001)))
        ));
        assertEquals(saved, restored.snapshot());
    }
}
