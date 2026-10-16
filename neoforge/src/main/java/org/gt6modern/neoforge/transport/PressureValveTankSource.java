// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.Set;
import java.util.function.BooleanSupplier;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.neoforge.attachment.PressureValveOwnedSource;

/** Valve-only access to the original channel/session, independent of its disconnected face. */
final class PressureValveTankSource implements PressureValveOwnedSource {
    private final ComponentFluidPipeTank tank;
    private final ComponentFluidPipeTank.TransferSession session;
    private final BooleanSupplier current;
    private boolean open = true;

    PressureValveTankSource(ComponentFluidPipeTank tank, BooleanSupplier current) {
        this.tank = tank;
        this.current = current;
        session = tank.openTransfer(() -> open && current.getAsBoolean());
    }
    private boolean live() { return open && current.getAsBoolean(); }
    @Override public long storedAmount() { return live() ? tank.storedAmount() : 0; }
    @Override public long capacity() { return live() ? tank.capacity() : 0; }
    @Override public int getTanks() { return 1; }
    @Override public FluidStack getFluidInTank(int index) { return live() ? session.getFluidInTank(index) : FluidStack.EMPTY; }
    @Override public int getTankCapacity(int index) { return live() ? session.getTankCapacity(index) : 0; }
    @Override public boolean isFluidValid(int index, FluidStack stack) { return false; }
    @Override public int fill(FluidStack stack, FluidAction action) { return 0; }
    @Override public FluidStack drain(int amount, FluidAction action) {
        if (action.execute()) throw new IllegalStateException("Valve requires an identity-bound debit");
        return live() ? session.drain(amount, action) : FluidStack.EMPTY;
    }
    @Override public FluidStack drain(FluidStack stack, FluidAction action) {
        return live() ? session.drain(stack, action) : FluidStack.EMPTY;
    }
    @Override public void restoreExactly(FluidStack stack) {
        // Roll back the ORIGINAL exclusive session even if the owner became stale mid-call.
        // The session itself proves identity/outstanding amount; never use a new owner's fill.
        if (!open) throw new IllegalStateException("Closed Valve debit");
        session.restoreExactly(stack);
    }
    @Override public void close() { session.close(); open = false; }

    static boolean malformedMask(net.minecraft.nbt.CompoundTag owner, String pipeKey) {
        if (!(owner.get(pipeKey) instanceof CompoundTag pipe) || !pipe.contains(DisconnectState.KEY)) return false;
        var probe = new DisconnectState(); probe.loadComplete(pipe);
        return !probe.readable();
    }

    /** Overlay a partial owner envelope, retaining absent pipe fields without interpreting raw values. */
    static CompoundTag retainPartial(CompoundTag current, CompoundTag incoming, String pipeKey) {
        CompoundTag retained = current.copy();
        for (String key : incoming.getAllKeys()) {
            Tag value = incoming.get(key);
            if (key.equals(pipeKey) && value instanceof CompoundTag partialPipe) {
                CompoundTag pipe = retained.getCompound(pipeKey).copy();
                // Every supplied field, including the opaque mask and unknown fields, is atomic.
                // In particular, never merge old schema/mask defaults into an incoming future tag.
                for (String field : partialPipe.getAllKeys()) pipe.put(field, partialPipe.get(field).copy());
                retained.put(pipeKey, pipe);
            } else retained.put(key, value.copy());
        }
        return retained;
    }

    /** Check the existing exclusive-session precondition before touching any live owner projection. */
    static void requireRecoveryIdle(ComponentFluidPipeTank tank) {
        // openTransfer checks activeSession BEFORE consulting this drain predicate. An empty probe
        // changes no quantity, identity, revision or callback, and can only close its own session.
        try (var probe = tank.openTransfer(() -> false)) {
            // No debit; release our newly acquired empty session immediately.
        }
    }

