// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.storage.MassStorageState;

public final class CatalogMassStorageRuntime {
    private final MassStorageState<StackKey> state;
    private final Runnable changed;
    private final BooleanSupplier active;
    private final java.util.function.Supplier<IItemHandler> downwardTarget;
    private boolean busy;
    private boolean dirty = true;

    public CatalogMassStorageRuntime(int capacity, Runnable changed, BooleanSupplier active) {
        this(capacity, changed, active, () -> null);
    }

    public CatalogMassStorageRuntime(int capacity, Runnable changed, BooleanSupplier active,
            java.util.function.Supplier<IItemHandler> downwardTarget) {
        this.changed = Objects.requireNonNull(changed);
        this.active = Objects.requireNonNull(active);
        this.downwardTarget = Objects.requireNonNull(downwardTarget);
        this.state = new MassStorageState<>(capacity);
    }

    public static boolean handles(MachineCatalogEntry entry) {
        if (entry == null) {
            return false;
        }
        switch (entry.legacyClass()) {
            case "MultiTileEntityMassStorageStandard":
            case "MultiTileEntityMassStorageLogistics":
            case "MultiTileEntityMassStorageBarrel":
            case "MultiTileEntityMassStorageBox":
                return true;
            default:
                return false;
        }
    }

    public static int capacityFor(MachineCatalogEntry entry) {
        if (!handles(entry)) {
            throw new IllegalArgumentException("Unsupported mass storage entry: " + entry);
        }
        String legacy = entry.legacyClass();
        if (legacy.endsWith("Standard") || legacy.endsWith("Logistics")) {
            return 1000000;
        }
        long cap = entry.capacity();
        if (cap <= 0 || cap > Integer.MAX_VALUE - 256) {
            throw new IllegalArgumentException("Invalid capacity for mass storage entry: " + cap);
        }
        return (int) cap;
    }

    public int wholeCount() {
        return state.wholeCount();
    }

    public long partialUnits() {
        return state.partialUnits();
    }

    public int capacity() {
        return state.capacity();
    }

    public int mode() {
        return state.mode();
    }

    public ItemStack filterStack() {
        StackKey filter = state.filter();
        return filter == null ? ItemStack.EMPTY : filter.template.copyWithCount(1);
    }

    public void setMode(int mode) {
        if (busy) {
            throw new IllegalStateException("Cannot change mode while busy");
        }
        if (this.state.mode() != mode) {
            this.state.setMode(mode);
            markChanged();
        }
    }

    private void markChanged() {
        this.dirty = true;
        this.changed.run();
    }

    private static final class StackKey {
        private final ItemStack template;

        private StackKey(ItemStack input) {
            this.template = input.copyWithCount(1);
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof StackKey key
                && ItemStack.isSameItemSameComponents(this.template, key.template);
        }

        @Override
        public int hashCode() {
            return this.template.getItem().hashCode();
        }
    }

        public ItemStack insert(ItemStack stack, boolean simulate) {
        Objects.requireNonNull(stack);
        if (busy || stack.isEmpty()) {
            return stack.copy();
        }
        StackKey key = new StackKey(stack);
        StackKey stored = state.filter();
        boolean convertible = stored != null
                && MassStorageForms.compatible(stored.template, stack);
        long units = MassStorageForms.describe(stack)
                .map(MassStorageForms.Form::units).orElse(0L);
        int accepted = state.insert(key, units, stack.getCount(), convertible, simulate);
        if (accepted > 0 && !simulate) {
            markChanged();
            if ((state.mode() & MassStorageState.MODE_OVERFLOW) != 0) {
                emitOverflow(downwardTarget.get(), false);
            }
        }
        return accepted == stack.getCount()
                ? ItemStack.EMPTY
                : stack.copyWithCount(stack.getCount() - accepted);
    }

    public ItemStack extract(int amount, boolean simulate) {
        if (busy || amount <= 0) {
            return ItemStack.EMPTY;
        }
        StackKey stored = state.filter();
        if (stored == null) {
            return ItemStack.EMPTY;
        }
        ItemStack template = stored.template;
        int taken = state.extract(Math.min(amount, template.getMaxStackSize()), simulate);
        if (taken <= 0) {
            return ItemStack.EMPTY;
        }
        if (!simulate) {
            markChanged();
        }
        return template.copyWithCount(taken);
    }

