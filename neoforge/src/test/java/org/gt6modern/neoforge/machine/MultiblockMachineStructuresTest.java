// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MultiblockMachineStructures;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.multiblock.MultiblockStructureDefinition;
import org.gt6modern.core.multiblock.StarterMultiblockStructures;
import org.junit.jupiter.api.Test;

class MultiblockMachineStructuresTest {

    private static Optional<MultiblockStructureDefinition> map(int legacyId) {
        MachineCatalog catalog = MachineCatalog.loadDefault();
        return catalog.ofFamily(MachineFamily.MULTIBLOCK_PROCESSOR).stream()
                .filter(entry -> entry.legacyId() == legacyId)
                .findFirst()
                .flatMap(MultiblockMachineStructures::forEntry);
    }

    @Test
    void cokeOvenMachineMapsToTheCokeOvenStructure() {
        MultiblockStructureDefinition def = map(17000).orElseThrow();
        assertEquals(StarterMultiblockStructures.cokeOven(), def);
    }

    @Test
    void unrelatedMachinesHaveNoStructure() {
        assertTrue(map(17001).isEmpty(), "a different multiblock_processor row must not map yet");
        assertTrue(MultiblockMachineStructures.forEntry(null).isEmpty());
    }
}
