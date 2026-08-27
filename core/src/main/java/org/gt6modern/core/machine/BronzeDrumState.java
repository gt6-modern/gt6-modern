// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Optional;

/** Pure one-slot state for the placed Bronze Drum; sealing and auto-output are later work. */
public final class BronzeDrumState {
    private final BronzeDrumDefinition.Definition definition;
    private CeramicJugFluid contents;
    public BronzeDrumState() { this(BronzeDrumDefinition.BRONZE); }
    public BronzeDrumState(BronzeDrumDefinition.Definition definition) {
        this.definition = java.util.Objects.requireNonNull(definition, "definition");
    }
    public Optional<CeramicJugFluid> contents() { return Optional.ofNullable(contents); }
    public long insert(CeramicJugFluid offered, boolean simulate) {
        if (offered == null || !definition.allows(new BronzeDrumDefinition.FluidProperties(
                offered.powerConducting(), offered.plasma(), offered.acid(), offered.magic(),
                offered.temperatureKelvin()
            )) || (contents != null && !contents.sameIdentity(offered))) return 0;
        long stored = contents == null ? 0 : contents.amountMb();
        long accepted = Math.max(0, Math.min(offered.amountMb(), BronzeDrumDefinition.CAPACITY_MB - stored));
        if (!simulate && accepted > 0) contents = offered.withAmount(stored + accepted);
        return accepted;
    }
    public long extract(CeramicJugFluid requested, boolean simulate) {
        if (requested == null || contents == null || !contents.sameIdentity(requested)) return 0;
        long taken = Math.min(requested.amountMb(), contents.amountMb());
        if (!simulate && taken > 0) {
            long left = contents.amountMb() - taken;
            contents = left == 0 ? null : contents.withAmount(left);
        }
        return taken;
    }
    public long extractAny(long requested, boolean simulate) {
        return contents == null || requested <= 0 ? 0 : extract(contents.withAmount(requested), simulate);
    }
    public BronzeDrumSnapshot snapshot() {
        return new BronzeDrumSnapshot(BronzeDrumSnapshot.CURRENT_SCHEMA_VERSION, contents());
    }
    public void restore(BronzeDrumSnapshot snapshot) {
        if (snapshot == null || snapshot.schemaVersion() != BronzeDrumSnapshot.CURRENT_SCHEMA_VERSION
            || snapshot.contents().map(value -> value.amountMb() > BronzeDrumDefinition.CAPACITY_MB
                || !definition.allows(new BronzeDrumDefinition.FluidProperties(
                    value.powerConducting(), value.plasma(), value.acid(), value.magic(),
                    value.temperatureKelvin()
                ))).orElse(false)) {
            throw new IllegalArgumentException("Invalid bronze drum snapshot");
        }
        contents = snapshot.contents().orElse(null);
    }
}
