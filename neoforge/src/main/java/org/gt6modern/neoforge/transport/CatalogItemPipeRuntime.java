// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.transport.CatalogItemPipeState;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.attachment.AttachmentDirections;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;

/**
 * Platform inventory adapter for one catalog {@code ITEM_PIPE}.
 *
 * <p>The reviewed core {@link CatalogItemPipeState} is the sole source of transfer
 * accounting and source-side origin state. This adapter owns only the raw stacks, a
 * changed callback and the capability-facing handlers. It performs no world routing;
 * routing and the block-entity/capability wiring are added by a later integration batch.
 *
 * <p>Input admission is empty-slot-only: an existing occupied slot is never merged
 * into. Extraction relies on the established item-extract attachments and the legacy
 * rule that {@code disabledOutputs} gates active sending, not external inventory
 * extraction.
 */
final class CatalogItemPipeRuntime {
    private static final int SCHEMA_VERSION = 1;
    private static final String SCHEMA_VERSION_KEY = "schema_version";
    private static final String INVENTORY_KEY = "inventory";
    private static final String COUNTER_WINDOW_KEY = "counter_window";
    private static final String TRANSFERS_KEY = "transfers";
    private static final String RECEIVED_FROM_KEY = "received_from";
    private static final String PREVIOUS_RECEIVED_FROM_KEY = "previous_received_from";
    private static final String DISABLED_INPUTS_KEY = "disabled_inputs";
    private static final String DISABLED_OUTPUTS_KEY = "disabled_outputs";
    private static final String SLOT_KEY = "Slot";

    private final TransportCatalogEntry definition;
    private final SideAttachmentComponent attachments;
    private final Runnable changed;
    private final BooleanSupplier unavailable;
    private final CatalogItemPipeState state;
    private final RawInventory inventory;

    private final IItemHandler contextFreeHandler;

    CatalogItemPipeRuntime(
        TransportCatalogEntry definition,
        SideAttachmentComponent attachments,
        Runnable changed,
        BooleanSupplier unavailable
    ) {
        this.definition = Objects.requireNonNull(definition, "definition");
        this.attachments = Objects.requireNonNull(attachments, "attachments");
        this.changed = Objects.requireNonNull(changed, "changed");
        this.unavailable = Objects.requireNonNull(unavailable, "unavailable");
        if (definition.kind() != TransportKind.ITEM_PIPE) {
            throw new IllegalArgumentException(
                "Not an ITEM_PIPE definition: " + definition.id() + " (" + definition.kind() + ")"
            );
        }
        if (definition.capacity() <= 0 || definition.capacity() > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(
                "Capacity not convertible to a positive int: " + definition.capacity()
            );
        }
        this.state = new CatalogItemPipeState((int) definition.capacity());
        this.inventory = new RawInventory((int) definition.capacity());
        this.contextFreeHandler = new ContextFreeHandler();
    }

    private boolean isUnavailable() {
        return unavailable.getAsBoolean();
    }

    // ---- package-visible API -------------------------------------------------

    CatalogItemPipeState state() {
        return state;
    }

    TransportCatalogEntry definition() {
        return definition;
    }

    IItemHandler itemHandler(Direction side) {
        return side == null ? contextFreeHandler : new SidedHandler(side);
    }

    boolean isEmpty() {
        return inventory.isEmpty();
    }

    ItemStack stackInSlot(int slot) {
        return inventory.getStackInSlot(slot).copy();
    }

    int slots() {
        return inventory.getSlots();
    }

    /**
     * Whether {@code side} may emit {@code stack} through active output. Checks the
     * removed flag, the output-disabled mask and the outlet attachment item-extract
     * filter. Never uses endpoint connection policy (item filters allow endpoints while
     * still blocking pipe-to-pipe).
     */
    boolean canOutput(Direction side, ItemStack stack) {
        Objects.requireNonNull(side, "side");
        if (stack == null || stack.isEmpty() || isUnavailable()) {
            return false;
        }
        AttachmentSide attachmentSide = AttachmentDirections.attachmentSide(side);
        if (state.isOutputDisabled(attachmentSide)) {
            return false;
        }
        return attachments.allowsItemExtract(attachmentSide, stack);
    }

