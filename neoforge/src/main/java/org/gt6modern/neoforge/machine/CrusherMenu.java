// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6Menus;

/** Server-authoritative two-slot Crusher menu with synchronized processing progress. */
public final class CrusherMenu extends AbstractContainerMenu {
    static final int INPUT_MENU_SLOT = 0;
    static final int OUTPUT_MENU_SLOT = 1;
    static final int MACHINE_SLOT_COUNT = 2;
    static final int DATA_COUNT = 4;
    static final int INPUT_SLOT_X = 56;
    static final int INPUT_SLOT_Y = 17;
    static final int OUTPUT_SLOT_X = 116;
    static final int OUTPUT_SLOT_Y = 35;

    private final ContainerLevelAccess access;
    private final ContainerData data;

    public CrusherMenu(int containerId, Inventory playerInventory) {
        this(
            containerId,
            playerInventory,
            new CrusherInventory(new ItemStackRecipeAdapter()::toCoreInput, () -> { }),
            new SimpleContainerData(DATA_COUNT),
            ContainerLevelAccess.NULL
        );
    }

    CrusherMenu(int containerId, Inventory playerInventory, CrusherBlockEntity crusher) {
        this(
            containerId,
            playerInventory,
            crusher.inventory(),
            crusher.menuData(),
            crusher.getLevel() == null
                ? ContainerLevelAccess.NULL
                : ContainerLevelAccess.create(crusher.getLevel(), crusher.getBlockPos())
        );
    }

    private CrusherMenu(
        int containerId,
        Inventory playerInventory,
        CrusherInventory inventory,
        ContainerData data,
        ContainerLevelAccess access
    ) {
        super(Gt6Menus.KINETIC_CRUSHER.get(), containerId);
        this.access = access;
        this.data = data;
        checkContainerDataCount(data, DATA_COUNT);

        addSlot(new SlotItemHandler(
            inventory,
            CrusherInventory.INPUT_SLOT,
            INPUT_SLOT_X,
            INPUT_SLOT_Y
        ));
        addSlot(new SlotItemHandler(
            inventory,
            CrusherInventory.OUTPUT_SLOT,
            OUTPUT_SLOT_X,
            OUTPUT_SLOT_Y
        ) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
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

    public int storedKineticUnits() {
        return data.get(3);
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
        } else if (!moveItemStackTo(stack, INPUT_MENU_SLOT, INPUT_MENU_SLOT + 1, false)) {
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
        return stillValid(access, player, Gt6Blocks.KINETIC_CRUSHER.get());
    }
}
