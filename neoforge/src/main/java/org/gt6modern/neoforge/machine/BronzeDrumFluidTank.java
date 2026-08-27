// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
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
    private FluidStack identity = FluidStack.EMPTY;
    BronzeDrumFluidTank(BronzeDrumState state, Runnable changed) { this.state = state; this.changed = changed; }
    @Override public int getTanks() { return 1; }
    @Override public FluidStack getFluidInTank(int tank) { require(tank); return state.contents().map(x -> identity.copyWithAmount(Math.toIntExact(x.amountMb()))).orElse(FluidStack.EMPTY); }
    @Override public int getTankCapacity(int tank) { require(tank); return Math.toIntExact(BronzeDrumDefinition.CAPACITY_MB); }
    @Override public boolean isFluidValid(int tank, FluidStack stack) { require(tank); return classify(stack).isPresent() && (identity.isEmpty() || FluidStack.isSameFluidSameComponents(identity, stack)); }
    @Override public int fill(FluidStack stack, FluidAction action) {
        Optional<CeramicJugFluid> offered = classify(stack); if (offered.isEmpty() || !isFluidValid(0, stack)) return 0;
        int accepted = Math.toIntExact(state.insert(offered.orElseThrow(), action == FluidAction.SIMULATE));
        if (accepted > 0 && action == FluidAction.EXECUTE) { if (identity.isEmpty()) identity = stack.copyWithAmount(1); changed.run(); }
        return accepted;
    }
    @Override public FluidStack drain(FluidStack request, FluidAction action) {
        if (identity.isEmpty() || !FluidStack.isSameFluidSameComponents(identity, request)) return FluidStack.EMPTY;
        Optional<CeramicJugFluid> wanted = classify(request); if (wanted.isEmpty()) return FluidStack.EMPTY;
        return drained(state.extract(wanted.orElseThrow(), action == FluidAction.SIMULATE), action);
    }
    @Override public FluidStack drain(int max, FluidAction action) { return max <= 0 || identity.isEmpty() ? FluidStack.EMPTY : drained(state.extractAny(max, action == FluidAction.SIMULATE), action); }
    CompoundTag save(HolderLookup.Provider registries) { CompoundTag tag = new CompoundTag(); tag.putInt(SCHEMA, 1); tag.put(CONTENTS, state.contents().isEmpty() ? new CompoundTag() : identity.copyWithAmount(Math.toIntExact(state.contents().orElseThrow().amountMb())).saveOptional(registries)); return tag; }
    void load(CompoundTag tag, HolderLookup.Provider registries) {
        if (!tag.contains(SCHEMA, Tag.TAG_INT) || tag.getInt(SCHEMA) != 1 || !tag.contains(CONTENTS, Tag.TAG_COMPOUND)) throw new IllegalArgumentException("Invalid bronze drum data");
        FluidStack restored = tag.getCompound(CONTENTS).isEmpty() ? FluidStack.EMPTY : FluidStack.parse(registries, tag.getCompound(CONTENTS)).orElseThrow();
        Optional<CeramicJugFluid> classified = restored.isEmpty() ? Optional.empty() : classify(restored);
        if (!restored.isEmpty() && classified.isEmpty()) throw new IllegalArgumentException("Disallowed bronze drum fluid");
        state.restore(new CeramicJugSnapshot(1, classified)); identity = restored.isEmpty() ? FluidStack.EMPTY : restored.copyWithAmount(1);
    }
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
    private FluidStack drained(long amount, FluidAction action) { if (amount == 0) return FluidStack.EMPTY; FluidStack result = identity.copyWithAmount(Math.toIntExact(amount)); if (action == FluidAction.EXECUTE) { if (state.contents().isEmpty()) identity = FluidStack.EMPTY; changed.run(); } return result; }
    private static void require(int tank) { if (tank != 0) throw new IndexOutOfBoundsException("Bronze drum tank: " + tank); }
}
