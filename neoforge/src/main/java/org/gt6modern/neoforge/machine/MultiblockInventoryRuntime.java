// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Formed-only input/output storage of a multiblock controller.
 *
 * <p>Legacy anchor: {@code TileEntityBase10MultiBlockBase} delegates every
 * {@code MultiTileEntityMultiBlockPart} inventory call straight to the
 * controller ({@code getSizeInventory(aPart)} → {@code getSizeInventory()},
 * lines 213-225); the controller owns one shared storage and the part shells
 * are transparent views of it. The port models that shared storage as a 4
 * input / 4 output handler with one-way automation views, exposed by the
 * controller BE only while formed.</p>
 */
public final class MultiblockInventoryRuntime extends ItemStackHandler {

    public static final int INPUT_SLOTS = 4;
    public static final int OUTPUT_SLOTS = 4;
    static final int OUTPUT_START = INPUT_SLOTS;
    static final int SLOT_COUNT = INPUT_SLOTS + OUTPUT_SLOTS;
    private static final String SCHEMA_KEY = "schema_version";
    private static final int SCHEMA = 1;

    private final Runnable changeListener;
    private final IItemHandler inputView = new RegionView(0, INPUT_SLOTS, true, false);
    private final IItemHandler outputView = new RegionView(OUTPUT_START, OUTPUT_SLOTS, false, true);

    public MultiblockInventoryRuntime(Runnable changeListener) {
        super(SLOT_COUNT);
        this.changeListener = Objects.requireNonNull(changeListener, "changeListener");
    }

    /** Insert-only view of the input region (hatch input bus). */
    public IItemHandler inputView() {
        return inputView;
    }

    /** Extract-only view of the output region (hatch output bus). */
    public IItemHandler outputView() {
        return outputView;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        // Legacy part buses accept any item; recipe filtering happens in the processors.
        return slot >= 0 && slot < INPUT_SLOTS;
    }

    @Override
    protected void onContentsChanged(int slot) {
        changeListener.run();
    }

    /** Neutral snapshot for persistence. */
    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(SCHEMA_KEY, SCHEMA);
        tag.put("items", serializeNBT(registries));
        return tag;
    }

    /** Restores a snapshot; missing/corrupt input fails closed (caller clears). */
    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        if (tag == null || !tag.contains(SCHEMA_KEY, Tag.TAG_INT) || tag.getInt(SCHEMA_KEY) != SCHEMA
                || !tag.contains("items", Tag.TAG_COMPOUND)) {
            throw new IllegalArgumentException("unsupported multiblock inventory schema");
        }
        deserializeNBT(registries, tag.getCompound("items"));
    }

    private final class RegionView implements IItemHandler {
        private final int start;
        private final int count;
        private final boolean allowInsert;
        private final boolean allowExtract;

        private RegionView(int start, int count, boolean allowInsert, boolean allowExtract) {
            this.start = start;
            this.count = count;
            this.allowInsert = allowInsert;
            this.allowExtract = allowExtract;
        }

        @Override
        public int getSlots() {
            return count;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return MultiblockInventoryRuntime.this.getStackInSlot(absolute(slot));
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return allowInsert
                ? MultiblockInventoryRuntime.this.insertItem(absolute(slot), stack, simulate)
                : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return allowExtract
                ? MultiblockInventoryRuntime.this.extractItem(absolute(slot), amount, simulate)
                : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return MultiblockInventoryRuntime.this.getSlotLimit(absolute(slot));
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return allowInsert && MultiblockInventoryRuntime.this.isItemValid(absolute(slot), stack);
        }

        private int absolute(int slot) {
            if (slot < 0 || slot >= count) {
                throw new IndexOutOfBoundsException("Multiblock inventory view slot: " + slot);
            }
            return start + slot;
        }
    }
}
