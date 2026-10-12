// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.ToIntFunction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.fluid.FluidPhase;
import org.gt6modern.core.machine.EnderGarbageRules;
import org.gt6modern.neoforge.fluid.Gt6Fluids;

/** Save-owned, cross-dimension fluid garbage. Full components identify each ordered long-count row. */
public final class EnderGarbageFluidPool extends SavedData implements IFluidHandler {
    public static final String DATA_ID = "gt6modern_ender_garbage_fluid_pool";
    public static final int SCHEMA_VERSION = 1;
    private static final SavedData.Factory<EnderGarbageFluidPool> FACTORY =
        new SavedData.Factory<>(EnderGarbageFluidPool::new, EnderGarbageFluidPool::load);

    private static final class Entry {
        private final FluidStack identity;
        private long amount;
        private Entry(FluidStack identity, long amount) {
            this.identity = identity.copyWithAmount(1);
            this.amount = amount;
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    /** One synchronous transfer owns this pool until close; callbacks cannot mutate a second row. */
    private Object session;

    /** Read existing data only. DimensionDataStorage.get never constructs or dirties absent data. */
    public static EnderGarbageFluidPool find(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().get(FACTORY, DATA_ID);
    }

    public static EnderGarbageFluidPool get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_ID);
    }

    /** Bin entry point: even simulation into a previously unused save creates no data or row. */
    public static int fill(ServerLevel level, FluidStack stack, FluidAction action) {
        if (stack == null || stack.isEmpty()) return 0;
        EnderGarbageFluidPool pool = action.simulate() ? find(level) : get(level);
        return pool == null ? stack.getAmount() : pool.fill(stack, action);
    }

    public static EnderGarbageFluidPool load(CompoundTag tag, HolderLookup.Provider registries) {
        EnderGarbageFluidPool pool = new EnderGarbageFluidPool();
        if (!tag.contains("version", Tag.TAG_INT) || tag.getInt("version") != SCHEMA_VERSION) return pool;
        ListTag saved = tag.getList("entries", Tag.TAG_COMPOUND);
        for (int i = 0; i < saved.size(); i++) {
            CompoundTag row = saved.getCompound(i);
            long amount = row.getLong("quantity");
            if (amount <= 0 || !row.contains("fluid", Tag.TAG_COMPOUND)) continue;
            FluidStack identity = FluidStack.parse(registries, row.getCompound("fluid")).orElse(FluidStack.EMPTY);
            if (identity.isEmpty()) continue;
            Entry existing = pool.findEntry(identity);
            if (existing == null) pool.entries.add(new Entry(identity, amount));
            else existing.amount = EnderGarbageRules.saturatedAdd(existing.amount, amount);
        }
        return pool;
    }

