// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.BottleCrateState;
import org.gt6modern.core.machine.MachineCatalogEntry;

/** Nine full-stack bottle cells. No GUI; all sides expose the same filtered inventory. */
public final class CatalogBottleCrateRuntime implements Container {
    public static final int SLOT_COUNT = BottleCrateState.SLOT_COUNT;
    public static final int SLOT_LIMIT = BottleCrateState.SLOT_LIMIT;
    private final NonNullList<ItemStack> stacks = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private final Runnable changed;
    private final Predicate<Player> validPlayer;
    private final BooleanSupplier active;
    private boolean removed;
    private CompoundTag removedState;
    private Visual[] clientVisuals;
    /** Immutable appearance only; never an inventory or portable ItemStack representation. */
    public record Visual(boolean occupied, boolean filled, int fluidId, int tintOverride) {}
    private static final Visual EMPTY_VISUAL = new Visual(false, false, 0, 0);
    private static final Visual GLASS_VISUAL = new Visual(true, false, 0, 0);
    private static final int VISUAL_WORDS_PER_SLOT = 3;
    private final IItemHandler handler = new IItemHandler() {
        @Override public int getSlots() { return SLOT_COUNT; }
        @Override public ItemStack getStackInSlot(int slot) {
            BottleCrateState.validateSlot(slot);
            return available() ? stacks.get(slot).copy() : ItemStack.EMPTY;
        }
        @Override public int getSlotLimit(int slot) { BottleCrateState.validateSlot(slot); return SLOT_LIMIT; }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            BottleCrateState.validateSlot(slot);
            return available() && accepts(stack);
        }
        @Override public ItemStack insertItem(int slot, ItemStack offered, boolean simulate) {
            BottleCrateState.validateSlot(slot);
            Objects.requireNonNull(offered, "offered");
            if (!available() || !accepts(offered)) return offered;
            ItemStack stored = stacks.get(slot);
            if (!stored.isEmpty() && !ItemStack.isSameItemSameComponents(stored, offered)) return offered;
            int accepted = Math.min(offered.getCount(), Math.min(SLOT_LIMIT, offered.getMaxStackSize()) - stored.getCount());
            if (accepted <= 0) return offered;
            if (!simulate) {
                stacks.set(slot, offered.copyWithCount(stored.getCount() + accepted));
                setChanged();
            }
            return offered.copyWithCount(offered.getCount() - accepted);
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            BottleCrateState.validateSlot(slot);
            if (!available() || amount <= 0) return ItemStack.EMPTY;
            ItemStack stored = stacks.get(slot);
            if (stored.isEmpty()) return ItemStack.EMPTY;
            int extracted = Math.min(amount, stored.getCount());
            ItemStack result = stored.copyWithCount(extracted);
            if (!simulate) {
                stacks.set(slot, stored.copyWithCount(stored.getCount() - extracted));
                setChanged();
            }
            return result;
        }
    };

    public CatalogBottleCrateRuntime(Runnable changed, Predicate<Player> validPlayer, BooleanSupplier active) {
        this.changed = Objects.requireNonNull(changed, "changed");
        this.validPlayer = Objects.requireNonNull(validPlayer, "validPlayer");
        this.active = Objects.requireNonNull(active, "active");
    }

    public static boolean handles(MachineCatalogEntry entry) { return BottleCrateState.variant(entry).isPresent()
        || org.gt6modern.core.machine.MaterialStorageVariant.forEntry(entry).filter(variant -> !variant.bookshelf()).isPresent()
        || org.gt6modern.core.machine.NativeWoodStorageVariant.forEntry(entry)
            .filter(wood -> !wood.bookshelf(entry)).isPresent(); }
    public IItemHandler itemHandler() { return handler; }
    private boolean available() { return !removed && active.getAsBoolean(); }

    CompoundTag previewPortableState(HolderLookup.Provider registries) {
        return removed ? removedState.copy() : save(registries);
    }

    /** Vanilla owns the carrier drop; content is never scattered or emitted a second time. */
    void removeForRemoval(HolderLookup.Provider registries) {
        if (removed) return;
        removedState = save(registries);
        removed = true;
        clearContent();
    }

    /** Source potionitem maps to the modern potion family; ordinary crafting bottle remainders qualify. */
    public static boolean accepts(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return stack.is(Items.GLASS_BOTTLE) || stack.is(Items.POTION)
            || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)
            || stack.is(Items.EXPERIENCE_BOTTLE) || stack.getCraftingRemainingItem().is(Items.GLASS_BOTTLE);
    }

    /** The same whole-stack preflight is used by client click prediction and server insertion. */
    public static boolean canInsertWholeStack(ItemStack stack) {
        return accepts(stack) && stack.getCount() <= Math.min(SLOT_LIMIT, stack.getMaxStackSize());
    }

    /** Atomic full-stack click; source ST.add never splits a withdrawal between destination slots. */
    public boolean swapWith(Player player, InteractionHand hand, int slot) {
        BottleCrateState.validateSlot(slot);
        if (player == null || player.level().isClientSide || !available() || !validPlayer.test(player)) return false;
        ItemStack stored = stacks.get(slot);
        if (!stored.isEmpty()) {
            int destination = withdrawalSlot(player, stored);
            if (destination < 0) return false;
            ItemStack present = player.getInventory().getItem(destination);
            player.getInventory().setItem(destination, stored.copyWithCount(stored.getCount() + present.getCount()));
            stacks.set(slot, ItemStack.EMPTY);
        } else {
            ItemStack held = player.getItemInHand(hand);
            if (!canInsertWholeStack(held)) return false;
            stacks.set(slot, held.copy());
            player.setItemInHand(hand, ItemStack.EMPTY);
        }
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        player.containerMenu.broadcastChanges();
        setChanged();
        return true;
    }

    private static int withdrawalSlot(Player player, ItemStack stored) {
        int selected = player.getInventory().selected;
        for (int index = 0; index < 36; index++) {
            if (index != selected && canMerge(player.getInventory().getItem(index), stored)) return index;
        }
        ItemStack selectedStack = player.getInventory().getItem(selected);
        if (selectedStack.isEmpty() || canMerge(selectedStack, stored)) return selected;
        for (int index = 0; index < 36; index++) {
            if (index != selected && player.getInventory().getItem(index).isEmpty()) return index;
        }
        return -1;
    }

    private static boolean canMerge(ItemStack destination, ItemStack source) {
        return !destination.isEmpty() && ItemStack.isSameItemSameComponents(destination, source)
            && source.getCount() + destination.getCount() <= destination.getMaxStackSize();
    }

    @Override public int getContainerSize() { return SLOT_COUNT; }
    @Override public boolean isEmpty() { return stacks.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { BottleCrateState.validateSlot(slot); return stacks.get(slot).copy(); }
    @Override public ItemStack removeItem(int slot, int amount) {
        BottleCrateState.validateSlot(slot);
        if (amount <= 0) return ItemStack.EMPTY;
        ItemStack stored = stacks.get(slot);
        int removed = Math.min(amount, stored.getCount());
        ItemStack result = stored.copyWithCount(removed);
        if (removed > 0) { stacks.set(slot, stored.copyWithCount(stored.getCount() - removed)); setChanged(); }
        return result;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) {
        BottleCrateState.validateSlot(slot);
        ItemStack result = stacks.get(slot);
        stacks.set(slot, ItemStack.EMPTY);
        return result;
    }
    @Override public void setItem(int slot, ItemStack stack) {
        BottleCrateState.validateSlot(slot);
        requireStack(stack);
        stacks.set(slot, stack.copy());
        setChanged();
    }
    @Override public int getMaxStackSize() { return SLOT_LIMIT; }
    @Override public int getMaxStackSize(ItemStack stack) { return Math.min(SLOT_LIMIT, stack.getMaxStackSize()); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { BottleCrateState.validateSlot(slot); return accepts(stack); }
    @Override public boolean stillValid(Player player) { return available() && validPlayer.test(player); }
    @Override public void setChanged() { changed.run(); }
    @Override public void clearContent() {
        if (isEmpty()) return;
        for (int slot = 0; slot < SLOT_COUNT; slot++) stacks.set(slot, ItemStack.EMPTY);
        setChanged();
    }

    public Visual visual(int slot) {
        BottleCrateState.validateSlot(slot);
        return clientVisuals == null ? projectVisual(stacks.get(slot)) : clientVisuals[slot];
    }

    /** Client prediction uses display occupancy; server decisions always use authoritative stacks. */
    public boolean isOccupiedForInteraction(int slot, boolean clientSide) {
        BottleCrateState.validateSlot(slot);
        return clientSide ? visual(slot).occupied() : !stacks.get(slot).isEmpty();
    }

    private static Visual projectVisual(ItemStack stack) {
        if (stack.isEmpty()) return EMPTY_VISUAL;
        if (stack.is(Items.GLASS_BOTTLE)) return GLASS_VISUAL;
        FluidStack contents = FluidUtil.getFluidHandler(stack.copyWithCount(1))
            .map(handler -> handler.getFluidInTank(0)).orElse(FluidStack.EMPTY);
        var fluid = contents.isEmpty() ? Fluids.WATER : contents.getFluid();
        int tint = 0;
        PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
        if (potion != null) tint = 0xff000000 | potion.getColor();
        if (stack.is(Items.EXPERIENCE_BOTTLE)) tint = 0xff000000 | new PotionContents(Potions.LEAPING).getColor();
        return new Visual(true, true, BuiltInRegistries.FLUID.getId(fluid), tint);
    }

    /** Fixed 27-integer projection; item and fluid components stay in server persistence. */
    public CompoundTag saveVisual(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema_version", 1);
        tag.putInt("size", SLOT_COUNT);
        int[] cells = new int[SLOT_COUNT * VISUAL_WORDS_PER_SLOT];
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            Visual visual = projectVisual(stacks.get(slot));
            int offset = slot * VISUAL_WORDS_PER_SLOT;
            cells[offset] = visual.occupied() ? visual.filled() ? 2 : 1 : 0;
            cells[offset + 1] = visual.fluidId();
            cells[offset + 2] = visual.tintOverride();
        }
        tag.putIntArray("cells", cells);
        return tag;
    }

    /** Atomically update only the client display; never overwrite stacks or notify the server. */
    public void loadVisual(CompoundTag tag, HolderLookup.Provider registries) {
        if (!tag.contains("schema_version", Tag.TAG_INT) || tag.getInt("schema_version") != 1
                || !tag.contains("size", Tag.TAG_INT) || tag.getInt("size") != SLOT_COUNT
                || !tag.contains("cells", Tag.TAG_INT_ARRAY)) {
            throw new IllegalArgumentException("Invalid bottle crate visual schema");
        }
        int[] cells = tag.getIntArray("cells");
        if (cells.length != SLOT_COUNT * VISUAL_WORDS_PER_SLOT) {
            throw new IllegalArgumentException("Wrong bottle crate visual cell count");
        }
        Visual[] draft = new Visual[SLOT_COUNT];
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            int offset = slot * VISUAL_WORDS_PER_SLOT;
            int kind = cells[offset], fluidId = cells[offset + 1], tint = cells[offset + 2];
            if (kind < 0 || kind > 2 || kind != 2 && (fluidId != 0 || tint != 0)
                    || tint != 0 && tint >>> 24 != 0xff) {
                throw new IllegalArgumentException("Invalid bottle crate visual cell");
            }
            if (kind == 2) {
                var fluid = BuiltInRegistries.FLUID.byId(fluidId);
                if (fluid == null || fluid == Fluids.EMPTY || BuiltInRegistries.FLUID.getId(fluid) != fluidId) {
                    throw new IllegalArgumentException("Unknown bottle crate visual fluid");
                }
                draft[slot] = new Visual(true, true, fluidId, tint);
            } else draft[slot] = kind == 1 ? GLASS_VISUAL : EMPTY_VISUAL;
        }
        clientVisuals = draft;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag result = new CompoundTag();
        result.putInt("schema_version", 1);
        result.putInt("size", SLOT_COUNT);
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

    /** Decode to a draft before committing; invalid portable state must not consume the placed item. */
    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        if (removed) throw new IllegalStateException("Removed bottle crate cannot be restored");
        if (tag == null || !tag.contains("schema_version", Tag.TAG_INT) || tag.getInt("schema_version") != 1
                || !tag.contains("size", Tag.TAG_INT) || tag.getInt("size") != SLOT_COUNT
                || !(tag.get("Items") instanceof ListTag items)
                || !items.isEmpty() && items.getElementType() != Tag.TAG_COMPOUND) {
            throw new IllegalArgumentException("Invalid bottle crate schema");
        }
        NonNullList<ItemStack> draft = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
        for (Tag element : items) {
            CompoundTag item = (CompoundTag) element;
            if (!item.contains("Slot", Tag.TAG_INT)) throw new IllegalArgumentException("Missing bottle crate slot");
            int slot = item.getInt("Slot");
            if (slot < 0 || slot >= SLOT_COUNT || !draft.get(slot).isEmpty()) {
                throw new IllegalArgumentException("Invalid or duplicate bottle crate slot " + slot);
            }
            ItemStack parsed = ItemStack.parse(registries, item).orElseThrow(
                () -> new IllegalArgumentException("Invalid bottle crate stack"));
            if (parsed.isEmpty()) throw new IllegalArgumentException("Empty bottle crate entry");
            requireStack(parsed);
            draft.set(slot, parsed);
        }
        for (int slot = 0; slot < SLOT_COUNT; slot++) stacks.set(slot, draft.get(slot));
        setChanged();
    }

    private static void requireStack(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        if (!stack.isEmpty() && (!accepts(stack) || stack.getCount() > Math.min(SLOT_LIMIT, stack.getMaxStackSize()))) {
            throw new IllegalArgumentException("Invalid bottle crate stack");
        }
    }
}
