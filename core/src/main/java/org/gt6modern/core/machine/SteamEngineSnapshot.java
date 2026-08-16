// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Objects;
import org.gt6modern.core.fluid.FluidTankSnapshot;

/** Versioned semantic state of the first Bronze Steam Engine. */
public record SteamEngineSnapshot(
    int schemaVersion,
    FluidTankSnapshot steamTank,
    long storedKineticUnits,
    boolean stopped
) {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    public SteamEngineSnapshot {
        Objects.requireNonNull(steamTank, "steamTank");
        if (storedKineticUnits < 0) {
            throw new IllegalArgumentException(
                "Stored kinetic energy must not be negative: " + storedKineticUnits
            );
        }
    }
}
