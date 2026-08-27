// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.neoforge.machine.FluidTapBlock;
import org.gt6modern.neoforge.machine.MachineBlockItem;
import org.junit.jupiter.api.Test;

class FluidTapRegistrationTest {
    private static final Set<Integer> TAP_IDS = Set.of(32080, 32728, 32729, 32730, 32731, 32732);

    @Test
    void exactlySixPlaceableRowsUseTheDedicatedTapBlockWithoutGenericBlockEntity() {
        var rows = MachineCatalog.loadDefault().entries().stream()
            .filter(entry -> TAP_IDS.contains(entry.legacyId()))
            .toList();
        assertEquals(TAP_IDS, rows.stream().map(entry -> entry.legacyId()).collect(Collectors.toSet()));
        assertEquals(6, rows.size());
        assertEquals(Set.of(MachineFamily.PLACEABLE),
            rows.stream().map(entry -> entry.family()).collect(Collectors.toSet()));

        var genericPlaceableType = Gt6BlockEntities.familyType(MachineFamily.PLACEABLE);
        for (var entry : rows) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path()
            );
            var block = assertInstanceOf(FluidTapBlock.class, Gt6Blocks.machineBlocks().get(id).get());
            assertEquals(entry.id(), block.machineId());
            assertEquals(entry.legacyId(), block.definition().legacyId());
            assertFalse(genericPlaceableType.isValid(block.defaultBlockState()));
        }
    }

    @Test
    void tapsRetainTheirCatalogBlockItems() {
        for (var entry : MachineCatalog.loadDefault().entries()) {
            if (!Gt6Blocks.isFluidTap(entry)) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path()
            );
            var item = assertInstanceOf(MachineBlockItem.class,
                Gt6Items.catalogMachineBlockItems().get(id).get());
            assertEquals(entry, item.entry());
            assertSame(Gt6Blocks.machineBlocks().get(id).get(), item.getBlock());
        }
    }
}
