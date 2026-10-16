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
    void allMaterialSlotsFollowTheIndependentSourceOffsetTable() {
        int[] slots = {1, 4, 6, 6, 18, 4, 5, 9, 4, 3, 5, 9, 12, 14, 27, 36, 2, 27, 6, 7, 8, 4, 3, 5, 8, 7, 36, 9, 36, 36, 18, 27, 36, 36, 36, 27, 36, 3, 4, 6, 9, 36, 18, 7, 9, 18, 6, 2, 27, 8, 36, 12, 12, 9, 6, 27, 5, 4, 5, 36};
        for (int offset = 0; offset < slots.length; offset++) for (boolean queue : new boolean[]{false, true}) {
            String tail = offset == 0 ? (queue ? "8200191" : "8000190") : Integer.toString((queue ? 8200 : 8000) + offset);
            assertEquals(new HopperProfile(queue, Math.max(queue ? 2 : 1, slots[offset])),
                HopperProfile.forEntry(entry("gt6modern:machine/storage_item/" + tail)).orElseThrow());
        }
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
