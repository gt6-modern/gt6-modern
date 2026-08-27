// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Optional;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;

/**
 * Pure semantics for the legacy measuring pot's adjustable one-fluid limit.
 * Lowering its limit intentionally never truncates already stored fluid.
 */
public final class MeasuringPotState {
    public static final long MAXIMUM_LIMIT_MB = 1_000;
    private long limitMb = MAXIMUM_LIMIT_MB;
    private FluidVolume contents;

    public long limitMb() {
        return limitMb;
    }

    public Optional<FluidVolume> contents() {
        return Optional.ofNullable(contents);
    }

    public long adjustFromHit(boolean horizontalFace, boolean holdingItem, double hitY, boolean sneaking) {
        if (!horizontalFace || holdingItem) return limitMb;
        long change;
        if (hitY > 6.0 / 16.0) change = sneaking ? 5 : 50;
        else if (hitY > 4.0 / 16.0) change = sneaking ? 1 : 10;
        else if (hitY > 2.0 / 16.0) change = sneaking ? -1 : -10;
        else change = sneaking ? -5 : -50;
        setLimit(limitMb + change);
        return limitMb;
    }

    public void setLimit(long requestedMb) {
        limitMb = Math.clamp(requestedMb, 1, MAXIMUM_LIMIT_MB);
    }

    public long insert(FluidVolume offered, boolean simulate) {
        if (offered == null || offered.amountMb() <= 0) return 0;
        if (contents != null && !contents.fluidId().equals(offered.fluidId())) return 0;
        long stored = contents == null ? 0 : contents.amountMb();
        long accepted = Math.max(0, Math.min(offered.amountMb(), limitMb - stored));
        if (!simulate && accepted > 0) {
            contents = new FluidVolume(offered.fluidId(), stored + accepted);
        }
        return accepted;
    }

    public long extract(FluidId fluidId, long requestedMb, boolean simulate) {
        if (contents == null || requestedMb <= 0 || !contents.fluidId().equals(fluidId)) return 0;
        long extracted = Math.min(contents.amountMb(), requestedMb);
        if (!simulate && extracted > 0) {
            long remaining = contents.amountMb() - extracted;
            contents = remaining == 0 ? null : contents.withAmount(remaining);
        }
        return extracted;
    }

    public MeasuringPotSnapshot snapshot() {
        return new MeasuringPotSnapshot(
            MeasuringPotSnapshot.CURRENT_SCHEMA_VERSION, limitMb, Optional.ofNullable(contents)
        );
    }

    /** Validates the whole incoming snapshot before mutating live state. */
    public void restore(MeasuringPotSnapshot snapshot) {
        if (snapshot.schemaVersion() != MeasuringPotSnapshot.CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported measuring pot schema: " + snapshot.schemaVersion());
        }
        if (snapshot.limitMb() < 1 || snapshot.limitMb() > MAXIMUM_LIMIT_MB) {
            throw new IllegalArgumentException("Invalid measuring pot limit: " + snapshot.limitMb());
        }
        FluidVolume restored = snapshot.contents().orElse(null);
        if (restored != null && restored.amountMb() > MAXIMUM_LIMIT_MB) {
            throw new IllegalArgumentException("Measuring pot contents exceed physical maximum");
        }
        limitMb = snapshot.limitMb();
        contents = restored;
    }
}
