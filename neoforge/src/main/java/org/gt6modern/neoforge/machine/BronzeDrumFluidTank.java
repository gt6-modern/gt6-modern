// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.BronzeDrumDefinition;
import org.gt6modern.core.machine.BronzeDrumSnapshot;
import org.gt6modern.core.machine.BronzeDrumState;
import org.gt6modern.core.machine.CeramicJugFluid;

/** Component-preserving adapter with one explicit, exclusive cap-nozzle session. */
final class BronzeDrumFluidTank implements IFluidHandler {
    private static final String SCHEMA = "schema_version", CONTENTS = "contents";
    private final BronzeDrumState state;
    private final BronzeDrumDefinition.Definition definition;
    private final Runnable changed;
    private FluidStack identity = FluidStack.EMPTY;
    private Object activeSession;

    BronzeDrumFluidTank(BronzeDrumState state, Runnable changed) {
        this(state, BronzeDrumDefinition.BRONZE, changed);
    }
    BronzeDrumFluidTank(BronzeDrumState state, BronzeDrumDefinition.Definition definition, Runnable changed) {
        this.state = state;
        this.definition = definition;
        this.changed = changed;
    }

    @Override public int getTanks() { return 1; }
    @Override public synchronized FluidStack getFluidInTank(int tank) {
        require(tank);
        return state.contents().map(value -> identity.copyWithAmount(Math.toIntExact(value.amountMb())))
            .orElse(FluidStack.EMPTY);
    }
    @Override public int getTankCapacity(int tank) { require(tank); return Math.toIntExact(BronzeDrumDefinition.CAPACITY_MB); }
    @Override public synchronized boolean isFluidValid(int tank, FluidStack stack) {
        require(tank);
        return isFluidValidLocked(stack);
    }
    @Override public synchronized int fill(FluidStack stack, FluidAction action) {
        return action == FluidAction.EXECUTE && activeSession != null ? 0 : fillLocked(stack, action);
    }
    @Override public synchronized FluidStack drain(FluidStack request, FluidAction action) {
        if (action == FluidAction.EXECUTE && activeSession != null) return FluidStack.EMPTY;
        if (identity.isEmpty() || !FluidStack.isSameFluidSameComponents(identity, request)) return FluidStack.EMPTY;
        Optional<CeramicJugFluid> wanted = classify(request);
        return wanted.isEmpty() ? FluidStack.EMPTY
            : drained(state.extract(wanted.orElseThrow(), action == FluidAction.SIMULATE), action);
    }
    @Override public synchronized FluidStack drain(int maximum, FluidAction action) {
        if (action == FluidAction.EXECUTE && activeSession != null) return FluidStack.EMPTY;
        return maximum <= 0 || identity.isEmpty() ? FluidStack.EMPTY
            : drained(state.extractAny(maximum, action == FluidAction.SIMULATE), action);
    }

    synchronized Object beginCapNozzleSession() {
        if (activeSession != null) return null;
        activeSession = new Object();
        return activeSession;
    }
    synchronized boolean hasCapNozzleSession() { return activeSession != null; }
    synchronized int transactionFill(Object session, FluidStack stack, FluidAction action) {
        return activeSession != session ? 0 : fillLocked(stack, action);
    }
    synchronized BronzeDrumSnapshot snapshotFor(Object session) {
        if (activeSession != session) throw new IllegalStateException("Inactive bronze drum session");
        return state.snapshot();
    }
    synchronized FluidStack identitySnapshotFor(Object session) {
        if (activeSession != session) throw new IllegalStateException("Inactive bronze drum session");
        return identity.copy();
    }
    synchronized void rollback(Object session, BronzeDrumSnapshot snapshot, FluidStack restoredIdentity) {
        if (activeSession != session) return;
        state.restore(snapshot);
        identity = restoredIdentity == null || restoredIdentity.isEmpty() ? FluidStack.EMPTY
            : restoredIdentity.copyWithAmount(1);
        activeSession = null;
        changed.run();
    }
    synchronized void commit(Object session) {
        if (activeSession == session) activeSession = null;
    }