    /**
     * Moves one stack from the given raw source slot to {@code destination} through the
     * shared transactional helper. This method never charges transfer budget: the future
     * route coordinator commits one {@code state.recordTransfer} per real path node only
     * after a positive moved count.
     */
    int moveStackTo(
        int sourceSlot,
        CatalogItemPipeRuntime outlet,
        Direction side,
        IItemHandler destination
    ) {
        Objects.requireNonNull(outlet, "outlet");
        Objects.requireNonNull(side, "side");
        Objects.requireNonNull(destination, "destination");
        if (isUnavailable() || outlet.isUnavailable()) {
            return 0;
        }
        ItemStack candidate = inventory.getStackInSlot(sourceSlot);
        if (candidate.isEmpty()) {
            return 0;
        }
        AttachmentSide attachmentSide = AttachmentDirections.attachmentSide(side);
        if (outlet == this && state.receivedFrom() == attachmentSide) {
            // Anti-return: a pipe never routes a stack back to the origin it received from.
            return 0;
        }
        // The destination outlet pipe's cover/mask gates active output to that face.
        if (!outlet.canOutput(side, candidate)) {
            return 0;
        }
        return TransactionalItemTransfer.move(inventory, sourceSlot, destination, 64);
    }

    void cycleSideConfiguration(Direction side) {
        Objects.requireNonNull(side, "side");
        state.cycleSideConfiguration(AttachmentDirections.attachmentSide(side));
        changed.run();
    }

    boolean recordTransfer(long gameTime) {
        boolean accepted = state.recordTransfer(gameTime);
        if (accepted) {
            changed.run();
        }
        return accepted;
    }

    // ---- persistence ---------------------------------------------------------

    CompoundTag save(HolderLookup.Provider registries) {
        Objects.requireNonNull(registries, "registries");
        CompoundTag tag = new CompoundTag();
        tag.putInt(SCHEMA_VERSION_KEY, SCHEMA_VERSION);
        tag.put(INVENTORY_KEY, inventory.serializeNBT(registries));
        CatalogItemPipeState.Snapshot snapshot = state.snapshot();
        tag.putLong(COUNTER_WINDOW_KEY, snapshot.counterWindow());
        tag.putInt(TRANSFERS_KEY, snapshot.transfers());
        if (snapshot.receivedFrom() != null) {
            tag.putString(RECEIVED_FROM_KEY, snapshot.receivedFrom().serializedName());
        }
        if (snapshot.previousReceivedFrom() != null) {
            tag.putString(
                PREVIOUS_RECEIVED_FROM_KEY,
                snapshot.previousReceivedFrom().serializedName()
            );
        }
        tag.putInt(DISABLED_INPUTS_KEY, snapshot.disabledInputs());
        tag.putInt(DISABLED_OUTPUTS_KEY, snapshot.disabledOutputs());
        return tag;
    }

