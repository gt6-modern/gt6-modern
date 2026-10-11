// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.storage;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class HopperProfileTest {

    private static MachineCatalogEntry entry(String id) {
        return MachineCatalog.loadDefault()
                .get(NamespacedId.parse(id))
                .orElseThrow();
    }

    @Test
    void currentOrdinaryTemplateIsOneSlotNotQueued() {
        Optional<HopperProfile> profile =
                HopperProfile.forEntry(entry("gt6modern:machine/storage_item/8000190"));
        assertTrue(profile.isPresent());
        assertEquals(new HopperProfile(false, 1), profile.get());
    }

    @Test
    void currentQueueTemplateIsTwoSlotsQueued() {
        Optional<HopperProfile> profile =
                HopperProfile.forEntry(entry("gt6modern:machine/storage_item/8200191"));
        assertTrue(profile.isPresent());
        assertEquals(new HopperProfile(true, 2), profile.get());
    }

    @Test
    void nullEntryIsEmpty() {
        assertTrue(HopperProfile.forEntry(null).isEmpty());
    }

    @Test
    void nonHopperEntryIsEmpty() {
        assertTrue(HopperProfile.forEntry(entry("gt6modern:machine/storage_item/0177")).isEmpty());
    }

    @Test
    void invalidNormalSlotsThrows() {
        assertThrows(IllegalArgumentException.class, () -> new HopperProfile(false, 0));
    }

    @Test
    void invalidQueueSlotsThrows() {
        assertThrows(IllegalArgumentException.class, () -> new HopperProfile(true, 1));
    }

    @Test
    void slotsAboveThirtySixThrows() {
        assertThrows(IllegalArgumentException.class, () -> new HopperProfile(false, 37));
    }
}
