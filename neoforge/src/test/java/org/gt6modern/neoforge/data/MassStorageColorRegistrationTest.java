// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.client.Gt6Client;
import org.gt6modern.neoforge.machine.MachineBlock;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class MassStorageColorRegistrationTest {
    @Test void actualClientColorRegistrationsBootstrapMassStorageMaterials() throws Exception {
        var blocks = construct(BlockColors.class);
        var items = construct(ItemColors.class);
        invokeCallbacks(new RegisterColorHandlersEvent.Block(blocks));
        invokeCallbacks(new RegisterColorHandlersEvent.Item(items, blocks));

        var standard = Gt6Blocks.machineBlocks().get(net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/storage_item/6000186"));
        assertNotNull(standard, "Standard mass storage 6000186 must be registered");
        var standardBlock = standard.get();
        assertTrue(standardBlock instanceof MachineBlock, "6000186 must be a MachineBlock");
        String standardMaterial = ((MachineBlock) standardBlock).entry().materialId();
        assertTrue(standardMaterial.isEmpty(), "6000186 materialId must be empty");
        var standardStack = new ItemStack(standardBlock);
        assertEquals(-1, blocks.getColor(standardBlock.defaultBlockState(), null, BlockPos.ZERO, 0), "6000186 block tint0 must be neutral -1");
        assertEquals(-1, items.getColor(standardStack, 0), "6000186 item tint0 must be neutral -1");
        assertEquals(-1, blocks.getColor(standardBlock.defaultBlockState(), null, BlockPos.ZERO, 1), "6000186 block overlay1 must be -1");
        assertEquals(-1, items.getColor(standardStack, 1), "6000186 item overlay1 must be -1");

        int count = 0;
        for (var entry : Gt6Blocks.machineBlocks().entrySet()) {
            var block = entry.getValue().get();
            if (!(block instanceof MachineBlock machineBlock)) {
                continue;
            }
            var machineEntry = machineBlock.entry();
            if (!org.gt6modern.neoforge.machine.CatalogMassStorageRuntime.handles(machineEntry)) {
                continue;
            }
            count++;
            String material = machineEntry.materialId();
            int expected = material.isEmpty() ? -1
                : CompleteMaterialAppearance.display(MaterialId.parse(material)).argb();
            var stack = new ItemStack(block);
            assertAll("entry " + entry.getKey(),
                () -> assertEquals(expected, blocks.getColor(block.defaultBlockState(), null, BlockPos.ZERO, 0),
                    "block tint0 for " + entry.getKey()),
                () -> assertEquals(expected, items.getColor(stack, 0),
                    "item tint0 for " + entry.getKey()),
                () -> assertEquals(-1, blocks.getColor(block.defaultBlockState(), null, BlockPos.ZERO, 1),
                    "block overlay1 for " + entry.getKey()),
                () -> assertEquals(-1, items.getColor(stack, 1),
                    "item overlay1 for " + entry.getKey()),
                () -> assertEquals(-1, blocks.getColor(block.defaultBlockState(), null, BlockPos.ZERO, 2),
                    "block overlay2 for " + entry.getKey()),
                () -> assertEquals(-1, items.getColor(stack, 2),
                    "item overlay2 for " + entry.getKey()));
        }
        assertEquals(19, count, "Expected 19 registered mass storage color entries");
    }

    private static <T> T construct(Class<T> type) throws Exception {
        var constructor = type.getDeclaredConstructor();
        constructor.setAccessible(true);
        return constructor.newInstance();
    }

    private static void invokeCallbacks(Object event) throws Exception {
        for (var method : Gt6Client.class.getDeclaredMethods()) {
            if (method.getParameterCount() == 1 && method.getParameterTypes()[0] == event.getClass()) {
                method.setAccessible(true);
                method.invoke(null, event);
            }
        }
    }
}
