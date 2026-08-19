// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.junit.jupiter.api.Test;

class TransactionalItemTransferTest {
    @Test
    void partialDestinationSpaceMovesOnlyAcceptedItemsAndConservesTotal() {
        ItemStackHandler source = handler(Items.COPPER_INGOT, 32);
        ItemStackHandler destination = handler(Items.COPPER_INGOT, 60);

        assertEquals(4, TransactionalItemTransfer.move(source, 0, destination, 64));
        assertEquals(28, source.getStackInSlot(0).getCount());
        assertEquals(64, destination.getStackInSlot(0).getCount());
    }

    @Test
    void incompatibleDestinationLeavesSourceUntouched() {
        ItemStackHandler source = handler(Items.COPPER_INGOT, 32);
        ItemStackHandler destination = handler(Items.IRON_INGOT, 1);

        assertEquals(0, TransactionalItemTransfer.move(source, 0, destination, 64));
        assertEquals(32, source.getStackInSlot(0).getCount());
        assertEquals(1, destination.getStackInSlot(0).getCount());
        assertTrue(source.getStackInSlot(0).is(Items.COPPER_INGOT));
    }

    private static ItemStackHandler handler(net.minecraft.world.item.Item item, int count) {
        ItemStackHandler handler = new ItemStackHandler(1);
        handler.setStackInSlot(0, new ItemStack(item, count));
        return handler;
    }
}