    void load(CompoundTag tag, HolderLookup.Provider registries) {
        Objects.requireNonNull(tag, "tag");
        Objects.requireNonNull(registries, "registries");
        if (!tag.contains(SCHEMA_VERSION_KEY, Tag.TAG_INT)
                || tag.getInt(SCHEMA_VERSION_KEY) != SCHEMA_VERSION) {
            throw new IllegalArgumentException(
                "Unsupported catalog item pipe schema: "
                    + (tag.contains(SCHEMA_VERSION_KEY, Tag.TAG_INT)
                        ? tag.getInt(SCHEMA_VERSION_KEY)
                        : "missing")
            );
        }
        if (!tag.contains(INVENTORY_KEY, Tag.TAG_COMPOUND)
                || !tag.contains(COUNTER_WINDOW_KEY, Tag.TAG_LONG)
                || !tag.contains(TRANSFERS_KEY, Tag.TAG_INT)
                || !tag.contains(DISABLED_INPUTS_KEY, Tag.TAG_INT)
                || !tag.contains(DISABLED_OUTPUTS_KEY, Tag.TAG_INT)
                || (tag.contains(RECEIVED_FROM_KEY)
                    && !tag.contains(RECEIVED_FROM_KEY, Tag.TAG_STRING))
                || (tag.contains(PREVIOUS_RECEIVED_FROM_KEY)
                    && !tag.contains(PREVIOUS_RECEIVED_FROM_KEY, Tag.TAG_STRING))) {
            throw new IllegalArgumentException("Incomplete catalog item pipe envelope");
        }

        // Validate the raw inventory envelope before deserializing anything, so a
        // malformed save can never allocate based on an unchecked size or install
        // partial content.
        int expectedSlots = inventory.getSlots();
        CompoundTag inventoryTag = tag.getCompound(INVENTORY_KEY);
        if (!inventoryTag.contains("Size", Tag.TAG_INT)
                || inventoryTag.getInt("Size") != expectedSlots
                || !inventoryTag.contains("Items", Tag.TAG_LIST)) {
            throw new IllegalArgumentException("Inventory size mismatch or missing Items list");
        }
        ListTag items = inventoryTag.getList("Items", Tag.TAG_COMPOUND);
        if (items.size() > expectedSlots) {
            throw new IllegalArgumentException("Inventory contains more entries than slots");
        }
        boolean[] seenSlots = new boolean[expectedSlots];
        for (int index = 0; index < items.size(); index++) {
            CompoundTag itemTag = items.getCompound(index);
            if (!itemTag.contains(SLOT_KEY, Tag.TAG_INT)) {
                throw new IllegalArgumentException("Inventory entry missing slot index");
            }
            int slot = itemTag.getInt(SLOT_KEY);
            if (slot < 0 || slot >= expectedSlots) {
                throw new IllegalArgumentException("Inventory slot out of range: " + slot);
            }
            if (seenSlots[slot]) {
                throw new IllegalArgumentException("Duplicate inventory slot: " + slot);
            }
            seenSlots[slot] = true;
        }

        // Deserialize a detached handler only after the envelope shape is proven.
        ItemStackHandler parsed = new ItemStackHandler(expectedSlots);
        parsed.deserializeNBT(registries, inventoryTag);
        if (parsed.getSlots() != expectedSlots) {
            throw new IllegalArgumentException(
                "Inventory size mismatch: expected " + expectedSlots
                    + " but got " + parsed.getSlots()
            );
        }
        // The detached handler must round-trip the exact original tag; this rejects
        // unknown/invalid/duplicate entries that deserialization silently ignores.
        if (!parsed.serializeNBT(registries).equals(inventoryTag)) {
            throw new IllegalArgumentException("Inventory tag is not a faithful round-trip");
        }
        for (int slot = 0; slot < parsed.getSlots(); slot++) {
            ItemStack stack = parsed.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getCount() <= 0
                    || stack.getCount() > Math.min(64, stack.getMaxStackSize())) {
                throw new IllegalArgumentException("Stack out of range in slot " + slot);
            }
        }

        CatalogItemPipeState.Snapshot snapshot = new CatalogItemPipeState.Snapshot(
            tag.getLong(COUNTER_WINDOW_KEY),
            tag.getInt(TRANSFERS_KEY),
            readSide(tag, RECEIVED_FROM_KEY),
            readSide(tag, PREVIOUS_RECEIVED_FROM_KEY),
            tag.getInt(DISABLED_INPUTS_KEY),
            tag.getInt(DISABLED_OUTPUTS_KEY)
        );

        // Snapshot validation must also stay detached so a malformed state leaves the
        // live state untouched.
        CatalogItemPipeState target = new CatalogItemPipeState((int) definition.capacity());
        target.restore(snapshot);

