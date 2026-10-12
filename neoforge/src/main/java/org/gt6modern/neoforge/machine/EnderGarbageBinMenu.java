// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.neoforge.registration.Gt6Menus;

/** The source 3 × 3 layout, using vanilla menu state IDs and cursor ownership. */
public final class EnderGarbageBinMenu extends AbstractContainerMenu {
    private final Container inventory;

    /** Client mirror; the vanilla menu synchronizer supplies every authoritative slot. */
    public EnderGarbageBinMenu(int id, Inventory playerInventory) {
        this(id, playerInventory, new SimpleContainer(CatalogEnderGarbageBinRuntime.SLOT_COUNT));
    }

    public EnderGarbageBinMenu(int id, Inventory playerInventory, CatalogEnderGarbageBinRuntime inventory) {
        this(id, playerInventory, (Container) inventory);
    }

    private EnderGarbageBinMenu(int id, Inventory playerInventory, Container inventory) {
        super(Gt6Menus.ENDER_GARBAGE_BIN.get(), id);
        this.inventory = inventory;
        checkContainerSize(inventory, 9);
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                addSlot(new Slot(inventory, row * 3 + column, 62 + column * 18, 17 + row * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, row * 9 + column + 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, 8 + column * 18, 142));
        }
        inventory.startOpen(playerInventory.player);
    }

    @Override public boolean stillValid(Player player) { return inventory.stillValid(player); }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        if (stillValid(player)) super.clicked(slot, button, type, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < 9
            ? moveItemStackTo(stack, 9, slots.size(), true)
            : moveItemStackTo(stack, 0, 9, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public void removed(Player player) {
        // Vanilla returns/drops only the cursor. Pending machine slots stay in the host.
        super.removed(player);
        inventory.stopOpen(player);
    }
}
