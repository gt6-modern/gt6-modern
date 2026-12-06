// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidTankSnapshot;
import org.gt6modern.core.fluid.FluidVolume;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link SteamEngineStateMigrations} (zero test references): the ordered
 * semantic migrations of the versioned Bronze Steam Engine state (AGENTS persistence rules require
 * versionable schemas). Pins the v1→v2→v3 and v2→v3 outcomes and fail-closed support bounds. */
class SteamEngineStateMigrationsTest {
    private static final FluidTankSnapshot STEAM =
            FluidTankSnapshot.of(new FluidVolume(new FluidId("gt6modern", "steam"), 4_000L));
    private static final FluidTankSnapshot CONDENSATE =
            FluidTankSnapshot.of(new FluidVolume(new FluidId("gt6modern", "condensate"), 500L));

    private static SteamEngineSnapshot snapshot(int version, FluidTankSnapshot steam,
            FluidTankSnapshot condensate, long kinetic, boolean stopped, int phase) {
        return new SteamEngineSnapshot(version, steam, condensate, kinetic, stopped, phase);
    }

    @Test
    void schemaOneMigratesToThreeClearingCondensateAndResettingPistonPhase() {
        SteamEngineSnapshot migrated = SteamEngineStateMigrations.migrate(
                snapshot(1, STEAM, CONDENSATE, 1_234L, true, 2));
        assertEquals(SteamEngineSnapshot.CURRENT_SCHEMA_VERSION, migrated.schemaVersion());
        assertEquals(STEAM, migrated.steamTank());
        assertEquals(FluidTankSnapshot.empty(), migrated.condensateTank());
        assertEquals(1_234L, migrated.storedKineticUnits());
        assertTrue(migrated.stopped());
        assertEquals(0, migrated.pistonPhase(), "v1→v2 resets the phase to 0");
    }

    @Test
    void schemaTwoMigratesToThreeClearingCondensateButKeepingPistonPhase() {
        SteamEngineSnapshot migrated = SteamEngineStateMigrations.migrate(
                snapshot(2, STEAM, CONDENSATE, 50L, false, 3));
        assertEquals(3, migrated.schemaVersion());
        assertEquals(STEAM, migrated.steamTank());
        assertEquals(FluidTankSnapshot.empty(), migrated.condensateTank());
        assertEquals(50L, migrated.storedKineticUnits());
        assertFalse(migrated.stopped());
        assertEquals(3, migrated.pistonPhase(), "v2→v3 keeps the stored phase");
    }

    @Test
    void currentSchemaIsReturnedUnchanged() {
        SteamEngineSnapshot current = snapshot(3, STEAM, FluidTankSnapshot.empty(), 7L, true, 1);
        assertSame(current, SteamEngineStateMigrations.migrate(current));
    }

    @Test
    void unsupportedSchemaVersionsFailClosed() {
        assertThrows(IllegalArgumentException.class,
                () -> SteamEngineStateMigrations.migrate(
                        snapshot(0, STEAM, FluidTankSnapshot.empty(), 0L, false, 0)));
        assertThrows(IllegalArgumentException.class,
                () -> SteamEngineStateMigrations.migrate(
                        snapshot(4, STEAM, FluidTankSnapshot.empty(), 0L, false, 0)));
    }
}
