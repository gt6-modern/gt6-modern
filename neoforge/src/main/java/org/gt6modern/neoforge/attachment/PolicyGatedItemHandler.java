// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentSide;

/**
 * P12-E02 S2: enforces a cover's resource-level item predicates on top of the machine's raw
 * inventory view.
 *
 * <p>The coarse {@code AttachmentAccessPolicy} gate (allowsInsert/allowsExtract) stays the
 * caller's precondition; this wrapper adds the per-{@link ItemStack} decision that filters
 * actually need. It is only installed while a cover is present, so a machine without covers
 * keeps returning the unwrapped view.</p>
 */
public final class PolicyGatedItemHandler implements IItemHandler {
    private final IItemHandler delegate;
    private final SideAttachmentComponent attachments;
    private final AttachmentSide side;

    public PolicyGatedItemHandler(
        IItemHandler delegate, SideAttachmentComponent attachments, AttachmentSide side
    ) {
        this.delegate = delegate;
        this.attachments = attachments;
        this.side = side;
    }

    @Override
    public int getSlots() {
        return delegate.getSlots();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return delegate.getStackInSlot(slot);
    }

    @Override
    public int getSlotLimit(int slot) {
        return delegate.getSlotLimit(slot);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return attachments.allowsItemInsert(side, stack) && delegate.isItemValid(slot, stack);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (!attachments.allowsItemInsert(side, stack)) return stack;
        return delegate.insertItem(slot, stack, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (!attachments.allowsItemExtract(side, delegate.getStackInSlot(slot))) {
            return ItemStack.EMPTY;
        }
        return delegate.extractItem(slot, amount, simulate);
    }
}
