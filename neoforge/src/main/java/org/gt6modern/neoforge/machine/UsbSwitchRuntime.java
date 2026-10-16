// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.attachment.SelectorAttachmentLogic;
import org.gt6modern.neoforge.attachment.AttachmentDirections;

/** Passive loaded-owner storage, opaque data consumer, and selector leaf. */
public final class UsbSwitchRuntime implements UsbDataPort {
    private final MachineBlockEntity host;
    private final boolean drive;
    private final ItemStack[] slots;
    private final IItemHandler inventory = new InventoryAccess();
    private int mode;
    private Tag unreadable;
    private boolean removed, selectorLoaded;
    public UsbSwitchRuntime(MachineBlockEntity host) {
        this.host = host; drive = host.entry().legacyId() == 19001;
        slots = new ItemStack[drive ? 1 : 16]; java.util.Arrays.fill(slots, ItemStack.EMPTY);
    }
    public static boolean handles(MachineCatalogEntry entry) {
        return entry != null && (entry.legacyId() == 19000 && entry.legacyClass().equals("MultiTileEntityUSBSwitch")
            || entry.legacyId() == 19001 && entry.legacyClass().equals("MultiTileEntityHDDSwitch"));
    }
    public boolean drive() { return drive; }
    public int mode() { return mode; }
    public boolean unreadable() { return unreadable != null; }
    public void loadVisual(boolean blocked) {
        if (host.getLevel() != null && host.getLevel().isClientSide) unreadable = blocked ? new CompoundTag() : null;
    }
    public boolean live() {
        if (removed || unreadable() || host.usbSwitchUnloaded() || host.isRemoved()
                || !(host.getLevel() instanceof ServerLevel level)) return false;
        var p = host.getBlockPos(); var chunk = level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4);
        return chunk != null && chunk.getBlockEntities().get(p) == host;
    }
    public boolean canUse(Player player) {
        return live() && player != null && player.level() == host.getLevel() && !player.isSpectator()
            && player.mayBuild() && player.distanceToSqr(host.getBlockPos().getCenter()) <= 64
            && host.getLevel().mayInteract(player, host.getBlockPos());
    }
    public IItemHandler inventory() { return inventory; }
    public int slots() { return slots.length; }
    public boolean accepts(ItemStack stack) { return UsbMedia.compatible(stack, drive ? UsbMedia.Kind.DRIVE : UsbMedia.Kind.STICK, 0); }
    public ItemStack stack(int slot) { return live() && slot >= 0 && slot < slots.length ? slots[slot].copy() : ItemStack.EMPTY; }
    public void replace(int slot, ItemStack stack) {
        if (!live() || slot < 0 || slot >= slots.length || !stack.isEmpty() && (!accepts(stack) || stack.getCount() != 1)) return;
        if (ItemStack.matches(slots[slot], stack)) return;
        slots[slot] = stack.copy(); host.setChanged();
    }
    @Override public CompoundTag read(int tier) { return live() ? UsbMedia.read(slots[drive ? 0 : mode], drive, mode, tier) : null; }
    @Override public boolean write(int tier, CompoundTag data) {
        if (!live()) return false;
        int slot = drive ? 0 : mode;
        ItemStack next = UsbMedia.write(slots[slot], drive, mode, tier, data);
        if (next == null) return false;
        replace(slot, next); return true;
    }
    /** Held stick copies data or clears. The source stack is neither consumed nor mutated. */
    public boolean copyHeld(ItemStack held) {
        if (!live() || !UsbMedia.compatible(held, UsbMedia.Kind.STICK, 0)) return false;
        CompoundTag data = UsbMedia.tag(held);
        if (!UsbMedia.readable(data, UsbMedia.Kind.STICK)) return false;
        return data.contains(UsbMedia.TIER) ? write(data.getByte(UsbMedia.TIER), data.getCompound(UsbMedia.DATA)) : write(0, null);
    }
    public int setMode(int next) {
        if (!live() || next < 0 || next > 15 || mode == next) return mode;
        mode = next; host.setChanged(); notifyCableNeighbors(); return mode;
    }
    private void notifyCableNeighbors() {
        ServerLevel level = (ServerLevel) host.getLevel();
        for (Direction side : Direction.values()) {
            var pos = host.getBlockPos().relative(side);
            var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null) continue;
            var target = chunk.getBlockEntities().get(pos);
            if (target == null || target.isRemoved()) continue;
            if (target instanceof MachineBlockEntity machine && (machine.extender() != null
                    || machine.entry().family() == org.gt6modern.core.machine.MachineFamily.PORTAL)) continue;
            // Source inspects inventories. Capability-backed modern inventories extend that same bounded boundary.
            IItemHandler handler = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                pos, target.getBlockState(), target, null);
            int count = target instanceof Container container ? container.getContainerSize() : handler == null ? 0 : handler.getSlots();
            for (int slot = 0; slot < count; slot++) {
                ItemStack stack = target instanceof Container container ? container.getItem(slot) : handler.getStackInSlot(slot);
                if (UsbMedia.cablePointsTo(stack, side.getOpposite())) { target.setChanged(); break; }
            }
        }
    }
    /** Invoked after applicable cover pre-ticks; no power production, conversion or demand. */
    public void tick() {
        if (!live()) return;
        if (!selectorLoaded) { selectorLoaded = true; selectorEvent(SelectorAttachmentLogic.Event.LOADED); }
        selectorEvent(SelectorAttachmentLogic.Event.PRE_TICK);
        selectorEvent(SelectorAttachmentLogic.Event.POST_TICK);
    }
    public void neighborChanged() { if (live()) selectorEvent(SelectorAttachmentLogic.Event.BLOCK_UPDATE); }
    private void selectorEvent(SelectorAttachmentLogic.Event event) {
        var view = org.gt6modern.neoforge.transport.CatalogTransportBlockEntity.loadedSignalView(host.getLevel());
        host.attachments().consumeSelectorRemoval(host);
        host.attachments().selectorEvent(event, host, side -> {
            Direction direction = AttachmentDirections.direction(side);
            return view.getSignal(host.getBlockPos().relative(direction), direction);
        });
    }
    public Tag save(HolderLookup.Provider registries) {
        if (unreadable != null) return unreadable.copy();
        CompoundTag root = new CompoundTag(), state = new CompoundTag();
        root.putInt("schema_version", 1); root.putString("machine_id", host.entry().id().toString());
        state.putByte("mode", (byte) mode); ListTag items = new ListTag();
        for (ItemStack stack : slots) items.add(stack.isEmpty() ? new CompoundTag() : stack.save(registries));
        state.put("items", items); root.put("usb_switch", state);
        root.put("covers", host.attachments().savePersistent()); return root;
    }
    public void load(Tag raw, HolderLookup.Provider registries) {
        if (raw == null) return; // Only a genuinely fresh BE has no owner payload.
        try {
            if (!(raw instanceof CompoundTag root) || !root.getAllKeys().equals(Set.of("schema_version", "machine_id", "usb_switch", "covers"))
                || !root.contains("schema_version", Tag.TAG_INT) || root.getInt("schema_version") != 1
                || !root.contains("machine_id", Tag.TAG_STRING) || !root.getString("machine_id").equals(host.entry().id().toString())
                || !root.contains("usb_switch", Tag.TAG_COMPOUND) || !root.contains("covers", Tag.TAG_COMPOUND)) throw new IllegalArgumentException();
            CompoundTag state = root.getCompound("usb_switch");
            if (!state.getAllKeys().equals(Set.of("mode", "items")) || !state.contains("mode", Tag.TAG_BYTE)
                    || state.getByte("mode") < 0 || state.getByte("mode") > 15 || !(state.get("items") instanceof ListTag list)
                    || list.getElementType() != Tag.TAG_COMPOUND || list.size() != slots.length) throw new IllegalArgumentException();
            ItemStack[] decoded = new ItemStack[slots.length];
            for (int i = 0; i < decoded.length; i++) {
                CompoundTag item = list.getCompound(i);
                decoded[i] = item.isEmpty() ? ItemStack.EMPTY : ItemStack.parse(registries, item).orElseThrow();
                if (!decoded[i].isEmpty() && (decoded[i].getCount() != 1 || !accepts(decoded[i])
                    || !decoded[i].save(registries).equals(item))) throw new IllegalArgumentException();
            }
            // Stage every paid cover and require lossless supported round-trip before activating anything.
            var covers = host.stageUsbCovers(root.getCompound("covers"));
            if (!covers.savePersistent().equals(root.getCompound("covers"))) throw new IllegalArgumentException();
            host.attachments().loadPersistent(covers.savePersistent());
            System.arraycopy(decoded, 0, slots, 0, slots.length); mode = state.getByte("mode");
            unreadable = null; removed = false; selectorLoaded = false;
        } catch (RuntimeException invalid) {
            unreadable = raw.copy();
            host.clearUsbCovers(); // Cached former state may not escape a quarantined whole owner.
        }
    }
    public List<ItemStack> takeContentsForRemoval() {
        if (!live()) return List.of();
        removed = true; List<ItemStack> result = new ArrayList<>();
        for (int i = 0; i < slots.length; i++) { if (!slots[i].isEmpty()) result.add(slots[i].copy()); slots[i] = ItemStack.EMPTY; }
        host.setChanged(); return result;
    }
    private final class InventoryAccess implements IItemHandler {
        @Override public int getSlots() { return slots.length; }
        @Override public ItemStack getStackInSlot(int slot) { return stack(slot); }
        @Override public int getSlotLimit(int slot) { return 1; }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return slot >= 0 && slot < slots.length && accepts(stack); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!live() || !isItemValid(slot, stack) || !slots[slot].isEmpty()) return stack.copy();
            ItemStack remaining = stack.copy(); remaining.shrink(1);
            if (!simulate) replace(slot, stack.copyWithCount(1)); return remaining;
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (!live() || slot < 0 || slot >= slots.length || amount < 1) return ItemStack.EMPTY;
            ItemStack result = slots[slot].copy(); if (!simulate && !result.isEmpty()) replace(slot, ItemStack.EMPTY); return result;
        }
    }
}
