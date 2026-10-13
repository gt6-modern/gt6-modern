// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MachineCatalogTest {
    @Test
    void loadsAll1754CatalogEntries() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        assertEquals(1_754, catalog.size());
    }

    @Test
    void familiesArePopulated() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        assertFalse(catalog.ofFamily(MachineFamily.BASIC_PROCESSING).isEmpty());
        assertFalse(catalog.ofFamily(MachineFamily.NUCLEAR_REACTOR).isEmpty());
        assertFalse(catalog.ofFamily(MachineFamily.SENSOR).isEmpty());
        assertTrue(catalog.ofFamily(MachineFamily.BASIC_PROCESSING).size() >= 246);
        assertEquals(408, catalog.ofFamily(MachineFamily.STORAGE_ITEM).size());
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
    void loadDefaultIsCached() {
        assertSame(MachineCatalog.loadDefault(), MachineCatalog.loadDefault());
    }
}
