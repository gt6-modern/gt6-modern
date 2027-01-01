// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.gt6modern.core.form.MaterialFormStack;
import org.gt6modern.core.form.MaterialFormVariant;

/** Shared 12-input/12-output inventory with atomic internal transactions. */
public final class BasicProcessingInventory extends ItemStackHandler {
    public static final int INPUT_SLOTS = 12;
    public static final int OUTPUT_SLOTS = 12;
    public static final int OUTPUT_START = INPUT_SLOTS;
    public static final int SLOT_COUNT = INPUT_SLOTS + OUTPUT_SLOTS;

    private final Function<ItemStack, Optional<MaterialFormStack>> inputAdapter;
    private final Function<MaterialFormStack, ItemStack> outputAdapter;
    private final Runnable changeListener;
    private java.util.function.Predicate<ItemStack> universalAdmission;
    private static final int LV_AUTOCRAFTER_SOURCE_INPUTS = 9;
    private Predicate<ItemStack> lvAutocrafterGuiAdmission;
    private Predicate<ItemStack> lvAutocrafterPaperAdmission;
    private final IItemHandler inputView = new RegionView(0, INPUT_SLOTS, true, false);
    private final IItemHandler outputView = new RegionView(OUTPUT_START, OUTPUT_SLOTS, false, true);

    public BasicProcessingInventory(
        Function<ItemStack, Optional<MaterialFormStack>> inputAdapter,
        Function<MaterialFormStack, ItemStack> outputAdapter,
        Runnable changeListener
    ) {
        super(SLOT_COUNT);
        this.inputAdapter = Objects.requireNonNull(inputAdapter, "inputAdapter");
        this.outputAdapter = Objects.requireNonNull(outputAdapter, "outputAdapter");
        this.changeListener = Objects.requireNonNull(changeListener, "changeListener");
    }

    public IItemHandler inputView() {
        return inputView;
    }

    public IItemHandler outputView() {
        return outputView;
    }

    public List<MaterialFormStack> semanticInputs() {
        List<MaterialFormStack> result = new ArrayList<>();
        for (int slot = 0; slot < INPUT_SLOTS; slot++) {
            inputAdapter.apply(getStackInSlot(slot)).ifPresent(result::add);
        }
        return List.copyOf(result);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        if (slot < 0 || slot >= INPUT_SLOTS) return false;
        return lvAutocrafterSourceSlot(slot) ? lvAutocrafterGuiAdmission.test(stack) : priorAdmission(stack);
    }

    // Legacy normal slots accept ordinary items; external ports retain their own recipe admission.
    void bindLvAutocrafterAdmission(Predicate<ItemStack> guiAdmission, Predicate<ItemStack> paperAdmission) {
        bindAutocrafterGuiAdmission(guiAdmission);
        lvAutocrafterPaperAdmission = Objects.requireNonNull(paperAdmission);
    }

    void bindAutocrafterGuiAdmission(Predicate<ItemStack> guiAdmission) {
        lvAutocrafterGuiAdmission = Objects.requireNonNull(guiAdmission);
    }

    private boolean lvAutocrafterSourceSlot(int slot) {
        return lvAutocrafterGuiAdmission != null && slot >= 0 && slot < LV_AUTOCRAFTER_SOURCE_INPUTS;
    }

    private boolean priorAdmission(ItemStack stack) {
        return universalAdmission == null ? inputAdapter.apply(stack).isPresent() : universalAdmission.test(stack);
    }

    private boolean externalAdmission(int slot, ItemStack stack) {
        if (lvAutocrafterSourceSlot(slot)) {
            // GUI-only higher tiers retain the existing external recipe gate.
            return lvAutocrafterPaperAdmission == null ? priorAdmission(stack)
                : lvAutocrafterGuiAdmission.test(stack)
                    && (lvAutocrafterPaperAdmission.test(stack) || priorAdmission(stack));
        }
        return isItemValid(slot, stack);
    }

    void bindUniversalAdmission(java.util.function.Predicate<ItemStack> admission) {
        universalAdmission = Objects.requireNonNull(admission);
    }

