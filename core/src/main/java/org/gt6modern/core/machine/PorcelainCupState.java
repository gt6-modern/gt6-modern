// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;

/** Deterministic one-fluid state for the 250 mB porcelain cup. */
public final class PorcelainCupState {
    private FluidVolume contents;

    public Optional<FluidVolume> contents() { return Optional.ofNullable(contents); }
    public long amountMb() { return contents == null ? 0 : contents.amountMb(); }

    public long insert(FluidVolume offered, boolean simulate) {
        if (offered == null || offered.amountMb() <= 0) return 0;
        if (contents != null && !contents.fluidId().equals(offered.fluidId())) return 0;
        long accepted = Math.min(offered.amountMb(), PorcelainCupDefinition.CAPACITY_MB - amountMb());
        if (!simulate && accepted > 0) {
            contents = new FluidVolume(offered.fluidId(), Math.addExact(amountMb(), accepted));
        }
        return accepted;
    }

    public long extract(FluidId fluidId, long requestedMb, boolean simulate) {
        Objects.requireNonNull(fluidId, "fluidId");
        if (requestedMb <= 0 || contents == null || !contents.fluidId().equals(fluidId)) return 0;
        long extracted = Math.min(requestedMb, contents.amountMb());
        if (!simulate) {
            long remaining = contents.amountMb() - extracted;
            contents = remaining == 0 ? null : contents.withAmount(remaining);
        }
        return extracted;
    }

    /** Removes exactly one legacy drinking quantum, never a partial amount. */
    public boolean drink(FluidId fluidId, boolean drinkable, boolean simulate) {
        Objects.requireNonNull(fluidId, "fluidId");
        if (!drinkable || contents == null || !contents.fluidId().equals(fluidId)
            || contents.amountMb() < PorcelainCupDefinition.DRINK_AMOUNT_MB) return false;
        extract(fluidId, PorcelainCupDefinition.DRINK_AMOUNT_MB, simulate);
        return true;
    }

    /** A filled legacy cup is unstackable; an empty one retains the catalog default (16). */
    public int maxStackSize(int catalogDefault) {
        if (catalogDefault <= 0) throw new IllegalArgumentException("Catalog stack size must be positive");
        return contents == null ? catalogDefault : 1;
    }

    public PorcelainCupSnapshot snapshot() {
        return new PorcelainCupSnapshot(PorcelainCupSnapshot.CURRENT_SCHEMA_VERSION, Optional.ofNullable(contents));
    }

    /** Validates the full snapshot before mutation, so invalid persistence cannot delete fluid. */
    public void restore(PorcelainCupSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        if (snapshot.schemaVersion() != PorcelainCupSnapshot.CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported porcelain cup schema: " + snapshot.schemaVersion());
        }
        FluidVolume restored = snapshot.contents().orElse(null);
        if (restored != null && restored.amountMb() > PorcelainCupDefinition.CAPACITY_MB) {
            throw new IllegalArgumentException("Porcelain cup contents exceed 250 mB");
        }
        contents = restored;
    }
}
