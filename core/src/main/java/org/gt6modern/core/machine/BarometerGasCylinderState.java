// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Optional;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;

/**
 * Pure state of the legacy barometer gas cylinder. Lowering the adjustable limit never deletes
 * stored gas; it only prevents later filling until the amount is below the new limit.
 */
public final class BarometerGasCylinderState {
    private long limitMb = BarometerGasCylinderDefinition.CAPACITY_MB;
    private FluidVolume contents;

    public long limitMb() { return limitMb; }
    public Optional<FluidVolume> contents() { return Optional.ofNullable(contents); }

    /** Exact legacy horizontal-face hit bands, with strict greater-than boundaries. */
    public long adjustFromHit(boolean horizontalFace, boolean holdingItem, double hitY, boolean sneaking) {
        if (!horizontalFace || holdingItem) return limitMb;
        long delta;
        if (hitY > 14.0 / 16.0) delta = sneaking ? 50 : 500;
        else if (hitY > 12.0 / 16.0) delta = sneaking ? 10 : 100;
        else if (hitY > 10.0 / 16.0) delta = sneaking ? 5 : 50;
        else if (hitY > 8.0 / 16.0) delta = sneaking ? 1 : 10;
        else if (hitY > 6.0 / 16.0) delta = sneaking ? -1 : -10;
        else if (hitY > 4.0 / 16.0) delta = sneaking ? -5 : -50;
        else if (hitY > 2.0 / 16.0) delta = sneaking ? -10 : -100;
        else delta = sneaking ? -50 : -500;
        setLimit(limitMb + delta);
        return limitMb;
    }

    public void setLimit(long requestedMb) {
        limitMb = Math.clamp(requestedMb, 1, BarometerGasCylinderDefinition.CAPACITY_MB);
    }

    public long insert(FluidVolume offered, boolean simulate) {
        if (offered == null || offered.amountMb() <= 0) return 0;
        if (contents != null && !contents.fluidId().equals(offered.fluidId())) return 0;
        long stored = contents == null ? 0 : contents.amountMb();
        long accepted = Math.max(0, Math.min(offered.amountMb(), limitMb - stored));
        if (!simulate && accepted > 0) contents = new FluidVolume(offered.fluidId(), stored + accepted);
        return accepted;
    }

    public long extract(FluidId fluidId, long requestedMb, boolean simulate) {
        if (contents == null || requestedMb <= 0 || !contents.fluidId().equals(fluidId)) return 0;
        long extracted = Math.min(contents.amountMb(), requestedMb);
        if (!simulate && extracted > 0) {
            long remainder = contents.amountMb() - extracted;
            contents = remainder == 0 ? null : contents.withAmount(remainder);
        }
        return extracted;
    }

    public BarometerGasCylinderSnapshot snapshot() {
        return new BarometerGasCylinderSnapshot(
            BarometerGasCylinderSnapshot.CURRENT_SCHEMA_VERSION, limitMb, Optional.ofNullable(contents)
        );
    }

    /** Validates every incoming field before changing live state. */
    public void restore(BarometerGasCylinderSnapshot snapshot) {
        if (snapshot.schemaVersion() != BarometerGasCylinderSnapshot.CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported barometer gas cylinder schema: " + snapshot.schemaVersion());
        }
        if (snapshot.limitMb() < 1 || snapshot.limitMb() > BarometerGasCylinderDefinition.CAPACITY_MB) {
            throw new IllegalArgumentException("Invalid barometer gas cylinder limit: " + snapshot.limitMb());
        }
        FluidVolume restored = snapshot.contents().orElse(null);
        if (restored != null && restored.amountMb() > BarometerGasCylinderDefinition.CAPACITY_MB) {
            throw new IllegalArgumentException("Barometer gas cylinder contents exceed physical capacity");
        }
        limitMb = snapshot.limitMb();
        contents = restored;
    }
}
