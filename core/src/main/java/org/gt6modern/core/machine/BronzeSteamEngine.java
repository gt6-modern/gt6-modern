// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import org.gt6modern.core.fluid.SingleFluidTank;
import org.gt6modern.core.fluid.FluidTankTransaction;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import java.util.Optional;

/** Pure-core steam conversion state for the selected GT6 Bronze Steam Engine. */
public final class BronzeSteamEngine {
    public static final long STEAM_PER_CONVERSION_MB = 200;
    public static final long THEORETICAL_KINETIC_PER_CONVERSION = 100;
    public static final long KINETIC_PER_CONVERSION = 50;
    public static final long CONVERSION_LOSS_PER_BATCH = 50;
    public static final long CONDENSATE_PER_CONVERSION_MB = 1;
    public static final long STEAM_TANK_CAPACITY_MB = 4_800;
    public static final long CONDENSATE_TANK_CAPACITY_MB = 1_000;
    public static final long KINETIC_CAPACITY = 24_000;
    public static final int EFFICIENCY_PER_TEN_THOUSAND = 5_000;
    public static final long LEGACY_RECOMMENDED_OUTPUT = 12;

    private final SingleFluidTank steamTank = new SingleFluidTank(STEAM_TANK_CAPACITY_MB);
    private final SingleFluidTank condensateTank =
        new SingleFluidTank(CONDENSATE_TANK_CAPACITY_MB);
    private long storedKineticUnits;
    private boolean stopped;
    private int pistonPhase;

    public SingleFluidTank steamTank() {
        return steamTank;
    }

    public SingleFluidTank condensateTank() {
        return condensateTank;
    }

    public long storedKineticUnits() {
        return storedKineticUnits;
    }

    public boolean stopped() {
        return stopped;
    }

    public int pistonPhase() {
        return pistonPhase;
    }

    public void setStopped(boolean stopped) {
        this.stopped = stopped;
    }

    /**
     * Converts only complete 200 L batches that fit in the kinetic buffer.
     * Partial steam and a full output buffer pause without consuming fluid.
     */
    public SteamEngineTickResult tickConversion() {
        if (stopped) {
            return SteamEngineTickResult.idle();
        }
        long completeBatches = steamTank.amountMb() / STEAM_PER_CONVERSION_MB;
        long fittingBatches = (KINETIC_CAPACITY - storedKineticUnits)
            / KINETIC_PER_CONVERSION;
        long conversions = Math.min(completeBatches, fittingBatches);
        if (conversions <= 0) {
            return SteamEngineTickResult.idle();
        }

        long steamConsumed = Math.multiplyExact(conversions, STEAM_PER_CONVERSION_MB);
        long kineticProduced = Math.multiplyExact(conversions, KINETIC_PER_CONVERSION);
        long conversionLoss = Math.multiplyExact(conversions, CONVERSION_LOSS_PER_BATCH);
        long condensateProduced = Math.multiplyExact(
            conversions,
            CONDENSATE_PER_CONVERSION_MB
        );
        long condensateStored = Math.min(
            condensateProduced,
            condensateTank.capacityMb() - condensateTank.amountMb()
        );
        FluidTankTransaction transaction = new FluidTankTransaction()
            .drain(steamTank, StarterFluids.STEAM, steamConsumed);
        if (condensateStored > 0) {
            transaction.fill(
                condensateTank,
                new FluidVolume(StarterFluids.DISTILLED_WATER, condensateStored)
            );
        }
        if (!transaction.commit()) {
            throw new IllegalStateException("Steam conversion transaction could not commit");
        }
        storedKineticUnits = Math.addExact(storedKineticUnits, kineticProduced);
        return new SteamEngineTickResult(
            conversions,
            steamConsumed,
            kineticProduced,
            conversionLoss,
            condensateProduced,
            condensateStored,
            condensateProduced - condensateStored
        );
    }

    public SteamEngineSnapshot snapshot() {
        return new SteamEngineSnapshot(
            SteamEngineSnapshot.CURRENT_SCHEMA_VERSION,
            steamTank.snapshot(),
            condensateTank.snapshot(),
            storedKineticUnits,
            stopped,
            pistonPhase
        );
    }

    /**
     * Emits one signed KU packet and spends it even when the world adapter cannot deliver it,
     * matching the selected engine's explicit running loss.
     */
    public Optional<EnergyPacket> emitKineticPacket() {
        if (stopped) {
            return Optional.empty();
        }
        int state = (int) Math.min(31, storedKineticUnits * 32 / KINETIC_CAPACITY);
        long outputSize = LEGACY_RECOMMENDED_OUTPUT * (state + 1) / 16;
        boolean active = outputSize > 0
            && storedKineticUnits > outputSize
            && outputSize * 2 > LEGACY_RECOMMENDED_OUTPUT;
        if (!active) {
            return Optional.empty();
        }
        long signedSize = pistonPhase > 1 ? -outputSize : outputSize;
        storedKineticUnits -= outputSize;
        pistonPhase = (pistonPhase + 1) & 3;
        return Optional.of(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, signedSize, 1));
    }

    public void restore(SteamEngineSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        if (snapshot.schemaVersion() < 1
            || snapshot.schemaVersion() > SteamEngineSnapshot.CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException(
                "Unsupported steam engine schema: " + snapshot.schemaVersion()
            );
        }
        if (snapshot.storedKineticUnits() > KINETIC_CAPACITY) {
            throw new IllegalArgumentException(
                "Saved kinetic energy exceeds engine capacity: "
                    + snapshot.storedKineticUnits()
            );
        }
        requireFluid(snapshot.steamTank(), StarterFluids.STEAM, "steam");
        if (snapshot.schemaVersion() >= 3) {
            requireFluid(
                snapshot.condensateTank(),
                StarterFluids.DISTILLED_WATER,
                "condensate"
            );
        }
        steamTank.restore(snapshot.steamTank());
        condensateTank.restore(
            snapshot.schemaVersion() < 3
                ? org.gt6modern.core.fluid.FluidTankSnapshot.empty()
                : snapshot.condensateTank()
        );
        storedKineticUnits = snapshot.storedKineticUnits();
        stopped = snapshot.stopped();
        pistonPhase = snapshot.schemaVersion() == 1 ? 0 : snapshot.pistonPhase();
    }

    private static void requireFluid(
        org.gt6modern.core.fluid.FluidTankSnapshot snapshot,
        org.gt6modern.core.fluid.FluidId expected,
        String tankName
    ) {
        snapshot.contents().ifPresent(contents -> {
            if (!contents.fluidId().equals(expected)) {
                throw new IllegalArgumentException(
                    "Invalid " + tankName + " tank fluid: " + contents.fluidId()
                );
            }
        });
    }
}
