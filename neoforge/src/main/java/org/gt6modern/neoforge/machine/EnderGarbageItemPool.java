// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Objects;

/**
 * Platform-wide compact item-only garbage pool.
 *
 * Identity is item + full components (legacy item+fullNBT merge). Quantity is a
 * separate saturated int (INT_MAX clamp, not lossless long). One global pool per
 * world root, shared across all dimensions via the overworld DataStorage.
 *
 * Schema version 1: list of { item: <ItemStack count=1>, quantity: <int> }.
 * Zero-count entries are retained only during runtime for stable slot indexes; reloads compact them away.
 */
public final class EnderGarbageItemPool extends SavedData implements IItemHandler {

    public static final String DATA_ID = "gt6modern_ender_garbage_item_pool";
    public static final int SCHEMA_VERSION = 1;

    private static final String KEY_VERSION = "version";
    private static final String KEY_ENTRIES = "entries";
    private static final String KEY_ITEM = "item";
    private static final String KEY_QUANTITY = "quantity";

    /** Exact source debug / garbage-blacklist IDs. */
    private static final ResourceLocation[] SOURCE_DEBUG_IDS = new ResourceLocation[] {
            ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_9001"),
            ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_9998"),
            ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_9999"),
            ResourceLocation.parse("gt6modern:machine/storage_item/32710")
    };

    /** Internal stable-slot entry. Template always count == 1. */
    private static final class Entry {
        ItemStack template;
        int quantity;

        Entry(ItemStack template, int quantity) {
            this.template = template;
            this.quantity = quantity;
        }
    }

    private final List<Entry> entries = new ArrayList<>();

    /** Bit i set iff entries.get(i).quantity > 0; runtime-only, never serialized. */
    private final BitSet nonEmptySlots = new BitSet();

    /** Reentrancy guard for shared synchronous transfer; transient, never serialized. */
    private boolean transferring;

    /** Public constructor for FML / test instantiation. */
    public EnderGarbageItemPool() {
    }

    /**
     * Returns the next slot index at or after {@code fromInclusive} whose entry has positive
     * quantity, or -1 if none exists.
     */
    int nextNonEmptySlot(int fromInclusive) {
        return nonEmptySlots.nextSetBit(fromInclusive);
    }