    public int normalize() {
        if (busy || (state.mode() & MassStorageState.MODE_SEALED) != 0) {
            return 0;
        }
        int normalized = state.normalize();
        if (normalized > 0) {
            markChanged();
        }
        return normalized;
    }
    public IItemHandler conveyorSource(IItemHandler sided) {
        final class ExtractionView implements IItemHandler {
            MassStorageState.Snapshot<StackKey> before;
            int extracted;
            @Override public int getSlots() { return sided.getSlots(); }
            @Override public ItemStack getStackInSlot(int slot) { return sided.getStackInSlot(slot); }
            @Override public int getSlotLimit(int slot) { return sided.getSlotLimit(slot); }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return false; }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return stack.copy(); }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (!simulate) before = state.snapshot();
                ItemStack result = sided.extractItem(slot, amount, simulate);
                if (!simulate) extracted = result.getCount();
                return result;
            }
            ItemStack restore(int slot, ItemStack remainder) {
                if (slot != 1 || before == null || before.filter() == null
                    || !ItemStack.isSameItemSameComponents(before.filter().template, remainder)
                    || remainder.getCount() > extracted) return remainder.copy();
                // snapshot predates ONLY this extraction, with a remainder after actual delivery.
                state.restore(new MassStorageState.Snapshot<>(before.schemaVersion(), before.capacity(),
                    before.filter(), before.unitsPerItem(), before.wholeCount() - extracted + remainder.getCount(),
                    before.partialUnits(), before.mode()));
                extracted -= remainder.getCount();
                markChanged();
                return ItemStack.EMPTY;
            }
        }
        ExtractionView view = new ExtractionView();
        return org.gt6modern.neoforge.attachment.ConveyorCoverHosts.ownedSource(view, view::restore);
    }

    public IItemHandler itemHandler(Direction side) {
    return new IItemHandler() {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            checkSlot(slot);
            if (slot == 0) {
                return ItemStack.EMPTY;
            }
            if (!active.getAsBoolean() || state.wholeCount() == 0) {
                return ItemStack.EMPTY;
            }
            return CatalogMassStorageRuntime.this.filterStack().copyWithCount(state.wholeCount());
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            checkSlot(slot);
            if (slot != 0 || !active.getAsBoolean() || busy
                    || (side == Direction.DOWN && !state.canInsertFromBottom())) {
                return stack.copy();
            }
            return CatalogMassStorageRuntime.this.insert(stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            checkSlot(slot);
            if (slot != 1 || !active.getAsBoolean() || busy) {
                return ItemStack.EMPTY;
            }
            return CatalogMassStorageRuntime.this.extract(amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            checkSlot(slot);
            return slot == 0 ? 64 : state.maxContent();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            checkSlot(slot);
            if (slot != 0 || !active.getAsBoolean() || busy
                    || (side == Direction.DOWN && !state.canInsertFromBottom())
                    || stack.isEmpty()) {
                return false;
            }
            return CatalogMassStorageRuntime.this.insert(stack, true).getCount() < stack.getCount();
        }
    };
}

private static void checkSlot(int slot) {
    if (slot < 0 || slot > 1) {
        throw new IndexOutOfBoundsException("Slot " + slot + " out of bounds for 2 slots");
    }
}
    public CompoundTag save(HolderLookup.Provider registries) {
    CompoundTag tag = new CompoundTag();
    tag.putInt("schema", 1);
    tag.putInt("capacity", state.capacity());
    MassStorageState.Snapshot<StackKey> snap = state.snapshot();
    tag.putInt("mode", snap.mode());
    tag.putInt("whole", snap.wholeCount());
    tag.putLong("partial", snap.partialUnits());
    tag.putLong("units", snap.unitsPerItem());
    tag.putBoolean("has_filter", false);
    if (state.filter() != null) {
        tag.putBoolean("has_filter", true);
        ItemStack template = state.filter().template;
        ItemStack copy = template.copy();
        copy.setCount(1);
        tag.put("filter", copy.save(registries));
    }
    return tag;
}

public void load(CompoundTag tag, HolderLookup.Provider registries) {
    if (busy) {
        throw new IllegalStateException("MassStorage: cannot load while busy");
    }
    Objects.requireNonNull(tag, "tag");
    requireType(tag, "schema", Tag.TAG_INT);
    requireType(tag, "capacity", Tag.TAG_INT);
    requireType(tag, "mode", Tag.TAG_INT);
    requireType(tag, "whole", Tag.TAG_INT);
    requireType(tag, "partial", Tag.TAG_LONG);
    requireType(tag, "units", Tag.TAG_LONG);
    requireType(tag, "has_filter", Tag.TAG_BYTE);

    byte hasFilterRaw = tag.getByte("has_filter");
    if (hasFilterRaw != 0 && hasFilterRaw != 1) {
        throw new IllegalArgumentException("MassStorage: malformed has_filter byte " + hasFilterRaw);
    }

    StackKey key = null;
    if (hasFilterRaw == 1) {
        requireType(tag, "filter", Tag.TAG_COMPOUND);
        ItemStack parsed = ItemStack.parse(registries, tag.getCompound("filter"))
                .orElseThrow(() -> new IllegalArgumentException("MassStorage: unparseable filter item"));
        if (parsed.isEmpty() || parsed.getCount() != 1) {
            throw new IllegalArgumentException("MassStorage: filter must be a single item");
        }
        key = new StackKey(parsed);
    } else {
        if (tag.contains("filter")) {
            throw new IllegalArgumentException("MassStorage: filter present with has_filter=false");
        }
    }

    long expectedUnits = key != null
            ? MassStorageForms.describe(key.template).map(MassStorageForms.Form::units).orElse(0L)
            : 0L;
    long savedUnits = tag.getLong("units");
    if (savedUnits != expectedUnits) {
        throw new IllegalArgumentException("MassStorage: units mismatch, saved=" + savedUnits + " expected=" + expectedUnits);
    }

    MassStorageState.Snapshot<StackKey> snap = new MassStorageState.Snapshot<>(
            tag.getInt("schema"),
            tag.getInt("capacity"),
            key,
            savedUnits,
            tag.getInt("whole"),
            tag.getLong("partial"),
            tag.getInt("mode"));

    state.restore(snap);
    markChanged();
}

private static void requireType(CompoundTag tag, String name, int type) {
    if (!tag.contains(name, type)) {
        throw new IllegalArgumentException("MassStorage: missing or wrong type for '" + name + "' (expected " + type + ")");
    }
}
        /**
     * Automatic downward transfer driver (server thread only).
     *
     * Disabled outputs are skipped; simulation / check-mode is skipped when the
     * runtime is clean except on periodic (100 tick) boundaries. After this call
     * the host must supply {@code below} with TOP (downward) access.
     *
     * Relies on the {@link IItemHandler} contract: a returned remainder must be
     * a stack that was not accepted and (if non-empty) must have the same
     * identity as the offered stack. Dishonest handlers cannot be recovered by
     * this model.
     */
    private boolean tickGateDue(long gameTime) {
        if (active == null || !active.getAsBoolean()) return false;
        if (busy) return false;
        if ((state.mode() & MassStorageState.MODE_SEALED) != 0) return false;
        if (!dirty && Math.floorMod(gameTime, 100) != 0) return false;
        boolean eligible = state.filter() != null && state.outputLimit(1) > 0;
        // Clear before any supplier call so a re-entrant callback cannot
        // re-trigger us, and so we do not lose the dirty flag if the
        // (possibly absent) downward target or output throws. An absent or
        // unresolved target still advances past this tick.
        dirty = false;
        return eligible;
    }

    public int tick(long gameTime) {
        if (!tickGateDue(gameTime)) return 0;
        IItemHandler target = downwardTarget.get();
        if (target == null) return 0;
        return outputDownward(target, false);
    }

    public int tick(long gameTime, IItemHandler below) {
        if (!tickGateDue(gameTime)) return 0;
        return outputDownward(below, false);
    }

    /**
     * Offer storable items downward into {@code below}. In simulate mode no
     * catalog / state / dirty / callback mutation occurs. In execute mode the
     * catalog is only mutated once the target actually accepts an offer;
     * {@code markChanged()} is invoked (outside the busy window) when any item
     * moved.
     *
     * The budget is computed from {@code state.outputLimit(...)}:
     * AUTO_OUTPUT limits to one stack of the filter template, OVERFLOW limits
     * to the overflow beyond capacity (capped defensively at 256). Any other
     * mode yields a zero budget.
     */
    public int outputDownward(IItemHandler below, boolean simulate) {
        return transferDownward(below, simulate, false);
    }

    public int emitOverflow(IItemHandler below, boolean simulate) {
        return transferDownward(below, simulate, true);
    }

    private int transferDownward(IItemHandler below, boolean simulate, boolean overflowOnly) {
        if (below == null) return 0;
        if (busy) return 0;
        if (active == null || !active.getAsBoolean()) return 0;
        if ((state.mode() & MassStorageState.MODE_SEALED) != 0) return 0;
        if (state.filter() == null || state.filter().template == null) return 0;

        ItemStack template = state.filter().template;
        int whole = state.wholeCount();

        int budget;
        int mode = state.mode();
        if (!overflowOnly && (mode & MassStorageState.MODE_AUTO_OUTPUT) != 0) {
            int limit = state.outputLimit(template.getMaxStackSize());
            budget = Math.min(whole, limit);
        } else if ((mode & MassStorageState.MODE_OVERFLOW) != 0) {
            int limit = state.outputLimit(256);
            budget = Math.min(Math.max(0, whole - state.capacity()), limit);
        } else {
            return 0;
        }
        if (budget <= 0) return 0;

        int maxPerSlot = template.getMaxStackSize();
        int moved = 0;
        busy = true;
        try {
            int slots = below.getSlots();
            int remaining = budget;
            boolean progress = true;
            while (remaining > 0 && progress) {
                progress = false;
                for (int slot = 0; slot < slots && remaining > 0; slot++) {
                    int offered = Math.min(remaining, maxPerSlot);
                    ItemStack offer = template.copyWithCount(offered);
                    ItemStack rem = below.insertItem(slot, offer, simulate);

                    int remCount = 0;
                    if (!Objects.requireNonNull(rem).isEmpty()) {
                        remCount = rem.getCount();
                        if (remCount <= 0 || remCount > offered) {
                            throw new IllegalStateException(
                                    "IItemHandler contract violation: bad remainder count " + remCount);
                        }
                        if (!ItemStack.isSameItemSameComponents(rem, template)) {
                            throw new IllegalStateException(
                                    "IItemHandler contract violation: remainder identity mismatch");
                        }
                    }

                    int accepted = offered - remCount;
                    if (accepted <= 0) continue;

                    if (!simulate) {
                        // Remove only after the target accepted; a failed
                        // extract would mean the target and catalog disagree.
                        int removed = state.extract(accepted, false);
                        if (removed != accepted) {
                            throw new IllegalStateException(
                                    "Catalog extract mismatch: expected " + accepted + " got " + removed);
                        }
                    }
                    moved += accepted;
                    remaining -= accepted;
                    progress = true;
                }
                if (simulate) break;
            }
        } finally {
            busy = false;
            if (!simulate && moved > 0) {
                markChanged();
            }
        }
        return moved;
    }
    public record Removal(java.util.List<ItemStack> drops, CompoundTag portableState) {}

    private static long emitPartial(ItemStack template,long units,java.util.List<ItemStack> drops){
        if(units<=0L)return 0L;
        java.util.List<MassStorageForms.Candidate> candidates=MassStorageForms.partialCandidates(template);
        org.gt6modern.core.machine.storage.MassStoragePartialPlan.Plan plan=
            org.gt6modern.core.machine.storage.MassStoragePartialPlan.plan(
                units,candidates.stream().map(MassStorageForms.Candidate::units).toList());
        java.util.List<Long> counts=plan.counts();
        for(int i=0;i<candidates.size()&&i<counts.size();i++){
            long remaining=counts.get(i);
            ItemStack stack=candidates.get(i).stack();
            int max=stack.getMaxStackSize();
            if(max<=0)max=1;
            while(remaining>0L){
                int chunk=(int)Math.min((long)max,remaining);
                ItemStack copy=stack.copy();
                copy.setCount(chunk);
                drops.add(copy);
                remaining-=chunk;
            }
        }
        return plan.remainderUnits();
    }

    public Removal takeForRemoval(HolderLookup.Provider registries){
        return takeForRemoval(registries,(stack,count)->{
            throw new IllegalStateException("Mass storage removal requires an explicit surplus sink");
        });
    }

    public Removal takeForRemoval(HolderLookup.Provider registries,java.util.function.ObjIntConsumer<ItemStack> surplusSink){
        if(this.busy){
            throw new IllegalStateException("Mass storage busy; removal not permitted");
        }
        boolean sealed=(this.state.mode()&MassStorageState.MODE_SEALED)!=0;
        long originalWhole=this.state.wholeCount();
        long originalPartial=this.state.partialUnits();
        StackKey originalFilter=this.state.filter();
        ItemStack chunkTemplate=originalFilter!=null?originalFilter.template:ItemStack.EMPTY;
        boolean hasWholeTemplate=chunkTemplate!=null&&!chunkTemplate.isEmpty();
        boolean debugWhole=hasWholeTemplate&&EnderGarbageItemPool.isSourceDebugItem(chunkTemplate);
        int nativeMax=1;
        if(hasWholeTemplate){
            nativeMax=chunkTemplate.getMaxStackSize();
            if(nativeMax<=0)nativeMax=1;
        }
        long boundedWhole=sealed?originalWhole:(debugWhole?0L:originalWhole);
        long surplusWhole=0L;
        if(!sealed&&!debugWhole&&hasWholeTemplate){
            long physicalCapacity=512L*(long)nativeMax;
            if(boundedWhole>physicalCapacity){
                surplusWhole=boundedWhole-physicalCapacity;
                boundedWhole=physicalCapacity;
            }
        }else if(!sealed&&!debugWhole&&!hasWholeTemplate){
            surplusWhole=boundedWhole;
            boundedWhole=0L;
        }
        this.busy=true;
        try{
            CompoundTag portable=this.save(registries);
            java.util.List<ItemStack> drops=new java.util.ArrayList<>();
            // legacy breakBlock drops partial forms even when sealed.
            long remainingPartial=emitPartial(this.filterStack(),originalPartial,drops);
            portable.putLong("partial",remainingPartial);
            long wholeAfter;
            if(sealed){
                wholeAfter=originalWhole;
            }else{
                wholeAfter=0L;
                if(debugWhole){
                    // debug whole items are neither physically dropped nor sinked.
                }else if(hasWholeTemplate){
                    long remainingWhole=boundedWhole;
                    while(remainingWhole>0L){
                        int chunk=(int)Math.min((long)nativeMax,remainingWhole);
                        ItemStack copy=chunkTemplate.copy();
                        copy.setCount(chunk);
                        drops.add(copy);
                        remainingWhole-=(long)chunk;
                    }
                }
                portable.putInt("whole",0);
            }
            boolean clearFilter=remainingPartial==0L
                &&(!sealed||(wholeAfter==0L&&(this.state.mode()&MassStorageState.MODE_RESET_FILTER)!=0));
            if(clearFilter){
                portable.remove("filter");
                portable.putLong("units",0L);
                portable.putBoolean("has_filter",false);
            }
            java.util.List<ItemStack> resultDrops=java.util.List.copyOf(drops);
            if(surplusWhole>0L){
                ItemStack surplusCopy=chunkTemplate.copy();
                surplusCopy.setCount(1);
                if(surplusWhole>Integer.MAX_VALUE){
                    surplusSink.accept(surplusCopy,Integer.MAX_VALUE);
                }else{
                    surplusSink.accept(surplusCopy,(int)surplusWhole);
                }
            }
            MassStorageState.Snapshot<StackKey> empty=
                new MassStorageState.Snapshot<>(
                    1, state.capacity(), null, 0L, 0, 0L, state.mode());
            this.state.restore(empty);
            if(originalFilter!=null){
                this.markChanged();
            }
            return new Removal(resultDrops,portable);
        }finally{
            this.busy=false;
        }
    }
    /**
     * Neighbor-below scheduling counterpart to the legacy
     * {@code adjacentInventoryUpdated} hook: when the block directly below
     * changes, mark this runtime dirty so the next tick re-evaluates output.
     * Only scheduling is performed here; {@code changed.run()} is intentionally
     * not invoked.
     */
    public void adjacentInventoryChanged(Direction side) {
        if (side == Direction.DOWN) dirty = true;
    }
    public CompoundTag previewPortableState(HolderLookup.Provider registries, boolean explosion) {
        Objects.requireNonNull(registries, "registries");
        CompoundTag portable = this.save(registries);
        boolean sealed = (this.state.mode() & MassStorageState.MODE_SEALED) != 0;
        long originalWhole = this.state.wholeCount();
        long originalPartial = this.state.partialUnits();
        long remainingPartial;
        if (explosion) {
            remainingPartial = 0L;
        } else {
            long units = originalPartial;
            if (units <= 0L) {
                remainingPartial = 0L;
            } else {
                java.util.List<MassStorageForms.Candidate> candidates =
                        MassStorageForms.partialCandidates(this.filterStack());
                org.gt6modern.core.machine.storage.MassStoragePartialPlan.Plan plan =
                        org.gt6modern.core.machine.storage.MassStoragePartialPlan.plan(
                                units, candidates.stream().map(MassStorageForms.Candidate::units).toList());
                remainingPartial = plan.remainderUnits();
            }
        }
        long wholeAfter = sealed ? originalWhole : 0L;
        portable.putInt("whole", (int) wholeAfter);
        portable.putLong("partial", remainingPartial);
        if (explosion) {
            if (wholeAfter == 0L) {
                portable.remove("filter");
                portable.putLong("units", 0L);
                portable.putBoolean("has_filter", false);
            }
        } else {
            boolean clearFilter = remainingPartial == 0L
                    && (!sealed || (wholeAfter == 0L
                            && (this.state.mode() & MassStorageState.MODE_RESET_FILTER) != 0));
            if (clearFilter) {
                portable.remove("filter");
                portable.putLong("units", 0L);
                portable.putBoolean("has_filter", false);
            }
        }
        return portable;
    }

    public void discardForExplosion() {
        if (this.busy) {
            throw new IllegalStateException("Mass storage busy; explosion discard not permitted");
        }
        StackKey originalFilter = this.state.filter();
        boolean hadContent = originalFilter != null
                || this.state.wholeCount() != 0
                || this.state.partialUnits() != 0L;
        MassStorageState.Snapshot<StackKey> empty = new MassStorageState.Snapshot<>(
                1, state.capacity(), null, 0L, 0, 0L, state.mode());
        this.state.restore(empty);
        if (hadContent) {
            this.markChanged();
        }
    }
    public boolean canUseTools() {
        return !busy && active.getAsBoolean();
    }

    public long usePincers(java.util.function.ToIntFunction<ItemStack> givePartial) {
        if (!canUseTools() || (state.mode() & MassStorageState.MODE_SEALED) != 0) {
            return 0;
        }
        busy = true;
        var before = state.snapshot();
        try {
            long originalPartial = partialUnits();
            long sourceWork = originalPartial > 0 ? 10L : 1L;
            if (originalPartial > 0) {
                java.util.Optional<org.gt6modern.neoforge.machine.MassStorageForms.Candidate> candidate =
                        org.gt6modern.neoforge.machine.MassStorageForms.toolPartialCandidate(filterStack(), originalPartial);
                if (candidate.isPresent()) {
                    org.gt6modern.neoforge.machine.MassStorageForms.Candidate c = candidate.get();
                    ItemStack offered = c.stack();
                    long unitsPerItem = c.units();
                    int offerCount = offered.getCount();
                    if (unitsPerItem > 0 && offerCount >= 1 && offerCount <= 64) {
                        long offeredUnits;
                        try {
                            offeredUnits = Math.multiplyExact((long) offerCount, unitsPerItem);
                        } catch (ArithmeticException e) {
                            throw new IllegalStateException("Pincer candidate units overflow", e);
                        }
                        if (offeredUnits > 0 && offeredUnits <= originalPartial) {
                            java.util.function.ToIntFunction<ItemStack> cb =
                                    Objects.requireNonNull(givePartial, "givePartial");
                            int accepted = cb.applyAsInt(offered.copy());
                            if (accepted < 0 || accepted > offerCount) {
                                throw new IllegalStateException("Pincer callback returned invalid count: " + accepted);
                            }
                            if (accepted > 0) {
                                long toExtract;
                                try {
                                    toExtract = Math.multiplyExact((long) accepted, unitsPerItem);
                                } catch (ArithmeticException e) {
                                    throw new IllegalStateException("Pincer extraction units overflow", e);
                                }
                                long actual = state.extractPartial(toExtract, false);
                                if (actual != toExtract) {
                                    throw new IllegalStateException("Partial extraction mismatch: expected " + toExtract + " but got " + actual);
                                }
                            }
                        }
                    }
                }
            }
            return sourceWork;
        } finally {
            busy = false;
            if (!state.snapshot().equals(before)) {
                markChanged();
            }
        }
    }
public long useSoftHammer(java.util.function.ToIntFunction<ItemStack> placeWhole,
                          java.util.function.ToIntFunction<ItemStack> dropPartial) {
    if (!canUseTools() || (state.mode() & MassStorageState.MODE_SEALED) != 0) {
        return 0;
    }
    ItemStack template = filterStack();
    if (template.isEmpty()) {
        return 0;
    }
    busy = true;
    var before = state.snapshot();
    try {
        ItemStack filterTemplate = template.copy();
        filterTemplate.setCount(1);
        int nativeMax = Math.max(1, filterTemplate.getMaxStackSize());

        int wholeOffers = 0;
        while (state.wholeCount() > nativeMax && wholeOffers < 128) {
            long whole = state.wholeCount();
            if (whole <= nativeMax) {
                break;
            }
            ItemStack offer = filterTemplate.copy();
            offer.setCount(nativeMax);
            java.util.function.ToIntFunction<ItemStack> cb =
                    Objects.requireNonNull(placeWhole, "placeWhole");
            int accepted = cb.applyAsInt(offer.copy());
            if (accepted < 0 || accepted > offer.getCount()) {
                throw new IllegalStateException("Soft hammer placeWhole callback returned invalid count: " + accepted);
            }
            if (accepted == 0) {
                break;
            }
            long actual = state.extract(accepted, false);
            if (actual != accepted) {
                throw new IllegalStateException("Whole extraction mismatch: expected " + accepted + " but got " + actual);
            }
            wholeOffers++;
        }

        long originalPartial = partialUnits();
        if (originalPartial > 0) {
            java.util.Optional<org.gt6modern.neoforge.machine.MassStorageForms.Candidate> candidate =
                    org.gt6modern.neoforge.machine.MassStorageForms.toolPartialCandidate(filterTemplate, originalPartial);
            if (candidate.isPresent()) {
                org.gt6modern.neoforge.machine.MassStorageForms.Candidate c = candidate.get();
                ItemStack offered = c.stack();
                long unitsPerItem = c.units();
                int offerCount = offered.getCount();
                if (unitsPerItem > 0 && offerCount >= 1 && offerCount <= 64) {
                    long offeredUnits;
                    try {
                        offeredUnits = Math.multiplyExact((long) offerCount, unitsPerItem);
                    } catch (ArithmeticException e) {
                        throw new IllegalStateException("Soft hammer candidate units overflow", e);
                    }
                    if (offeredUnits > 0 && offeredUnits <= originalPartial) {
                        java.util.function.ToIntFunction<ItemStack> cb =
                                Objects.requireNonNull(dropPartial, "dropPartial");
                        int accepted = cb.applyAsInt(offered.copy());
                        if (accepted < 0 || accepted > offerCount) {
                            throw new IllegalStateException("Soft hammer dropPartial callback returned invalid count: " + accepted);
                        }
                        if (accepted > 0) {
                            long toExtract;
                            try {
                                toExtract = Math.multiplyExact((long) accepted, unitsPerItem);
                            } catch (ArithmeticException e) {
                                throw new IllegalStateException("Soft hammer partial extraction units overflow", e);
                            }
                            long actual = state.extractPartial(toExtract, false);
                            if (actual != toExtract) {
                                throw new IllegalStateException("Partial extraction mismatch: expected " + toExtract + " but got " + actual);
                            }
                        }
                    }
                }
            }
        }

        long remainingWhole = state.wholeCount();
        if (remainingWhole > 0 && remainingWhole <= nativeMax) {
            ItemStack offer = filterTemplate.copy();
            offer.setCount((int) remainingWhole);
            java.util.function.ToIntFunction<ItemStack> cb =
                    Objects.requireNonNull(placeWhole, "placeWhole");
            int accepted = cb.applyAsInt(offer.copy());
            if (accepted < 0 || accepted > offer.getCount()) {
                throw new IllegalStateException("Soft hammer placeWhole callback returned invalid count: " + accepted);
            }
            if (accepted > 0) {
                long actual = state.extract(accepted, false);
                if (actual != accepted) {
                    throw new IllegalStateException("Whole extraction mismatch: expected " + accepted + " but got " + actual);
                }
            }
        }

        state.clearFilterIfEmpty();
        return 2000L;
    } finally {
        busy = false;
        if (!state.snapshot().equals(before)) {
            markChanged();
        }
    }
}

}
