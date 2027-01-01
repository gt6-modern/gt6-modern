// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.gt6modern.core.bee.BumbleMeta;
import org.gt6modern.neoforge.item.bumble.BumbleBeeItem;
import org.gt6modern.neoforge.registration.Gt6Menus;

/**
 * Server-authoritative 36-slot Bumbliary menu (pinned legacy {@code 3703e403}).
 *
 * <p>Slot permissions follow {@code MultiTileEntityBumbliary}: only the royal slot
 * (princesses) and the dedicated drone slot (drones) accept placement
 * ({@code isItemValidForSlotGUI}, L356-364); a living queen in the royal slot is never
 * click-extractable ({@code canTakeOutOfSlotGUI}, L367-369); the normal GUI cannot
 * click-take the royal, dedicated drone or general drone slots (Slot_Normal
 * {@code setCanTake(F)}, L399-421) while the scoop GUI can; creative players bypass the
 * flag ({@code Slot_Base.canTakeStack}); comb and dead slots are output-only.</p>
 */
public final class BumbliaryMenu extends AbstractContainerMenu {
    static final int MACHINE_SLOT_COUNT = BumbliaryInventoryBridge.SLOT_COUNT;
    static final int DATA_COUNT = 9;

    private final boolean scoop;
    private final ContainerLevelAccess access;
    private final ContainerData data;

    public BumbliaryMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory,
            new net.neoforged.neoforge.items.ItemStackHandler(MACHINE_SLOT_COUNT), false,
            new SimpleContainerData(DATA_COUNT), ContainerLevelAccess.NULL);
    }

    BumbliaryMenu(int containerId, Inventory playerInventory,
        net.neoforged.neoforge.items.IItemHandler handler, boolean scoop) {
        this(containerId, playerInventory, handler, scoop,
            new SimpleContainerData(DATA_COUNT), ContainerLevelAccess.NULL);
    }

    BumbliaryMenu(int containerId, Inventory playerInventory,
        net.neoforged.neoforge.items.IItemHandler handler, boolean scoop,
        ContainerLevelAccess access) {
        this(containerId, playerInventory, handler, scoop,
            new SimpleContainerData(DATA_COUNT), access);
    }

    BumbliaryMenu(int containerId, Inventory playerInventory,
        BumbliaryBlockEntity bumbliary, boolean scoop) {
        this(containerId, playerInventory, bumbliary.inventory(), scoop, bumbliary.menuData(),
            bumbliary.getLevel() == null
                ? ContainerLevelAccess.NULL
                : ContainerLevelAccess.create(bumbliary.getLevel(), bumbliary.getBlockPos()));
    }

    BumbliaryMenu(int containerId, Inventory playerInventory,
        net.neoforged.neoforge.items.IItemHandler handler, boolean scoop,
        ContainerData data, ContainerLevelAccess access) {
        super(Gt6Menus.BUMBLIARY.get(), containerId);
        this.scoop = scoop;
        this.access = access;
        this.data = data;
        checkContainerDataCount(data, DATA_COUNT);

        for (int slot = 0; slot < MACHINE_SLOT_COUNT; slot++) {
            final int machineSlot = slot;
            addSlot(new SlotItemHandler(handler, slot, guiX(slot), guiY(slot)) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return canPlace(machineSlot, stack);
                }

                @Override
                public boolean mayPickup(Player player) {
                    if (machineSlot == BumbliaryInventoryBridge.SLOT_ROYAL) {
                        ItemStack current = getItem();
                        if (!current.isEmpty()
                            && current.getItem() instanceof BumbleBeeItem bee
                            && bee.caste() == BumbleMeta.QUEEN) {
                            return false;
                        }
                    }
                    if (player != null && player.isCreative()) {
                        return true;
                    }
                    if (scoop) {
                        return true;
                    }
                    return machineSlot != BumbliaryInventoryBridge.SLOT_ROYAL
                        && machineSlot != BumbliaryInventoryBridge.SLOT_DRONE
                        && !BumbliaryInventoryBridge.inDroneSlots(machineSlot);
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
        addDataSlots(data);
    }

    public int lifeTicks() {
        return data.get(0);
    }

    public int breedingCountDown() {
        return data.get(1);
    }

    public int temperatureKelvin() {
        return data.get(2);
    }

    public int humidityPercent() {
        return data.get(3);
    }

    public boolean skyExposed() {
        return data.get(4) != 0;
    }

    public boolean queenActive() {
        return data.get(5) != 0;
    }

    public boolean passiveRunning() {
        return data.get(6) != 0;
    }

    public int offspringCount() {
        return data.get(7);
    }

    /** Legacy basic and advanced Bumbliaries use different GUI backgrounds. */
    public boolean advanced() {
        return data.get(8) != 0;
    }

    private boolean canPlace(int machineSlot, ItemStack stack) {
        // Legacy isItemValidForSlotGUI: only the royal slot (princesses) and the dedicated
        // drone slot (drones) accept items; the general drone slots have setCanPut(false)
        // in both GUIs even for drones.
        if (machineSlot == BumbliaryInventoryBridge.SLOT_ROYAL) {
            return stack.getItem() instanceof BumbleBeeItem bee && bee.caste() == BumbleMeta.PRINCESS;
        }
        if (machineSlot == BumbliaryInventoryBridge.SLOT_DRONE) {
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
            // Legacy shift click uses Slot.isItemValid (canPut && isItemValidForSlotGUI):
            // princesses reach the royal slot, drones the dedicated drone slot.
            if (stack.getItem() instanceof BumbleBeeItem bee) {
                int target = bee.caste() == BumbleMeta.PRINCESS
                    ? BumbliaryInventoryBridge.SLOT_ROYAL
                    : bee.caste() == BumbleMeta.DRONE
                        ? BumbliaryInventoryBridge.SLOT_DRONE : -1;
                if (target < 0 || !moveItemStackTo(stack, target, target + 1, false)) {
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
