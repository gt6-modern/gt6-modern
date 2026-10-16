// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.BookshelfState;
import org.gt6modern.core.machine.BookshelfVariant;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MaterialStorageVariant;
import org.gt6modern.neoforge.recipe.OreDictionaryBookRegistry;

/** Six wooden and sixty material shelves: 28 real single-item slots, source controls, and live-sided automation. */
public final class CatalogBookshelfRuntime {
    public static final int SLOT_COUNT = 28;
    public static final int SCHEMA_VERSION = 1;
    private final NonNullList<ItemStack> stacks = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private final BookshelfState state = new BookshelfState();
    private final Runnable changed;
    private final Runnable signalChanged;
    private final BooleanSupplier active;
    private final BiPredicate<Direction, ItemStack> canInsert;
    private final BiPredicate<Direction, ItemStack> canExtract;
    private final Map<Direction, IItemHandler> handlers = new EnumMap<>(Direction.class);
    private final IItemHandler unsided = new Handler(null);
    private boolean removed;
    private final boolean magical;
    /** Client-only server-authoritative tier projection, including reload-owned records. */
    private int[] clientDisplayTiers;

    public CatalogBookshelfRuntime(Runnable changed, Runnable signalChanged, BooleanSupplier active,
            BiPredicate<Direction, ItemStack> canInsert, BiPredicate<Direction, ItemStack> canExtract) {
        this(false, changed, signalChanged, active, canInsert, canExtract);
    }

    public CatalogBookshelfRuntime(boolean magical, Runnable changed, Runnable signalChanged, BooleanSupplier active,
            BiPredicate<Direction, ItemStack> canInsert, BiPredicate<Direction, ItemStack> canExtract) {
        this.magical = magical;
        this.changed = Objects.requireNonNull(changed);
        this.signalChanged = Objects.requireNonNull(signalChanged);
        this.active = Objects.requireNonNull(active);
        this.canInsert = Objects.requireNonNull(canInsert);
        this.canExtract = Objects.requireNonNull(canExtract);
    }

    public static boolean handles(MachineCatalogEntry entry) { return entry != null && (BookshelfVariant.forEntry(entry).isPresent()
        || MaterialStorageVariant.forEntry(entry).filter(MaterialStorageVariant::bookshelf).isPresent()
        || org.gt6modern.core.machine.NativeWoodStorageVariant.forEntry(entry)
            .filter(wood -> wood.bookshelf(entry)).isPresent()); }
    public ItemStack stackInSlot(int slot) { checkSlot(slot); return stacks.get(slot).copy(); }
    public int displayTier(int slot) {
        checkSlot(slot);
        return clientDisplayTiers == null ? OreDictionaryBookRegistry.tier(stacks.get(slot)).orElse(0) : clientDisplayTiers[slot];
    }
    public int redstoneDelay() { return state.countdown(); }
    public int weakSignal() { return removed ? 0 : state.signal(); }
    public float enchantPowerBonus() {
        int points = 0;
        for (ItemStack stack : stacks) points += OreDictionaryBookRegistry.enchantPoints(stack);
        return (magical ? 1.0F : 0.0F) + points / 12.0F;
    }
    public IItemHandler itemHandler(Direction side) {
        return side == null ? unsided : handlers.computeIfAbsent(side, Handler::new);
    }
    private boolean live() { return !removed && active.getAsBoolean(); }

    /** Source normal click: controls act without removal; sneak bypasses the control. */
    public boolean click(int slot, boolean sneaking, ItemStack held, Inventory inventory) {
        checkSlot(slot);
        if (!live()) return false;
        ItemStack present = stacks.get(slot);
        if (!present.isEmpty()) {
            if (!sneaking && isButton(present)) {
                state.button();
                changed.run();
                signalChanged.run();
                return true;
            }
            if (!sneaking && (present.is(Items.LEVER) || present.is(Items.REDSTONE_TORCH))) {
                state.toggle();
                changed.run();
                signalChanged.run();
                return true;
            }
            return retrieve(slot, inventory);
        }
        if (held.isEmpty() || OreDictionaryBookRegistry.tier(held).isEmpty()) return false;
        stacks.set(slot, held.copyWithCount(1));
        // Legacy consumes one even for a creative player.
        held.shrink(1);
        changed.run();
        return true;
    }

