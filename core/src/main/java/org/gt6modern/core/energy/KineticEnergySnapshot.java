// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.energy;

import java.util.Objects;
import java.util.Optional;

/** Versioned semantic state of one bounded KU receiver. */
public record KineticEnergySnapshot(
    int schemaVersion,
    EnergyTypeId energyType,
    long storedUnits,
    Optional<KineticPhase> lastPhase
) {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    public KineticEnergySnapshot {
        Objects.requireNonNull(energyType, "energyType");
        Objects.requireNonNull(lastPhase, "lastPhase");
        if (storedUnits < 0) {
            throw new IllegalArgumentException("Stored KU must not be negative");
        }
        if (storedUnits == 0 && lastPhase.isPresent()) {
            throw new IllegalArgumentException("An empty KU buffer cannot retain a packet phase");
        }
    }
}
