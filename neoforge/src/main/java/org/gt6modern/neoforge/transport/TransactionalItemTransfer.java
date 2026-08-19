// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.Objects;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** Simulate/execute one-stack movement with exact source rollback on shortfall. */
public final class TransactionalItemTransfer {
    private TransactionalItemTransfer() {
    }

    public static int move(
        IItemHandler source,
        int sourceSlot,
        IItemHandler destination,
        int maxItems
    ) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(destination, "destination");
        if (maxItems <= 0) {
            return 0;
        }
        ItemStack available = source.extractItem(sourceSlot, maxItems, true);
        if (available.isEmpty()) {
            return 0;
        }
        for (int slot = 0; slot < destination.getSlots(); slot++) {
            ItemStack simulatedRemainder = destination.insertItem(slot, available, true);
            int planned = available.getCount() - simulatedRemainder.getCount();
            if (planned <= 0) {
                continue;
            }
            ItemStack extracted = source.extractItem(sourceSlot, planned, false);
            if (extracted.getCount() != planned) {
                rollback(source, sourceSlot, extracted);
                return 0;
            }
            ItemStack remainder;
            try {
                remainder = destination.insertItem(slot, extracted, false);
            } catch (RuntimeException exception) {
                rollback(source, sourceSlot, extracted);
                throw exception;
            }
            int delivered = extracted.getCount() - remainder.getCount();
            rollback(source, sourceSlot, remainder);
            return delivered;
        }
        return 0;
    }

    private static void rollback(IItemHandler source, int sourceSlot, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        ItemStack remainder = source.insertItem(sourceSlot, stack, false);
        if (!remainder.isEmpty()) {
            throw new IllegalStateException(
                "Item transfer rollback failed: " + remainder.getCount()
            );
        }
    }
}
