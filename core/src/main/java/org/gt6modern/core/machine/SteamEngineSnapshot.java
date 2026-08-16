// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import org.gt6modern.core.fluid.FluidTankSnapshot;

/** Versioned semantic state of the first Bronze Steam Engine. */
public record SteamEngineSnapshot(
    int schemaVersion,
    FluidTankSnapshot steamTank,
    FluidTankSnapshot condensateTank,
    long storedKineticUnits,
    boolean stopped,
    int pistonPhase
) {
    public static final int CURRENT_SCHEMA_VERSION = 3;

    public SteamEngineSnapshot {
        Objects.requireNonNull(steamTank, "steamTank");
        Objects.requireNonNull(condensateTank, "condensateTank");
        if (storedKineticUnits < 0) {
            throw new IllegalArgumentException(
                "Stored kinetic energy must not be negative: " + storedKineticUnits
            );
        }
        if (pistonPhase < 0 || pistonPhase > 3) {
            throw new IllegalArgumentException("Steam engine piston phase must be 0..3");
        }
    }
}