        // Everything validated: overwrite exact live slots, then swap state. A malformed
        // save never reaches this point, so current state/inventory stays untouched.
        for (int slot = 0; slot < expectedSlots; slot++) {
            inventory.setStackInSlot(slot, parsed.getStackInSlot(slot).copy());
        }
        state.restore(snapshot);
    }

    /**
     * Clears every raw slot as well as the input origin and returns copies for a
     * one-shot world drop. A second call returns an empty list.
     */
    List<ItemStack> drainContents() {
        List<ItemStack> drained = inventory.drain();
        if (state.receivedFrom() != null || state.previousReceivedFrom() != null) {
            state.restore(new CatalogItemPipeState.Snapshot(
                state.snapshot().counterWindow(),
                state.snapshot().transfers(),
                null,
                null,
                state.disabledInputs(),
                state.disabledOutputs()
            ));
        }
        return drained;
    }

    private static AttachmentSide readSide(CompoundTag tag, String key) {
        if (!tag.contains(key, Tag.TAG_STRING)) {
            return null;
        }
        return AttachmentSide.parse(tag.getString(key));
    }

    // ---- raw inventory -------------------------------------------------------

    /** Raw slot storage. Only exposes copies except for the transactional helper. */
    private final class RawInventory extends ItemStackHandler {
        RawInventory(int size) {
            super(size);
        }

        @Override
        protected void onContentsChanged(int slot) {
            changed.run();
        }

        boolean isEmpty() {
            for (int slot = 0; slot < getSlots(); slot++) {
                if (!getStackInSlot(slot).isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        List<ItemStack> drain() {
            List<ItemStack> drained = new ArrayList<>();
            for (int slot = 0; slot < getSlots(); slot++) {
                ItemStack stack = getStackInSlot(slot);
                if (!stack.isEmpty()) {
                    drained.add(stack.copy());
                    setStackInSlot(slot, ItemStack.EMPTY);
                }
            }
            return drained;
        }
    }

    // ---- capability-facing handlers -----------------------------------------

    /**
     * Normal handler with a fixed external face. Inputs require the slot to be empty and
     * admit only when {@link CatalogItemPipeState#canAcceptFrom} and the face attachment
     * allow insertion. Extraction follows existing extract attachments; the output mask
     * gates active sending but never external extraction.
     */
    private final class SidedHandler implements IItemHandler {
        private final Direction side;
        private final AttachmentSide attachmentSide;

        SidedHandler(Direction side) {
            this.side = side;
            this.attachmentSide = AttachmentDirections.attachmentSide(side);
        }

        @Override
        public int getSlots() {
            return inventory.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inventory.getStackInSlot(slot).copy();
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack == null || stack.isEmpty()) {
                return stack == null ? ItemStack.EMPTY : stack;
            }
            if (slot < 0 || slot >= getSlots()) {
                throw new IndexOutOfBoundsException("Slot " + slot + " out of range");
            }
            if (isUnavailable()) {
                return stack;
            }
            if (!inventory.getStackInSlot(slot).isEmpty()) {
                return stack;
            }
            boolean inventoryEmpty = inventory.isEmpty();
            if (!state.canAcceptFrom(attachmentSide, inventoryEmpty)) {
                return stack;
            }
            if (!attachments.allowsItemInsert(attachmentSide, stack)) {
                return stack;
            }
            ItemStack remainder = inventory.insertItem(slot, stack, simulate);
            if (!simulate && remainder.getCount() != stack.getCount()) {
                state.recordInput(attachmentSide, inventoryEmpty);
            }
            return remainder;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (amount <= 0) {
                return ItemStack.EMPTY;
            }
            if (slot < 0 || slot >= getSlots()) {
                throw new IndexOutOfBoundsException("Slot " + slot + " out of range");
            }
            if (isUnavailable()) {
                return ItemStack.EMPTY;
            }
            ItemStack available = inventory.getStackInSlot(slot);
            if (available.isEmpty()) {
                return ItemStack.EMPTY;
            }
            if (!attachments.allowsItemExtract(attachmentSide, available)) {
                return ItemStack.EMPTY;
            }
            return inventory.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return inventory.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (isUnavailable() || stack == null || stack.isEmpty()) {
                return false;
            }
            if (!inventory.getStackInSlot(slot).isEmpty()) {
                return false;
            }
            if (!state.canAcceptFrom(attachmentSide, inventory.isEmpty())) {
                return false;
            }
            return attachments.allowsItemInsert(attachmentSide, stack);
        }
    }

    /**
     * Context-free handler (no physical side). Bypasses face filters and masks but stays
     * guarded: unavailable blocks all mutation and insertion is empty-slot-only. Because
     * no physical origin is supplied, inserting into an empty inventory first clears any
     * prior origin via {@link CatalogItemPipeState#finishAttempt(boolean)} and never calls
     * {@code recordInput(null)}.
     */
    private final class ContextFreeHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return inventory.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inventory.getStackInSlot(slot).copy();
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack == null || stack.isEmpty()) {
                return stack == null ? ItemStack.EMPTY : stack;
            }
            if (slot < 0 || slot >= getSlots()) {
                throw new IndexOutOfBoundsException("Slot " + slot + " out of range");
            }
            if (isUnavailable()) {
                return stack;
            }
            if (!inventory.getStackInSlot(slot).isEmpty()) {
                return stack;
            }
            boolean inventoryWasEmpty = inventory.isEmpty();
            ItemStack remainder = inventory.insertItem(slot, stack, simulate);
            if (!simulate && remainder.getCount() != stack.getCount() && inventoryWasEmpty) {
                // No physical origin is supplied: clear any prior origin only after a real,
                // non-zero accepted insertion.
                state.finishAttempt(true);
            }
            return remainder;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (amount <= 0) {
                return ItemStack.EMPTY;
            }
            if (slot < 0 || slot >= getSlots()) {
                throw new IndexOutOfBoundsException("Slot " + slot + " out of range");
            }
            if (isUnavailable()) {
                return ItemStack.EMPTY;
            }
            return inventory.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return inventory.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (isUnavailable() || stack == null || stack.isEmpty()) {
                return false;
            }
            return inventory.getStackInSlot(slot).isEmpty();
        }
    }
}
