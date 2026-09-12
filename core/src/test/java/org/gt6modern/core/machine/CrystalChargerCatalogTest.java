// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * P12-E06 slice S3: crystal_charger coverage locks. The 4 crystal_charger
 * catalog rows (10130, 10140, 11170, 11171) share the BatteryBoxEnergyLogic
 * band/scan/mode skeleton via the legacy TileEntityBase10EnergyBatBox base;
 * their distinguishing traits are input=0 (no external packet accept) and
 * QU-family emission for the laser pair (11170/11171).
 */
class CrystalChargerCatalogTest {
    @Test
    void allFourCrystalChargerRowsExist() {
        var catalog = MachineCatalog.loadDefault();
        for (int legacyId : new int[] {10130, 10140, 11170, 11171}) {
            var entries = catalog.getByLegacyId(legacyId);
            assertEquals(1, entries.size(), "expected exactly 1 row for legacyId " + legacyId);
            assertEquals("crystal_charger", entries.getFirst().family().toString().toLowerCase(),
                "wrong family for legacyId " + legacyId);
        }
    }

    @Test
    void laserPairHasNoExternalEnergyInput() {
        var catalog = MachineCatalog.loadDefault();
        for (int legacyId : new int[] {10130, 10140}) {
            var entries = catalog.getByLegacyId(legacyId);
            assertEquals(1, entries.size());
            // input=0 means no external packet accept (charging from items only).
            assertEquals(0, entries.getFirst().input(), "expected input=0 for " + legacyId);
        }
    }

    @Test
    void quPairUsesQUFamily() {
        var catalog = MachineCatalog.loadDefault();
        for (int legacyId : new int[] {11170, 11171}) {
            var entries = catalog.getByLegacyId(legacyId);
            assertEquals(1, entries.size());
            assertTrue(entries.getFirst().energyAccepted().equalsIgnoreCase("QU"),
                "expected QU family for legacyId " + legacyId);
        }
    }

    @Test
    void sharedLogicCoversCrystalChargerBandScan() {
        // The crystal charger uses the same BatteryBoxEnergyLogic band scan
        // (inherited from TileEntityBase10EnergyBatBox); lock a representative
        // band transition.
        assertEquals(BatteryBoxEnergyLogic.BatteryAction.EXTRACT,
            BatteryBoxEnergyLogic.batteryAction(
                BatteryBoxEnergyLogic.energyBand(39, 1, 1)
            ));
        assertEquals(BatteryBoxEnergyLogic.BatteryAction.INJECT,
            BatteryBoxEnergyLogic.batteryAction(
                BatteryBoxEnergyLogic.energyBand(100_000, 1, 1)
            ));
    }
}
