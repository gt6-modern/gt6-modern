// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/**
 * B04 authorized tape partial-stage implementation.
 *
 * <p>Maps the six legacy standalone multi-item tape registry IDs onto an immutable
 * {@link Profile} and provides read/write access to the per-stack remaining-uses
 * component. This adapter performs no player/world interaction, no first-use
 * behavior and no stack-size mutation beyond what the caller requests; the caller
 * is responsible for server-side gating, {@code count == 1} and {@code canEdit}.
 */
public final class DuctTapeStateAdapter {

    private DuctTapeStateAdapter() {
    }

    private static final String NS = "gt6modern";

    private static final ResourceLocation FULL_0 = ResourceLocation.fromNamespaceAndPath(NS, "standalone_multi_item_random_tools_12000");
    private static final ResourceLocation USED_0 = ResourceLocation.fromNamespaceAndPath(NS, "standalone_multi_item_random_tools_12001");
    private static final ResourceLocation FULL_1 = ResourceLocation.fromNamespaceAndPath(NS, "standalone_multi_item_random_tools_12002");
    private static final ResourceLocation USED_1 = ResourceLocation.fromNamespaceAndPath(NS, "standalone_multi_item_random_tools_12003");
    private static final ResourceLocation FULL_2 = ResourceLocation.fromNamespaceAndPath(NS, "standalone_multi_item_random_tools_12008");
    private static final ResourceLocation USED_2 = ResourceLocation.fromNamespaceAndPath(NS, "standalone_multi_item_random_tools_12009");

    public static final int CAPACITY_0 = 10000;
    public static final int CAPACITY_1 = 100000;
    public static final int CAPACITY_2 = 10000000;

    /**
     * Immutable tape profile pairing a full and a used registered item id with the
     * capacity and quality of that tier.
     */
    public record Profile(ResourceLocation fullId, ResourceLocation usedId, int capacity, int quality) {
        public Profile {
            if (fullId == null) throw new IllegalArgumentException("fullId must not be null");
            if (usedId == null) throw new IllegalArgumentException("usedId must not be null");
            if (capacity <= 0) throw new IllegalArgumentException("capacity must be positive: " + capacity);
        }
    }

    public static final Profile PROFILE_0 = new Profile(FULL_0, USED_0, CAPACITY_0, 0);
    public static final Profile PROFILE_1 = new Profile(FULL_1, USED_1, CAPACITY_1, 1);
    public static final Profile PROFILE_2 = new Profile(FULL_2, USED_2, CAPACITY_2, 2);

    private static final Profile[] PROFILES = { PROFILE_0, PROFILE_1, PROFILE_2 };

    /**
     * Resolves the profile carried by the given stack, based on its registered item id.
     * The stack count is not considered here.
     */
    public static Optional<Profile> profile(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return Optional.empty();
        ResourceLocation id = itemId(stack);
        if (id == null) return Optional.empty();
        return profileForId(id);
    }

    /** Returns the profile for an exact registered full or used id, if known. */
    public static Optional<Profile> profileForId(ResourceLocation id) {
        if (id == null) return Optional.empty();
        for (Profile profile : PROFILES) {
            if (profile.fullId().equals(id) || profile.usedId().equals(id)) return Optional.of(profile);
        }
        return Optional.empty();
    }

    /** True when the given id is one of the six known full/used registry ids. */
    public static boolean matchesExactProfile(ResourceLocation id) {
        return profileForId(id).isPresent();
    }

    /** True when the given stack's item is one of the six known registry items. */
    public static boolean matchesExactProfile(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        ResourceLocation id = itemId(stack);
        return id != null && matchesExactProfile(id);
    }

    /**
     * Remaining uses for the given stack. A full stack always reports its profile
     * capacity; a used stack reports the stored integer component, or 0 when absent.
     * Vanilla damage is never used to infer remaining uses.
     */
    public static int remaining(ItemStack stack) {
        Optional<Profile> profile = profile(stack);
        if (profile.isEmpty()) return 0;
        Profile p = profile.get();
        ResourceLocation id = itemId(stack);
        if (id == null) return 0;
        if (p.fullId().equals(id)) return p.capacity();
        Integer stored = stack.get(Gt6DataComponents.TAPE_REMAINING.get());
        if (stored == null) return 0;
        if (stored < 0 || stored > p.capacity()) {
            throw new IllegalStateException(
                "tape remaining out of range for " + p.usedId() + ": " + stored + " (capacity " + p.capacity() + ")");
        }
        return stored;
    }

    /**
     * Prepares a stack for tape use.
     *
     * <ul>
     *   <li>{@code count != 1} or unknown item → returned unchanged.</li>
     *   <li>Known full item at {@code count == 1} → a transmuted copy onto the registered
     *       used item preserving the component patch and count, with the remaining
     *       component set to the profile capacity.</li>
     *   <li>Known used item at {@code count == 1} → the same live stack, without
     *       gratuitous copying or refilling.</li>
     * </ul>
     */
    public static ItemStack initializeForUse(ItemStack stack) {
        if (stack == null || stack.getCount() != 1) return stack;
        Optional<Profile> profile = profile(stack);
        if (profile.isEmpty()) return stack;
        Profile p = profile.get();
        ResourceLocation id = itemId(stack);
        if (id == null) return stack;

        if (p.usedId().equals(id)) {
            return stack;
        }
        if (p.fullId().equals(id)) {
            Item usedItem = resolveRegisteredUsed(p.usedId());
            ItemStack transmuted = stack.transmuteCopy(usedItem);
            transmuted.set(Gt6DataComponents.TAPE_REMAINING.get(), p.capacity());
            return transmuted;
        }
        return stack;
    }

    /**
     * Writes the remaining-uses component for a known used stack.
     *
     * <p>The value must be within {@code [0, profile.capacity]} for the stack's profile;
     * a positive value is stored, and a value of 0 removes the component. The stack is
     * never shrunk here; the caller is responsible for consuming an exhausted stack.
     */
    public static void writeRemaining(ItemStack stack, int value) {
        if (stack == null || stack.isEmpty()) return;
        Optional<Profile> profile = profile(stack);
        if (profile.isEmpty()) return;
        Profile p = profile.get();
        ResourceLocation id = itemId(stack);
        if (id == null || !p.usedId().equals(id)) return;
        if (value < 0 || value > p.capacity()) {
            throw new IllegalArgumentException(
                "tape remaining out of range for " + p.usedId() + ": " + value + " (capacity " + p.capacity() + ")");
        }
        if (value > 0) {
            stack.set(Gt6DataComponents.TAPE_REMAINING.get(), value);
        } else {
            stack.remove(Gt6DataComponents.TAPE_REMAINING.get());
        }
    }

    /** The registered item id of the stack, or {@code null} when unregistered/empty. */
    private static ResourceLocation itemId(ItemStack stack) {
        Item item = stack.getItem();
        if (item == null) return null;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (id == null) return null;
        return id;
    }

    /**
     * Resolves a registered used item id to its live {@link Item}, throwing rather than
     * silently falling back to air when the registration is missing.
     */
    private static Item resolveRegisteredUsed(ResourceLocation usedId) {
        Item item = BuiltInRegistries.ITEM.get(usedId);
        if (item == null || item == net.minecraft.world.item.Items.AIR) {
            throw new IllegalStateException("Used tape item not registered: " + usedId);
        }
        return item;
    }


}
