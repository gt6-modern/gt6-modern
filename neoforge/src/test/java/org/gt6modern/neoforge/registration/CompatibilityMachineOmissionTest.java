// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.junit.jupiter.api.Test;

/**
 * D188 (#495 option 1): the two external-mod compatibility families keep their
 * catalogue identity and historical art, but the modern side must expose no block,
 * no BlockItem and no family BlockEntity for them. Native Tap/Nozzle, sensor and
 * basic-machine content is untouched.
 */
class CompatibilityMachineOmissionTest {
    private static final List<Integer> BUILDCRAFT_IDS = List.of(10071, 10072, 10073, 10074, 10075);
    private static final List<Integer> FLUX_IDS = List.of(
        11001, 11002, 11003, 11004, 11005,
        11011, 11012, 11013, 11014, 11015,
        11021, 11022, 11023, 11024, 11025,
        11031, 11032, 11033, 11034, 11035,
        11101, 11102, 11103, 11104, 11105,
        11111, 11112, 11113, 11114, 11115,
        11161, 11162, 11163, 11164, 11165
    );

    @Test
    void fortyCompatibilityRowsRemainInTheCatalogButAreNotPublished() {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        assertEquals(35, catalog.ofFamily(MachineFamily.FLUX_COMPAT).size());
        assertEquals(5, catalog.ofFamily(MachineFamily.BUILDCRAFT_COMPAT).size());

        for (int legacyId : concat(BUILDCRAFT_IDS, FLUX_IDS)) {
            List<MachineCatalogEntry> entries = catalog.getByLegacyId(legacyId);
            assertEquals(1, entries.size(), "catalog row for " + legacyId);
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entries.getFirst().id().namespace(), entries.getFirst().id().path());
            assertFalse(Gt6Blocks.machineBlocks().containsKey(id),
                "D188 block must not be registered: " + id);
            assertFalse(Gt6Items.catalogMachineBlockItems().containsKey(id),
                "D188 BlockItem must not be registered: " + id);
        }
        assertEquals(2_082 - 40 - 63, Gt6Blocks.machineBlocks().size());
        assertEquals(2_082 - 40 - 63, Gt6Items.catalogMachineBlockItems().size());
        assertEquals(Gt6Blocks.machineBlocks().keySet(),
            Gt6Items.catalogMachineBlockItems().keySet());
    }

    @Test
    void compatibilityFamiliesPublishNoFamilyIdsAndNoFamilyBlockEntity() {
        var byFamily = Gt6Blocks.machineBlockIdsByFamily();
        assertFalse(byFamily.containsKey(MachineFamily.FLUX_COMPAT));
        assertFalse(byFamily.containsKey(MachineFamily.BUILDCRAFT_COMPAT));
        assertNull(Gt6BlockEntities.familyType(MachineFamily.FLUX_COMPAT));
        assertNull(Gt6BlockEntities.familyType(MachineFamily.BUILDCRAFT_COMPAT));

        // Every published family has a concrete family BlockEntity type and every
        // published id resolves to a registered block. (Some families such as
        // fluid_tank and placeable publish through dedicated block classes, so
        // the family map is not expected to contain all 24 eligible families.)
        assertTrue(byFamily.size() > 0);
        byFamily.forEach((family, ids) -> {
            assertTrue(family.isModernRegistrationEligible(), "published family " + family);
            assertNotNull(Gt6BlockEntities.familyType(family), "family type for " + family);
            for (ResourceLocation id : ids) {
                assertTrue(Gt6Blocks.machineBlocks().containsKey(id),
                    "published family id must have a block: " + id);
                assertTrue(Gt6Blocks.machineBlocks().get(id).get().defaultBlockState().getBlock()
                    == Gt6Blocks.machineBlocks().get(id).get());
            }
        });
    }

    @Test
    void retainedNativeRowsAreStillPublished() {
        // Tap/Nozzle are native placeable machines, explicitly outside D188.
        for (String path : Set.of(
            "machine/placeable/32080",
            "machine/placeable/32746"
        )) {
            ResourceLocation id = ResourceLocation.parse("gt6modern:" + path);
            assertTrue(Gt6Blocks.machineBlocks().containsKey(id), "retained block " + id);
            assertTrue(Gt6Items.catalogMachineBlockItems().containsKey(id), "retained item " + id);
        }
    }

    private static List<Integer> concat(List<Integer> first, List<Integer> second) {
        List<Integer> all = new java.util.ArrayList<>(first);
        all.addAll(second);
        return List.copyOf(all);
    }
}
