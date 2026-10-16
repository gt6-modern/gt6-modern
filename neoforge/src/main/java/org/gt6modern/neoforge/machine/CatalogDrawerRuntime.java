// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.storage.CompartmentDrawerLayout;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Shared inventory runtime for the legacy GT6 Modern Quad Drawer.
 *
 * <p>One 144-slot backing storage is exposed through four 36-slot compartment menus, the
 * vanilla {@link Container} view, and per-side NeoForge {@link IItemHandler} views whose
 * exposed slots are computed from {@link CompartmentDrawerLayout}. The runtime is the
 * storage half of the Quad Drawer world host: the block opens one of the four compartment
 * menus, the server {@code onRemove} drops the remaining stacks via
 * {@link #takeContentsForRemoval()}, and automation reads/writes through the per-side
 * capability view.</p>
 *
 * <p>Slot limit is {@code min(64, ItemStack.getMaxStackSize())} including dynamic
 * {@code MAX_STACK_SIZE} data components. Legacy BlockItem stack size 16 belongs only to
 * the item and is not applied to storage.</p>
 *
 * <p>Persistence uses versioned schema {@code 1} with platform ItemStack serialization so
 * every slot and its {@code DataComponents} round-trip; no legacy 1.7.10 NBT compatibility.</p>
 */
public final class CatalogDrawerRuntime implements Container {

    public static final int SLOT_COUNT = CompartmentDrawerLayout.SLOT_COUNT;
    public static final int COMPARTMENT_SLOTS = CompartmentDrawerLayout.COMPARTMENT_SLOTS;
    public static final int COMPARTMENT_COUNT = CompartmentDrawerLayout.COMPARTMENT_COUNT;
    public static final int SLOT_LIMIT = 64;

    private static final int SCHEMA_VERSION = 1;
    private static final String TAG_SCHEMA = "schema_version";
    private static final String TAG_SIZE = "size";
    private static final String TAG_SIDED_ACCESS = "sided_access";
    private static final String TAG_ITEMS = "Items";
    private static final String TAG_SLOT = "Slot";

    private final NonNullList<ItemStack> stacks = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private final Runnable changed;
    private final Predicate<Player> validPlayer;
    private final Supplier<Direction> facingSupplier;
    private final BooleanSupplier activeSupplier;
    private final Map<Direction, IItemHandler> sidedHandlers = new EnumMap<>(Direction.class);
    private final IItemHandler unsidedHandler = new SideItemHandler(null);

    private boolean sidedAccess;
    private boolean explosionApplied;


    /**
     * @param changed       callback invoked when the shared contents may have changed
     * @param validPlayer   owner validity predicate, delegated by {@link #stillValid(Player)}
     * @param facing        supplier of the current front face (all six directions), re-read on each operation
     * @param active        supplier of whether per-side automation is enabled, re-read on each operation
     */
    public CatalogDrawerRuntime(Runnable changed, Predicate<Player> validPlayer,
                                Supplier<Direction> facing, BooleanSupplier active) {
        this.changed = Objects.requireNonNull(changed, "changed");
        this.validPlayer = Objects.requireNonNull(validPlayer, "validPlayer");
        this.facingSupplier = Objects.requireNonNull(facing, "facing");
        this.activeSupplier = Objects.requireNonNull(active, "active");
    }

    /**
     * Null-safe selector for the Quad Drawer host. Returns true only for a non-null catalog
     * entry whose exact {@code legacyClass} is {@code MultiTileEntityDrawerQuad}. No other
     * class, including {@code ChargingLocker}, matches.
     */
    public static boolean handles(MachineCatalogEntry entry) {
        return entry != null && "MultiTileEntityDrawerQuad".equals(entry.legacyClass());
    }

    /** Whether per-side compartment automation access is enabled. */
    public boolean isSidedAccess() {
        return sidedAccess;
    }

    /** Enables or disables per-side compartment automation access. */
    public void setSidedAccess(boolean sidedAccess) {
        if (this.sidedAccess != sidedAccess) {
            this.sidedAccess = sidedAccess;
            setChanged();
        }
    }

    /**
     * Returns the dynamic per-side {@link IItemHandler}. The wrapper is cached per side, but
     * every operation re-evaluates the active, sided and facing state through the suppliers,
     * so a cached handler reflects later mode changes. An inactive wrapper reads as empty and
     * rejects writes, returning the input stack unchanged.
     */
    public IItemHandler itemHandler(Direction side) {
        return side == null ? unsidedHandler : sidedHandlers.computeIfAbsent(side, this::createSideHandler);
    }

    /** Global 144-slot capability view, used when no specific side is requested. */
    public IItemHandler itemHandler() {
        return unsidedHandler;
    }

    /**
     * Builds the vanilla four-row chest menu over a live 36-slot compartment view.
     *
     * @param menuId      menu id assigned by the host
     * @param playerInventory the opening player's inventory
     * @param compartment compartment index in {@code [0,4)}
     */
    public ChestMenu createMenu(int menuId, Inventory playerInventory, int compartment) {
        if (compartment < 0 || compartment >= COMPARTMENT_COUNT) {
            throw new IndexOutOfBoundsException("compartment " + compartment + " not in range [0," + COMPARTMENT_COUNT + ")");
        }
        return new ChestMenu(MenuType.GENERIC_9x4, menuId, playerInventory,
                new CompartmentView(compartment), 4);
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
     * Serializes the full 144-slot inventory and sided-access flag under versioned schema
     * {@code 1}. Empty inventories are saved as an explicit empty item list.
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
        tag.putBoolean(TAG_SIDED_ACCESS, sidedAccess);
        tag.put(TAG_ITEMS, items);
        return tag;
    }

    /**
     * Loads versioned schema {@code 1} atomically. Any parse or validation failure throws
     * {@link IllegalArgumentException} and leaves the live inventory, the sided-access flag
     * and the dirty callback untouched. {@code Items} must be present and a list; a nonempty
     * list must be a list of compounds.
     */
    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        if (tag == null) {
            throw new IllegalArgumentException("Missing catalog drawer tag");
        }
        if (!tag.contains(TAG_SCHEMA, Tag.TAG_INT) || tag.getInt(TAG_SCHEMA) != SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported catalog drawer schema version");
        }
        if (!tag.contains(TAG_SIZE, Tag.TAG_INT) || tag.getInt(TAG_SIZE) != SLOT_COUNT) {
            throw new IllegalArgumentException("Unexpected catalog drawer slot count");
        }
        if (!tag.contains(TAG_SIDED_ACCESS, Tag.TAG_BYTE)) {
            throw new IllegalArgumentException("Missing catalog drawer sided-access flag");
        }
        boolean draftSided = tag.getBoolean(TAG_SIDED_ACCESS);
        if (!tag.contains(TAG_ITEMS, Tag.TAG_LIST)) {
            throw new IllegalArgumentException("Missing or wrongly typed catalog drawer item list");
        }

        Tag rawItems = tag.get(TAG_ITEMS);
        if (!(rawItems instanceof ListTag items)) {
            throw new IllegalArgumentException("Missing or wrongly typed catalog drawer item list");
        }
        // Reject nonempty lists whose element type is not compound. CompoundTag.getList
        // silently returns an empty list in that case, hiding malformed payloads.
        if (!items.isEmpty() && items.getElementType() != Tag.TAG_COMPOUND) {
            throw new IllegalArgumentException("Catalog drawer item list is not compound-typed");
        }

        NonNullList<ItemStack> draft = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
        for (int i = 0; i < items.size(); i++) {
            Tag element = items.get(i);
            if (!(element instanceof CompoundTag entry)) {
                throw new IllegalArgumentException("Non-compound entry in catalog drawer item list");
            }
            if (!entry.contains(TAG_SLOT, Tag.TAG_INT)) {
                throw new IllegalArgumentException("Missing slot index in catalog drawer entry");
            }
            int slot = entry.getInt(TAG_SLOT);
            if (slot < 0 || slot >= SLOT_COUNT) {
                throw new IllegalArgumentException("Slot index out of range: " + slot);
            }
            if (!draft.get(slot).isEmpty()) {
                throw new IllegalArgumentException("Duplicate slot index in catalog drawer: " + slot);
            }
            ItemStack parsed = ItemStack.parse(registries, entry).orElseThrow(
                    () -> new IllegalArgumentException("Invalid item stack in catalog drawer slot " + slot));
            if (parsed.isEmpty()) {
                throw new IllegalArgumentException("Empty item stack in catalog drawer slot " + slot);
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
        sidedAccess = draftSided;
        setChanged();
    }

    // ------------------------------------------------------------------
    // Removal handoff
    // ------------------------------------------------------------------

    /**
     * Applies Base05Inventories.onExploded once to this world runtime: each of the 144
     * slots consumes one nextInt(3), including empty slots, and nonzero trashes the entire
     * stack into the existing global pool before clearing it. The host then uses its ordinary removal path to scatter surviving stacks.
     * This transient removal guard is deliberately not part of the inventory save schema.
     */
    public void applyExplosionLoss(RandomSource random, EnderGarbageItemPool pool) {
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(pool, "pool");
        if (explosionApplied) return;
        explosionApplied = true;
        boolean any = false;
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            if (random.nextInt(3) != 0 && !stacks.get(slot).isEmpty()) {
                ItemStack stack = stacks.get(slot);
                pool.deposit(stack, stack.getCount());
                // Source clears even a blacklisted stack or a saturated pool entry.
                stacks.set(slot, ItemStack.EMPTY);
                any = true;
            }
        }
        if (any) setChanged();
    }

    /**
     * Clears the inventory and returns a compact list containing each remaining stack
     * exactly once, in ascending slot order. Owning views observe the cleared state through
     * the shared backing. Repeated calls return an empty list and subsequent saves are empty.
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

    private IItemHandler createSideHandler(Direction side) {
        return new SideItemHandler(side);
    }

    private static AttachmentSide toAttachmentSide(Direction direction) {
        if (direction == null) {
            return null;
        }
        return switch (direction) {
            case DOWN -> AttachmentSide.DOWN;
            case UP -> AttachmentSide.UP;
            case NORTH -> AttachmentSide.NORTH;
            case SOUTH -> AttachmentSide.SOUTH;
            case WEST -> AttachmentSide.WEST;
            case EAST -> AttachmentSide.EAST;
            default -> null;
        };
    }

    private static AttachmentSide currentFacing(Supplier<Direction> supplier) {
        Direction direction = supplier.get();
        if (direction == null) {
            throw new IllegalStateException("Drawer facing is not available");
        }
        return toAttachmentSide(direction);
    }

    private boolean automationActive() {
        return activeSupplier.getAsBoolean();
    }

    private static void validateSlotIndex(int slot) {
        if (slot < 0 || slot >= SLOT_COUNT) {
            throw new IndexOutOfBoundsException("Slot " + slot + " not in range [0," + SLOT_COUNT + ")");
        }
    }

    private static void validateViewIndex(int slot, int count) {
        if (slot < 0 || slot >= count) {
            throw new IndexOutOfBoundsException("View slot " + slot + " not in range [0," + count + ")");
        }
    }

    /**
     * Live 36-slot vanilla {@link Container} view over one compartment of the shared backing.
     * Writes route through the runtime so limits, copying and change notification stay
     * identical to the 144-slot view.
     */
    private final class CompartmentView implements Container {
        private final int compartment;

        CompartmentView(int compartment) {
            this.compartment = compartment;
        }

        @Override
        public int getContainerSize() {
            return COMPARTMENT_SLOTS;
        }

        @Override
        public boolean isEmpty() {
            for (int i = 0; i < COMPARTMENT_SLOTS; i++) {
                if (!CatalogDrawerRuntime.this.getItem(global(i)).isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            validateViewIndex(slot, COMPARTMENT_SLOTS);
            return CatalogDrawerRuntime.this.getItem(global(slot));
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            validateViewIndex(slot, COMPARTMENT_SLOTS);
            return CatalogDrawerRuntime.this.removeItem(global(slot), amount);
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            validateViewIndex(slot, COMPARTMENT_SLOTS);
            return CatalogDrawerRuntime.this.removeItemNoUpdate(global(slot));
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            validateViewIndex(slot, COMPARTMENT_SLOTS);
            CatalogDrawerRuntime.this.setItem(global(slot), stack);
        }

        @Override
        public int getMaxStackSize() {
            return SLOT_LIMIT;
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return CatalogDrawerRuntime.this.getMaxStackSize(stack);
        }

        @Override
        public void setChanged() {
            CatalogDrawerRuntime.this.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return CatalogDrawerRuntime.this.stillValid(player);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            validateViewIndex(slot, COMPARTMENT_SLOTS);
            return true;
        }

        @Override
        public void clearContent() {
            for (int i = 0; i < COMPARTMENT_SLOTS; i++) {
                CatalogDrawerRuntime.this.setItem(global(i), ItemStack.EMPTY);
            }
        }

        private int global(int localSlot) {
            return CompartmentDrawerLayout.compartmentSlot(compartment, localSlot);
        }
    }

    /**
     * Dynamic per-side {@link IItemHandler}. The exposed slot set is recomputed from the
     * current active, sided and facing state on every call, so mode changes are reflected
     * immediately. While inactive all reads are empty, all writes are rejected, and the
     * input stack is returned unchanged.
     */
    private final class SideItemHandler implements IItemHandler {
        private final Direction side;

        SideItemHandler(Direction side) {
            this.side = side;
        }

        @Override
        public int getSlots() {
            return CompartmentDrawerLayout.slotCount(currentFacing(facingSupplier),
                    toAttachmentSide(side), sidedAccess);
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            if (!automationActive()) {
                return ItemStack.EMPTY;
            }
            int global = globalForView(slot, getSlots());
            return CatalogDrawerRuntime.this.getItem(global).copy();
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            Objects.requireNonNull(stack, "stack");
            if (!automationActive() || stack.isEmpty()) {
                return stack;
            }
            int global = globalForView(slot, getSlots());
            int limit = Math.min(SLOT_LIMIT, stack.getMaxStackSize());
            ItemStack present = CatalogDrawerRuntime.this.getItem(global);
            if (!present.isEmpty()) {
                if (!ItemStack.isSameItemSameComponents(present, stack)) {
                    return stack;
                }
                int space = limit - present.getCount();
                if (space <= 0) {
                    return stack;
                }
                int moved = Math.min(space, stack.getCount());
                if (!simulate) {
                    ItemStack merged = present.copy();
                    merged.setCount(present.getCount() + moved);
                    CatalogDrawerRuntime.this.setItem(global, merged);
                }
                if (moved >= stack.getCount()) {
                    return ItemStack.EMPTY;
                }
                ItemStack remainder = stack.copy();
                remainder.setCount(stack.getCount() - moved);
                return remainder;
            }
            int moved = Math.min(stack.getCount(), limit);
            if (!simulate) {
                ItemStack placed = stack.copy();
                placed.setCount(moved);
                CatalogDrawerRuntime.this.setItem(global, placed);
            }
            if (moved >= stack.getCount()) {
                return ItemStack.EMPTY;
            }
            ItemStack remainder = stack.copy();
            remainder.setCount(stack.getCount() - moved);
            return remainder;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (!automationActive() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            int global = globalForView(slot, getSlots());
            if (simulate) {
                ItemStack present = CatalogDrawerRuntime.this.getItem(global);
                if (present.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                return present.copyWithCount(Math.min(amount, present.getCount()));
            }
            return CatalogDrawerRuntime.this.removeItem(global, amount);
        }

        @Override
        public int getSlotLimit(int slot) {
            globalForView(slot, getSlots());
            return SLOT_LIMIT;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (!automationActive() || stack == null || stack.isEmpty()) {
                return false;
            }
            globalForView(slot, getSlots());
            return true;
        }

        private int globalForView(int viewSlot, int count) {
            validateViewIndex(viewSlot, count);
            AttachmentSide facing = currentFacing(facingSupplier);
            return CompartmentDrawerLayout.globalSlot(facing, toAttachmentSide(side), sidedAccess, viewSlot);
        }
    }
}
