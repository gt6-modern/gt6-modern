// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import org.gt6modern.core.energy.EnergyTypeId;

/** Outcome of one energy-machine tick with exact conservation accounting. */
public record EnergyTickResult(
    EnergyMachinePhase phase,
    long overflowDiscarded,
    long emittedUnits,
    EnergyTypeId acceptedType,
    EnergyTypeId emittedType,
    EnergyMachineSnapshot state
) {
    public EnergyTickResult {
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(acceptedType, "acceptedType");
        Objects.requireNonNull(emittedType, "emittedType");
        Objects.requireNonNull(state, "state");
        if (overflowDiscarded < 0 || emittedUnits < 0) {
            throw new IllegalArgumentException("energy accounting must be non-negative");
        }
    }
}
