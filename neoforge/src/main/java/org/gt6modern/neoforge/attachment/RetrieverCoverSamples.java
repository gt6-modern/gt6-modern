// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTagVisitor;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.attachment.RetrieverCoverState;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.neoforge.machine.FilterItemIdentities;

/** Registry-aware ghost sample boundary. Invalid display data never means an empty filter. */
public final class RetrieverCoverSamples {
    private RetrieverCoverSamples() { }
    /** Detect the exact paid identity even when its enclosing schema is not understood. */
    public static boolean containsRetriever(net.minecraft.nbt.Tag value) {
        if (value instanceof net.minecraft.nbt.StringTag text)
            return "gt6modern:cover_retriever_item".equals(text.getAsString());
        if (value instanceof CompoundTag compound) {
            for (String key : compound.getAllKeys()) if (containsRetriever(compound.get(key))) return true;
        } else if (value instanceof net.minecraft.nbt.ListTag list) {
            for (var child : list) if (containsRetriever(child)) return true;
        }
        return false;
    }

    public static boolean completeOwnerEnvelope(CompoundTag tag, boolean catalog) {
        return tag.contains("gt6modern_attachments")
            && tag.contains(catalog ? "gt6modern_catalog_item_pipe" : "gt6modern_item_pipe")
            && (!catalog || tag.contains("gt6modern_transport"));
    }

    /** Finite1031 owner schema; standard engine metadata remains legal, never treated as unknown mod data. */
    public static void validateOwnerEnvelope(CompoundTag tag, boolean catalog, HolderLookup.Provider registries) {
        if (!completeOwnerEnvelope(tag, catalog)) throw new IllegalArgumentException("Incomplete Retriever owner snapshot");
        if (!tag.contains("gt6modern_attachments", net.minecraft.nbt.Tag.TAG_COMPOUND)
                || !tag.contains(catalog ? "gt6modern_catalog_item_pipe" : "gt6modern_item_pipe", net.minecraft.nbt.Tag.TAG_COMPOUND)
                || catalog && !tag.contains("gt6modern_transport", net.minecraft.nbt.Tag.TAG_COMPOUND))
            throw new IllegalArgumentException("Malformed Retriever owner payload types");
        var allowed = new java.util.HashSet<>(java.util.Set.of("gt6modern_attachments", "id", "x", "y", "z",
            "keepPacked", "components", "NeoForgeData", "neoforge:attachments"));
        allowed.add(catalog ? "gt6modern_catalog_item_pipe" : "gt6modern_item_pipe");
        if (catalog) allowed.add("gt6modern_transport");
        if (!allowed.containsAll(tag.getAllKeys())) throw new IllegalArgumentException("Unknown Retriever owner fields");
        for (String key : java.util.List.of("x", "y", "z")) if (tag.contains(key) && !tag.contains(key, net.minecraft.nbt.Tag.TAG_INT))
            throw new IllegalArgumentException("Invalid block entity coordinates");
        if (tag.contains("id") && !tag.contains("id", net.minecraft.nbt.Tag.TAG_STRING)) throw new IllegalArgumentException("Invalid block entity ID");
        if (tag.contains("keepPacked") && (!tag.contains("keepPacked", net.minecraft.nbt.Tag.TAG_BYTE)
                || tag.getByte("keepPacked") < 0 || tag.getByte("keepPacked") > 1)) throw new IllegalArgumentException("Invalid packed flag");
        for (String key : java.util.List.of("components", "NeoForgeData", "neoforge:attachments"))
            if (tag.contains(key) && !tag.contains(key, net.minecraft.nbt.Tag.TAG_COMPOUND)) throw new IllegalArgumentException("Invalid engine block entity data");
        if (tag.contains("components")) {
            var ops = registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
            var components = net.minecraft.core.component.DataComponentMap.CODEC.parse(ops, tag.get("components")).getOrThrow();
            var encoded = net.minecraft.core.component.DataComponentMap.CODEC.encodeStart(ops, components).getOrThrow();
            if (!encoded.equals(tag.get("components"))) throw new IllegalArgumentException("Nonfaithful block entity components");
        }
        CompoundTag pipe = tag.getCompound(catalog ? "gt6modern_catalog_item_pipe" : "gt6modern_item_pipe");
        if (!pipe.contains("schema_version", net.minecraft.nbt.Tag.TAG_INT)) throw new IllegalArgumentException("Missing pipe schema");
        var keys = new java.util.HashSet<>(java.util.Set.of("schema_version", "inventory", "counter_window", "transfers", "received_from"));
        if (catalog || pipe.getInt("schema_version") != 1) { keys.add("disabled_inputs"); keys.add("disabled_outputs"); }
        if (catalog) keys.add("previous_received_from");
        if (!keys.containsAll(pipe.getAllKeys())) throw new IllegalArgumentException("Unknown Retriever pipe fields");
        if (catalog && !tag.getCompound("gt6modern_transport").getAllKeys().equals(java.util.Set.of("schema_version", "legacy_id", "redstone_signal")))
            throw new IllegalArgumentException("Unknown transport envelope fields");
        validateEnvelope(tag);
    }

    /** A supported complete replacement removes old persistent superclass keys before loading new ones. */
    public static void clearEngineProjection(net.minecraft.world.level.block.entity.BlockEntity owner,
            HolderLookup.Provider registries) {
        CompoundTag oldAttachments = owner.serializeAttachments(registries);
        if (oldAttachments != null) for (String key : oldAttachments.getAllKeys()) {
            var type = net.neoforged.neoforge.registries.NeoForgeRegistries.ATTACHMENT_TYPES.get(
                net.minecraft.resources.ResourceLocation.parse(key));
            if (type != null) owner.removeData(type);
        }
        CompoundTag persistent = owner.getPersistentData();
        for (String key : java.util.List.copyOf(persistent.getAllKeys())) persistent.remove(key);
    }

