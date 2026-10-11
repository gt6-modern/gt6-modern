// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Server-side menu for the catalog hopper.
 *
 * <p>The hopper exposes a live number of "real" slots (1..36) backed by the
 * {@link CatalogHopperRuntime}. Because the backing size can vary, the top
 * section is padded up to a multiple of 9 so the fixed vanilla generic chest
 * menu types (9x1..9x4) can be used without a custom client registration.
 * Padding slots are permanently inactive and reject all interaction so no
 * item can ever be inserted into or extracted from them.
 */
public final class CatalogHopperMenu extends AbstractContainerMenu {

    /** Number of real (runtime-backed) top slots. */
    private final int realSlots;
    /** Total top slots including padding; always a multiple of 9. */
    private final int topSlots;
    /** Final so slot indices stay stable for the menu's lifetime. */
    private final CatalogHopperRuntime runtime;

    public CatalogHopperMenu(int menuId, Inventory playerInventory, CatalogHopperRuntime runtime) {
        super(menuType(runtime.getContainerSize()), menuId);
        this.runtime = runtime;

        this.realSlots = runtime.getContainerSize();
        this.topSlots = ((this.realSlots + 8) / 9) * 9;

        // Real slots: map hopper index -> runtime, live max stack size.
        for (int i = 0; i < this.realSlots; i++) {
            final int index = i;
            this.addSlot(new Slot(runtime, index, 8 + (index % 9) * 18, 18 + (index / 9) * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return !stack.isEmpty() && runtime.canPlaceItem(index, stack);
                }

                @Override
                public int getMaxStackSize() {
                    // Live mode limit; never mutate stored oversized stacks.
                    return runtime.getMaxStackSize();
                }

                @Override
                public int getMaxStackSize(ItemStack stack) {
                    return Math.min(super.getMaxStackSize(stack), runtime.getMaxStackSize());
                }
            });
        }

        // Padding slots: inert, never usable, never expose fake items.
        Container padding = new SimpleContainer(this.topSlots);
        for (int i = this.realSlots; i < this.topSlots; i++) {
            final int index = i;
            this.addSlot(new Slot(padding, index, 8 + (index % 9) * 18, 18 + (index / 9) * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }

                @Override
                public boolean mayPickup(Player player) {
                    return false;
                }

                @Override
                public boolean isActive() {
                    return false;
                }

                @Override
                public int getMaxStackSize() {
                    return 0;
                }
            });
        }

        // Player inventory (3 rows) + hotbar, vanilla coordinates.
        int rows = this.topSlots / 9;
        int playerMainY = 103 + (rows - 4) * 18;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, playerMainY + row * 18));
            }
        }
        int hotbarY = 161 + (rows - 4) * 18;
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, hotbarY));
        }

        runtime.startOpen(playerInventory.player);
    }

    /**
     * Resolves the generic chest menu type for the requested live size.
     *
     * @throws IllegalArgumentException if the size is outside 1..36
     */
    public static MenuType<?> menuType(int size) {
        if (size < 1 || size > 36) {
            throw new IllegalArgumentException("CatalogHopper size out of range: " + size);
        }
        return switch ((size + 8) / 9) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4;
            default -> throw new IllegalArgumentException("CatalogHopper size out of range: " + size);
        };
    }

    @Override
    public boolean stillValid(Player player) {
        return this.runtime.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player)) {
            return ItemStack.EMPTY;
        }
        if (index < 0 || index >= this.slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = this.slots.get(index);
        if (!slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack original = slot.getItem().copy();
        boolean moved;
        if (index < this.topSlots) {
            // Top -> player inventory, fill from the end.
            moved = this.moveItemStackTo(slot.getItem(), this.topSlots, this.slots.size(), true);
        } else {
            // Player -> top (real slots only; padding rejects via mayPlace).
            moved = this.moveItemStackTo(slot.getItem(), 0, this.topSlots, false);
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }

        if (slot.getItem().isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, slot.getItem());
        return original;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.runtime.stopOpen(player);
    }
}
