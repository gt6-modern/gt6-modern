// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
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
import org.gt6modern.core.machine.MechanicalSafeState;

/**
 * Fifteen ordinary slots behind the source owner gate. This Container is menu-only:
 * the owning BlockEntity does not implement Container and exposes no automation handler.
 * Slot contents and owner belong to versioned world state, never the dropped safe item.
 */
public final class CatalogMechanicalSafeRuntime implements Container {
    public static final int SLOT_COUNT = MechanicalSafeState.SLOT_COUNT;
    public static final int SLOT_LIMIT = MechanicalSafeState.SLOT_LIMIT;
    private static final int SCHEMA_VERSION = 1;
    private final MechanicalSafeState ownership = new MechanicalSafeState();
    private final NonNullList<ItemStack> stacks = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private final Runnable changed;
    private final Predicate<Player> validPlayer;
    private boolean removed;
    private Tag unreadableWorldState;

    /** validPlayer must check the authoritative server, current loaded host, distance and world protection. */
    public CatalogMechanicalSafeRuntime(Runnable changed, Predicate<Player> validPlayer) {
        this.changed = Objects.requireNonNull(changed, "changed");
        this.validPlayer = Objects.requireNonNull(validPlayer, "validPlayer");
    }

    /** The 60 mechanical registrations are a separate contract from Key Locked Safe. */
    public static boolean handles(MachineCatalogEntry entry) {
        if (entry == null || !"MultiTileEntitySafeMechanical".equals(entry.legacyClass())
                || entry.legacyId() < 2000 || entry.legacyId() > 2059) return false;
        String tail = entry.legacyId() == 2000 ? "2000179" : Integer.toString(entry.legacyId());
        return entry.id().toString().equals("gt6modern:machine/storage_item/" + tail);
    }

    /** Keep old legitimate stacks intact; only newly introduced identities use source max16. */
    public static int maxItemStack(MachineCatalogEntry entry) {
        if (!handles(entry)) throw new IllegalArgumentException("Not a Mechanical Safe");
        return entry.legacyId() == 2000 ? 64 : 16;
    }

    public UUID owner() { return ownership.owner(); }

    boolean hasUnreadableWorldState() { return unreadableWorldState != null; }

    /** Called only for actual server actions, including the first side/cover/mining interaction. */
    public boolean allowInteraction(Player player) {
        if (removed || unreadableWorldState != null || player == null || !validPlayer.test(player)) return false;
        UUID previous = owner();
        boolean allowed = ownership.allowInteraction(player.getUUID());
        if (!Objects.equals(previous, owner())) setChanged();
        return allowed;
    }

    public void placedBy(Player player) {
        if (player != null && player.isShiftKeyDown()) allowInteraction(player);
    }

    /** Menu validation is a read. It must not claim ownership or revive an unloaded/replaced host. */
    @Override public boolean stillValid(Player player) {
        return !removed && unreadableWorldState == null && player != null && validPlayer.test(player) && ownership.permits(player.getUUID());
    }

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
            throw new IllegalArgumentException("Mechanical Safe stack exceeds slot limit at " + slot);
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

    /** A corrupt saved owner/slot payload must survive resave without becoming an unowned safe. */
    public void restoreWorldState(Tag saved, HolderLookup.Provider registries) {
        if (saved == null) return;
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
        if (owner() != null) result.putUUID("owner", owner());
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

    /** Parse everything before replacing live contents or owner. Malformed owner data must not unlock a safe. */
    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        if (tag == null || !tag.contains("schema_version", Tag.TAG_INT)
                || tag.getInt("schema_version") != SCHEMA_VERSION
                || !tag.contains("size", Tag.TAG_INT) || tag.getInt("size") != SLOT_COUNT) {
            throw new IllegalArgumentException("Unsupported Mechanical Safe schema or slot count");
        }
        UUID owner = null;
        if (tag.contains("owner")) {
            if (!tag.hasUUID("owner")) throw new IllegalArgumentException("Malformed Mechanical Safe owner");
            owner = tag.getUUID("owner");
        }
        if (!(tag.get("Items") instanceof ListTag items)
                || !items.isEmpty() && items.getElementType() != Tag.TAG_COMPOUND) {
            throw new IllegalArgumentException("Malformed Mechanical Safe item list");
        }
        NonNullList<ItemStack> draft = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
        for (int index = 0; index < items.size(); index++) {
            CompoundTag item = items.getCompound(index);
            if (!item.contains("Slot", Tag.TAG_INT)) throw new IllegalArgumentException("Missing safe slot");
            int slot = item.getInt("Slot");
            if (slot < 0 || slot >= SLOT_COUNT || !draft.get(slot).isEmpty()) {
                throw new IllegalArgumentException("Invalid or repeated safe slot: " + slot);
            }
            ItemStack stack = ItemStack.parse(registries, item).orElseThrow(
                () -> new IllegalArgumentException("Malformed safe item at slot " + slot));
            if (stack.isEmpty() || stack.getCount() > getMaxStackSize(stack)) {
                throw new IllegalArgumentException("Invalid safe item count at slot " + slot);
            }
            draft.set(slot, stack);
        }
        for (int slot = 0; slot < SLOT_COUNT; slot++) stacks.set(slot, draft.get(slot));
        ownership.loadOwner(owner);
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
