// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.machine.PorcelainCupDefinition;
import org.gt6modern.core.machine.PorcelainCupSnapshot;
import org.gt6modern.core.machine.PorcelainCupState;

/** One-tank handler plus strict versioned persistence seam for a porcelain cup state. */
final class PorcelainCupFluidTank implements IFluidHandler {
    static final String SCHEMA = "schema_version";
    static final String FLUID = "fluid_id";
    static final String AMOUNT = "amount_mb";
    private final PorcelainCupState state;
    private final Predicate<FluidStack> allowed;
    private final Runnable changed;
    private final PorcelainCupFluidAdapter adapter = new PorcelainCupFluidAdapter();

    PorcelainCupFluidTank(PorcelainCupState state, Predicate<FluidStack> allowed, Runnable changed) {
        this.state = java.util.Objects.requireNonNull(state, "state");
        this.allowed = java.util.Objects.requireNonNull(allowed, "allowed");
        this.changed = java.util.Objects.requireNonNull(changed, "changed");
    }
    @Override public int getTanks() { return 1; }
    @Override public FluidStack getFluidInTank(int tank) { requireTank(tank); return state.contents().map(adapter::toPlatform).orElse(FluidStack.EMPTY); }
    @Override public int getTankCapacity(int tank) { requireTank(tank); return Math.toIntExact(PorcelainCupDefinition.CAPACITY_MB); }
    @Override public boolean isFluidValid(int tank, FluidStack stack) { requireTank(tank); return adapter.toCore(stack).isPresent() && allowed.test(stack); }
    @Override public int fill(FluidStack stack, FluidAction action) {
        if (!isFluidValid(0, stack)) return 0;
        long accepted = state.insert(adapter.toCore(stack).orElseThrow(), action == FluidAction.SIMULATE);
        if (accepted > 0 && action == FluidAction.EXECUTE) changed.run();
        return Math.toIntExact(accepted);
    }
    @Override public FluidStack drain(FluidStack requested, FluidAction action) {
        Optional<FluidVolume> volume = adapter.toCore(requested);
        if (volume.isEmpty()) return FluidStack.EMPTY;
        long drained = state.extract(volume.orElseThrow().fluidId(), volume.orElseThrow().amountMb(), action == FluidAction.SIMULATE);
        if (drained == 0) return FluidStack.EMPTY;
        if (action == FluidAction.EXECUTE) changed.run();
        return adapter.toPlatform(volume.orElseThrow().withAmount(drained));
    }
    @Override public FluidStack drain(int maximum, FluidAction action) {
        if (maximum <= 0 || state.contents().isEmpty()) return FluidStack.EMPTY;
        FluidVolume contents = state.contents().orElseThrow();
        long drained = state.extract(contents.fluidId(), maximum, action == FluidAction.SIMULATE);
        if (drained == 0) return FluidStack.EMPTY;
        if (action == FluidAction.EXECUTE) changed.run();
        return adapter.toPlatform(contents.withAmount(drained));
    }
    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt(SCHEMA, state.snapshot().schemaVersion());
        state.contents().ifPresent(contents -> { tag.putString(FLUID, contents.fluidId().toString()); tag.putLong(AMOUNT, contents.amountMb()); });
        return tag;
    }
    void load(CompoundTag tag) {
        if (!tag.contains(SCHEMA, Tag.TAG_INT)) throw new IllegalArgumentException("Incomplete porcelain cup persistent state");
        boolean hasFluid = tag.contains(FLUID); boolean hasAmount = tag.contains(AMOUNT);
        if (hasFluid != hasAmount || (hasFluid && (!tag.contains(FLUID, Tag.TAG_STRING) || !tag.contains(AMOUNT, Tag.TAG_LONG)))) {
            throw new IllegalArgumentException("Malformed porcelain cup fluid state");
        }
        Optional<FluidVolume> contents = hasFluid ? Optional.of(new FluidVolume(FluidId.parse(tag.getString(FLUID)), tag.getLong(AMOUNT))) : Optional.empty();
        if (contents.isPresent()) {
            FluidVolume volume = contents.orElseThrow();
            if (!adapter.isResolvable(volume.fluidId()) || !allowed.test(adapter.toPlatform(volume))) throw new IllegalArgumentException("Disallowed porcelain cup fluid");
        }
        state.restore(new PorcelainCupSnapshot(tag.getInt(SCHEMA), contents));
    }
    FluidStack portableContents() {
        return getFluidInTank(0);
    }
    void loadPortable(FluidStack stack) {
        if (stack == null || stack.isEmpty()) {
            state.restore(PorcelainCupSnapshot.empty());
            return;
        }
        Optional<FluidVolume> contents = adapter.toCore(stack);
        if (contents.isEmpty() || !allowed.test(stack)
                || contents.orElseThrow().amountMb() > PorcelainCupDefinition.CAPACITY_MB) {
            throw new IllegalArgumentException("Invalid portable porcelain cup contents");
        }
        state.restore(new PorcelainCupSnapshot(
            PorcelainCupSnapshot.CURRENT_SCHEMA_VERSION, contents
        ));
    }
    private static void requireTank(int tank) { if (tank != 0) throw new IndexOutOfBoundsException("Fluid tank index: " + tank); }
}
