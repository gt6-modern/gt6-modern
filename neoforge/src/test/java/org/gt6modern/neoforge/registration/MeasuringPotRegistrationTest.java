// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineFamily;
import org.junit.jupiter.api.Test;

class MeasuringPotRegistrationTest {
    @Test
    void exactlyFourFluidTankCatalogEntriesAreDedicatedPots() {
        var pots = MachineCatalog.loadDefault().entries().stream()
            .filter(Gt6Blocks::isMeasuringPot).toList();
        assertEquals(Set.of(32738, 32743, 32744, 32077), pots.stream().map(p -> p.legacyId()).collect(java.util.stream.Collectors.toSet()));
        assertTrue(pots.stream().allMatch(p -> p.family() == MachineFamily.FLUID_TANK));
        assertEquals(84, Gt6Blocks.machineBlockIdsByFamily().get(MachineFamily.FLUID_TANK).size());
        assertEquals(MachineCatalog.loadDefault().size(), Gt6Blocks.machineBlocks().size());
    }
}