    /** ST.add(player, stack, true): full inventories keep the item in its shelf slot. */
    public boolean retrieve(int slot, Inventory inventory) {
        checkSlot(slot);
        if (!live() || inventory == null || stacks.get(slot).isEmpty()) return false;
        ItemStack present = stacks.get(slot);
        int selected = inventory.selected;
        for (int i = 0; i < 36; i++) {
            if (i != selected && mergeInto(inventory, i, present)) return finishRetrieval(slot, inventory);
        }
        if (putInto(inventory, selected, present)) return finishRetrieval(slot, inventory);
        for (int i = 0; i < 36; i++) {
            if (i != selected && inventory.getItem(i).isEmpty()) {
                inventory.setItem(i, present.copy());
                return finishRetrieval(slot, inventory);
            }
        }
        return false;
    }
    private static boolean mergeInto(Inventory inventory, int slot, ItemStack present) {
        ItemStack target = inventory.getItem(slot);
        if (!target.isEmpty() && ItemStack.isSameItemSameComponents(target, present)
                && target.getCount() + 1 <= Math.min(inventory.getMaxStackSize(), target.getMaxStackSize())) {
            target.grow(1);
            return true;
        }
        return false;
    }
    private static boolean putInto(Inventory inventory, int slot, ItemStack present) {
        if (inventory.getItem(slot).isEmpty()) { inventory.setItem(slot, present.copy()); return true; }
        return mergeInto(inventory, slot, present);
    }
    private boolean finishRetrieval(int slot, Inventory inventory) {
        stacks.set(slot, ItemStack.EMPTY);
        inventory.setChanged();
        // Deliberately leave the active countdown/latch alone.
        changed.run();
        return true;
    }

    public void tick() {
        if (!live() || state.countdown() <= 0) return;
        boolean expired = state.tick();
        if (expired) signalChanged.run();
    }

