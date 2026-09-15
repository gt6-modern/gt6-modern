// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.neoforge.machine.PortableFluidMachineBlockItem;
import org.gt6modern.neoforge.machine.PorcelainCupBlock;
import org.junit.jupiter.api.Test;

class PorcelainCupRegistrationTest {
    @Test void exact32739UsesDedicatedBlockEntityAndPortableItem() {
        var entry = MachineCatalog.loadDefault().entries().stream()
            .filter(candidate -> candidate.legacyId() == 32739)
            .findFirst().orElseThrow();
        assertEquals(MachineFamily.FLUID_TANK, entry.family());
        assertTrue(Gt6Blocks.isPorcelainCup(entry));
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
            entry.id().namespace(), entry.id().path()
        );
        var block = Gt6Blocks.machineBlocks().get(id).get();
        assertInstanceOf(PorcelainCupBlock.class, block);
        assertTrue(Gt6BlockEntities.PORCELAIN_CUP.get().isValid(block.defaultBlockState()));
        assertFalse(Gt6BlockEntities.familyType(MachineFamily.FLUID_TANK)
            .isValid(block.defaultBlockState()));
        assertEquals(1, Gt6Blocks.porcelainCupBlocks().size());
        var item = Gt6Items.catalogMachineBlockItems().get(id).get();
        assertInstanceOf(PortableFluidMachineBlockItem.class, item);
        assertEquals(16, item.getDefaultMaxStackSize());
    }
}