    /** Same overworld-backed instance for every dimension. */
    public static EnderGarbageItemPool get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(EnderGarbageItemPool::new, EnderGarbageItemPool::load),
                DATA_ID);
    }

    public static EnderGarbageItemPool load(CompoundTag tag, HolderLookup.Provider registries) {
        EnderGarbageItemPool pool = new EnderGarbageItemPool();
        if (!tag.contains(KEY_VERSION, Tag.TAG_INT) || tag.getInt(KEY_VERSION) != SCHEMA_VERSION) {
            return pool;
        }
        ListTag list = tag.getList(KEY_ENTRIES, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entryTag = list.getCompound(i);
            int quantity = entryTag.getInt(KEY_QUANTITY);
            if (quantity <= 0) {
                continue;
            }
            if (!entryTag.contains(KEY_ITEM, Tag.TAG_COMPOUND)) {
                continue;
            }
            ItemStack parsed = ItemStack.parseOptional(registries, entryTag.getCompound(KEY_ITEM));
            if (parsed.isEmpty()) {
                continue;
            }
            if (isSourceDebugItem(parsed)) {
                continue;
            }
            int slot = pool.entries.size();
            pool.entries.add(new Entry(parsed.copyWithCount(1), quantity));
            pool.nonEmptySlots.set(slot);
        }
        return pool;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt(KEY_VERSION, SCHEMA_VERSION);
        ListTag list = new ListTag();
        for (Entry entry : entries) {
            CompoundTag entryTag = new CompoundTag();
            Tag itemTag = entry.template.saveOptional(registries);
            entryTag.put(KEY_ITEM, itemTag);
            entryTag.putInt(KEY_QUANTITY, entry.quantity);
            list.add(entryTag);
        }
        tag.put(KEY_ENTRIES, list);
        return tag;
    }

    /** Blacklist predicate shared by insert rejection and removal skip. */
    public static boolean isSourceDebugItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null) {
            return false;
        }
        for (ResourceLocation blocked : SOURCE_DEBUG_IDS) {
            if (blocked.equals(id)) {
                return true;
            }
        }
        return false;
    }

    private static boolean sameIdentity(ItemStack a, ItemStack b) {
        return ItemStack.isSameItemSameComponents(a, b);
    }

    private int findSlot(ItemStack template) {
        for (int i = 0; i < entries.size(); i++) {
            if (sameIdentity(entries.get(i).template, template)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Deposit surplus into the pool. Nonpositive counts and exact blacklisted
     * items are ignored (source-aligned). Never mutates the supplied stack.
     *
     * @return true if any quantity was actually added.
     */
    public boolean deposit(ItemStack stack, int count) {
        if (stack == null || stack.isEmpty() || count <= 0) {
            return false;
        }
        if (isSourceDebugItem(stack)) {
            return false;
        }

        ItemStack template = stack.copyWithCount(1);
        int slot = findSlot(template);
        if (slot < 0) {
            int newSlot = entries.size();
            entries.add(new Entry(template, count));
            nonEmptySlots.set(newSlot);
            setDirty();
            return true;
        }

        Entry entry = entries.get(slot);
        long merged = (long) entry.quantity + (long) count;
        int clamped = merged >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) merged;
        if (clamped == entry.quantity) {
            return false;
        }
        entry.quantity = clamped;
        if (entry.quantity > 0) {
            nonEmptySlots.set(slot);
        }
        setDirty();
        return true;
    }

    /** Conveyor admission: exact accepted count, without the legacy saturating deposit loss. */
    public int depositAccepted(ItemStack stack, int count, boolean simulate) {
        if (stack == null || stack.isEmpty() || count <= 0 || isSourceDebugItem(stack)) return 0;
        int slot = findSlot(stack);
        int present = slot < 0 ? 0 : entries.get(slot).quantity;
        int accepted = Math.min(count, Integer.MAX_VALUE - present);
        if (accepted > 0 && !simulate) deposit(stack, accepted);
        return accepted;
    }

    /** Test/debug inspection: quantity currently recorded in a stable slot. */
    public int getQuantityInSlot(int slot) {
        if (slot < 0 || slot >= entries.size()) {
            return 0;
        }
        return entries.get(slot).quantity;
    }

    // ---- IItemHandler (dump side) ----

    @Override
    public int getSlots() {
        return entries.size();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (slot < 0 || slot >= entries.size()) {
            return ItemStack.EMPTY;
        }
        Entry entry = entries.get(slot);
        if (entry.quantity <= 0) {
            return ItemStack.EMPTY;
        }
        int display = Math.min(entry.quantity, entry.template.getMaxStackSize());
        return entry.template.copyWithCount(display);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return stack == null ? ItemStack.EMPTY : stack.copy();
    }

    /**
     * Shared synchronous transfer guard. Offers a detached copy to the caller
     * supplied accept callback, then debits the pool exactly once by the
     * accepted count. While the callback runs, any extractItem (simulate or
     * actual) returns EMPTY so a reentrant external extract cannot debit the
     * same slot before the internal debit happens.
     *
     * @return accepted count, or 0 if transferring, invalid, empty or nonpositive.
     */
    public int transfer(int slot, int requested, java.util.function.ToIntFunction<ItemStack> accept) {
        if (transferring) {
            return 0;
        }
        if (accept == null || slot < 0 || slot >= entries.size() || requested <= 0) {
            return 0;
        }
        Entry entry = entries.get(slot);
        if (entry.quantity <= 0) {
            return 0;
        }
        int offerCount = Math.min(Math.min(requested, 64), entry.quantity);
        if (offerCount <= 0) {
            return 0;
        }
        ItemStack offer = entry.template.copyWithCount(offerCount);
        transferring = true;
        try {
            int accepted = accept.applyAsInt(offer);
            if (accepted < 0 || accepted > offerCount) {
                throw new IllegalStateException("transfer accept returned " + accepted + " outside [0, " + offerCount + "]");
            }
            if (accepted > 0) {
                entry.quantity -= accepted;
                setDirty();
            }
            if (entry.quantity > 0) {
                nonEmptySlots.set(slot);
            } else {
                nonEmptySlots.clear(slot);
            }
            return accepted;
        } finally {
            transferring = false;
        }
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (transferring) {
            return ItemStack.EMPTY;
        }
        if (slot < 0 || slot >= entries.size() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        Entry entry = entries.get(slot);
        if (entry.quantity <= 0) {
            return ItemStack.EMPTY;
        }
        int nativeMax = entry.template.getMaxStackSize();
        int taken = Math.min(Math.min(amount, nativeMax), entry.quantity);
        if (taken <= 0) {
            return ItemStack.EMPTY;
        }
        if (!simulate) {
            entry.quantity -= taken;
            if (entry.quantity > 0) {
                nonEmptySlots.set(slot);
            } else {
                nonEmptySlots.clear(slot);
            }
            setDirty();
        }
        return entry.template.copyWithCount(taken);
    }

    @Override
    public int getSlotLimit(int slot) {
        if (slot < 0 || slot >= entries.size()) {
            return 0;
        }
        return entries.get(slot).template.getMaxStackSize();
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return false;
    }
}
