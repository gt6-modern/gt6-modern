// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.form.MaterialFormStack;

/** Two-slot Crusher storage with explicit automation views. */
public final class CrusherInventory extends ItemStackHandler {
    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;
    public static final int SLOT_COUNT = 2;

    private final Function<ItemStack, Optional<MaterialFormStack>> inputAdapter;
    private final Runnable changeListener;
    private final IItemHandler inputView = new SlotView(INPUT_SLOT, true, false);
    private final IItemHandler outputView = new SlotView(OUTPUT_SLOT, false, true);

    public CrusherInventory(
        Function<ItemStack, Optional<MaterialFormStack>> inputAdapter,
        Runnable changeListener
    ) {
        super(SLOT_COUNT);
        this.inputAdapter = Objects.requireNonNull(inputAdapter, "inputAdapter");
        this.changeListener = Objects.requireNonNull(changeListener, "changeListener");
    }

    public Optional<MaterialFormStack> semanticInput() {
        return inputAdapter.apply(getStackInSlot(INPUT_SLOT));
    }

    public IItemHandler inputView() {
        return inputView;
    }

    public IItemHandler outputView() {
        return outputView;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slot == INPUT_SLOT && inputAdapter.apply(stack).isPresent();
    }

    public boolean canAcceptOutput(ItemStack output) {
        Objects.requireNonNull(output, "output");
        if (output.isEmpty()) {
            return false;
        }
        ItemStack existing = getStackInSlot(OUTPUT_SLOT);
        if (existing.isEmpty()) {
            return output.getCount() <= output.getMaxStackSize();
        }
        return ItemStack.isSameItemSameComponents(existing, output)
            && (long) existing.getCount() + output.getCount() <= existing.getMaxStackSize();
    }

    public void consumeInputExact(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Input consumption must be positive");
        }
        ItemStack consumed = extractItem(INPUT_SLOT, amount, false);
        if (consumed.getCount() != amount) {
            throw new IllegalStateException("Crusher input changed after transaction preflight");
        }
    }

    public void insertOutputExact(ItemStack output) {
        if (!canAcceptOutput(output)) {
            throw new IllegalStateException("Crusher output changed after transaction preflight");
        }
        ItemStack existing = getStackInSlot(OUTPUT_SLOT);
        if (existing.isEmpty()) {
            setStackInSlot(OUTPUT_SLOT, output.copy());
        } else {
            ItemStack merged = existing.copy();
            merged.grow(output.getCount());
            setStackInSlot(OUTPUT_SLOT, merged);
        }
    }

    @Override
    protected void onContentsChanged(int slot) {
        changeListener.run();
    }

    private final class SlotView implements IItemHandler {
        private final int inventorySlot;
        private final boolean allowInsert;
        private final boolean allowExtract;

        private SlotView(int inventorySlot, boolean allowInsert, boolean allowExtract) {
            this.inventorySlot = inventorySlot;
            this.allowInsert = allowInsert;
            this.allowExtract = allowExtract;
        }

        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            validateViewSlot(slot);
            return CrusherInventory.this.getStackInSlot(inventorySlot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            validateViewSlot(slot);
            return allowInsert
                ? CrusherInventory.this.insertItem(inventorySlot, stack, simulate)
                : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            validateViewSlot(slot);
            return allowExtract
                ? CrusherInventory.this.extractItem(inventorySlot, amount, simulate)
                : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            validateViewSlot(slot);
            return CrusherInventory.this.getSlotLimit(inventorySlot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            validateViewSlot(slot);
            return allowInsert && CrusherInventory.this.isItemValid(inventorySlot, stack);
        }

        private void validateViewSlot(int slot) {
            if (slot != 0) {
                throw new IllegalArgumentException("Crusher automation view has one slot");
            }
        }
    }
}
