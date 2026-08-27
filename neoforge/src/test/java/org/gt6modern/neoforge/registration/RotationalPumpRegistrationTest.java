// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.registration;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.neoforge.machine.MachineBlock;
import org.gt6modern.neoforge.machine.MachineBlockItem;
import org.gt6modern.neoforge.machine.RotationalPumpBlock;
import org.junit.jupiter.api.Test;

class RotationalPumpRegistrationTest {
    private static final Set<Integer> PUMP_IDS = Set.of(16001, 16002, 16003, 16004);

    @Test
    void exactlyFourFluidPumpRowsUseTheDedicatedBlockEntity() {
        var rows = MachineCatalog.loadDefault().entries().stream()
            .filter(entry -> PUMP_IDS.contains(entry.legacyId()))
            .toList();
        assertEquals(PUMP_IDS, rows.stream().map(entry -> entry.legacyId()).collect(Collectors.toSet()));
        assertTrue(rows.stream().allMatch(entry -> entry.family() == MachineFamily.FLUID_PUMP));
        assertNull(Gt6BlockEntities.familyType(MachineFamily.FLUID_PUMP),
            "all fluid-pump rows are owned by the dedicated controller");

        for (var entry : MachineCatalog.loadDefault().entries()) {
            if (entry.family() != MachineFamily.FLUID_PUMP) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path());
            var block = Gt6Blocks.machineBlocks().get(id).get();
            if (PUMP_IDS.contains(entry.legacyId())) {
                assertInstanceOf(RotationalPumpBlock.class, block);
                assertTrue(Gt6BlockEntities.ROTATIONAL_PUMP.get().isValid(block.defaultBlockState()));
            } else {
                fail("unexpected non-dedicated fluid-pump row " + entry.id());
            }
        }
    }

    @Test
    void dedicatedPumpsRetainCatalogBlockItems() {
        for (var entry : MachineCatalog.loadDefault().entries()) {
            if (!Gt6Blocks.isRotationalPump(entry)) continue;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path());
            var item = Gt6Items.catalogMachineBlockItems().get(id).get();
            assertInstanceOf(MachineBlockItem.class, item);
            assertEquals(entry, ((MachineBlockItem) item).entry());
            assertSame(Gt6Blocks.machineBlocks().get(id).get(), ((MachineBlockItem) item).getBlock());
        }
    }
}
