// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.gt6modern.core.attachment.AttachmentId;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;

/** Versioned endpoint state; route objects and remote inventory never enter either envelope. */
final class ItemPipelineState {
    static final String WORLD_KEY = "gt6modern_item_pipeline";
    static final String PORTABLE_KEY = "gt6modern_item_pipeline_covers";
    static final String MACHINE_ID = "gt6modern:machine/storage_item/10060";
    private ItemPipelineState() { }

    record Loaded(boolean stopped, BlockPos targetHint, CompoundTag covers) { }

    static CompoundTag saveWorld(boolean stopped, BlockPos hint, BlockPos own, SideAttachmentComponent covers) {
        CompoundTag result = identity();
        result.putBoolean("stopped", stopped);
        boolean hasHint = hint != null && !hint.equals(own);
        result.putBoolean("has_target_hint", hasHint);
        if (hasHint) {
            result.putInt("target_x", hint.getX());
            result.putInt("target_y", hint.getY());
            result.putInt("target_z", hint.getZ());
        }
        result.put("covers", covers.savePersistent());
        return result;
    }

    static Optional<Loaded> readWorld(CompoundTag tag, BlockPos own) {
        if (tag.contains(WORLD_KEY)) {
            require(tag, WORLD_KEY, Tag.TAG_COMPOUND);
            CompoundTag data = tag.getCompound(WORLD_KEY);
            requireIdentity(data, false);
            require(data, "stopped", Tag.TAG_BYTE);
            require(data, "has_target_hint", Tag.TAG_BYTE);
            require(data, "covers", Tag.TAG_COMPOUND);
            BlockPos hint = null;
            if (data.getBoolean("has_target_hint")) {
                require(data, "target_x", Tag.TAG_INT);
                require(data, "target_y", Tag.TAG_INT);
                require(data, "target_z", Tag.TAG_INT);
                hint = new BlockPos(data.getInt("target_x"), data.getInt("target_y"), data.getInt("target_z"));
                if (hint.equals(own)) hint = null;
            }
            return Optional.of(new Loaded(data.getBoolean("stopped"), hint, validatedCovers(data.getCompound("covers"))));
        }
        // Only the previously registered generic 10060 envelope is a supported migration.
        if (!tag.contains("gt6modern_machine")) return Optional.empty();
        require(tag, "gt6modern_machine", Tag.TAG_COMPOUND);
        CompoundTag old = tag.getCompound("gt6modern_machine");
        requireIdentity(old, true);
        SideAttachmentComponent staged = emptyCovers();
        if (old.contains("covers", Tag.TAG_COMPOUND)) {
            staged.loadPersistent(old.getCompound("covers"));
        } else if (old.contains("covers", Tag.TAG_LIST)) {
            ListTag list = (ListTag) old.get("covers");
            if (!list.isEmpty() && list.getElementType() != Tag.TAG_COMPOUND) {
                throw new IllegalArgumentException("Non-compound legacy covers");
            }
            EnumSet<AttachmentSide> seen = EnumSet.noneOf(AttachmentSide.class);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag cover = list.getCompound(i);
                require(cover, "side", Tag.TAG_STRING);
                require(cover, "id", Tag.TAG_STRING);
                AttachmentSide side = AttachmentSide.parse(cover.getString("side"));
                if (!seen.add(side)) throw new IllegalArgumentException("Duplicate legacy cover side");
                staged.install(side, Gt6Attachments.REGISTRY.require(AttachmentId.parse(cover.getString("id"))).defaultAttachment());
            }
        } else if (old.contains("covers")) {
            throw new IllegalArgumentException("Wrong-typed legacy covers");
        }
        // Generic 10060 had no stopped flag, target or local item storage to migrate.
        return Optional.of(new Loaded(false, null, staged.savePersistent()));
    }

    static List<ItemStack> decorateDrops(List<ItemStack> original, Item expected, SideAttachmentComponent covers) {
        List<ItemStack> result = new ArrayList<>(original.stream().map(ItemStack::copy).toList());
        boolean hasCovers = java.util.Arrays.stream(AttachmentSide.values()).anyMatch(side -> covers.attachment(side).isPresent());
        if (!hasCovers) return List.copyOf(result);
        for (ItemStack stack : result) {
            if (stack.isEmpty() || stack.getItem() != expected || stack.getCount() != 1) continue;
            CompoundTag data = identity();
            CompoundTag portableCovers = covers.savePersistent();
            // Neighbour-derived cover host state is world state, not a portable stopped flag.
            portableCovers.remove("host_state");
            data.put("covers", portableCovers);
            CompoundTag custom = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            custom.put(PORTABLE_KEY, data);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
            break;
        }
        return List.copyOf(result);
    }

    static Optional<CompoundTag> readPortable(ItemStack stack, Item expected) {
        if (stack.isEmpty() || stack.getItem() != expected) throw new IllegalArgumentException("Wrong pipeline item");
        CompoundTag custom = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!custom.contains(PORTABLE_KEY)) return Optional.empty();
        require(custom, PORTABLE_KEY, Tag.TAG_COMPOUND);
        CompoundTag data = custom.getCompound(PORTABLE_KEY);
        requireIdentity(data, false);
        require(data, "covers", Tag.TAG_COMPOUND);
        CompoundTag covers = data.getCompound("covers").copy();
        covers.remove("host_state");
        return Optional.of(validatedCovers(covers));
    }

    private static CompoundTag identity() {
        CompoundTag result = new CompoundTag();
        result.putInt("schema_version", 1);
        result.putString("machine_id", MACHINE_ID);
        return result;
    }
    private static void requireIdentity(CompoundTag tag, boolean legacy) {
        require(tag, "schema_version", Tag.TAG_INT);
        int schema = tag.getInt("schema_version");
        if (schema != 1 && !(legacy && schema == 2)) throw new IllegalArgumentException("Unknown pipeline schema");
        require(tag, "machine_id", Tag.TAG_STRING);
        if (!MACHINE_ID.equals(tag.getString("machine_id"))) throw new IllegalArgumentException("Foreign pipeline identity");
    }
    private static CompoundTag validatedCovers(CompoundTag data) {
        SideAttachmentComponent staged = emptyCovers();
        staged.loadPersistent(data);
        return staged.savePersistent();
    }
    private static SideAttachmentComponent emptyCovers() {
        return new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> { });
    }
    private static void require(CompoundTag tag, String key, int type) {
        if (!tag.contains(key, type)) throw new IllegalArgumentException("Missing or wrong-typed pipeline field: " + key);
    }
}
