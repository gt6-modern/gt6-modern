// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import org.gt6modern.core.machine.filter.FilterProfile;
import org.gt6modern.core.machine.filter.FilterState;

/** Atomic versioned world/configuration decoding; render-only ghost markers are never an input. */
public final class FilterStateCodec {
    public static final int SCHEMA_VERSION = 1;

    private FilterStateCodec() { }

    public record Snapshot(boolean inverted, String prefix, List<FilterState.Rule> rules,
            List<ItemStack> samples, Direction front, Direction second) {
        public Snapshot {
            rules = List.copyOf(rules);
            samples = samples.stream().map(ItemStack::copy).toList();
        }
    }

    public static CompoundTag save(FilterRuntime runtime, HolderLookup.Provider registries, boolean facings) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema", SCHEMA_VERSION);
        tag.putInt("profile", runtime.profile().legacyId());
        tag.putBoolean("inverted", runtime.state().inverted());
        tag.putString("prefix", runtime.state().prefix());
        if (facings) {
            tag.putString("front", runtime.front().getName());
            tag.putString("second", runtime.second().getName());
        }
        ListTag rules = new ListTag();
        for (int i = 0; i < FilterState.SLOT_COUNT; i++) {
            FilterState.Rule rule = runtime.state().rule(i);
            if (rule.mode() == FilterState.Mode.EMPTY) continue;
            CompoundTag entry = new CompoundTag();
            entry.putInt("slot", i);
            entry.putString("mode", rule.mode().name());
            if (rule.mode() == FilterState.Mode.FLUID) entry.putString("fluid", rule.fluidId());
            else {
                ItemStack sample = runtime.sample(i);
                CompoundTag item = (CompoundTag) sample.save(registries);
                FilterItemIdentities.CUSTOM_DATA_COMPONENTS.forEach((id, type) -> {
                    var custom = sample.getComponentsPatch().get(type);
                    if (custom != null && custom.isPresent()) {
                        // Native CustomData codecs also accept SNBT. RegistryOps conversion of
                        // CompoundTag merges numeric lists into arrays; strings survive both
                        // this payload and a portable ItemStack's later nested serialization.
                        item.getCompound("components").putString(id,
                                new net.minecraft.nbt.StringTagVisitor().visit(custom.orElseThrow().copyTag()));
                    }
                });
                entry.put("item", item);
            }
            rules.add(entry);
        }
        tag.put("rules", rules);
        return tag;
    }

    public static Snapshot load(CompoundTag tag, FilterProfile profile, HolderLookup.Provider registries,
            Direction initialFront, Direction initialSecond, boolean facings) {
        require(tag.contains("schema", Tag.TAG_INT) && tag.getInt("schema") == SCHEMA_VERSION,
                "Unsupported filter schema");
        require(tag.contains("profile", Tag.TAG_INT) && tag.getInt("profile") == profile.legacyId(),
                "Wrong filter profile");
        require(tag.contains("inverted", Tag.TAG_BYTE), "Missing inversion");
        require(tag.contains("prefix", Tag.TAG_STRING), "Missing prefix");
        String prefix = tag.getString("prefix");
        require(prefix.isEmpty() || profile.prefix() && FilterPrefixResolver.validPrefix(prefix), "Unknown prefix");
        Direction front = initialFront;
        Direction second = initialSecond;
        if (facings) {
            require(tag.contains("front", Tag.TAG_STRING) && tag.contains("second", Tag.TAG_STRING), "Missing facings");
            front = Direction.byName(tag.getString("front"));
            second = Direction.byName(tag.getString("second"));
            require(front != null && second != null, "Invalid facings");
        } else {
            require(!tag.contains("front") && !tag.contains("second"), "Portable configuration contains facings");
        }
        require(tag.contains("rules", Tag.TAG_LIST), "Missing rules");
        ListTag encoded = (ListTag) tag.get("rules");
        require(encoded.size() <= FilterState.SLOT_COUNT
                && (encoded.isEmpty() || encoded.getElementType() == Tag.TAG_COMPOUND), "Invalid rule list");
        List<FilterState.Rule> rules = new ArrayList<>(Collections.nCopies(FilterState.SLOT_COUNT, FilterState.Rule.empty()));
        List<ItemStack> samples = new ArrayList<>(Collections.nCopies(FilterState.SLOT_COUNT, ItemStack.EMPTY));
        boolean[] occupied = new boolean[FilterState.SLOT_COUNT];
        for (Tag value : encoded) {
            CompoundTag entry = (CompoundTag) value;
            require(entry.contains("slot", Tag.TAG_INT), "Missing slot");
            int slot = entry.getInt("slot");
            require(slot >= 0 && slot < FilterState.SLOT_COUNT && !occupied[slot], "Invalid or duplicate slot");
            occupied[slot] = true;
            require(entry.contains("mode", Tag.TAG_STRING), "Missing rule mode");
            FilterState.Mode mode;
            try { mode = FilterState.Mode.valueOf(entry.getString("mode")); }
            catch (RuntimeException invalid) { throw new IllegalArgumentException("Unknown rule mode", invalid); }
            require(mode != FilterState.Mode.EMPTY && !profile.prefix(), "Unexpected rule");
            if (mode == FilterState.Mode.FLUID) {
                require(entry.contains("fluid", Tag.TAG_STRING) && !entry.contains("item"), "Invalid fluid rule");
                ResourceLocation id = ResourceLocation.tryParse(entry.getString("fluid"));
                require(id != null && BuiltInRegistries.FLUID.containsKey(id)
                        && BuiltInRegistries.FLUID.get(id) != Fluids.EMPTY, "Unknown fluid");
                rules.set(slot, FilterState.Rule.fluid(id.toString()));
            } else {
                require(entry.contains("item", Tag.TAG_COMPOUND) && !entry.contains("fluid"), "Invalid item rule");
                CompoundTag item = entry.getCompound("item").copy();
                // Accept the ordinary compound representation losslessly as well as our SNBT
                // form. Normalize only a copy, before the platform's RegistryOps conversion.
                FilterItemIdentities.CUSTOM_DATA_COMPONENTS.keySet().forEach(id -> {
                    if (item.getCompound("components").get(id) instanceof CompoundTag custom) {
                        item.getCompound("components").putString(id,
                                new net.minecraft.nbt.StringTagVisitor().visit(custom));
                    }
                });
                // ItemStack's optional fields are lenient: reject explicit invalid data rather
                // than silently replacing a malformed count or component patch with defaults.
                require(!item.contains("count") || item.contains("count", Tag.TAG_INT)
                        && item.getInt("count") == 1, "Ghost sample must have count one");
                if (item.contains("components")) {
                    require(item.contains("components", Tag.TAG_COMPOUND), "Invalid ghost components");
                    net.minecraft.core.component.DataComponentPatch.CODEC.parse(
                            registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), item.get("components"))
                            .getOrThrow(message -> new IllegalArgumentException("Invalid ghost components: " + message));
                }
                ItemStack sample = ItemStack.parse(registries, item)
                        .orElseThrow(() -> new IllegalArgumentException("Invalid ghost sample"));
                require(!sample.isEmpty() && sample.getCount() == 1, "Ghost sample must have count one");
                FilterState.ItemIdentity identity = FilterItemIdentities.of(sample, registries)
                        .orElseThrow(() -> new IllegalArgumentException("Invalid ghost identity"));
                rules.set(slot, new FilterState.Rule(mode, identity, ""));
                samples.set(slot, sample.copy());
            }
        }
        FilterState staged = new FilterState(profile);
        staged.replace(tag.getBoolean("inverted"), prefix, rules);
        return new Snapshot(staged.inverted(), staged.prefix(), staged.rules(), samples, front, second);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalArgumentException(message);
    }
}
