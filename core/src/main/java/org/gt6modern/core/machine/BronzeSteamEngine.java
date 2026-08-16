// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import org.gt6modern.core.fluid.SingleFluidTank;
import org.gt6modern.core.fluid.StarterFluids;

/** Pure-core steam conversion state for the selected GT6 Bronze Steam Engine. */
public final class BronzeSteamEngine {
    public static final long STEAM_PER_CONVERSION_MB = 200;
    public static final long THEORETICAL_KINETIC_PER_CONVERSION = 100;
    public static final long KINETIC_PER_CONVERSION = 50;
    public static final long CONVERSION_LOSS_PER_BATCH = 50;
    public static final long CONDENSATE_PER_CONVERSION_MB = 1;
    public static final long STEAM_TANK_CAPACITY_MB = 4_800;
    public static final long KINETIC_CAPACITY = 24_000;
    public static final int EFFICIENCY_PER_TEN_THOUSAND = 5_000;
    public static final long LEGACY_RECOMMENDED_OUTPUT = 12;

    private final SingleFluidTank steamTank = new SingleFluidTank(STEAM_TANK_CAPACITY_MB);
    private long storedKineticUnits;
    private boolean stopped;

    public SingleFluidTank steamTank() {
        return steamTank;
    }

    public long storedKineticUnits() {
        return storedKineticUnits;
    }

    public boolean stopped() {
        return stopped;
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
        long condensateDiscarded = Math.multiplyExact(
            conversions,
            CONDENSATE_PER_CONVERSION_MB
        );
        long extracted = steamTank.extract(StarterFluids.STEAM, steamConsumed, false);
        if (extracted != steamConsumed) {
            throw new IllegalStateException("Steam tank changed during core conversion");
        }
        storedKineticUnits = Math.addExact(storedKineticUnits, kineticProduced);
        return new SteamEngineTickResult(
            conversions,
            steamConsumed,
            kineticProduced,
            conversionLoss,
            condensateDiscarded
        );
    }

    public SteamEngineSnapshot snapshot() {
        return new SteamEngineSnapshot(
            SteamEngineSnapshot.CURRENT_SCHEMA_VERSION,
            steamTank.snapshot(),
            storedKineticUnits,
            stopped
        );
    }

    public void restore(SteamEngineSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        if (snapshot.schemaVersion() != SteamEngineSnapshot.CURRENT_SCHEMA_VERSION) {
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
        steamTank.restore(snapshot.steamTank());
        storedKineticUnits = snapshot.storedKineticUnits();
        stopped = snapshot.stopped();
    }
}
