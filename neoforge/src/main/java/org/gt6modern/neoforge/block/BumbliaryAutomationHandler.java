// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.bee.BumbliaryInventory;

/**
 * Automation view of the Bumbliary inventory (pinned legacy {@code 3703e403}:
 * {@code MultiTileEntityBumbliary.getAccessibleSlotsFromSide2/canInsertItem2/canExtractItem2}
 * and the {@code MultiTileEntityBumbliaryAdvanced} counterparts). No side accepts inserts; the
 * basic machine exposes only the nine dead slots, the advanced machine also exposes its comb
 * slots (legacy {@code SLOTS_AUTO}), and everything exposed may be extracted.
 */
public final class BumbliaryAutomationHandler implements IItemHandler {

    private static final int[] BASIC_SLOTS = BumbliaryInventory.DEAD_SLOTS.clone();
    private static final int[] ADVANCED_SLOTS = advancedSlots();

    private final ItemStackHandler inventory;
    private final int[] slots;

    public BumbliaryAutomationHandler(ItemStackHandler inventory, boolean advanced) {
        this.inventory = inventory;
        this.slots = advanced ? ADVANCED_SLOTS : BASIC_SLOTS;
    }

    private static int[] advancedSlots() {
        int[] combs = BumbliaryInventory.COMB_SLOTS;
        int[] dead = BumbliaryInventory.DEAD_SLOTS;
        int[] all = java.util.Arrays.copyOf(combs, combs.length + dead.length);
        System.arraycopy(dead, 0, all, combs.length, dead.length);
        return all;
    }

    /** The handler slot behind automation index {@code slot}. */
    int inventorySlot(int slot) {
        if (slot < 0 || slot >= slots.length) {
            throw new IndexOutOfBoundsException("automation slot " + slot + " of " + slots.length);
        }
        return slots[slot];
    }

    @Override
    public int getSlots() {
        return slots.length;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return inventory.getStackInSlot(inventorySlot(slot));
    }

    @Override
    public int getSlotLimit(int slot) {
        return inventory.getSlotLimit(inventorySlot(slot));
    }

    /** Legacy {@code canInsertItem2} is false for every slot. */
    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        inventorySlot(slot);
        return false;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        inventorySlot(slot);
        return stack;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return inventory.extractItem(inventorySlot(slot), amount, simulate);
    }
}