    public void consumeInputsExact(List<MaterialFormStack> inputs) {
        Objects.requireNonNull(inputs, "inputs");
        Map<MaterialFormVariant, Long> required = aggregate(inputs);
        Map<MaterialFormVariant, Long> available = aggregate(semanticInputs());
        for (var entry : required.entrySet()) {
            if (available.getOrDefault(entry.getKey(), 0L) < entry.getValue()) {
                throw new IllegalStateException("Basic-processing inputs changed after preflight");
            }
        }
        for (var entry : required.entrySet()) {
            long remaining = entry.getValue();
            for (int slot = 0; slot < INPUT_SLOTS && remaining > 0; slot++) {
                ItemStack current = getStackInSlot(slot);
                Optional<MaterialFormStack> semantic = inputAdapter.apply(current);
                if (semantic.isEmpty() || !semantic.orElseThrow().variant().equals(entry.getKey())) {
                    continue;
                }
                int amount = Math.toIntExact(Math.min(remaining, current.getCount()));
                ItemStack extracted = extractItem(slot, amount, false);
                if (extracted.getCount() != amount) {
                    throw new IllegalStateException("Basic-processing input commit was not exact");
                }
                remaining -= amount;
            }
        }
    }

    public boolean outputsFit(List<MaterialFormStack> outputs) {
        return plannedOutputState(outputs).isPresent();
    }

    public boolean outputsEmpty() {
        for (int slot = OUTPUT_START; slot < SLOT_COUNT; slot++) {
            if (!getStackInSlot(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public void insertOutputsExact(List<MaterialFormStack> outputs) {
        List<ItemStack> planned = plannedOutputState(outputs).orElseThrow(
            () -> new IllegalStateException("Basic-processing outputs changed after preflight")
        );
        for (int index = 0; index < OUTPUT_SLOTS; index++) {
            setStackInSlot(OUTPUT_START + index, planned.get(index));
        }
    }

    @Override
    protected void onContentsChanged(int slot) {
        changeListener.run();
    }

    private Optional<List<ItemStack>> plannedOutputState(List<MaterialFormStack> outputs) {
        Objects.requireNonNull(outputs, "outputs");
        List<ItemStack> planned = new ArrayList<>(OUTPUT_SLOTS);
        for (int index = 0; index < OUTPUT_SLOTS; index++) {
            planned.add(getStackInSlot(OUTPUT_START + index).copy());
        }
        for (MaterialFormStack output : outputs) {
            Objects.requireNonNull(output, "output");
            ItemStack prototype = outputAdapter.apply(new MaterialFormStack(output.variant(), 1));
            if (prototype.isEmpty()) {
                throw new IllegalArgumentException("Output adapter returned an empty stack");
            }
            long remaining = output.itemCount();
            for (int index = 0; index < OUTPUT_SLOTS && remaining > 0; index++) {
                ItemStack current = planned.get(index);
                if (current.isEmpty() || !ItemStack.isSameItemSameComponents(current, prototype)) {
                    continue;
                }
                int room = Math.min(getSlotLimit(OUTPUT_START + index), current.getMaxStackSize())
                    - current.getCount();
                int inserted = Math.toIntExact(Math.min(remaining, Math.max(0, room)));
                if (inserted > 0) {
                    ItemStack merged = current.copy();
                    merged.grow(inserted);
                    planned.set(index, merged);
                    remaining -= inserted;
                }
            }
            for (int index = 0; index < OUTPUT_SLOTS && remaining > 0; index++) {
                if (!planned.get(index).isEmpty()) {
                    continue;
                }
                int limit = Math.min(getSlotLimit(OUTPUT_START + index), prototype.getMaxStackSize());
                int inserted = Math.toIntExact(Math.min(remaining, limit));
                planned.set(index, prototype.copyWithCount(inserted));
                remaining -= inserted;
            }
            if (remaining > 0) {
                return Optional.empty();
            }
        }
        return Optional.of(List.copyOf(planned));
    }

    private static Map<MaterialFormVariant, Long> aggregate(List<MaterialFormStack> stacks) {
        Map<MaterialFormVariant, Long> result = new HashMap<>();
        for (MaterialFormStack stack : stacks) {
            Objects.requireNonNull(stack, "stack");
            result.merge(stack.variant(), stack.itemCount(), Math::addExact);
        }
        return result;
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
            return BasicProcessingInventory.this.getStackInSlot(absolute(slot));
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!allowInsert) return stack;
            int index = absolute(slot);
            if (lvAutocrafterSourceSlot(index) && !externalAdmission(index, stack)) return stack;
            return BasicProcessingInventory.this.insertItem(index, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return allowExtract
                ? BasicProcessingInventory.this.extractItem(absolute(slot), amount, simulate)
                : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return BasicProcessingInventory.this.getSlotLimit(absolute(slot));
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return allowInsert && externalAdmission(absolute(slot), stack);
        }

        private int absolute(int slot) {
            if (slot < 0 || slot >= count) {
                throw new IndexOutOfBoundsException("Basic-processing view slot: " + slot);
            }
            return start + slot;
        }
    }
}
