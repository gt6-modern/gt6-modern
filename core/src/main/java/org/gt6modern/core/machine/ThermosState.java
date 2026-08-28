// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Optional;
import org.gt6modern.core.registry.NamespacedId;

/** Pure, one-fluid contract for legacy Aluminium Thermos Can 32737. */
public final class ThermosState {
    public static final long CAPACITY_MB = 4_000, MAX_TEMPERATURE_KELVIN = 883, DRINK_AMOUNT_MB = 250;
    public static final NamespacedId MACHINE_ID = NamespacedId.parse("gt6modern:machine/fluid_tank/32737");
    private CeramicJugFluid contents;
    public Optional<CeramicJugFluid> contents() { return Optional.ofNullable(contents); }
    public boolean accepts(CeramicJugFluid fluid) {
        return fluid != null && fluid.phase() == CeramicJugFluid.Phase.LIQUID && !fluid.acid()
            && !fluid.plasma() && !fluid.powerConducting() && fluid.temperatureKelvin() <= MAX_TEMPERATURE_KELVIN;
    }
    public long insert(CeramicJugFluid fluid, boolean simulate) {
        if (!accepts(fluid) || (contents != null && !contents.sameIdentity(fluid))) return 0;
        long stored = contents == null ? 0 : contents.amountMb(), accepted = Math.min(fluid.amountMb(), CAPACITY_MB - stored);
        if (!simulate && accepted > 0) contents = fluid.withAmount(stored + accepted);
        return accepted;
    }
    public long extract(CeramicJugFluid fluid, boolean simulate) {
        if (fluid == null || contents == null || !contents.sameIdentity(fluid)) return 0;
        long taken = Math.min(fluid.amountMb(), contents.amountMb());
        if (!simulate && taken > 0) contents = taken == contents.amountMb() ? null : contents.withAmount(contents.amountMb() - taken);
        return taken;
    }
    public long extractAny(long amount, boolean simulate) { return contents == null || amount <= 0 ? 0 : extract(contents.withAmount(amount), simulate); }
    public int maxStackSize(int defaultSize) { if (defaultSize <= 0) throw new IllegalArgumentException(); return contents == null ? defaultSize : 1; }
    public ThermosSnapshot snapshot() { return new ThermosSnapshot(ThermosSnapshot.CURRENT_SCHEMA_VERSION, Optional.ofNullable(contents)); }
    public void restore(ThermosSnapshot snapshot) {
        if (snapshot == null || snapshot.schemaVersion() != ThermosSnapshot.CURRENT_SCHEMA_VERSION) throw new IllegalArgumentException("Unsupported thermos schema");
        CeramicJugFluid restored = snapshot.contents().orElse(null);
        if (restored != null && (!accepts(restored) || restored.amountMb() > CAPACITY_MB)) throw new IllegalArgumentException("Invalid thermos contents");
        contents = restored;
    }
}
