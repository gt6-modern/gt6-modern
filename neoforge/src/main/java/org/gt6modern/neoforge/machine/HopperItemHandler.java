// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

import org.gt6modern.core.machine.storage.HopperTransferPolicy;
import org.gt6modern.neoforge.attachment.AttachmentDirections;

/**
 * Package-private adapter that enforces an already-reviewed {@link HopperTransferPolicy}
 * over a supplied {@link Container}. No persistence, menu or world logic.
 */
final class HopperItemHandler implements IItemHandler {

    private final Container inventory;
    private final HopperTransferPolicy policy;
    private final Direction access;
    private final Supplier<Direction> facing;
    private final BooleanSupplier active;
    private final boolean internal;

    HopperItemHandler(Container inventory, HopperTransferPolicy policy, Direction access,
                      Supplier<Direction> facing, BooleanSupplier active, boolean internal) {
        this.inventory = Objects.requireNonNull(inventory, "inventory");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.access = access;
        this.facing = Objects.requireNonNull(facing, "facing");
        this.active = Objects.requireNonNull(active, "active");
        this.internal = internal;
    }

    @Override
    public int getSlots() {
        return this.internal ? this.inventory.getContainerSize() : this.policy.accessibleSlotCount();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (!this.active.getAsBoolean()) {
            return ItemStack.EMPTY;
        }
        int global = toGlobal(slot);
        if (global < 0 || global >= this.inventory.getContainerSize()) {
            return ItemStack.EMPTY;
        }
        return this.inventory.getItem(global).copy();
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (!this.active.getAsBoolean() || stack.isEmpty()) {
            return stack.copy();
        }
        int global = toGlobal(slot);
        if (global < 0 || global >= this.inventory.getContainerSize()) {
            return stack.copy();
        }
        if (!this.internal && !this.policy.canInsert(global, (this.access == null ? null : AttachmentDirections.attachmentSide(this.access)),
                this.facingSide())) {
            return stack.copy();
        }
        ItemStack existing = this.inventory.getItem(global); // live stack: never expose/mutate directly
        int limit = Math.min(this.internal ? 64 : this.policy.slotLimit(), Math.max(stack.getMaxStackSize(), 0));
        if (limit <= 0) {
            return stack.copy();
        }
        int room;
        if (existing.isEmpty()) {
            room = limit;
        } else if (ItemStack.isSameItemSameComponents(existing, stack)) {
            room = limit - existing.getCount();
        } else {
            return stack.copy();
        }
        if (room <= 0) {
            return stack.copy();
        }
        int move = Math.min(room, stack.getCount());
        if (move <= 0) {
            return stack.copy();
        }
        ItemStack result = stack.copyWithCount(stack.getCount() - move);
        if (!simulate) {
            if (existing.isEmpty()) {
                ItemStack toSet = stack.copyWithCount(move);
                this.inventory.setItem(global, toSet);
            } else {
                ItemStack toSet = existing.copyWithCount(existing.getCount() + move);
                this.inventory.setItem(global, toSet);
            }
        }
        return result;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (!this.active.getAsBoolean() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        int global = toGlobal(slot);
        if (global < 0 || global >= this.inventory.getContainerSize()) {
            return ItemStack.EMPTY;
        }
        if (!this.internal && !this.policy.canExtract(global, (this.access == null ? null : AttachmentDirections.attachmentSide(this.access)),
                this.facingSide(), false)) {
            return ItemStack.EMPTY;
        }
        ItemStack present = this.inventory.getItem(global); // live stack: copy before use
        if (present.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int taken = Math.min(amount, present.getCount());
        if (taken <= 0) {
            return ItemStack.EMPTY;
        }
        if (simulate) {
            return present.copyWithCount(taken);
        }
        return this.inventory.removeItem(global, taken);
    }

    @Override
    public int getSlotLimit(int slot) {
        int global = toGlobal(slot);
        if (global < 0 || global >= this.inventory.getContainerSize()) {
            return 0;
        }
        return this.internal ? 64 : this.policy.slotLimit();
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        if (!this.active.getAsBoolean() || stack.isEmpty()) {
            return false;
        }
        int global = toGlobal(slot);
        if (global < 0 || global >= this.inventory.getContainerSize()) {
            return false;
        }
        if (this.internal) {
            return true;
        }
        return this.policy.canInsert(global, (this.access == null ? null : AttachmentDirections.attachmentSide(this.access)), this.facingSide());
    }

    private int toGlobal(int slot) {
        if (this.internal) {
            if (slot < 0 || slot >= this.inventory.getContainerSize()) {
                return -1;
            }
            return slot;
        }
        return this.policy.globalSlot(slot);
    }

    private org.gt6modern.core.attachment.AttachmentSide facingSide() {
        return AttachmentDirections.attachmentSide(this.facing.get());
    }
}
