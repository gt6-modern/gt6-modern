// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.machine.MachineCatalogEntry;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Shared inventory runtime for the ordinary GT6 Modern Chest.
 *
 * <p>Single 54-slot backing storage shared by the vanilla {@link Container} view,
 * the NeoForge {@link IItemHandler} view and the vanilla {@link ChestMenu}. This runtime
 * is the storage half of the ordinary Chest world host: the block opens the real menu, the
 * server {@code onRemove} drops the remaining stacks via {@link #takeContentsForRemoval()},
 * and the comparator reads through {@code getRedstoneSignalFromContainer}. No loot table,
 * lid, owner system or registry mutation happens here.</p>
 *
 * <p>Slot limit is {@code min(64, ItemStack.getMaxStackSize())} including dynamic
 * {@code MAX_STACK_SIZE} data components. Legacy BlockItem stack size 16 belongs
 * only to the item and is not applied to storage.</p>
 *
 * <p>Persistence uses versioned schema {@code 1} with platform ItemStack
 * serialization so every slot and its {@code DataComponents} round-trip; no
 * legacy 1.7.10 NBT compatibility.</p>
 */
public final class CatalogChestRuntime implements Container {

    public static final int SLOT_COUNT = 54;
    public static final int SLOT_LIMIT = 64;

    private static final int SCHEMA_VERSION = 1;
    private static final String TAG_SCHEMA = "schema_version";
    private static final String TAG_SIZE = "size";
    private static final String TAG_ITEMS = "Items";
    private static final String TAG_SLOT = "Slot";

    private final NonNullList<ItemStack> stacks = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private final Runnable changed;
    private final Predicate<Player> validPlayer;
    private final java.util.function.Consumer<Player> opened;
    private final java.util.function.Consumer<Player> closed;

    private final ItemStackHandler itemHandler = new ItemStackHandler(stacks) {
        @Override
        protected void validateSlotIndex(int slot) {
            CatalogChestRuntime.validateSlotIndex(slot);
        }

        @Override
        public int getSlotLimit(int slot) {
            validateSlotIndex(slot);
            return SLOT_LIMIT;
        }

        @Override
        protected int getStackLimit(int slot, ItemStack stack) {
            Objects.requireNonNull(stack, "stack");
            return Math.min(SLOT_LIMIT, stack.getMaxStackSize());
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            validateSlotIndex(slot);
            return true;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            Objects.requireNonNull(stack, "stack");
            validateSlotIndex(slot);
            if (stack.isEmpty()) {
                return ItemStack.EMPTY;
            }
            // Work on an owned copy so the caller stack is never aliased or mutated.
            return super.insertItem(slot, stack.copy(), simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            validateSlotIndex(slot);
            if (amount <= 0) {
                return ItemStack.EMPTY;
            }
            return super.extractItem(slot, amount, simulate);
        }

        @Override
        protected void onContentsChanged(int slot) {
            CatalogChestRuntime.this.setChanged();
        }

        @Override
        public void setSize(int size) {
            throw new UnsupportedOperationException("CatalogChestRuntime has a fixed size of " + SLOT_COUNT);
        }

        @Override
        public void setStackInSlot(int slot, ItemStack stack) {
            // Route through the bounded Container setter so oversize or
            // caller-owned stacks are validated, copied and never aliased.
            CatalogChestRuntime.this.setItem(slot, stack);
        }
    };

    /**
     * @param changed callback invoked when the shared contents may have changed
     * @param validPlayer owner validity predicate, delegated verbatim by {@link #stillValid(Player)}
     */
    public CatalogChestRuntime(Runnable changed, Predicate<Player> validPlayer) {
        this(changed, validPlayer, player -> {}, player -> {});
    }

    public CatalogChestRuntime(Runnable changed, Predicate<Player> validPlayer,
            java.util.function.Consumer<Player> opened, java.util.function.Consumer<Player> closed) {
        this.opened = Objects.requireNonNull(opened, "opened");
        this.closed = Objects.requireNonNull(closed, "closed");
        this.changed = Objects.requireNonNull(changed, "changed");
        this.validPlayer = Objects.requireNonNull(validPlayer, "validPlayer");
    }

    @Override public void startOpen(Player player) { opened.accept(player); }
    @Override public void stopOpen(Player player) { closed.accept(player); }

    /** Exposes the shared 54-slot capability view. */
    public IItemHandler itemHandler() {
        return itemHandler;
    }

    /** Builds the real vanilla six-row chest menu over this runtime. */
    public ChestMenu createMenu(int menuId, Inventory playerInventory) {
        return ChestMenu.sixRows(menuId, playerInventory, this);
    }

    /**
     * Null-safe selector for the ordinary Chest host. Returns true only for a non-null
     * catalog entry whose exact {@code legacyClass} is {@code MultiTileEntityChest}, which
     * matches the 60 metal products and the unchanged reinforced-wood/loot representatives.
     * The reinforced-wood template remains unexpanded outside the metal stage.
     * This is the sole selector reused by the block, block entity, capability and item.
     */
    public static boolean handles(MachineCatalogEntry entry) {
        return entry != null && "MultiTileEntityChest".equals(entry.legacyClass());
    }

    /** Standalone L151 loot chest, deliberately outside the 180 material Chest/Locker family. */
    public static boolean isLootChest(MachineCatalogEntry entry) {
        return handles(entry) && entry.family() == org.gt6modern.core.machine.MachineFamily.STORAGE_ITEM
            && entry.id().toString().equals("gt6modern:machine/storage_item/32745")
            && entry.legacyId() == 32745 && entry.sourceLine() == 151
            && entry.materialExpression().equals("MT.Stone") && entry.materialId().equals("gt6modern:stone")
            && entry.texture().equals("lootchest");
    }

    // ------------------------------------------------------------------
    // Container view
    // ------------------------------------------------------------------

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (!stacks.get(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        validateSlotIndex(slot);
        return stacks.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        validateSlotIndex(slot);
        ItemStack present = stacks.get(slot);
        if (present.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack removed = present.split(amount);
        if (present.isEmpty()) {
            stacks.set(slot, ItemStack.EMPTY);
        }
        if (!removed.isEmpty()) {
            setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        validateSlotIndex(slot);
        ItemStack present = stacks.get(slot);
        if (present.isEmpty()) {
            return ItemStack.EMPTY;
        }
        stacks.set(slot, ItemStack.EMPTY);
        return present;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        validateSlotIndex(slot);
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty()) {
            stacks.set(slot, ItemStack.EMPTY);
            setChanged();
            return;
        }
        int limit = Math.min(SLOT_LIMIT, stack.getMaxStackSize());
        if (stack.getCount() > limit) {
            throw new IllegalArgumentException(
                    "Stack count " + stack.getCount() + " exceeds slot limit " + limit + " at slot " + slot);
        }
        stacks.set(slot, stack.copy());
        setChanged();
    }

    @Override
    public int getMaxStackSize() {
        return SLOT_LIMIT;
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        return Math.min(SLOT_LIMIT, stack.getMaxStackSize());
    }

    @Override
    public void setChanged() {
        changed.run();
    }

    /**
     * Delegates directly to the injected owner predicate. Non-null enforcement is
     * the predicate's responsibility; production receives the real player.
     */
    @Override
    public boolean stillValid(Player player) {
        return validPlayer.test(player);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        validateSlotIndex(slot);
        return true;
    }

    @Override
    public void clearContent() {
        boolean any = false;
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (!stacks.get(i).isEmpty()) {
                stacks.set(i, ItemStack.EMPTY);
                any = true;
            }
        }
        if (any) {
            setChanged();
        }
    }

    // ------------------------------------------------------------------
    // Persistence (versioned schema 1)
    // ------------------------------------------------------------------

    /**
     * Serializes the full 54-slot inventory under versioned schema {@code 1}.
     * Empty inventories are saved as an explicit empty item list.
     */
    public CompoundTag save(HolderLookup.Provider registries) {
        ListTag items = new ListTag();
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack stack = stacks.get(slot);
            if (!stack.isEmpty()) {
                CompoundTag entry = new CompoundTag();
                entry.putInt(TAG_SLOT, slot);
                items.add(stack.save(registries, entry));
            }
        }
        CompoundTag tag = new CompoundTag();
        tag.putInt(TAG_SCHEMA, SCHEMA_VERSION);
        tag.putInt(TAG_SIZE, SLOT_COUNT);
        tag.put(TAG_ITEMS, items);
        return tag;
    }

    /**
     * Loads versioned schema {@code 1} atomically. Any parse or validation
     * failure throws {@link IllegalArgumentException} and leaves the live
     * inventory, and the dirty callback, untouched. {@code Items} must be
     * present and a list; a nonempty list must be a list of compounds.
     */
    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        if (tag == null) {
            throw new IllegalArgumentException("Missing catalog chest tag");
        }
        if (!tag.contains(TAG_SCHEMA, Tag.TAG_INT) || tag.getInt(TAG_SCHEMA) != SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported catalog chest schema version");
        }
        if (!tag.contains(TAG_SIZE, Tag.TAG_INT) || tag.getInt(TAG_SIZE) != SLOT_COUNT) {
            throw new IllegalArgumentException("Unexpected catalog chest slot count");
        }
        if (!tag.contains(TAG_ITEMS, Tag.TAG_LIST)) {
            throw new IllegalArgumentException("Missing or wrongly typed catalog chest item list");
        }

        Tag rawItems = tag.get(TAG_ITEMS);
        if (!(rawItems instanceof ListTag items)) {
            throw new IllegalArgumentException("Missing or wrongly typed catalog chest item list");
        }
        // Reject nonempty lists whose element type is not compound. CompoundTag.getList
        // silently returns an empty list in that case, hiding malformed payloads.
        if (!items.isEmpty() && items.getElementType() != Tag.TAG_COMPOUND) {
            throw new IllegalArgumentException("Catalog chest item list is not compound-typed");
        }

        NonNullList<ItemStack> draft = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) {
            Tag element = items.get(i);
            if (!(element instanceof CompoundTag entry)) {
                throw new IllegalArgumentException("Non-compound entry in catalog chest item list");
            }
            if (!entry.contains(TAG_SLOT, Tag.TAG_INT)) {
                throw new IllegalArgumentException("Missing slot index in catalog chest entry");
            }
            int slot = entry.getInt(TAG_SLOT);
            if (slot < 0 || slot >= SLOT_COUNT) {
                throw new IllegalArgumentException("Slot index out of range: " + slot);
            }
            if (!draft.get(slot).isEmpty()) {
                throw new IllegalArgumentException("Duplicate slot index in catalog chest: " + slot);
            }
            ItemStack parsed = ItemStack.parse(registries, entry).orElseThrow(
                    () -> new IllegalArgumentException("Invalid item stack in catalog chest slot " + slot));
            if (parsed.isEmpty()) {
                throw new IllegalArgumentException("Empty item stack in catalog chest slot " + slot);
            }
            int limit = Math.min(SLOT_LIMIT, parsed.getMaxStackSize());
            if (parsed.getCount() > limit) {
                throw new IllegalArgumentException(
                        "Stack count " + parsed.getCount() + " exceeds slot limit " + limit + " at slot " + slot);
            }
            draft.set(slot, parsed);
        }

        for (int i = 0; i < SLOT_COUNT; i++) {
            stacks.set(i, draft.get(i));
        }
        setChanged();
    }

    // ------------------------------------------------------------------
    // Removal handoff
    // ------------------------------------------------------------------

    /**
     * Clears the inventory and returns a compact list containing each remaining
     * stack exactly once, in ascending slot order. Owning views observe the
     * cleared state through the shared backing. Repeated calls return an empty
     * list and subsequent saves are empty. No world drops, no persistent flag.
     */
    public List<ItemStack> takeContentsForRemoval() {
        List<ItemStack> taken = new ArrayList<>();
        boolean any = false;
        for (int i = 0; i < SLOT_COUNT; i++) {
            ItemStack present = stacks.get(i);
            if (!present.isEmpty()) {
                taken.add(present);
                stacks.set(i, ItemStack.EMPTY);
                any = true;
            }
        }
        if (any) {
            setChanged();
        }
        return taken;
    }

    // ------------------------------------------------------------------
    // Internals
    // ------------------------------------------------------------------

    private static void validateSlotIndex(int slot) {
        if (slot < 0 || slot >= SLOT_COUNT) {
            throw new IndexOutOfBoundsException("Slot " + slot + " not in range [0," + SLOT_COUNT + ")");
        }
    }
}