    /** Consume before spawning drops or cover callbacks; repeated teardown is inert. */
    public List<ItemStack> takeContentsForRemoval() {
        if (removed) return List.of();
        removed = true;
        List<ItemStack> result = new ArrayList<>();
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (!stacks.get(i).isEmpty()) result.add(stacks.get(i).copy());
            stacks.set(i, ItemStack.EMPTY);
        }
        return List.copyOf(result);
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema_version", SCHEMA_VERSION);
        tag.putInt("size", SLOT_COUNT);
        tag.putInt("redstone_delay", state.countdown());
        ListTag items = new ListTag();
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (stacks.get(i).isEmpty()) continue;
            CompoundTag item = new CompoundTag();
            item.putInt("Slot", i);
            items.add(stacks.get(i).save(registries, item));
        }
        tag.put("Items", items);
        return tag;
    }

    /** Fixed-size display projection; full book components stay in persistent server state. */
    public CompoundTag saveVisual(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema_version", SCHEMA_VERSION);
        tag.putInt("size", SLOT_COUNT);
        int[] tiers = new int[SLOT_COUNT];
        for (int slot = 0; slot < SLOT_COUNT; slot++) tiers[slot] = displayTier(slot);
        tag.putIntArray("display_tiers", tiers);
        return tag;
    }

    public void loadVisual(CompoundTag tag, HolderLookup.Provider registries) {
        if (!tag.contains("schema_version", Tag.TAG_INT) || tag.getInt("schema_version") != SCHEMA_VERSION
                || !tag.contains("size", Tag.TAG_INT) || tag.getInt("size") != SLOT_COUNT) {
            throw new IllegalArgumentException("Invalid bookshelf visual schema");
        }
        if (!tag.contains("display_tiers", Tag.TAG_INT_ARRAY)) throw new IllegalArgumentException("Missing bookshelf display tiers");
        int[] tiers = tag.getIntArray("display_tiers");
        if (tiers.length != SLOT_COUNT) throw new IllegalArgumentException("Wrong bookshelf display tier count");
        for (int tier : tiers) if (tier < 0 || tier > 255) throw new IllegalArgumentException("Invalid bookshelf display tier");
        // Validate everything before publishing; never overwrite inventory or redstone state.
        clientDisplayTiers = tiers.clone();
    }

    /** Atomically restore full ItemStack components. */
    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        if (!tag.contains("schema_version", Tag.TAG_INT) || tag.getInt("schema_version") != SCHEMA_VERSION
                || !tag.contains("size", Tag.TAG_INT) || tag.getInt("size") != SLOT_COUNT
                || !tag.contains("redstone_delay", Tag.TAG_INT) || !tag.contains("Items", Tag.TAG_LIST)) {
            throw new IllegalArgumentException("Invalid bookshelf schema");
        }
        BookshelfState draft = new BookshelfState();
        draft.load(tag.getInt("redstone_delay"));
        ListTag items = (ListTag) tag.get("Items");
        if (!items.isEmpty() && items.getElementType() != Tag.TAG_COMPOUND) {
            throw new IllegalArgumentException("Invalid bookshelf items");
        }
        NonNullList<ItemStack> proposed = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
        for (Tag raw : items) {
            CompoundTag item = (CompoundTag) raw;
            if (!item.contains("Slot", Tag.TAG_INT)) throw new IllegalArgumentException("Missing bookshelf slot");
            int slot = item.getInt("Slot");
            if (slot < 0 || slot >= SLOT_COUNT || !proposed.get(slot).isEmpty()) {
                throw new IllegalArgumentException("Invalid or duplicate bookshelf slot");
            }
            ItemStack stack = ItemStack.parse(registries, item)
                .orElseThrow(() -> new IllegalArgumentException("Invalid bookshelf stack"));
            if (stack.isEmpty() || stack.getCount() != 1) throw new IllegalArgumentException("Bookshelf slots hold one item");
            proposed.set(slot, stack);
        }
        for (int i = 0; i < SLOT_COUNT; i++) stacks.set(i, proposed.get(i));
        state.load(draft.countdown());
        clientDisplayTiers = null;
    }

    private static boolean isButton(ItemStack stack) { return stack.is(Items.OAK_BUTTON) || stack.is(Items.STONE_BUTTON); }
    private static boolean manualOnly(ItemStack stack) {
        return isButton(stack) || stack.is(Items.LEVER) || stack.is(Items.REDSTONE_TORCH) || stack.is(Items.COBBLESTONE);
    }
    private static void checkSlot(int slot) {
        if (slot < 0 || slot >= SLOT_COUNT) throw new IndexOutOfBoundsException("bookshelf slot " + slot);
    }

    private final class Handler implements IItemHandler {
        private final Direction side;
        Handler(Direction side) { this.side = side; }
        @Override public int getSlots() { return SLOT_COUNT; }
        @Override public ItemStack getStackInSlot(int slot) { checkSlot(slot); return live() ? stackInSlot(slot) : ItemStack.EMPTY; }
        @Override public int getSlotLimit(int slot) { checkSlot(slot); return 1; }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            checkSlot(slot);
            return live() && !stack.isEmpty() && stacks.get(slot).isEmpty()
                && OreDictionaryBookRegistry.tier(stack).isPresent() && canInsert.test(side, stack);
        }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isItemValid(slot, stack)) return stack;
            if (!simulate) { stacks.set(slot, stack.copyWithCount(1)); changed.run(); }
            return stack.getCount() == 1 ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - 1);
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            checkSlot(slot);
            ItemStack present = stacks.get(slot);
            if (!live() || amount <= 0 || present.isEmpty() || manualOnly(present) || !canExtract.test(side, present)) {
                return ItemStack.EMPTY;
            }
            ItemStack result = present.copy();
            if (!simulate) { stacks.set(slot, ItemStack.EMPTY); changed.run(); }
            return result;
        }
    }
}
