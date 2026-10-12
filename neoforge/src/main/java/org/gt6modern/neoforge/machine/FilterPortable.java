// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.filter.FilterProfile;

/** A dropped Filter carries only source configuration/inversion, never endpoint inventory or facings. */
public final class FilterPortable {
    public static final String ROOT_KEY = "gt6modern_filter";

    private FilterPortable() { }

    public static List<ItemStack> decorateDrops(List<ItemStack> original, Item expected, FilterRuntime runtime,
            HolderLookup.Provider registries) {
        List<ItemStack> result = new ArrayList<>(original.stream().map(ItemStack::copy).toList());
        for (int i = 0; i < result.size(); i++) {
            ItemStack stack = result.get(i);
            if (stack.isEmpty() || stack.getItem() != expected || stack.getCount() != 1) continue;
            ItemStack copy = stack.copy();
            CompoundTag envelope = new CompoundTag();
            envelope.putInt("schema", 1);
            envelope.putString("machine_id", runtime.host().entry().id().toString());
            envelope.put("configuration", FilterStateCodec.save(runtime, registries, false));
            CompoundTag custom = copy.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            custom.put(ROOT_KEY, envelope);
            copy.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
            result.set(i, copy);
            break;
        }
        return List.copyOf(result);
    }

    public static Optional<CompoundTag> read(ItemStack stack, Item expected, MachineCatalogEntry entry,
            HolderLookup.Provider registries) {
        FilterProfile profile = FilterProfile.of(entry);
        if (profile == null || stack.isEmpty() || stack.getItem() != expected) {
            throw new IllegalArgumentException("Wrong portable Filter item");
        }
        CompoundTag custom = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!custom.contains(ROOT_KEY)) return Optional.empty();
        if (!custom.contains(ROOT_KEY, Tag.TAG_COMPOUND)) throw new IllegalArgumentException("Invalid Filter envelope");
        CompoundTag envelope = custom.getCompound(ROOT_KEY);
        if (!envelope.contains("schema", Tag.TAG_INT) || envelope.getInt("schema") != 1
                || !envelope.contains("machine_id", Tag.TAG_STRING)
                || !envelope.getString("machine_id").equals(entry.id().toString())
                || !envelope.contains("configuration", Tag.TAG_COMPOUND)) {
            throw new IllegalArgumentException("Invalid portable Filter schema or identity");
        }
        CompoundTag configuration = envelope.getCompound("configuration");
        FilterStateCodec.load(configuration, profile, registries, Direction.NORTH, Direction.SOUTH, false);
        return Optional.of(configuration.copy());
    }
}
