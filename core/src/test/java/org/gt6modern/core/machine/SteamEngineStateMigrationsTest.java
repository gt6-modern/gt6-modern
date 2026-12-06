// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidTankSnapshot;
import org.gt6modern.core.fluid.FluidVolume;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link SteamEngineStateMigrations} (zero test references): the ordered
 * 1->2->3 schema migration of the Bronze Steam Engine snapshot. Versioning is a persistence
 * contract (AGENTS.md), so the transformed fields are pinned. */
class SteamEngineStateMigrationsTest {
    private static FluidTankSnapshot tank(String path, long amount) {
        return FluidTankSnapshot.of(new FluidVolume(new FluidId("gt6modern", path), amount));
    }

    @Test
    void version1EmptiesCondensateTankAndZeroesPistonPhase() {
        SteamEngineSnapshot input = new SteamEngineSnapshot(
            1, tank("steam", 500L), tank("condensate", 200L), 7L, true, 2);
        SteamEngineSnapshot migrated = SteamEngineStateMigrations.migrate(input);
        assertEquals(SteamEngineSnapshot.CURRENT_SCHEMA_VERSION, migrated.schemaVersion());
        assertEquals(input.steamTank(), migrated.steamTank());
        assertEquals(FluidTankSnapshot.empty(), migrated.condensateTank());
        assertEquals(7L, migrated.storedKineticUnits());
        assertTrue(migrated.stopped());
        // step 1 zeroes the phase, so step 2 carries the zeroed value.
        assertEquals(0, migrated.pistonPhase());
    }

    @Test
    void version2EmptiesCondensateTankButPreservesPistonPhase() {
        SteamEngineSnapshot input = new SteamEngineSnapshot(
            2, tank("steam", 500L), tank("condensate", 200L), 7L, false, 3);
        SteamEngineSnapshot migrated = SteamEngineStateMigrations.migrate(input);
        assertEquals(3, migrated.schemaVersion());
        assertEquals(input.steamTank(), migrated.steamTank());
        assertEquals(FluidTankSnapshot.empty(), migrated.condensateTank());
        assertEquals(7L, migrated.storedKineticUnits());
        assertEquals(false, migrated.stopped());
        assertEquals(3, migrated.pistonPhase());
    }

    @Test
    void currentVersionIsANoOp() {
        SteamEngineSnapshot current = new SteamEngineSnapshot(
            3, tank("steam", 500L), FluidTankSnapshot.empty(), 0L, false, 1);
        assertSame(current, SteamEngineStateMigrations.migrate(current));
    }

    @Test
    void unsupportedVersionsAreRejected() {
        SteamEngineSnapshot tooOld = new SteamEngineSnapshot(
            0, FluidTankSnapshot.empty(), FluidTankSnapshot.empty(), 0L, false, 0);
        SteamEngineSnapshot tooNew = new SteamEngineSnapshot(
            4, FluidTankSnapshot.empty(), FluidTankSnapshot.empty(), 0L, false, 0);
        assertThrows(IllegalArgumentException.class,
                () -> SteamEngineStateMigrations.migrate(tooOld));
        assertThrows(IllegalArgumentException.class,
                () -> SteamEngineStateMigrations.migrate(tooNew));
    }
}
