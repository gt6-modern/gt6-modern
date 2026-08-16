// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.machine;

import org.gt6modern.core.fluid.FluidTankSnapshot;
import org.gt6modern.core.persistence.SchemaMigrationPlan;

/** Ordered semantic migrations for Bronze Steam Engine state. */
final class SteamEngineStateMigrations {
    private static final SchemaMigrationPlan<SteamEngineSnapshot> PLAN =
        SchemaMigrationPlan.<SteamEngineSnapshot>builder(
            SteamEngineSnapshot.CURRENT_SCHEMA_VERSION,
            SteamEngineSnapshot::schemaVersion
        )
            .step(1, snapshot -> new SteamEngineSnapshot(
                2,
                snapshot.steamTank(),
                FluidTankSnapshot.empty(),
                snapshot.storedKineticUnits(),
                snapshot.stopped(),
                0
            ))
            .step(2, snapshot -> new SteamEngineSnapshot(
                3,
                snapshot.steamTank(),
                FluidTankSnapshot.empty(),
                snapshot.storedKineticUnits(),
                snapshot.stopped(),
                snapshot.pistonPhase()
            ))
            .build();

    private SteamEngineStateMigrations() {
    }

    static SteamEngineSnapshot migrate(SteamEngineSnapshot snapshot) {
        return PLAN.migrate(snapshot);
    }
}
