// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.neoforge.machine.HandCrankBlock;
import org.gt6modern.neoforge.machine.MachineBlockItem;
import org.junit.jupiter.api.Test;

class HandCrankRegistrationTest {
    @Test
    void exactCatalogRow32111UsesTheDedicatedHandCrankBlockEntity() {
        var entry = MachineCatalog.loadDefault().entries().stream()
            .filter(row -> row.legacyId() == 32111).findFirst().orElseThrow();
        assertEquals(MachineFamily.PLACEABLE, entry.family());
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path());
        var block = Gt6Blocks.machineBlocks().get(id).get();
        assertInstanceOf(HandCrankBlock.class, block);
        assertTrue(Gt6Blocks.isHandCrank(entry));
        assertTrue(Gt6BlockEntities.HAND_CRANK.get().isValid(block.defaultBlockState()));
        assertFalse(Gt6BlockEntities.familyType(MachineFamily.PLACEABLE).isValid(block.defaultBlockState()));
    }

    @Test
    void dedicatedCrankRetainsItsCatalogBlockItem() {
        var entry = MachineCatalog.loadDefault().entries().stream()
            .filter(row -> row.legacyId() == 32111).findFirst().orElseThrow();
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path());
        var item = Gt6Items.catalogMachineBlockItems().get(id).get();
        assertInstanceOf(MachineBlockItem.class, item);
        assertEquals(entry, ((MachineBlockItem) item).entry());
        assertSame(Gt6Blocks.machineBlocks().get(id).get(), ((MachineBlockItem) item).getBlock());
    }
}
