// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.KeyLockedSafeState;
import org.gt6modern.neoforge.item.DungeonKeyItem;

/**
 * Fifteen ordinary slots behind the source opened gate. This Container is menu-only:
 * the owning BlockEntity does not implement Container and exposes no automation handler.
 * Slot contents, key and opened state belong to versioned world state, never the dropped safe item.
 */
public final class CatalogKeyLockedSafeRuntime implements Container {
    public static final int SLOT_COUNT = KeyLockedSafeState.SLOT_COUNT;
    public static final int SLOT_LIMIT = KeyLockedSafeState.SLOT_LIMIT;
    private static final int SCHEMA_VERSION = 1;
    private final KeyLockedSafeState lock = new KeyLockedSafeState();
    private final NonNullList<ItemStack> stacks = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private final Runnable changed;
    private final Predicate<Player> validPlayer;
    private boolean removed;
    private Tag unreadableWorldState;

    /** validPlayer must check the authoritative server, current loaded host, distance and world protection. */
    public CatalogKeyLockedSafeRuntime(Runnable changed, Predicate<Player> validPlayer) {
        this.changed = Objects.requireNonNull(changed, "changed");
        this.validPlayer = Objects.requireNonNull(validPlayer, "validPlayer");
    }

    /** Only the 60 source Key Locked Safe registrations belong to this runtime. */
    public static boolean handles(MachineCatalogEntry entry) {
        if (entry == null || !"MultiTileEntitySafeKeyLocked".equals(entry.legacyClass())
                || entry.legacyId() < 3000 || entry.legacyId() > 3059) return false;
        String tail = entry.legacyId() == 3000 ? "3000180" : Integer.toString(entry.legacyId());
        return entry.id().toString().equals("gt6modern:machine/storage_item/" + tail);
    }

    /** Keep old legitimate stacks intact; only newly introduced identities use source max16. */
    public static int maxItemStack(MachineCatalogEntry entry) {
        if (!handles(entry)) throw new IllegalArgumentException("Not a Key Locked Safe");
        return entry.legacyId() == 3000 ? 64 : 16;
    }

    public long keyId() { return lock.keyId(); }
    public boolean opened() { return lock.opened(); }
    /** Opaque lock/inventory state must survive every ordinary destructive entry point. */
    boolean hasUnreadableWorldState() { return unreadableWorldState != null; }

    private boolean canUseHost(Player player) {
        return !removed && unreadableWorldState == null && player != null && validPlayer.test(player);
    }

    /** Key dispatch must run before the ordinary opened gate, on any face. */
    public boolean useKey(Player player, ItemStack stack, LongSupplier freshKey) {
        if (!canUseHost(player) || stack.isEmpty() || !(stack.getItem() instanceof DungeonKeyItem)) return false;
        long offered = DungeonKeyItem.getKeyId(stack);
        if (offered == 0) {
            if (keyId() != 0) {
                if (!lock.canCloneKey()) return false;
                DungeonKeyItem.setKeyId(stack, keyId());
                return true; // A clone does not toggle the safe.
            }
            offered = freshKey.getAsLong();
            if (offered == 0) offered = 1;
            DungeonKeyItem.setKeyId(stack, offered);
        }
        if (!lock.useKey(offered)) return false;
        setChanged();
        return true;
    }

    public boolean allowInteraction(Player player) { return canUseHost(player) && opened(); }

    /** Rechecked for every menu mutation, including when another player has just locked it. */
    @Override public boolean stillValid(Player player) { return allowInteraction(player); }

