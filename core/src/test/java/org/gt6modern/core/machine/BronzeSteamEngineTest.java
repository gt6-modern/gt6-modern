// SPDX-License-Identifier: AGPL-3.0-or-later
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
        assertEquals(2, result.condensateProducedMb());
        assertEquals(2, result.condensateStoredMb());
        assertEquals(0, result.condensateDiscardedMb());
        assertEquals(50, engine.steamTank().amountMb());
        assertEquals(100, engine.storedKineticUnits());
        assertEquals(2, engine.condensateTank().amountMb());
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
                4,
                FluidTankSnapshot.empty(),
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
                FluidTankSnapshot.empty(),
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

    @Test
    void lowStoreThresholdPreservesLegacySilenceThenFirstSevenKuPacket() {
        // Pinned MultiTileEntityEngineSteam.onTick2:138-141 requires output * 2 > mOutput.
        // With output basis 12 and capacity 24000, 6749 KU yields 6 and 6750 yields 7.
        BronzeSteamEngine engine = new BronzeSteamEngine();
        engine.restore(new SteamEngineSnapshot(
            SteamEngineSnapshot.CURRENT_SCHEMA_VERSION,
            FluidTankSnapshot.empty(), FluidTankSnapshot.empty(), 6749, false, 0
        ));
        assertFalse(engine.emitKineticPacket().isPresent());
        assertEquals(6749, engine.storedKineticUnits());
        assertEquals(0, engine.pistonPhase());

        engine.restore(new SteamEngineSnapshot(
            SteamEngineSnapshot.CURRENT_SCHEMA_VERSION,
            FluidTankSnapshot.empty(), FluidTankSnapshot.empty(), 6750, false, 0
        ));
        var packet = engine.emitKineticPacket().orElseThrow();
        assertEquals(7, packet.signedSize());
        assertEquals(1, packet.packetCount());
        assertEquals(6743, engine.storedKineticUnits());
        assertEquals(6750, engine.storedKineticUnits() + packet.signedSize());
        assertEquals(1, engine.pistonPhase());
        assertFalse(engine.emitKineticPacket().isPresent());
        assertEquals(6743, engine.storedKineticUnits());
    }

    @Test
    void stoppedEngineAtOutputThresholdKeepsEnergyAndPhaseUntilResumed() {
        BronzeSteamEngine engine = new BronzeSteamEngine();
        engine.restore(new SteamEngineSnapshot(
            SteamEngineSnapshot.CURRENT_SCHEMA_VERSION,
            FluidTankSnapshot.empty(), FluidTankSnapshot.empty(), 6750, true, 2
        ));
        assertFalse(engine.emitKineticPacket().isPresent());
        assertEquals(6750, engine.storedKineticUnits());
        assertEquals(2, engine.pistonPhase());
        engine.setStopped(false);
        assertEquals(-7, engine.emitKineticPacket().orElseThrow().signedSize());
        assertEquals(6743, engine.storedKineticUnits());
        assertEquals(3, engine.pistonPhase());
    }

    @Test
    void fullCondensateTankMakesOnlyTheExplicitOverflowAConversionLoss() {
        BronzeSteamEngine engine = new BronzeSteamEngine();
        engine.condensateTank().insert(
            new FluidVolume(
                StarterFluids.DISTILLED_WATER,
                BronzeSteamEngine.CONDENSATE_TANK_CAPACITY_MB
            ),
            false
        );
        engine.steamTank().insert(new FluidVolume(StarterFluids.STEAM, 200), false);

        SteamEngineTickResult result = engine.tickConversion();

        assertEquals(1, result.condensateProducedMb());
        assertEquals(0, result.condensateStoredMb());
        assertEquals(1, result.condensateDiscardedMb());
        assertEquals(0, engine.steamTank().amountMb());
        assertEquals(50, engine.storedKineticUnits());
    }

    @Test
    void oldSchemaMigratesWithEmptyCondensateAndInvalidTankFluidFailsClosed() {
        BronzeSteamEngine engine = new BronzeSteamEngine();
        engine.restore(new SteamEngineSnapshot(
            2,
            FluidTankSnapshot.of(new FluidVolume(StarterFluids.STEAM, 200)),
            FluidTankSnapshot.of(new FluidVolume(StarterFluids.DISTILLED_WATER, 50)),
            10,
            false,
            2
        ));
        assertEquals(0, engine.condensateTank().amountMb());
        assertEquals(SteamEngineSnapshot.CURRENT_SCHEMA_VERSION, engine.snapshot().schemaVersion());

        BronzeSteamEngine schemaOne = new BronzeSteamEngine();
        schemaOne.restore(new SteamEngineSnapshot(
            1,
            FluidTankSnapshot.of(new FluidVolume(StarterFluids.STEAM, 200)),
            FluidTankSnapshot.of(new FluidVolume(StarterFluids.DISTILLED_WATER, 50)),
            10,
            true,
            3
        ));
        assertEquals(SteamEngineSnapshot.CURRENT_SCHEMA_VERSION, schemaOne.snapshot().schemaVersion());
        assertEquals(0, schemaOne.pistonPhase());
        assertEquals(0, schemaOne.condensateTank().amountMb());
        assertEquals(200, schemaOne.steamTank().amountMb());
        assertEquals(10, schemaOne.storedKineticUnits());

        assertThrows(
            IllegalArgumentException.class,
            () -> engine.restore(new SteamEngineSnapshot(
                3,
                FluidTankSnapshot.empty(),
                FluidTankSnapshot.of(new FluidVolume(StarterFluids.STEAM, 1)),
                0,
                false,
                0
            ))
        );
    }
}