    synchronized CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(SCHEMA, BronzeDrumSnapshot.CURRENT_SCHEMA_VERSION);
        tag.put(CONTENTS, state.contents().isEmpty() ? new CompoundTag()
            : identity.copyWithAmount(Math.toIntExact(state.contents().orElseThrow().amountMb()))
                .saveOptional(registries));
        return tag;
    }
    synchronized void load(CompoundTag tag, HolderLookup.Provider registries) {
        if (activeSession != null) throw new IllegalStateException("Bronze drum session is active");
        if (!tag.contains(SCHEMA, Tag.TAG_INT)
            || tag.getInt(SCHEMA) != BronzeDrumSnapshot.CURRENT_SCHEMA_VERSION
            || !tag.contains(CONTENTS, Tag.TAG_COMPOUND)) throw new IllegalArgumentException("Invalid bronze drum data");
        FluidStack restored = tag.getCompound(CONTENTS).isEmpty() ? FluidStack.EMPTY
            : FluidStack.parse(registries, tag.getCompound(CONTENTS)).orElseThrow();
        Optional<CeramicJugFluid> classified = restored.isEmpty() ? Optional.empty() : classify(restored);
        if (!restored.isEmpty() && classified.isEmpty()) throw new IllegalArgumentException("Disallowed bronze drum fluid");
        state.restore(new BronzeDrumSnapshot(BronzeDrumSnapshot.CURRENT_SCHEMA_VERSION, classified));
        identity = restored.isEmpty() ? FluidStack.EMPTY : restored.copyWithAmount(1);
    }

    synchronized void loadPortable(FluidStack restored) {
        if (activeSession != null) throw new IllegalStateException("Bronze drum session is active");
        Optional<CeramicJugFluid> classified = restored.isEmpty() ? Optional.empty() : classify(restored);
        if (!restored.isEmpty() && classified.isEmpty()) throw new IllegalArgumentException("Disallowed bronze drum fluid");
        state.restore(new BronzeDrumSnapshot(BronzeDrumSnapshot.CURRENT_SCHEMA_VERSION, classified));
        identity = restored.isEmpty() ? FluidStack.EMPTY : restored.copyWithAmount(1);
    }

    private int fillLocked(FluidStack stack, FluidAction action) {
        Optional<CeramicJugFluid> offered = classify(stack);
        if (offered.isEmpty() || !isFluidValidLocked(stack)) return 0;
        int accepted = Math.toIntExact(state.insert(offered.orElseThrow(), action == FluidAction.SIMULATE));
        if (accepted > 0 && action == FluidAction.EXECUTE) {
            if (identity.isEmpty()) identity = stack.copyWithAmount(1);
            changed.run();
        }
        return accepted;
    }
    private boolean isFluidValidLocked(FluidStack stack) {
        return classify(stack).isPresent() && (identity.isEmpty()
            || FluidStack.isSameFluidSameComponents(identity, stack));
    }
    private Optional<CeramicJugFluid> classify(FluidStack stack) {
        return CeramicJugFluidPolicy.classify(stack).filter(value -> definition.allows(
            new BronzeDrumDefinition.FluidProperties(value.powerConducting(), value.plasma(),
                value.acid(), value.magic(), value.temperatureKelvin())
        ));
    }
    private FluidStack drained(long amount, FluidAction action) {
        if (amount == 0) return FluidStack.EMPTY;
        FluidStack result = identity.copyWithAmount(Math.toIntExact(amount));
        if (action == FluidAction.EXECUTE) {
            if (state.contents().isEmpty()) identity = FluidStack.EMPTY;
            changed.run();
        }
        return result;
    }
    private static void require(int tank) {
        if (tank != 0) throw new IndexOutOfBoundsException("Bronze drum tank: " + tank);
    }
}