    /** Superclass attachment codecs may ignore unknown IDs. A staged round-trip must not lose them. */
    public static void validateEngineRoundTrip(CompoundTag incoming, CompoundTag staged) {
        for (String key : java.util.List.of("NeoForgeData", "neoforge:attachments")) {
            if (incoming.contains(key) && !(incoming.get(key) instanceof CompoundTag empty && empty.isEmpty() && !staged.contains(key))
                    && !incoming.get(key).equals(staged.get(key)))
                throw new IllegalArgumentException("Nonfaithful engine field: " + key);
        }
    }

    /** Validate before the generic visual decoder can discard unknown fields or wrong list types. */
    public static void validateVisualEnvelope(CompoundTag root) {
        if (!java.util.Set.of("schema_version", "source_revision", "sides", "host_state").containsAll(root.getAllKeys())
                || !(root.get("sides") instanceof net.minecraft.nbt.ListTag list)
                || !list.isEmpty() && list.getElementType() != net.minecraft.nbt.Tag.TAG_COMPOUND)
            throw new IllegalArgumentException("Invalid Retriever visual envelope");
        for (var child : list) {
            CompoundTag entry = (CompoundTag) child;
            if (!entry.getAllKeys().equals(java.util.Set.of("side", "id", "visual")))
                throw new IllegalArgumentException("Unknown Retriever visual entry fields");
        }
        if (root.contains("host_state") && (!(root.get("host_state") instanceof CompoundTag host)
                || !host.getAllKeys().equals(java.util.Set.of("schema_version", "stopped", "source_revision"))))
            throw new IllegalArgumentException("Invalid Retriever visual host state");
    }

    /** The generic historical codec tolerates unknown keys/list element types;1031 must not. */
    public static void validateEnvelope(CompoundTag ownerTag) {
        var value = ownerTag.get("gt6modern_attachments");
        if (value == null) return;
        if (!(value instanceof CompoundTag root)) throw new IllegalArgumentException("Invalid Retriever cover envelope");
        var allowed = java.util.Set.of("schema_version", "sides", "host_state");
        if (!allowed.containsAll(root.getAllKeys()) || !root.contains("schema_version", net.minecraft.nbt.Tag.TAG_INT)
                || root.getInt("schema_version") != 1 || !(root.get("sides") instanceof net.minecraft.nbt.ListTag list)
                || !list.isEmpty() && list.getElementType() != net.minecraft.nbt.Tag.TAG_COMPOUND)
            throw new IllegalArgumentException("Unsupported Retriever cover envelope");
        for (var child : list) {
            CompoundTag side = (CompoundTag) child;
            if (!side.getAllKeys().equals(java.util.Set.of("side", "id", "configuration", "state")))
                throw new IllegalArgumentException("Unknown Retriever cover entry fields");
        }
        if (root.contains("host_state")) {
            if (!(root.get("host_state") instanceof CompoundTag state)
                    || !state.getAllKeys().equals(java.util.Set.of("schema_version", "stopped"))
                    || !state.contains("schema_version", net.minecraft.nbt.Tag.TAG_INT)
                    || state.getInt("schema_version") != 1 || !state.contains("stopped", net.minecraft.nbt.Tag.TAG_BYTE)
                    || state.getByte("stopped") < 0 || state.getByte("stopped") > 1)
                throw new IllegalArgumentException("Invalid Retriever host state");
        }
    }

    public static Optional<SideAttachment> capture(SideAttachment installed, ItemStack held, HolderLookup.Provider registries) {
        if (held.isEmpty() || RetrieverCoverState.rawSample(installed) != null) return Optional.empty();
        try {
            var identity = FilterItemIdentities.metadataOnly(held, registries);
            if (identity.isEmpty()) return Optional.empty();
            ItemStack copy = held.copyWithCount(1);
            String raw = new StringTagVisitor().visit(copy.save(registries));
            var result = RetrieverCoverState.capture(installed, identity.orElseThrow(), raw);
            return read(result, registries).isPresent() ? Optional.of(result) : Optional.empty();
        } catch (RuntimeException invalid) { return Optional.empty(); }
    }
    public static Optional<ItemStack> read(SideAttachment installed, HolderLookup.Provider registries) {
        String raw = RetrieverCoverState.rawSample(installed);
        if (raw == null) return Optional.empty();
        try {
            CompoundTag tag = TagParser.parseTag(raw);
            var result = ItemStack.parse(registries, tag);
            if (result.isEmpty() || result.orElseThrow().getCount() != 1) return Optional.empty();
            ItemStack sample = result.orElseThrow();
            if (!sample.save(registries).equals(tag)) return Optional.empty();
            var identity = FilterItemIdentities.metadataOnly(sample, registries);
            if (identity.isEmpty() || !identity.orElseThrow().equals(RetrieverCoverState.sample(installed))) return Optional.empty();
            return Optional.of(sample.copy());
        } catch (Exception invalid) { return Optional.empty(); }
    }
    public static boolean valid(SideAttachment installed, HolderLookup.Provider registries) {
        return RetrieverCoverState.rawSample(installed) == null || read(installed, registries).isPresent();
    }
}
