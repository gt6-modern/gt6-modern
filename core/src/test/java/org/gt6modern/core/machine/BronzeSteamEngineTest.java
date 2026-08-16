// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Optional;
import org.gt6modern.core.fluid.FluidTankSnapshot;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.junit.jupiter.api.Test;

class BronzeSteamEngineTest {
    @Test
    void exactLegacyBronzeBatchPreservesConversionAndLossAccounting() {
        BronzeSteamEngine engine = new BronzeSteamEngine();
        engine.steamTank().insert(new FluidVolume(StarterFluids.STEAM, 450), false);

        SteamEngineTickResult result = engine.tickConversion();

        assertEquals(2, result.conversions());
        assertEquals(400, result.steamConsumedMb());
        assertEquals(100, result.kineticProduced());
        assertEquals(100, result.conversionLoss());
        assertEquals(2, result.condensateDiscardedMb());
        assertEquals(50, engine.steamTank().amountMb());
        assertEquals(100, engine.storedKineticUnits());
        assertEquals(
            result.conversions() * BronzeSteamEngine.THEORETICAL_KINETIC_PER_CONVERSION,
            result.kineticProduced() + result.conversionLoss()
        );
    }

    @Test
    void noSteamPartialSteamAndStoppedStateCannotRun() {
        BronzeSteamEngine engine = new BronzeSteamEngine();
        assertFalse(engine.tickConversion().converted());

        engine.steamTank().insert(new FluidVolume(StarterFluids.STEAM, 199), false);
        assertFalse(engine.tickConversion().converted());
        assertEquals(199, engine.steamTank().amountMb());

        engine.steamTank().insert(new FluidVolume(StarterFluids.STEAM, 1), false);
        engine.setStopped(true);
        assertFalse(engine.tickConversion().converted());
        assertEquals(200, engine.steamTank().amountMb());
    }

    @Test
    void snapshotRoundTripDoesNotRepeatConversion() {
        BronzeSteamEngine original = new BronzeSteamEngine();
        original.steamTank().insert(new FluidVolume(StarterFluids.STEAM, 250), false);
        original.tickConversion();

        BronzeSteamEngine restored = new BronzeSteamEngine();
        restored.restore(original.snapshot());
        assertEquals(original.snapshot(), restored.snapshot());
        assertFalse(restored.tickConversion().converted());
        assertEquals(50, restored.steamTank().amountMb());
        assertEquals(50, restored.storedKineticUnits());
    }

    @Test
    void invalidPersistentEnergyFailsClosed() {
        BronzeSteamEngine engine = new BronzeSteamEngine();
        assertThrows(
            IllegalArgumentException.class,
            () -> engine.restore(new SteamEngineSnapshot(
                3,
                FluidTankSnapshot.empty(),
                0,
                false,
                0
            ))
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> engine.restore(new SteamEngineSnapshot(
                1,
                new FluidTankSnapshot(1, Optional.empty()),
                BronzeSteamEngine.KINETIC_CAPACITY + 1,
                false,
                0
            ))
        );
    }

    @Test
    void outputUsesSignedPistonPacketsAndSpendsUndeliveredEnergy() {
        BronzeSteamEngine engine = new BronzeSteamEngine();
        engine.restore(new SteamEngineSnapshot(
            SteamEngineSnapshot.CURRENT_SCHEMA_VERSION,
            FluidTankSnapshot.empty(),
            18_000,
            false,
            0
        ));

        long before = engine.storedKineticUnits();
        var first = engine.emitKineticPacket().orElseThrow();
        var second = engine.emitKineticPacket().orElseThrow();
        var third = engine.emitKineticPacket().orElseThrow();

        assertEquals(18, first.signedSize());
        assertEquals(18, second.signedSize());
        assertEquals(-18, third.signedSize());
        assertEquals(before - 54, engine.storedKineticUnits());
        assertEquals(3, engine.pistonPhase());
    }
}
