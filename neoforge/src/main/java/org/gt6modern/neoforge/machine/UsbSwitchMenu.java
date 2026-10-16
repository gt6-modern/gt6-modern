// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.neoforge.registration.Gt6Menus;

/** ContainerCommon source positions: 16 at (53,8) in 4x4; one disk at (80,35). */
public final class UsbSwitchMenu extends AbstractContainerMenu {
    private final UsbSwitchRuntime runtime;
    private final Player viewer;
    private final boolean drive;
    private boolean closed;
    private int synchronizedMode;
    public static UsbSwitchMenu usb(int id, Inventory inventory) { return new UsbSwitchMenu(id, inventory, null, false); }
    public static UsbSwitchMenu hdd(int id, Inventory inventory) { return new UsbSwitchMenu(id, inventory, null, true); }
    public UsbSwitchMenu(int id, Inventory inventory, UsbSwitchRuntime runtime) { this(id, inventory, runtime, runtime.drive()); }
    private UsbSwitchMenu(int id, Inventory inventory, UsbSwitchRuntime runtime, boolean drive) {
        super(drive ? Gt6Menus.HDD_SWITCH.get() : Gt6Menus.USB_SWITCH.get(), id);
        this.runtime = runtime; this.viewer = inventory.player; this.drive = drive;
        SimpleContainer client = new SimpleContainer(drive ? 1 : 16);
        for (int i = 0; i < client.getContainerSize(); i++) {
            final int index = i;
            addSlot(new Slot(client, i, drive ? 80 : 53+i%4*18, drive ? 35 : 8+i/4*18) {
                @Override public ItemStack getItem() { return runtime == null ? super.getItem() : runtime.stack(index); }
                @Override public boolean mayPlace(ItemStack stack) {
                    return runtime == null ? UsbMedia.compatible(stack, drive ? UsbMedia.Kind.DRIVE : UsbMedia.Kind.STICK, 0)
                        : runtime.canUse(viewer) && runtime.accepts(stack);
                }
                @Override public boolean mayPickup(Player player) { return runtime == null || runtime.canUse(player); }
                @Override public int getMaxStackSize() { return 1; }
                @Override public int getMaxStackSize(ItemStack stack) { return 1; }
                @Override public void set(ItemStack stack) { if (runtime == null) super.set(stack); else runtime.replace(index, stack); }
                @Override public ItemStack remove(int amount) {
                    return runtime == null ? super.remove(amount) : runtime.inventory().extractItem(index, amount, false);
                }
                @Override public void setChanged() { /* Mutations commit through set/remove, never a borrowed stack. */ }
            });
        }
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inventory, col+row*9+9, 8+col*18, 84+row*18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8+col*18, 142));
        addDataSlot(new DataSlot() {
            @Override public int get() { return mode(); }
            @Override public void set(int value) { if (UsbSwitchMenu.this.runtime == null) synchronizedMode = value; }
        });
    }
    public boolean drive() { return drive; }
    public int mode() { return runtime == null ? synchronizedMode : runtime.mode(); }
    @Override public boolean stillValid(Player player) {
        return !closed && viewer == player && (runtime == null || runtime.canUse(player));
    }
    private boolean mayChange(Player player) { return runtime != null && stillValid(player) && player.containerMenu == this; }
    @Override public void clicked(int index, int button, ClickType type, Player player) {
        if (mayChange(player)) super.clicked(index, button, type, player);
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!mayChange(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index); if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), original = stack.copy(); int count = drive ? 1 : 16;
        if (!(index < count ? moveItemStackTo(stack, count, slots.size(), true) : moveItemStackTo(stack, 0, count, false))) return ItemStack.EMPTY;
        slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack); slot.onTake(player, stack); return original;
    }
    @Override public void removed(Player player) {
        if (closed || player != viewer) return; closed = true; super.removed(player);
    }
}
