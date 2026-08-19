// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.fluid;

import java.util.Objects;
import java.util.Optional;

/**
 * Deterministic one-fluid tank with bounded, simulation-friendly transfer operations.
 * Capacity is machine configuration and is deliberately not owned by the save snapshot.
 */
public final class SingleFluidTank {
    private final long capacityMb;
    private FluidVolume contents;

    public SingleFluidTank(long capacityMb) {
        if (capacityMb <= 0) {
            throw new IllegalArgumentException("Tank capacity must be positive: " + capacityMb);
        }
        this.capacityMb = capacityMb;
    }

    public long capacityMb() {
        return capacityMb;
    }

    public Optional<FluidVolume> contents() {
        return Optional.ofNullable(contents);
    }

    public long amountMb() {
        return contents == null ? 0 : contents.amountMb();
    }

    public long insert(FluidVolume offered, boolean simulate) {
        Objects.requireNonNull(offered, "offered");
        if (contents != null && !contents.fluidId().equals(offered.fluidId())) {
            return 0;
        }
        long accepted = Math.min(offered.amountMb(), capacityMb - amountMb());
        if (!simulate && accepted > 0) {
            contents = new FluidVolume(offered.fluidId(), Math.addExact(amountMb(), accepted));
        }
        return accepted;
    }

    public long extract(FluidId requestedFluid, long requestedAmountMb, boolean simulate) {
        Objects.requireNonNull(requestedFluid, "requestedFluid");
        if (requestedAmountMb < 0) {
            throw new IllegalArgumentException(
                "Requested extraction must not be negative: " + requestedAmountMb
            );
        }
        if (requestedAmountMb == 0 || contents == null
            || !contents.fluidId().equals(requestedFluid)) {
            return 0;
        }
        long extracted = Math.min(requestedAmountMb, contents.amountMb());
        if (!simulate) {
            long remaining = contents.amountMb() - extracted;
            contents = remaining == 0 ? null : contents.withAmount(remaining);
        }
        return extracted;
    }

    public FluidTankSnapshot snapshot() {
        return contents == null ? FluidTankSnapshot.empty() : FluidTankSnapshot.of(contents);
    }

    public void restore(FluidTankSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        if (snapshot.schemaVersion() != FluidTankSnapshot.CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException(
                "Unsupported fluid tank schema: " + snapshot.schemaVersion()
            );
        }
        FluidVolume restored = snapshot.contents().orElse(null);
        if (restored != null && restored.amountMb() > capacityMb) {
            throw new IllegalArgumentException(
                "Saved fluid exceeds tank capacity: " + restored.amountMb() + " > " + capacityMb
            );
        }
        contents = restored;
    }
}
