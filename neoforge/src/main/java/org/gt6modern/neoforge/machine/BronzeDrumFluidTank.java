// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.BronzeDrumDefinition;
import org.gt6modern.core.machine.BronzeDrumState;
import org.gt6modern.core.machine.CeramicJugFluid;
import org.gt6modern.core.machine.CeramicJugSnapshot;

/** Component-preserving platform adapter for one 64,000 mB Bronze Drum tank. */
final class BronzeDrumFluidTank implements IFluidHandler {
    private static final String SCHEMA = "schema_version", CONTENTS = "contents";
    private final BronzeDrumState state;
    private final Runnable changed;
    /* A cap-nozzle session is exclusive until commit/rollback so a rollback cannot erase
       a legal mutation performed by another automation path. */
    private final ReentrantLock transactionLock = new ReentrantLock();
    private FluidStack identity = FluidStack.EMPTY;
    BronzeDrumFluidTank(BronzeDrumState state, Runnable changed) { this.state = state; this.changed = changed; }
    @Override public int getTanks() { return 1; }
    @Override public FluidStack getFluidInTank(int tank) { transactionLock.lock(); try { require(tank); return state.contents().map(x -> identity.copyWithAmount(Math.toIntExact(x.amountMb()))).orElse(FluidStack.EMPTY); } finally { transactionLock.unlock(); } }
    @Override public int getTankCapacity(int tank) { require(tank); return Math.toIntExact(BronzeDrumDefinition.CAPACITY_MB); }
    @Override public boolean isFluidValid(int tank, FluidStack stack) { transactionLock.lock(); try { require(tank); return isFluidValidLocked(stack); } finally { transactionLock.unlock(); } }
    @Override public int fill(FluidStack stack, FluidAction action) {
        transactionLock.lock(); try {
            Optional<CeramicJugFluid> offered = classify(stack); if (offered.isEmpty() || !isFluidValidLocked(stack)) return 0;
            int accepted = Math.toIntExact(state.insert(offered.orElseThrow(), action == FluidAction.SIMULATE));
            if (accepted > 0 && action == FluidAction.EXECUTE) { if (identity.isEmpty()) identity = stack.copyWithAmount(1); changed.run(); }
            return accepted;
        } finally { transactionLock.unlock(); }
    }
    @Override public FluidStack drain(FluidStack request, FluidAction action) {
        transactionLock.lock(); try {
            if (identity.isEmpty() || !FluidStack.isSameFluidSameComponents(identity, request)) return FluidStack.EMPTY;
            Optional<CeramicJugFluid> wanted = classify(request); if (wanted.isEmpty()) return FluidStack.EMPTY;
            return drained(state.extract(wanted.orElseThrow(), action == FluidAction.SIMULATE), action);
        } finally { transactionLock.unlock(); }
    }
    @Override public FluidStack drain(int max, FluidAction action) { transactionLock.lock(); try { return max <= 0 || identity.isEmpty() ? FluidStack.EMPTY : drained(state.extractAny(max, action == FluidAction.SIMULATE), action); } finally { transactionLock.unlock(); } }
    CompoundTag save(HolderLookup.Provider registries) { transactionLock.lock(); try { CompoundTag tag = new CompoundTag(); tag.putInt(SCHEMA, CeramicJugSnapshot.CURRENT_SCHEMA_VERSION); tag.put(CONTENTS, state.contents().isEmpty() ? new CompoundTag() : identity.copyWithAmount(Math.toIntExact(state.contents().orElseThrow().amountMb())).saveOptional(registries)); return tag; } finally { transactionLock.unlock(); } }
    void load(CompoundTag tag, HolderLookup.Provider registries) {
        transactionLock.lock(); try {
        if (!tag.contains(SCHEMA, Tag.TAG_INT) || tag.getInt(SCHEMA) != CeramicJugSnapshot.CURRENT_SCHEMA_VERSION || !tag.contains(CONTENTS, Tag.TAG_COMPOUND)) throw new IllegalArgumentException("Invalid bronze drum data");
        FluidStack restored = tag.getCompound(CONTENTS).isEmpty() ? FluidStack.EMPTY : FluidStack.parse(registries, tag.getCompound(CONTENTS)).orElseThrow();
        Optional<CeramicJugFluid> classified = restored.isEmpty() ? Optional.empty() : classify(restored);
        if (!restored.isEmpty() && classified.isEmpty()) throw new IllegalArgumentException("Disallowed bronze drum fluid");
        state.restore(new CeramicJugSnapshot(CeramicJugSnapshot.CURRENT_SCHEMA_VERSION, classified));
        identity = restored.isEmpty() ? FluidStack.EMPTY : restored.copyWithAmount(1);
        } finally { transactionLock.unlock(); }
    }
    void lockTransaction() { transactionLock.lock(); }
    void unlockTransaction() { transactionLock.unlock(); }
    CeramicJugSnapshot snapshot() { return state.snapshot(); }
    FluidStack identitySnapshot() { return identity.copy(); }
    void restore(CeramicJugSnapshot snapshot, FluidStack restoredIdentity) {
        state.restore(snapshot);
        identity = restoredIdentity == null || restoredIdentity.isEmpty() ? FluidStack.EMPTY : restoredIdentity.copyWithAmount(1);
        changed.run();
    }
    private Optional<CeramicJugFluid> classify(FluidStack stack) {
        return CeramicJugFluidPolicy.classify(stack).filter(value -> BronzeDrumDefinition.allows(new BronzeDrumDefinition.FluidProperties(value.powerConducting(), value.plasma(), value.acid(), value.magic(), value.temperatureKelvin())));
    }
    private boolean isFluidValidLocked(FluidStack stack) {
        return classify(stack).isPresent() && (identity.isEmpty()
            || FluidStack.isSameFluidSameComponents(identity, stack));
    }
    private FluidStack drained(long amount, FluidAction action) { if (amount == 0) return FluidStack.EMPTY; FluidStack result = identity.copyWithAmount(Math.toIntExact(amount)); if (action == FluidAction.EXECUTE) { if (state.contents().isEmpty()) identity = FluidStack.EMPTY; changed.run(); } return result; }
    private static void require(int tank) { if (tank != 0) throw new IndexOutOfBoundsException("Bronze drum tank: " + tank); }
}
