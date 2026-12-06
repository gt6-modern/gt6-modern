// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Direct coverage for {@link MachineLegacyIdGroup} (zero test references): the legacy-id group
 * tables that single out specialized machine families (ISSUE-180) and the family+id match used
 * by the platform binding. */
class MachineLegacyIdGroupTest {
    @Test
    void everyGroupHasFamilyAndImmutableIdSet() {
        for (MachineLegacyIdGroup group : MachineLegacyIdGroup.values()) {
            assertNotNull(group.family(), group.name());
            assertFalse(group.legacyIds().isEmpty(), group.name());
            assertThrows(UnsupportedOperationException.class,
                    () -> group.legacyIds().add(0), group.name());
        }
    }

    @Test
    void knownIdsAndFamiliesAreStable() {
        assertEquals(MachineFamily.FLUID_TANK, MachineLegacyIdGroup.BRONZE_DRUM.family());
        assertTrue(MachineLegacyIdGroup.BRONZE_DRUM.legacyIds().containsAll(java.util.Set.of(32102, 32064, 32716)));
        assertEquals(MachineFamily.FLUID_PUMP, MachineLegacyIdGroup.ROTATIONAL_PUMP.family());
        assertTrue(MachineLegacyIdGroup.ROTATIONAL_PUMP.legacyIds().containsAll(java.util.Set.of(16001, 16002, 16003, 16004)));
        assertEquals(MachineFamily.PLACEABLE, MachineLegacyIdGroup.HAND_CRANK.family());
        assertEquals(java.util.Set.of(32111), MachineLegacyIdGroup.HAND_CRANK.legacyIds());
    }

    @Test
    void matchesRejectsAnEntryOutsideTheGroup() {
        var entries = MachineCatalog.loadDefault().entries();
        var bronzeDrum = entries.stream()
                .filter(entry -> entry.legacyId() == 32102)
                .findFirst()
                .orElseThrow(() -> new AssertionError("catalog has no 32102"));
        assertTrue(MachineLegacyIdGroup.BRONZE_DRUM.matches(bronzeDrum));
        assertFalse(MachineLegacyIdGroup.MEASURING_POT.matches(bronzeDrum), "id not in the group");
        var handCrank = entries.stream()
                .filter(entry -> entry.legacyId() == 32111)
                .findFirst()
                .orElseThrow(() -> new AssertionError("catalog has no 32111"));
        assertTrue(MachineLegacyIdGroup.HAND_CRANK.matches(handCrank));
        // Isolate the family half: the same bronze-drum row with only its family changed.
        MachineCatalogEntry differentFamily = withFamily(bronzeDrum, MachineFamily.PLACEABLE);
        assertEquals(bronzeDrum.legacyId(), differentFamily.legacyId());
        assertFalse(MachineLegacyIdGroup.BRONZE_DRUM.matches(differentFamily),
                "the same legacy id under a different family must not match");
        assertFalse(
                MachineLegacyIdGroup.BRONZE_DRUM.matches(handCrank),
                "an entry outside both the family and the id set must not match");
    }

    /** The same catalog row with only its family changed: isolates the family half of matches(). */
    private static MachineCatalogEntry withFamily(MachineCatalogEntry entry, MachineFamily family) {
        return new MachineCatalogEntry(entry.id(), family, entry.legacyClass(), entry.legacyId(),
                entry.creativeTabId(), entry.localisedName(), entry.categoryName(), entry.materialExpression(),
                entry.materialId(), entry.texture(), entry.recipeMap(), entry.recipeMapId(),
                entry.energyAccepted(), entry.energyEmitted(), entry.energyAcceptedSides(), entry.input(),
                entry.output(), entry.capacity(), entry.efficiency(), entry.invSideIn(), entry.invSideOut(),
                entry.invSideAutoIn(), entry.invSideAutoOut(), entry.tankSideIn(), entry.tankSideOut(),
                entry.tankSideAutoIn(), entry.tankSideAutoOut(), entry.tankCapacity(), entry.parallel(),
                entry.parallelDuration(), entry.hidden(), entry.hardness(), entry.resistance(), entry.fuelmap(),
                entry.designs(), entry.flammability(), entry.outputSu(), entry.resolution(), entry.sourcePath(),
                entry.sourceLine());
    }
}