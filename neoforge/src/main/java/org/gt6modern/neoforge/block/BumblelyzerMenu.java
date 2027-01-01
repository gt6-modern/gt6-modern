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
import org.gt6modern.neoforge.item.bumble.BumbleBeeItem;
import org.gt6modern.neoforge.registration.Gt6Menus;

/**
 * Server-authoritative 3-slot Bumblelyzer menu (pinned legacy {@code 3703e403},
 * {@code MultiTileEntityBasicMachine} slot layout): slot 0 takes a bumble stack (up to a
 * full stack, matching the legacy {@code NBT_PARALLEL = 64} batching), slot 1 takes tiny
 * paper plates, slot 2 is the output-only slot.
 */
public final class BumblelyzerMenu extends AbstractContainerMenu {
    public static final int SLOT_BEE = BumblelyzerBlockEntity.SLOT_BEE;
    public static final int SLOT_PLATE = BumblelyzerBlockEntity.SLOT_PLATE;
    public static final int SLOT_OUTPUT = BumblelyzerBlockEntity.SLOT_OUTPUT;
    static final int MACHINE_SLOT_COUNT = BumblelyzerBlockEntity.SLOT_COUNT;
    static final int DATA_COUNT = 8;

    private final ContainerLevelAccess access;
    private final ContainerData data;

    public BumblelyzerMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory,
            new net.neoforged.neoforge.items.ItemStackHandler(MACHINE_SLOT_COUNT),
            new SimpleContainerData(DATA_COUNT), ContainerLevelAccess.NULL);
    }

    BumblelyzerMenu(int containerId, Inventory playerInventory,
        net.neoforged.neoforge.items.IItemHandler handler, ContainerLevelAccess access) {
        this(containerId, playerInventory, handler, new SimpleContainerData(DATA_COUNT), access);
    }

    BumblelyzerMenu(int containerId, Inventory playerInventory,
        BumblelyzerBlockEntity analyzer) {
        this(containerId, playerInventory, analyzer.inventory(), analyzer.menuData(),
            analyzer.getLevel() == null
                ? ContainerLevelAccess.NULL
                : ContainerLevelAccess.create(analyzer.getLevel(), analyzer.getBlockPos()));
    }

    BumblelyzerMenu(int containerId, Inventory playerInventory,
        net.neoforged.neoforge.items.IItemHandler handler, ContainerData data,
        ContainerLevelAccess access) {
        super(Gt6Menus.BUMBLELYZER.get(), containerId);
        this.access = access;
        this.data = data;
        checkContainerDataCount(data, DATA_COUNT);
        // Legacy ContainerCommonBasicMachine slot coordinates (inputs 35/53,25; output
        // 107,25) so the source GUI background's baked slot frames line up.
        addSlot(new SlotItemHandler(handler, SLOT_BEE, 35, 25) {
            @Override public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof BumbleBeeItem;
            }
        });
        addSlot(new SlotItemHandler(handler, SLOT_PLATE, 53, 25) {
            @Override public boolean mayPlace(ItemStack stack) {
                return BumblelyzerBlockEntity.isTinyPaperPlate(stack);
            }
        });
        addSlot(new SlotItemHandler(handler, SLOT_OUTPUT, 107, 25) {
            @Override public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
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

    public int progressTicks() {
        return data.get(0);
    }

    public int durationTicks() {
        return data.get(1);
    }

    public int storedEnergy() {
        return data.get(2);
    }

    public int energyCapacity() {
        return data.get(3);
    }

    public int honeyAmount() {
        return data.get(4);
    }

    public int honeyCapacity() {
        return data.get(5);
    }

    public int parallelCount() {
        return data.get(6);
    }

    public boolean active() {
        return data.get(7) != 0;
    }

    public int scaledProgress(int width) {
        int duration = durationTicks();
        return duration <= 0
            ? 0
            : (int) Math.clamp((long) progressTicks() * width / duration, 0, width);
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
        } else if (stack.getItem() instanceof BumbleBeeItem) {
            if (!moveItemStackTo(stack, SLOT_BEE, SLOT_BEE + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (BumblelyzerBlockEntity.isTinyPaperPlate(stack)) {
            if (!moveItemStackTo(stack, SLOT_PLATE, SLOT_PLATE + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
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
        var valid = access.evaluate((level, pos) ->
            level.getBlockState(pos).getBlock() instanceof BumblelyzerBlock
                && player.distanceToSqr(
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0);
        return valid.isPresent() && valid.get();
    }
}
