// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.neoforge.machine.MachineBlockItem;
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

    @Test
    void dedicatedPotBlocksStillUseCatalogBlockItemsWithoutMachineBlockCasting() {
        for (var entry : MachineCatalog.loadDefault().entries()) {
            if (!Gt6Blocks.isMeasuringPot(entry)) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path()
            );
            var item = Gt6Items.catalogMachineBlockItems().get(id).get();
            assertInstanceOf(MachineBlockItem.class, item);
            assertEquals(entry, ((MachineBlockItem) item).entry());
            assertSame(Gt6Blocks.machineBlocks().get(id).get(), ((MachineBlockItem) item).getBlock());
        }
    }
}
