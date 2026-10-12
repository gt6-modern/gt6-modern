// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.junit.jupiter.api.Test;

class FilterProfileTest {
    @Test
    void exactlyTheFourCatalogFiltersResolveWithTheirSourceMediaFlags() {
        var catalog = MachineCatalog.loadDefault();
        assertEquals(List.of(30256, 30257, 30258, 30259), catalog.entries().stream()
            .filter(entry -> FilterProfile.of(entry) != null).map(MachineCatalogEntry::legacyId).sorted().toList());
        assertEquals(4, FilterProfile.values().length);
        for (FilterProfile profile : FilterProfile.values()) {
            var matches = catalog.getByLegacyId(profile.legacyId()).stream()
                .filter(entry -> entry.family() == MachineFamily.STORAGE_ITEM).toList();
            assertEquals(1, matches.size());
            assertSame(profile, FilterProfile.of(matches.getFirst()));
        }
        assertTrue(FilterProfile.ITEMS.inventory());
        assertFalse(FilterProfile.ITEMS.fluid());
        assertFalse(FilterProfile.ITEMS.prefix());
        assertFalse(FilterProfile.FLUIDS.inventory());
        assertTrue(FilterProfile.FLUIDS.fluid());
        assertFalse(FilterProfile.FLUIDS.prefix());
        assertTrue(FilterProfile.BOTH.inventory());
        assertTrue(FilterProfile.BOTH.fluid());
        assertFalse(FilterProfile.BOTH.prefix());
        assertTrue(FilterProfile.PREFIX.inventory());
        assertTrue(FilterProfile.PREFIX.fluid());
        assertTrue(FilterProfile.PREFIX.prefix());
    }

    @Test
    void matchingIdCannotBypassTheExactClassAndFamilyChecks() {
        for (FilterProfile profile : FilterProfile.values()) {
            MachineCatalogEntry original = MachineCatalog.loadDefault().getByLegacyId(profile.legacyId()).getFirst();
            String expectedClass = profile.prefix() ? "MultiTileEntityFilterPrefix" : "MultiTileEntityFilter";
            assertEquals(expectedClass, original.legacyClass());
            for (MachineFamily family : MachineFamily.values()) {
                if (family != MachineFamily.STORAGE_ITEM) {
                    assertNull(FilterProfile.of(copyIdentity(original, family, expectedClass, profile.legacyId())));
                }
            }
            for (String wrongClass : List.of("MultiTileEntityExtender", expectedClass.toLowerCase(),
                    "gregtech.tileentity.extenders." + expectedClass,
                    profile.prefix() ? "MultiTileEntityFilter" : "MultiTileEntityFilterPrefix")) {
                assertNull(FilterProfile.of(copyIdentity(original, original.family(), wrongClass, profile.legacyId())));
            }
            for (int wrongId : new int[] {30000, 30001, 30002, 30255, 30260, 30500, 30755}) {
                assertNull(FilterProfile.of(copyIdentity(original, original.family(), expectedClass, wrongId)));
            }
        }
        assertNull(FilterProfile.of(null));
    }

    private static MachineCatalogEntry copyIdentity(MachineCatalogEntry entry, MachineFamily family,
            String legacyClass, int legacyId) {
        return new MachineCatalogEntry(entry.id(), family, legacyClass, legacyId, entry.creativeTabId(),
            entry.localisedName(), entry.categoryName(), entry.materialExpression(), entry.materialId(),
            entry.texture(), entry.recipeMap(), entry.recipeMapId(), entry.energyAccepted(), entry.energyEmitted(),
            entry.energyAcceptedSides(), entry.input(), entry.output(), entry.capacity(), entry.efficiency(),
            entry.invSideIn(), entry.invSideOut(), entry.invSideAutoIn(), entry.invSideAutoOut(),
            entry.tankSideIn(), entry.tankSideOut(), entry.tankSideAutoIn(), entry.tankSideAutoOut(),
            entry.tankCapacity(), entry.parallel(), entry.parallelDuration(), entry.hidden(), entry.hardness(),
            entry.resistance(), entry.fuelmap(), entry.designs(), entry.flammability(), entry.outputSu(),
            entry.resolution(), entry.sourcePath(), entry.sourceLine());
    }
}
