// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Exact legacy spray identities; invalid or absent used-can charge never becomes a refill. */
public final class ConstructionFoamSprayState {
    public static final int CAPACITY = 2560, COST = 10;
    public static final String KEY = "gt6modern_construction_spray";
    private static final String PREFIX = "standalone_multi_item_random_tools_";
    public enum Action { APPLY, HARDEN, REMOVE }
    public record Profile(int fullId, int color, boolean owned, Action action) {}
    private ConstructionFoamSprayState() {}

    public static Optional<Profile> profile(ResourceLocation id) {
        if (!"gt6modern".equals(id.getNamespace()) || !id.getPath().startsWith(PREFIX)) return Optional.empty();
        int number;
        try { number = Integer.parseInt(id.getPath().substring(PREFIX.length())); }
        catch (NumberFormatException invalid) { return Optional.empty(); }
        if (!id.getPath().equals(PREFIX + number)) return Optional.empty();
        if (number >= 1100 && number <= 1163) {
            int full = number & ~1;
            return Optional.of(new Profile(full, ((full - 1100) % 32) / 2, full >= 1132, Action.APPLY));
        }
        if (number == 1196 || number == 1197) return Optional.of(new Profile(1196, 0, false, Action.REMOVE));
        if (number == 1198 || number == 1199) return Optional.of(new Profile(1198, 0, false, Action.HARDEN));
        return Optional.empty();
    }

    public static Optional<Profile> profile(ItemStack stack) {
        return stack.isEmpty() ? Optional.empty() : profile(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    public static ResourceLocation id(int number) { return ResourceLocation.fromNamespaceAndPath("gt6modern", PREFIX + number); }

    public static int remaining(ItemStack stack) {
        var profile = profile(stack);
        if (profile.isEmpty()) return 0;
        CompoundTag custom = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!custom.contains(KEY)) return BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(id(profile.get().fullId())) ? CAPACITY : 0;
        if (!custom.contains(KEY, Tag.TAG_COMPOUND)) return 0;
        CompoundTag data = custom.getCompound(KEY);
        if (!data.contains("schema", Tag.TAG_INT) || data.getInt("schema") != 1
                || !data.contains("remaining", Tag.TAG_INT)) return 0;
        int value = data.getInt("remaining");
        return value >= 0 && value <= CAPACITY ? value : 0;
    }

    /** Prepare the replacement before the target mutates. Failure leaves the original stack untouched. */
    public static ItemStack afterUse(ItemStack stack) {
        var profile = profile(stack).orElseThrow();
        int remaining = remaining(stack);
        if (stack.getCount() != 1 || remaining < COST) return ItemStack.EMPTY;
        int next = remaining - COST;
        ItemStack result = stack.transmuteCopy(BuiltInRegistries.ITEM.get(id(next == 0 ? 999 : profile.fullId() + 1)), 1);
        if (result.isEmpty()) return ItemStack.EMPTY;
        CompoundTag custom = result.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        custom.remove(KEY);
        if (next > 0) {
            CompoundTag charge = new CompoundTag(); charge.putInt("schema", 1); charge.putInt("remaining", next);
            custom.put(KEY, charge);
        }
        if (custom.isEmpty()) result.remove(DataComponents.CUSTOM_DATA);
        else result.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
        return result;
    }
}
