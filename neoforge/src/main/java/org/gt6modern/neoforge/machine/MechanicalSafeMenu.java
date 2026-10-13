// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Source ContainerCommon's 15-slot grid. Every server click rechecks the host and owner. */
public final class MechanicalSafeMenu extends AbstractContainerMenu {
    private final Container contents;
    private final Player viewer;
    private boolean closed;

    /** Registration supplies this constructor with the one registered Mechanical Safe menu type. */
    public MechanicalSafeMenu(MenuType<?> type, int id, Inventory inventory) {
        this(type, id, inventory, new SimpleContainer(CatalogMechanicalSafeRuntime.SLOT_COUNT));
    }

    public MechanicalSafeMenu(MenuType<?> type, int id, Inventory inventory, Container contents) {
        super(type, id);
        checkContainerSize(contents, CatalogMechanicalSafeRuntime.SLOT_COUNT);
        this.contents = contents;
        this.viewer = inventory.player;
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 5; column++) {
                addSlot(new Slot(contents, row * 5 + column, 44 + column * 18, 17 + row * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, row * 9 + column + 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, 8 + column * 18, 142));
        contents.startOpen(viewer);
    }

    @Override public boolean stillValid(Player player) {
        return !closed && player != null && player == viewer && contents.stillValid(player);
    }

    private boolean canChange(Player player) {
        return stillValid(player) && player.containerMenu == this;
    }

    @Override public void clicked(int index, int button, ClickType type, Player player) {
        if (canChange(player)) super.clicked(index, button, type, player);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!canChange(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < CatalogMechanicalSafeRuntime.SLOT_COUNT
            ? moveItemStackTo(stack, CatalogMechanicalSafeRuntime.SLOT_COUNT, slots.size(), true)
            : moveItemStackTo(stack, 0, CatalogMechanicalSafeRuntime.SLOT_COUNT, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    @Override public void removed(Player player) {
        if (closed || player != viewer) return;
        closed = true;
        super.removed(player);
        contents.stopOpen(player);
    }
}
