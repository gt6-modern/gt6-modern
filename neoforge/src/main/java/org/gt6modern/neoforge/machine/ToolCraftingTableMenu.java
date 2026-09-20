// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.gt6modern.neoforge.registration.Gt6Menus;

/** Both source GUI views address the same 71 physical slots; holograms cannot be extracted. */
public final class ToolCraftingTableMenu extends AbstractContainerMenu {
    private final ToolCraftingTableBlockEntity table;
    private final boolean storage;
    private final int machineSlots;

    public ToolCraftingTableMenu(int id, Inventory playerInventory) {
        this(id, playerInventory, null, false);
    }
    public static ToolCraftingTableMenu storage(int id, Inventory playerInventory) {
        return new ToolCraftingTableMenu(id, playerInventory, null, true);
    }
    ToolCraftingTableMenu(int id, Inventory playerInventory, ToolCraftingTableBlockEntity table, boolean storage) {
        super(storage ? Gt6Menus.TOOL_CRAFTING_STORAGE.get() : Gt6Menus.TOOL_CRAFTING_TABLE.get(), id);
        this.table = table;
        this.storage = storage;
        ItemStackHandler inventory = table == null ? new ItemStackHandler(71) : table.inventory();
        if (storage) {
            for (int slot = 35; slot < 71; slot++) addSlot(new SlotItemHandler(inventory, slot,
                8 + (slot - 35) % 9 * 18, 18 + (slot - 35) / 9 * 18));
        } else {
            for (int slot = 0; slot < 16; slot++) addSlot(new SlotItemHandler(inventory, slot,
                7 + slot % 4 * 18, 8 + slot / 4 * 18));
            for (int slot = 16; slot < 21; slot++) addSlot(new SlotItemHandler(inventory, slot,
                80 + (slot - 16) * 18, 8));
            for (int slot = 21; slot < 30; slot++) addSlot(new SlotItemHandler(inventory, slot,
                80 + (slot - 21) % 3 * 18, 28 + (slot - 21) / 3 * 18));
            addSlot(new SlotItemHandler(inventory, 30, 135, 28) {
                @Override public int getMaxStackSize() { return 1; }
                @Override public boolean mayPlace(ItemStack stack) {
                    var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
                    return id.equals(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        "gt6modern", "standalone_multi_item_random_tools_7010"))
                        || id.equals(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                            "gt6modern", "standalone_multi_item_random_tools_7011"))
                        || id.equals(org.gt6modern.neoforge.registration.Gt6Items.SELECTOR_TAG_ID)
                            && stack.getOrDefault(org.gt6modern.neoforge.registration.Gt6DataComponents
                                .SELECTOR_CONFIGURATION.get(), 0) >= 2
                            && stack.getOrDefault(org.gt6modern.neoforge.registration.Gt6DataComponents
                                .SELECTOR_CONFIGURATION.get(), 0) <= 9;
                }
            });
            addSlot(new SlotItemHandler(inventory, 33, 153, 28));
            addSlot(new SlotItemHandler(inventory, 34, 153, 64));
            addHologram(inventory, 31, 135, 64);
            addHologram(inventory, 32, 153, 46);
            addHologram(inventory, 32, 135, 46);
        }
        machineSlots = slots.size();
        int playerTop = storage ? 104 : 94;
        for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, 9 + row * 9 + column, 8 + column * 18, playerTop + row * 18));
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(playerInventory, column,
            8 + column * 18, playerTop + 58));
    }
    private void addHologram(ItemStackHandler inventory, int slot, int x, int y) {
        addSlot(new SlotItemHandler(inventory, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean mayPickup(Player player) { return false; }
        });
    }
    public boolean storageView() { return storage; }
    @Override public void broadcastChanges() {
        if (table != null && !storage) {
            ItemStack preview = ToolCraftingTransaction.preview(table);
            if (!ItemStack.matches(preview, table.inventory().getStackInSlot(31))) {
                table.inventory().setStackInSlot(31, preview);
            }
        }
        super.broadcastChanges();
    }
    @Override public void clicked(int slot, int button, ClickType click, Player player) {
        if (!storage && table != null && click == ClickType.PICKUP && button == 0 && slot == 34) {
            table.enableFlush();
            broadcastChanges();
            return;
        }
        if (!storage && table != null && click == ClickType.PICKUP && button == 0 && slot == 35) {
            table.sortGridIntoStorage();
            broadcastChanges();
            return;
        }
        if (!storage && table != null && slot >= 0 && slot < machineSlots
            && slots.get(slot).x == 135 && slots.get(slot).y == 64) {
            if (click == ClickType.PICKUP && button == 0) ToolCraftingTransaction.craft(table, player, this);
            broadcastChanges();
            return;
        }
        super.clicked(slot, button, click, player);
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (!storage && table != null && index == 30 && table.encodeBlueprint()) {
            broadcastChanges();
            return original;
        }
        boolean moved = index < machineSlots
            ? moveItemStackTo(stack, machineSlots, slots.size(), true)
            : moveItemStackTo(stack, 0, storage ? machineSlots : 21, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
    @Override public boolean stillValid(Player player) {
        return table == null || table.getLevel() != null
            && table.getLevel().getBlockEntity(table.getBlockPos()) == table
            && player.distanceToSqr(table.getBlockPos().getX() + .5, table.getBlockPos().getY() + .5,
                table.getBlockPos().getZ() + .5) <= 64;
    }
}
