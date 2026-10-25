// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MachineCatalogTest {
    @Test
    void loadsAll2082CatalogEntries() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        assertEquals(2_082, catalog.size());
    }

    @Test
    void familiesArePopulated() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        assertFalse(catalog.ofFamily(MachineFamily.BASIC_PROCESSING).isEmpty());
        assertFalse(catalog.ofFamily(MachineFamily.NUCLEAR_REACTOR).isEmpty());
        assertFalse(catalog.ofFamily(MachineFamily.SENSOR).isEmpty());
        assertTrue(catalog.ofFamily(MachineFamily.BASIC_PROCESSING).size() >= 246);
        assertEquals(736, catalog.ofFamily(MachineFamily.STORAGE_ITEM).size());
    }

    @Test
    void entriesCarryDeterministicParameters() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        for (MachineCatalogEntry entry : catalog.entries()) {
            assertFalse(entry.id().path().isBlank(), "machine id must not be blank");
            assertFalse(entry.family().name().isBlank());
            assertFalse(entry.legacyClass().isBlank(), "legacy class must not be blank");
            assertTrue(entry.legacyId() >= 0);
            assertTrue(entry.sourceLine() > 0);
            assertTrue(entry.sourcePath().contains("Loader_MultiTileEntities"));
        }
    }

    @Test
    void generatedTierMaterialsAndEnergyValuesLoadWithoutTruncation() {
        int materials = 0;
        int boxes = 0;
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (entry.materialExpression().startsWith("MT.DATA.")) {
                assertFalse(entry.materialId().isBlank(), entry.materialExpression());
                materials++;
            }
            if (!entry.output().isEmpty()) assertTrue(Long.parseLong(entry.output()) > 0, entry.id().toString());
            if (java.util.Set.of(894, 895, 970, 971, 1000, 1001).contains(entry.sourceLine())) {
                int tier = entry.legacyId() >= 11170 ? 7 : entry.legacyId() % 10;
                assertEquals(8L << (2 * tier), entry.input());
                assertEquals(Long.toString(entry.input()), entry.output());
                assertEquals(0L, entry.capacity());
                boxes++;
            }
            if (entry.legacyId() == 17998) assertEquals(589_824_000L, entry.capacity());
        }
        assertEquals(395, materials);
        assertEquals(42, boxes);
    }

    @Test
    void loadDefaultIsCached() {
        assertSame(MachineCatalog.loadDefault(), MachineCatalog.loadDefault());
    }

    /**
     * D188: the two external-mod compatibility families stay in the catalogue as
     * migration evidence but are not modern registration targets. Exactly the 40
     * measured rows are excluded; no other family is affected.
     */
    @Test
    void exactlyFortyCompatibilityRowsAreNotRegistrationTargets() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        long flux = catalog.ofFamily(MachineFamily.FLUX_COMPAT).size();
        long buildcraft = catalog.ofFamily(MachineFamily.BUILDCRAFT_COMPAT).size();
        assertEquals(35, flux);
        assertEquals(5, buildcraft);
        assertEquals(40, flux + buildcraft);

        long excluded = catalog.entries().stream()
            .filter(entry -> !entry.family().isModernRegistrationEligible())
            .count();
        assertEquals(40, excluded);
        assertTrue(catalog.entries().stream()
            .filter(entry -> !entry.family().isModernRegistrationEligible())
            .allMatch(entry -> entry.family() == MachineFamily.FLUX_COMPAT
                || entry.family() == MachineFamily.BUILDCRAFT_COMPAT));

        for (MachineFamily family : MachineFamily.values()) {
            boolean compatibility = family == MachineFamily.FLUX_COMPAT
                || family == MachineFamily.BUILDCRAFT_COMPAT;
            assertEquals(!compatibility, family.isModernRegistrationEligible(), family.name());
        }
        // The other 24 families remain ordinary delivery targets.
        assertEquals(24, java.util.Arrays.stream(MachineFamily.values())
            .filter(MachineFamily::isModernRegistrationEligible).count());
    }
}
