// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Optional;
import org.gt6modern.core.registry.NamespacedId;

/**
 * Pure oracle for legacy {@code MultiTileEntityJug}: 32740, 2000 mB, ceramic
 * liquid-proof vessel. World effects (rain, crops and source pickup) remain platform work.
 */
public final class CeramicJugState {
    public static final int LEGACY_ENTRY_ID = 32_740;
    public static final NamespacedId MACHINE_ID = NamespacedId.parse(
        "gt6modern:machine/fluid_tank/32740"
    );
    public static final long CAPACITY_MB = 2_000;
    public static final long DRINK_AMOUNT_MB = 250;
    public static final long MAX_TEMPERATURE_KELVIN = 2_000;
    private CeramicJugFluid contents;

    public Optional<CeramicJugFluid> contents() { return Optional.ofNullable(contents); }
    public long capacityMb() { return CAPACITY_MB; }

    public boolean allowsTapFillFromTop(boolean topFace) { return topFace; }
    public boolean canFillWithRain() { return true; }
    public boolean canWaterCrops() { return true; }
    public boolean canPickUpSourceFluids() { return true; }
    public boolean canDrinkFromTop(boolean topFace) { return topFace; }

    /** Mirrors Base08 isFluidAllowed: no power fluids, liquid proof only, no acid/plasma/magic. */
    public boolean accepts(CeramicJugFluid offered) {
        return offered != null && offered.phase() == CeramicJugFluid.Phase.LIQUID
            && !offered.acid() && !offered.plasma() && !offered.magic()
            && !offered.powerConducting() && offered.temperatureKelvin() <= MAX_TEMPERATURE_KELVIN;
    }

    public long insert(CeramicJugFluid offered, boolean simulate) {
        if (!accepts(offered) || (contents != null && !contents.sameIdentity(offered))) return 0;
        long stored = contents == null ? 0 : contents.amountMb();
        long accepted = Math.min(offered.amountMb(), CAPACITY_MB - stored);
        if (!simulate && accepted > 0) contents = offered.withAmount(stored + accepted);
        return accepted;
    }

    public long extract(CeramicJugFluid requested, boolean simulate) {
        if (requested == null || contents == null || !contents.sameIdentity(requested)) return 0;
        long extracted = Math.min(contents.amountMb(), requested.amountMb());
        if (!simulate && extracted > 0) {
            long remaining = contents.amountMb() - extracted;
            contents = remaining == 0 ? null : contents.withAmount(remaining);
        }
        return extracted;
    }

    public long extractAny(long requestedMb, boolean simulate) {
        if (contents == null || requestedMb <= 0) return 0;
        return extract(contents.withAmount(requestedMb), simulate);
    }

    /** Removes one inherited 250 mB drinking quantum from the top face only. */
    public boolean drink(CeramicJugFluid requested, boolean topFace,
                         boolean drinkable, boolean simulate) {
        if (!topFace || !drinkable || requested == null || contents == null
            || !contents.sameIdentity(requested) || contents.amountMb() < DRINK_AMOUNT_MB) {
            return false;
        }
        extract(contents.withAmount(DRINK_AMOUNT_MB), simulate);
        return true;
    }

    public int maxStackSize(int catalogDefault) {
        if (catalogDefault <= 0) {
            throw new IllegalArgumentException("Catalog stack size must be positive");
        }
        return contents == null ? catalogDefault : 1;
    }

    public CeramicJugSnapshot snapshot() {
        return new CeramicJugSnapshot(CeramicJugSnapshot.CURRENT_SCHEMA_VERSION, Optional.ofNullable(contents));
    }

    /** Validates before mutation, so malformed saves cannot delete valid in-memory contents. */
    public void restore(CeramicJugSnapshot snapshot) {
        if (snapshot == null || snapshot.schemaVersion() != CeramicJugSnapshot.CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported ceramic jug schema");
        }
        CeramicJugFluid restored = snapshot.contents().orElse(null);
        if (restored != null && (!accepts(restored) || restored.amountMb() > CAPACITY_MB)) {
            throw new IllegalArgumentException("Invalid ceramic jug contents");
        }
        contents = restored;
    }
}
