// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Source record semantics within versioned modern CUSTOM_DATA; no recipe protocol. */
public final class UsbMedia {
    public static final String SCHEMA = "gt6modern.usb.schema";
    public static final String TIER = "gt.usb.tier", DATA = "gt.usb.data", DRIVE = "gt.usb.drive", DIRECTION = "gt.usb.dir";
    public enum Kind { STICK(32000), CABLE(32010), DRIVE(32020);
        final int base; Kind(int base) { this.base = base; }
    }
    private UsbMedia() { }
    public static int physicalTier(ItemStack stack, Kind kind) {
        if (stack.isEmpty()) return -1;
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!id.getNamespace().equals("gt6modern")) return -1;
        for (int tier = 1; tier <= 4; tier++)
            if (id.getPath().equals("standalone_multi_item_technological_" + (kind.base + tier))) return tier;
        return -1;
    }
    public static boolean compatible(ItemStack stack, Kind kind, int tier) {
        return tier >= 0 && tier <= 4 && physicalTier(stack, kind) >= Math.max(1, tier);
    }
    public static CompoundTag tag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }
    /** Malformed/future owned fields remain untouched and non-operational. Other custom data is opaque. */
    public static boolean readable(CompoundTag root, Kind kind) {
        boolean owned = root.getAllKeys().stream().anyMatch(k -> k.startsWith("gt.usb."));
        if (root.contains(SCHEMA)) {
            if (!root.contains(SCHEMA, Tag.TAG_INT) || root.getInt(SCHEMA) != 1) return false;
        } else if (owned) return false;
        Set<String> allowed = kind == Kind.DRIVE ? Set.of(DRIVE) : Set.of(TIER, DATA);
        for (String key : root.getAllKeys()) if (key.startsWith("gt.usb.") && !allowed.contains(key)) return false;
        if (kind == Kind.DRIVE) {
            if (!root.contains(DRIVE)) return true;
            if (!root.contains(DRIVE, Tag.TAG_COMPOUND)) return false;
            CompoundTag records = root.getCompound(DRIVE); Set<String> keys = new HashSet<>();
            for (int i = 0; i < 16; i++) { keys.add(TIER+i); keys.add(DATA+i); if (!recordReadable(records, ""+i)) return false; }
            return keys.containsAll(records.getAllKeys());
        }
        return recordReadable(root, "");
    }
    private static boolean recordReadable(CompoundTag data, String suffix) {
        return (!data.contains(TIER+suffix) || data.contains(TIER+suffix, Tag.TAG_BYTE)
                && data.getByte(TIER+suffix) >= 0 && data.getByte(TIER+suffix) <= 4)
            && (!data.contains(DATA+suffix) || data.contains(DATA+suffix, Tag.TAG_COMPOUND));
    }
    public static CompoundTag read(ItemStack stack, boolean drive, int mode, int tier) {
        Kind kind = drive ? Kind.DRIVE : Kind.STICK;
        if (mode < 0 || mode > 15 || !compatible(stack, kind, tier)) return null;
        CompoundTag root = tag(stack);
        if (!readable(root, kind) || !stack.has(DataComponents.CUSTOM_DATA)) return null;
        CompoundTag records = drive ? root.getCompound(DRIVE) : root;
        String suffix = drive ? ""+mode : "";
        if (records.getByte(TIER+suffix) > tier || drive && !records.contains(DATA+suffix)) return null;
        return records.getCompound(DATA+suffix).copy();
    }
    /** Returns an owned replacement, or null on refusal. Never edits the supplied stack/data. */
    public static ItemStack write(ItemStack stack, boolean drive, int mode, int tier, CompoundTag data) {
        Kind kind = drive ? Kind.DRIVE : Kind.STICK;
        if (mode < 0 || mode > 15 || !compatible(stack, kind, tier)) return null;
        CompoundTag root = tag(stack);
        if (!readable(root, kind)) return null;
        CompoundTag records = drive ? root.getCompound(DRIVE).copy() : root;
        String suffix = drive ? ""+mode : "";
        if (data == null || data.isEmpty()) { records.remove(TIER+suffix); records.remove(DATA+suffix); }
        else { records.putByte(TIER+suffix, (byte) tier); records.put(DATA+suffix, data.copy()); }
        if (drive) { if (records.isEmpty()) root.remove(DRIVE); else root.put(DRIVE, records); }
        if (root.contains(DATA) || root.contains(TIER) || root.contains(DRIVE)) root.putInt(SCHEMA, 1);
        else root.remove(SCHEMA);
        ItemStack result = stack.copy();
        if (root.isEmpty()) result.remove(DataComponents.CUSTOM_DATA);
        else result.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        return result;
    }
    /** Cable direction is the adjacent inventory's physical face toward the switch. */
    public static boolean cablePointsTo(ItemStack stack, Direction face) {
        if (!compatible(stack, Kind.CABLE, 0)) return false;
        CompoundTag data = tag(stack);
        return !data.contains(DIRECTION) || data.contains(DIRECTION, Tag.TAG_BYTE)
            && (data.getByte(DIRECTION) == face.get3DDataValue() || data.getByte(DIRECTION) == 6 || data.getByte(DIRECTION) == 7);
    }
}
