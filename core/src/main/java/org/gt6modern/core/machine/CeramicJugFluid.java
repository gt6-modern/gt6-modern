// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import org.gt6modern.core.fluid.FluidId;

/** Immutable, platform-neutral identity of fluid stored in the ceramic jug. */
public record CeramicJugFluid(
    FluidId fluidId,
    long amountMb,
    Phase phase,
    boolean acid,
    boolean plasma,
    boolean magic,
    boolean powerConducting,
    long temperatureKelvin,
    String componentIdentity
) {
    public enum Phase { LIQUID, GAS, PLASMA }

    public CeramicJugFluid {
        Objects.requireNonNull(fluidId, "fluidId");
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(componentIdentity, "componentIdentity");
        if (amountMb <= 0 || temperatureKelvin < 0) {
            throw new IllegalArgumentException("Jug fluid amount and temperature must be non-negative");
        }
    }

    public CeramicJugFluid withAmount(long amount) {
        return new CeramicJugFluid(fluidId, amount, phase, acid, plasma, magic, powerConducting,
            temperatureKelvin, componentIdentity);
    }

    public boolean sameIdentity(CeramicJugFluid other) {
        return other != null && fluidId.equals(other.fluidId())
            && componentIdentity.equals(other.componentIdentity());
    }
}