    /** Only opaque Valve-owner recovery uses this strict, lossless envelope validation. */
    static net.minecraft.core.component.DataComponentMap recoveryComponents(CompoundTag incoming,
            net.minecraft.core.HolderLookup.Provider registries, String pipeKey, boolean catalog) {
        var keys = new java.util.HashSet<>(Set.of(pipeKey, "gt6modern_attachments", "id", "x", "y", "z",
            "keepPacked", "components", "NeoForgeData", "neoforge:attachments"));
        if (catalog) keys.add("gt6modern_transport");
        if (!keys.containsAll(incoming.getAllKeys())) throw new IllegalArgumentException("Unknown Valve owner fields");
        for (String key : java.util.List.of(pipeKey, "gt6modern_attachments"))
            if (!incoming.contains(key, Tag.TAG_COMPOUND)) throw new IllegalArgumentException("Incomplete Valve owner payload");
        if (catalog && !incoming.contains("gt6modern_transport", Tag.TAG_COMPOUND))
            throw new IllegalArgumentException("Incomplete Valve transport payload");
        for (String key : java.util.List.of("components", "NeoForgeData", "neoforge:attachments"))
            if (incoming.contains(key) && !incoming.contains(key, Tag.TAG_COMPOUND))
                throw new IllegalArgumentException("Invalid Valve engine payload");
        for (String key : java.util.List.of("x", "y", "z"))
            if (incoming.contains(key) && !incoming.contains(key, Tag.TAG_INT))
                throw new IllegalArgumentException("Invalid Valve coordinates");
        if (incoming.contains("id") && !incoming.contains("id", Tag.TAG_STRING))
            throw new IllegalArgumentException("Invalid Valve block identity");
        if (incoming.contains("keepPacked") && (!incoming.contains("keepPacked", Tag.TAG_BYTE)
                || incoming.getByte("keepPacked") < 0 || incoming.getByte("keepPacked") > 1))
            throw new IllegalArgumentException("Invalid Valve packed flag");
        if (!incoming.contains("components")) return net.minecraft.core.component.DataComponentMap.EMPTY;
        var ops = registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        var components = net.minecraft.core.component.DataComponentMap.CODEC.parse(ops, incoming.get("components")).getOrThrow();
        if (!net.minecraft.core.component.DataComponentMap.CODEC.encodeStart(ops, components).getOrThrow()
                .equals(incoming.get("components"))) throw new IllegalArgumentException("Nonfaithful Valve components");
        return components;
    }

    static void validateRecoveryRoundTrip(CompoundTag incoming, CompoundTag staged, String pipeKey, boolean catalog) {
        CompoundTag normalizedPipe = staged.getCompound(pipeKey).copy();
        if (!incoming.getCompound(pipeKey).contains(DisconnectState.KEY)) normalizedPipe.remove(DisconnectState.KEY);
        if (!incoming.get(pipeKey).equals(normalizedPipe)) throw new IllegalArgumentException("Nonfaithful Valve pipe recovery");
        CompoundTag normalizedCovers = staged.getCompound("gt6modern_attachments").copy();
        if (!incoming.getCompound("gt6modern_attachments").contains("host_state")) normalizedCovers.remove("host_state");
        if (!incoming.get("gt6modern_attachments").equals(normalizedCovers))
            throw new IllegalArgumentException("Nonfaithful Valve paid-cover recovery");
        if (catalog && !incoming.get("gt6modern_transport").equals(staged.get("gt6modern_transport")))
            throw new IllegalArgumentException("Nonfaithful Valve transport recovery");
        org.gt6modern.neoforge.attachment.RetrieverCoverSamples.validateEngineRoundTrip(incoming, staged);
    }

    /** Persist only Valve-created disconnections. Invalid original fields are retained verbatim. */
    static final class DisconnectState {
        static final String KEY = "pressure_valve_disconnect";
        private int mask;
        private Tag unreadable;
        boolean readable() { return unreadable == null; }
        boolean disconnected(Direction face) { return face != null && (mask & (1 << face.get3DDataValue())) != 0; }
        boolean set(Direction face, boolean disconnected) {
            if (!readable() || face == null) return false;
            int next = disconnected ? mask | 1 << face.get3DDataValue() : mask & ~(1 << face.get3DDataValue());
            if (next == mask) return false;
            mask = next;
            return true;
        }
        void save(CompoundTag completePipe) {
            if (unreadable != null) { completePipe.put(KEY, unreadable.copy()); return; }
            CompoundTag value = new CompoundTag();
            value.putInt("schema_version", 1);
            value.putInt("mask", mask);
            completePipe.put(KEY, value);
        }
        void loadComplete(CompoundTag completePipe) {
            Tag raw = completePipe.get(KEY);
            if (raw == null) { mask = 0; unreadable = null; return; }
            if (raw instanceof CompoundTag value && value.getAllKeys().equals(Set.of("schema_version", "mask"))
                    && value.contains("schema_version", Tag.TAG_INT) && value.getInt("schema_version") == 1
                    && value.contains("mask", Tag.TAG_INT) && value.getInt("mask") >= 0 && value.getInt("mask") <= 63) {
                mask = value.getInt("mask"); unreadable = null;
            } else unreadable = raw.copy();
        }
    }
}
