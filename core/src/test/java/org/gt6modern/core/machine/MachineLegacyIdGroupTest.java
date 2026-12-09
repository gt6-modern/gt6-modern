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
    // Literal expectation per group: every family and every legacy id is spelled out, so an id
    // removed, added or changed on the production table fails here instead of passing a
    // non-emptiness check.
    private static final java.util.Map<MachineLegacyIdGroup, String> EXPECTED = java.util.Map.ofEntries(
            java.util.Map.entry(MachineLegacyIdGroup.MEASURING_POT, "FLUID_TANK 32077,32738,32743,32744"),
            java.util.Map.entry(MachineLegacyIdGroup.BAROMETER_GAS_CYLINDER, "FLUID_TANK 32055,32056,32057,32078"),
            java.util.Map.entry(MachineLegacyIdGroup.PORCELAIN_CUP, "FLUID_TANK 32739"),
            java.util.Map.entry(MachineLegacyIdGroup.CERAMIC_JUG, "FLUID_TANK 32740"),
            java.util.Map.entry(MachineLegacyIdGroup.THERMOS, "FLUID_TANK 32737"),
            java.util.Map.entry(MachineLegacyIdGroup.BRONZE_DRUM, "FLUID_TANK 32064,32102,32716"),
            java.util.Map.entry(MachineLegacyIdGroup.ROTATIONAL_PUMP, "FLUID_PUMP 16001,16002,16003,16004"),
            java.util.Map.entry(MachineLegacyIdGroup.HAND_CRANK, "PLACEABLE 32111"),
            java.util.Map.entry(MachineLegacyIdGroup.FLUID_TAP, "PLACEABLE 32080,32728,32729,32730,32731,32732"),
            java.util.Map.entry(MachineLegacyIdGroup.FLUID_NOZZLE, "PLACEABLE 32079,32746,32747,32748,32749,32750"),
            java.util.Map.entry(MachineLegacyIdGroup.FLUID_FUNNEL, "PLACEABLE 32081,32723,32724,32725,32726,32727"),
            java.util.Map.entry(MachineLegacyIdGroup.FLUID_CAP_NOZZLE, "PLACEABLE 32058,32059,32060,32061,32062,32082"));

    @Test
    void everyGroupMatchesItsLiteralFamilyAndIdSet() {
        assertEquals(MachineLegacyIdGroup.values().length, EXPECTED.size(),
                "the literal table covers every group exactly once");
        for (MachineLegacyIdGroup group : MachineLegacyIdGroup.values()) {
            String expected = EXPECTED.get(group);
            assertNotNull(expected, "missing literal expectation for " + group.name());
            String[] parts = expected.split(" ", 2);
            String ids = parts[1];
            assertEquals(MachineFamily.valueOf(parts[0]), group.family(),
                    group.name() + " family");
            var expectedIds = new java.util.TreeSet<Integer>();
            for (String id : ids.split(",")) expectedIds.add(Integer.valueOf(id));
            assertEquals(expectedIds, new java.util.TreeSet<>(group.legacyIds()),
                    group.name() + " legacy id set");
        }
    }

    @Test
    void everyGroupHasAnImmutableIdSet() {
        for (MachineLegacyIdGroup group : MachineLegacyIdGroup.values()) {
            assertThrows(UnsupportedOperationException.class,
                    () -> group.legacyIds().add(0), group.name() + " ids are immutable");
        }
    }
    @Test
    void knownIdsAndFamiliesAreStable() {
        assertEquals(MachineFamily.FLUID_TANK, MachineLegacyIdGroup.BRONZE_DRUM.family(), "bronze drum family");
        assertTrue(MachineLegacyIdGroup.BRONZE_DRUM.legacyIds().containsAll(java.util.Set.of(32102, 32064, 32716)));
        assertEquals(MachineFamily.FLUID_PUMP, MachineLegacyIdGroup.ROTATIONAL_PUMP.family(), "rotational pump family");
        assertTrue(MachineLegacyIdGroup.ROTATIONAL_PUMP.legacyIds().containsAll(java.util.Set.of(16001, 16002, 16003, 16004)));
        assertEquals(MachineFamily.PLACEABLE, MachineLegacyIdGroup.HAND_CRANK.family(), "hand crank family");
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
