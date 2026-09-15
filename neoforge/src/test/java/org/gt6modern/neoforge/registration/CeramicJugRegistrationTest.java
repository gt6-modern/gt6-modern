// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.neoforge.machine.CeramicJugBlock;
import org.gt6modern.neoforge.machine.PortableFluidMachineBlockItem;
import org.junit.jupiter.api.Test;

class CeramicJugRegistrationTest {
    @Test void exact32740UsesDedicatedBlockEntityAndPortableItem() {
        var entry = MachineCatalog.loadDefault().entries().stream()
            .filter(candidate -> candidate.legacyId() == 32740)
            .findFirst().orElseThrow();
        assertEquals(MachineFamily.FLUID_TANK, entry.family());
        assertTrue(Gt6Blocks.isCeramicJug(entry));
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
            entry.id().namespace(), entry.id().path()
        );
        var block = Gt6Blocks.machineBlocks().get(id).get();
        assertInstanceOf(CeramicJugBlock.class, block);
        assertTrue(Gt6BlockEntities.CERAMIC_JUG.get().isValid(block.defaultBlockState()));
        assertFalse(Gt6BlockEntities.familyType(MachineFamily.FLUID_TANK)
            .isValid(block.defaultBlockState()));
        assertEquals(1, Gt6Blocks.ceramicJugBlocks().size());
        var item = Gt6Items.catalogMachineBlockItems().get(id).get();
        assertInstanceOf(PortableFluidMachineBlockItem.class, item);
        assertEquals(16, item.getDefaultMaxStackSize());
    }
}