    @Override public synchronized CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("version", SCHEMA_VERSION);
        ListTag saved = new ListTag();
        for (Entry entry : entries) {
            CompoundTag row = new CompoundTag();
            row.put("fluid", entry.identity.saveOptional(registries));
            row.putLong("quantity", entry.amount);
            saved.add(row);
        }
        tag.put("entries", saved);
        return tag;
    }

    private Entry findEntry(FluidStack stack) {
        for (Entry entry : entries) {
            if (FluidStack.isSameFluidSameComponents(entry.identity, stack)) return entry;
        }
        return null;
    }

    /** Full accepted input, including intentionally voided excess. */
    public synchronized long deposit(FluidStack stack, long amount) {
        if (session != null || stack == null || stack.isEmpty() || amount <= 0) return 0;
        add(stack, amount);
        return amount;
    }

    private Entry add(FluidStack stack, long amount) {
        Entry entry = findEntry(stack);
        if (entry == null) {
            entry = new Entry(stack, amount);
            entries.add(entry);
            setDirty();
        } else {
            long after = EnderGarbageRules.saturatedAdd(entry.amount, amount);
            if (after != entry.amount) {
                entry.amount = after;
                setDirty();
            }
        }
        return entry;
    }

    public synchronized long getQuantityInTank(int tank) {
        return tank >= 0 && tank < entries.size() ? entries.get(tank).amount : 0;
    }

    @Override public synchronized int getTanks() { return entries.size(); }
    @Override public synchronized FluidStack getFluidInTank(int tank) {
        return tank < 0 || tank >= entries.size() ? FluidStack.EMPTY : offered(entries.get(tank), Integer.MAX_VALUE);
    }
    @Override public synchronized int getTankCapacity(int tank) {
        return tank >= 0 && tank < entries.size() ? Integer.MAX_VALUE : 0;
    }
    @Override public boolean isFluidValid(int tank, FluidStack stack) { return false; }
    @Override public synchronized int fill(FluidStack stack, FluidAction action) {
        if (session != null || stack == null || stack.isEmpty()) return 0;
        if (action.execute()) add(stack, stack.getAmount());
        return stack.getAmount();
    }
    @Override public synchronized FluidStack drain(FluidStack request, FluidAction action) {
        return session != null || request == null || request.isEmpty() ? FluidStack.EMPTY
            : drainEntry(findEntry(request), request.getAmount(), action);
    }
    @Override public synchronized FluidStack drain(int maximum, FluidAction action) {
        return session != null ? FluidStack.EMPTY : drainEntry(first(false, false), maximum, action);
    }

    private static FluidStack offered(Entry entry, int maximum) {
        return entry == null || entry.amount <= 0 || maximum <= 0 ? FluidStack.EMPTY
            : entry.identity.copyWithAmount((int) Math.min(entry.amount, maximum));
    }
    private FluidStack drainEntry(Entry entry, int maximum, FluidAction action) {
        FluidStack result = offered(entry, maximum);
        if (!result.isEmpty() && action.execute()) {
            entry.amount -= result.getAmount();
            setDirty();
        }
        return result;
    }

    /** Source FL.gas includes catalog plasma; use the same classifier/fallback as the nozzle. */
    private static boolean gas(FluidStack stack) {
        FluidPhase phase = FluidNozzleTransfer.resolvePhase(
            Gt6Fluids.idOf(stack.getFluid()).flatMap(id -> CompleteFluidCatalog.loadDefault().get(id))
                .map(entry -> entry.phase()), stack.getFluid().getFluidType().isLighterThanAir());
        return phase == FluidPhase.GAS || phase == FluidPhase.PLASMA;
    }
    private Entry first(boolean preferred, boolean gasFirst) {
        Entry fallback = null;
        for (Entry entry : entries) {
            if (entry.amount <= 0) continue;
            if (fallback == null) fallback = entry;
            if (!preferred || gas(entry.identity) == gasFirst) return entry;
        }
        return fallback;
    }

    /** Natural Dump transfer: once per row, up to INT_MAX, debit only the actual acceptance. */
    public synchronized int transfer(int tank, ToIntFunction<FluidStack> accept) {
        if (session != null || accept == null || tank < 0 || tank >= entries.size()) return 0;
        Entry entry = entries.get(tank);
        FluidStack offer = offered(entry, Integer.MAX_VALUE);
        if (offer.isEmpty()) return 0;
        int amount = offer.getAmount();
        session = new Object();
        try {
            int accepted = accept.applyAsInt(offer.copy());
            if (accepted < 0 || accepted > amount) throw new IllegalStateException("Invalid garbage fluid acceptance: " + accepted);
            if (accepted > 0) {
                entry.amount -= accepted;
                setDirty();
            }
            return accepted;
        } finally {
            session = null;
        }
    }

    /** Lazy world entry point: opening and previewing a funnel do not create SavedData. */
    public static FluidFunnelTransactionalTarget openFunnel(ServerLevel level, BooleanSupplier valid) {
        Objects.requireNonNull(valid, "valid");
        if (!valid.getAsBoolean()) return null;
        return new FluidFunnelTransactionalTarget() {
            private FluidFunnelTransactionalTarget delegate;
            private boolean closed;
            @Override public int fill(FluidStack stack, boolean simulate) {
                if (closed || !valid.getAsBoolean() || stack == null || stack.isEmpty()) return 0;
                if (delegate == null) {
                    EnderGarbageFluidPool pool = simulate ? find(level) : get(level);
                    if (pool == null) return stack.getAmount();
                    delegate = pool.openFunnel(valid);
                    if (delegate == null) return 0;
                }
                return delegate.fill(stack, simulate);
            }
            @Override public FluidStack removeExactly(FluidStack stack) {
                if (closed || delegate == null) throw new IllegalStateException("No garbage funnel operation to restore");
                return delegate.removeExactly(stack);
            }
            @Override public void close() {
                if (closed) return;
                closed = true;
                if (delegate != null) delegate.close();
            }
        };
    }

    /** One operation's pre-fill amount is retained, rather than subtracting the void-excess acceptance. */
    public synchronized FluidFunnelTransactionalTarget openFunnel(BooleanSupplier valid) {
        if (session != null || !valid.getAsBoolean()) return null;
        Object token = new Object();
        session = token;
        return new FluidFunnelTransactionalTarget() {
            private Entry changed;
            private long before;
            private FluidStack accepted = FluidStack.EMPTY;
            private boolean created;
            private boolean executed;
            @Override public int fill(FluidStack stack, boolean simulate) {
                synchronized (EnderGarbageFluidPool.this) {
                    if (session != token || !valid.getAsBoolean() || executed || stack == null || stack.isEmpty()) return 0;
                    if (simulate) return stack.getAmount();
                    Entry previous = findEntry(stack);
                    before = previous == null ? 0 : previous.amount;
                    created = previous == null;
                    changed = add(stack, stack.getAmount());
                    accepted = stack.copy();
                    executed = true;
                    return stack.getAmount();
                }
            }
            @Override public FluidStack removeExactly(FluidStack stack) {
                synchronized (EnderGarbageFluidPool.this) {
                    if (session != token || !executed || accepted.isEmpty() || stack == null
                        || stack.getAmount() != accepted.getAmount()
                        || !FluidStack.isSameFluidSameComponents(stack, accepted)) {
                        throw new IllegalStateException("Garbage funnel rollback does not match accepted input");
                    }
                    // Rollback is allowed after host invalidation: it restores this session's own work only.
                    if (created) entries.remove(changed);
                    else changed.amount = before;
                    setDirty();
                    FluidStack result = accepted.copy();
                    accepted = FluidStack.EMPTY;
                    return result;
                }
            }
            @Override public void close() {
                synchronized (EnderGarbageFluidPool.this) {
                    if (session == token) session = null;
                }
            }
        };
    }

    /** Tap/non-gas-first or nozzle/gas-first session, with exact partial/full rollback. */
    public synchronized FluidTapTransactionalSource openSource(boolean gasFirst, BooleanSupplier valid) {
        if (session != null || !valid.getAsBoolean()) return null;
        Object token = new Object();
        session = token;
        return new FluidTapTransactionalSource() {
            private Entry drainedEntry;
            private int outstanding;
            private boolean executed;
            private boolean usable() { return session == token && valid.getAsBoolean(); }
            @Override public int getTanks() {
                synchronized (EnderGarbageFluidPool.this) { return usable() ? entries.size() : 0; }
            }
            @Override public FluidStack getFluidInTank(int tank) {
                synchronized (EnderGarbageFluidPool.this) {
                    return usable() ? EnderGarbageFluidPool.this.getFluidInTank(tank) : FluidStack.EMPTY;
                }
            }
            @Override public int getTankCapacity(int tank) {
                synchronized (EnderGarbageFluidPool.this) {
                    return usable() ? EnderGarbageFluidPool.this.getTankCapacity(tank) : 0;
                }
            }
            @Override public boolean isFluidValid(int tank, FluidStack stack) { return false; }
            @Override public int fill(FluidStack stack, FluidAction action) { return 0; }
            @Override public FluidStack drain(FluidStack stack, FluidAction action) {
                synchronized (EnderGarbageFluidPool.this) {
                    return stack == null || stack.isEmpty() ? FluidStack.EMPTY : take(findEntry(stack), stack.getAmount(), action);
                }
            }
            @Override public FluidStack drain(int maximum, FluidAction action) {
                synchronized (EnderGarbageFluidPool.this) { return take(first(true, gasFirst), maximum, action); }
            }
            private FluidStack take(Entry entry, int maximum, FluidAction action) {
                if (!usable() || executed) return FluidStack.EMPTY;
                FluidStack drained = drainEntry(entry, maximum, action);
                if (action.execute() && !drained.isEmpty()) {
                    drainedEntry = entry;
                    outstanding = drained.getAmount();
                    executed = true;
                }
                return drained;
            }
            @Override public void restoreExactly(FluidStack stack) {
                synchronized (EnderGarbageFluidPool.this) {
                    if (session != token || stack == null || stack.isEmpty() || drainedEntry == null
                        || stack.getAmount() > outstanding
                        || !FluidStack.isSameFluidSameComponents(drainedEntry.identity, stack)) {
                        throw new IllegalStateException("Garbage source rollback exceeds its own drain");
                    }
                    drainedEntry.amount += stack.getAmount();
                    outstanding -= stack.getAmount();
                    setDirty();
                }
            }
            @Override public void close() {
                synchronized (EnderGarbageFluidPool.this) { if (session == token) session = null; }
            }
        };
    }
}
