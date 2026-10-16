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
        var bus = net.neoforged.bus.api.BusBuilder.builder().build();
        Gt6Client.bootstrap(bus);
        bus.post(new RegisterColorHandlersEvent.Block(blocks));
        bus.post(new RegisterColorHandlersEvent.Item(items, blocks));

        var standard = Gt6Blocks.machineBlocks().get(net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/storage_item/6000186"));
        assertNotNull(standard, "Standard mass storage 6000186 must be registered");
        var standardBlock = standard.get();
        assertTrue(standardBlock instanceof MachineBlock, "6000186 must be a MachineBlock");
        String standardMaterial = ((MachineBlock) standardBlock).entry().materialId();
        assertEquals("gt6modern:lead", standardMaterial, "the published representative now carries its source material");
        int leadColor = CompleteMaterialAppearance.display(MaterialId.parse(standardMaterial)).argb();
        var standardStack = new ItemStack(standardBlock);
        assertEquals(leadColor, blocks.getColor(standardBlock.defaultBlockState(), null, BlockPos.ZERO, 0), "6000186 block tint0 must be Lead");
        assertEquals(leadColor, items.getColor(standardStack, 0), "6000186 item tint0 must be Lead");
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
        assertEquals(78, count, "60 Standard plus the retained 18 other mass-storage products");
    }

    private static <T> T construct(Class<T> type) throws Exception {
        var constructor = type.getDeclaredConstructor();
        constructor.setAccessible(true);
        return constructor.newInstance();
    }

    @Test
    void actualClientColorEventsCoverAll120DrawerAndStandardItemsAndEveryWorldState() throws Exception {
        var blocks = construct(BlockColors.class);
        var items = construct(ItemColors.class);
        var bus = net.neoforged.bus.api.BusBuilder.builder().build();
        Gt6Client.bootstrap(bus);
        bus.post(new RegisterColorHandlersEvent.Block(blocks));
        bus.post(new RegisterColorHandlersEvent.Item(items, blocks));
        var variants = org.gt6modern.core.machine.MaterialDrawerMassVariant.all();
        assertEquals(120, variants.size());
        for (var variant : variants) {
            var id = net.minecraft.resources.ResourceLocation.parse(variant.entry().id().toString());
            var block = Gt6Blocks.machineBlocks().get(id).get();
            int expected = CompleteMaterialAppearance.display(variant.materialId()).argb();
            for (var state : block.getStateDefinition().getPossibleStates()) {
                assertEquals(expected, blocks.getColor(state, null, BlockPos.ZERO, 0), id.toString());
                for (int tint : new int[]{-1, 1, 2}) {
                    assertEquals(-1, blocks.getColor(state, null, BlockPos.ZERO, tint), id + " untinted layer " + tint);
                }
            }
            var stack = new ItemStack(block);
            assertEquals(expected, items.getColor(stack, 0), id.toString());
            for (int tint : new int[]{-1, 1, 2}) assertEquals(-1, items.getColor(stack, tint), id.toString());
        }
    }
    @Test
    void actualClientColorEventsCoverAll120HoppersAndEveryWorldState() throws Exception {
        var blocks = construct(BlockColors.class);
        var items = construct(ItemColors.class);
        var bus = net.neoforged.bus.api.BusBuilder.builder().build();
        Gt6Client.bootstrap(bus);
        bus.post(new RegisterColorHandlersEvent.Block(blocks));
        bus.post(new RegisterColorHandlersEvent.Item(items, blocks));
        var variants = org.gt6modern.core.machine.MaterialHopperVariant.all();
        assertEquals(120, variants.size());
        for (var variant : variants) {
            var id = net.minecraft.resources.ResourceLocation.parse(variant.entry().id().toString());
            var block = Gt6Blocks.machineBlocks().get(id).get();
            int expected = CompleteMaterialAppearance.display(variant.materialId()).argb();
            for (var state : block.getStateDefinition().getPossibleStates()) {
                assertEquals(expected, blocks.getColor(state, null, BlockPos.ZERO, 0), id.toString());
                for (int tint : new int[]{-1, 1, 2}) {
                    assertEquals(-1, blocks.getColor(state, null, BlockPos.ZERO, tint), id + " untinted layer " + tint);
                }
            }
            var stack = new ItemStack(block);
            assertEquals(expected, items.getColor(stack, 0), id.toString());
            for (int tint : new int[]{-1, 1, 2}) assertEquals(-1, items.getColor(stack, tint), id.toString());
        }
    }
}