    @Override public int getContainerSize() { return SLOT_COUNT; }
    @Override public int getMaxStackSize() { return SLOT_LIMIT; }
    @Override public int getMaxStackSize(ItemStack stack) {
        return Math.min(SLOT_LIMIT, Objects.requireNonNull(stack, "stack").getMaxStackSize());
    }
    @Override public boolean isEmpty() { return stacks.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { validateSlot(slot); return stacks.get(slot); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { validateSlot(slot); return true; }
    @Override public void setChanged() { changed.run(); }

    @Override public void setItem(int slot, ItemStack stack) {
        validateSlot(slot);
        Objects.requireNonNull(stack, "stack");
        if (!stack.isEmpty() && stack.getCount() > getMaxStackSize(stack)) {
            throw new IllegalArgumentException("Key Locked Safe stack exceeds slot limit at " + slot);
        }
        stacks.set(slot, stack.copy());
        setChanged();
    }

    @Override public ItemStack removeItem(int slot, int amount) {
        validateSlot(slot);
        if (amount <= 0 || stacks.get(slot).isEmpty()) return ItemStack.EMPTY;
        ItemStack removed = stacks.get(slot).split(amount);
        if (stacks.get(slot).isEmpty()) stacks.set(slot, ItemStack.EMPTY);
        if (!removed.isEmpty()) setChanged();
        return removed;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) {
        validateSlot(slot);
        ItemStack removed = stacks.get(slot);
        stacks.set(slot, ItemStack.EMPTY);
        return removed;
    }

    @Override public void clearContent() {
        if (!isEmpty()) {
            stacks.replaceAll(stack -> ItemStack.EMPTY);
            setChanged();
        }
    }

    /** A corrupt saved lock/slot payload survives resave without becoming accessible. */
    public void restoreWorldState(Tag saved, HolderLookup.Provider registries) {
        if (saved == null) {
            // A validated legacy generic-shell envelope explicitly has no safe state.
            // Loading into an existing host must replace its state, not retain old contents.
            stacks.replaceAll(stack -> ItemStack.EMPTY);
            lock.load(0, false);
            unreadableWorldState = null;
            setChanged();
            return;
        }
        try {
            if (!(saved instanceof CompoundTag compound)) throw new IllegalArgumentException("Invalid safe state");
            load(compound, registries);
            unreadableWorldState = null;
        } catch (IllegalArgumentException malformed) {
            unreadableWorldState = saved.copy();
        }
    }

    public Tag saveWorldState(HolderLookup.Provider registries) {
        return unreadableWorldState == null ? save(registries) : unreadableWorldState.copy();
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag result = new CompoundTag();
        result.putInt("schema_version", SCHEMA_VERSION);
        result.putInt("size", SLOT_COUNT);
        result.putLong("key_id", keyId());
        result.putBoolean("opened", opened());
        ListTag items = new ListTag();
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            if (stacks.get(slot).isEmpty()) continue;
            CompoundTag item = new CompoundTag();
            item.putInt("Slot", slot);
            items.add(stacks.get(slot).save(registries, item));
        }
        result.put("Items", items);
        return result;
    }

    /** Parse everything before replacing live contents or the lock. Malformed data must not unlock a safe. */
    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        if (tag == null || !tag.contains("schema_version", Tag.TAG_INT)
                || tag.getInt("schema_version") != SCHEMA_VERSION
                || !tag.contains("size", Tag.TAG_INT) || tag.getInt("size") != SLOT_COUNT) {
            throw new IllegalArgumentException("Unsupported Key Locked Safe schema or slot count");
        }
        if (!tag.contains("key_id", Tag.TAG_LONG) || !tag.contains("opened", Tag.TAG_BYTE)) {
            throw new IllegalArgumentException("Malformed Key Locked Safe lock");
        }
        long key = tag.getLong("key_id");
        boolean opened = tag.getBoolean("opened");
        if (key == 0 && opened) throw new IllegalArgumentException("Unbound Key Locked Safe cannot be opened");
        if (!(tag.get("Items") instanceof ListTag items)
                || !items.isEmpty() && items.getElementType() != Tag.TAG_COMPOUND) {
            throw new IllegalArgumentException("Malformed Key Locked Safe item list");
        }
        NonNullList<ItemStack> draft = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
        for (int index = 0; index < items.size(); index++) {
            CompoundTag item = items.getCompound(index);
            if (!item.contains("Slot", Tag.TAG_INT)) throw new IllegalArgumentException("Missing safe slot");
            int slot = item.getInt("Slot");
            if (slot < 0 || slot >= SLOT_COUNT || !draft.get(slot).isEmpty()) {
                throw new IllegalArgumentException("Invalid or repeated safe slot: " + slot);
            }
            // ItemStack's count codec defaults malformed values to one. Reject a present
            // invalid count before decoding; absent count retains Minecraft's legal default.
            if (item.contains("count") && (!item.contains("count", Tag.TAG_INT)
                    || item.getInt("count") < 1 || item.getInt("count") > 99)) {
                throw new IllegalArgumentException("Malformed safe item count at slot " + slot);
            }
            // ItemStack.parse accepts partial component patches. A paid inventory must
            // retain the complete original payload instead of silently dropping bad components.
            ItemStack stack = ItemStack.CODEC.parse(registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), item)
                .result().orElseThrow(() -> new IllegalArgumentException("Malformed safe item at slot " + slot));
            if (stack.isEmpty() || stack.getCount() > getMaxStackSize(stack)) {
                throw new IllegalArgumentException("Invalid safe item count at slot " + slot);
            }
            draft.set(slot, stack);
        }
        for (int slot = 0; slot < SLOT_COUNT; slot++) stacks.set(slot, draft.get(slot));
        lock.load(key, opened);
        setChanged();
    }

    /**
     * Normal removal and source explosion removal scatter the same contents, once.
     * Safe.onExploded bypasses the base inventory's random trash step; it does not erase slots.
     */
    public List<ItemStack> takeContentsForRemoval() {
        removed = true;
        List<ItemStack> result = new ArrayList<>();
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            if (stacks.get(slot).isEmpty()) continue;
            result.add(stacks.get(slot));
            stacks.set(slot, ItemStack.EMPTY);
        }
        if (!result.isEmpty()) setChanged();
        return result;
    }

    private static void validateSlot(int slot) {
        if (slot < 0 || slot >= SLOT_COUNT) throw new IndexOutOfBoundsException("Safe slot " + slot);
    }
}
