// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.gt6modern.core.bee.BumbleMeta;
import org.gt6modern.neoforge.item.bumble.BumbleBeeItem;
import org.gt6modern.neoforge.registration.Gt6Menus;

/**
 * Server-authoritative 36-slot Bumbliary menu (pinned legacy {@code 3703e403}): the
 * royal slot accepts only princesses and holds the queen un-extractable (scoop access
 * excepted), drone slots accept only drones, comb and dead slots are output-only.
 */
public final class BumbliaryMenu extends AbstractContainerMenu {
    static final int MACHINE_SLOT_COUNT = BumbliaryInventoryBridge.SLOT_COUNT;
    static final int DATA_COUNT = 0;

    private final boolean scoop;
    private final ContainerLevelAccess access;

    public BumbliaryMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory,
            new net.neoforged.neoforge.items.ItemStackHandler(MACHINE_SLOT_COUNT), false,
            ContainerLevelAccess.NULL);
    }

    BumbliaryMenu(int containerId, Inventory playerInventory,
        net.neoforged.neoforge.items.IItemHandler handler, boolean scoop) {
        this(containerId, playerInventory, handler, scoop, ContainerLevelAccess.NULL);
    }

    BumbliaryMenu(int containerId, Inventory playerInventory,
        net.neoforged.neoforge.items.IItemHandler handler, boolean scoop,
        ContainerLevelAccess access) {
        super(Gt6Menus.BUMBLIARY.get(), containerId);
        this.scoop = scoop;
        this.access = access;

        for (int slot = 0; slot < MACHINE_SLOT_COUNT; slot++) {
            final int machineSlot = slot;
            addSlot(new SlotItemHandler(handler, slot, guiX(slot), guiY(slot)) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return canPlace(machineSlot, stack);
                }

                @Override
                public boolean mayPickup(Player player) {
                    if (machineSlot == BumbliaryInventoryBridge.SLOT_ROYAL && !scoop) {
                        ItemStack current = getItem();
                        return !current.isEmpty()
                            && current.getItem() instanceof BumbleBeeItem bee
                            && bee.caste() != BumbleMeta.QUEEN;
                    }
                    return true;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9, 8 + column * 18,
                    84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, 8 + column * 18, 142));
        }
    }

    private boolean canPlace(int machineSlot, ItemStack stack) {
        // Legacy isItemValidForSlotGUI: only the royal and drone slots accept items.
        if (machineSlot == BumbliaryInventoryBridge.SLOT_ROYAL) {
            return stack.getItem() instanceof BumbleBeeItem bee && bee.caste() == BumbleMeta.PRINCESS;
        }
        if (machineSlot == BumbliaryInventoryBridge.SLOT_DRONE
            || BumbliaryInventoryBridge.inDroneSlots(machineSlot)) {
            return stack.getItem() instanceof BumbleBeeItem bee && bee.caste() == BumbleMeta.DRONE;
        }
        return false;
    }

    /** Legacy GUI coordinates: nine columns from x=8, four rows from y=8. */
    private static int guiX(int slot) {
        return 8 + (slot % 9) * 18;
    }

    private static int guiY(int slot) {
        return 8 + (slot / 9) * 18;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (slotIndex < MACHINE_SLOT_COUNT) {
            if (!moveItemStackTo(stack, MACHINE_SLOT_COUNT, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            // Princesses try the royal slot first, drones the drone slots (legacy shift
            // click routes by caste).
            if (stack.getItem() instanceof BumbleBeeItem bee) {
                if (bee.caste() == BumbleMeta.PRINCESS
                    && moveItemStackTo(stack, BumbliaryInventoryBridge.SLOT_ROYAL,
                        BumbliaryInventoryBridge.SLOT_ROYAL + 1, false)) {
                    // routed
                } else if (bee.caste() == BumbleMeta.DRONE) {
                    boolean moved = moveItemStackTo(stack,
                        BumbliaryInventoryBridge.SLOT_DRONE,
                        BumbliaryInventoryBridge.SLOT_DRONE + 1, false);
                    for (int target : BumbliaryInventoryBridge.DRONE_SLOTS) {
                        moved = moveItemStackTo(stack, target, target + 1, false) || moved;
                    }
                    if (!moved) return ItemStack.EMPTY;
                } else {
                    return ItemStack.EMPTY;
                }
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        // Legacy stillInUse: the menu closes when the player leaves an 8-block
        // radius or the Bumbliary block is replaced.
        var valid = access.evaluate((level, pos) ->
            level.getBlockState(pos).getBlock() instanceof BumbliaryBlock
                && player.distanceToSqr(
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0);
        return valid.isPresent() && valid.get();
    }

    public boolean scoop() {
        return scoop;
    }

    /** Static slot geometry shared with the BE (keeps the menu dependency-light). */
    static final class BumbliaryInventoryBridge {
        static final int SLOT_COUNT = org.gt6modern.core.bee.BumbliaryInventory.SLOT_COUNT;
        static final int SLOT_ROYAL = org.gt6modern.core.bee.BumbliaryInventory.SLOT_ROYAL;
        static final int SLOT_DRONE = org.gt6modern.core.bee.BumbliaryInventory.SLOT_DRONE;
        static final int[] DRONE_SLOTS = org.gt6modern.core.bee.BumbliaryInventory.DRONE_SLOTS;

        static boolean inDroneSlots(int slot) {
            for (int candidate : DRONE_SLOTS) {
                if (candidate == slot) return true;
            }
            return false;
        }

        private BumbliaryInventoryBridge() {
        }
    }
}
