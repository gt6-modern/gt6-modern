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
import org.gt6modern.core.machine.BarometerGasCylinderSnapshot;
import org.gt6modern.core.machine.BarometerGasCylinderState;

/**
 * One-slot NeoForge handler and strict persistence seam for the gas-cylinder block entity.
 * Registration owns the predicate: it must classify real platform fluids through the exact core
 * definition before exposing this handler on any direction.
 */
final class BarometerGasCylinderFluidTank implements IFluidHandler {
    private static final String SCHEMA = "schema_version";
    private static final String LIMIT = "limit_mb";
    private static final String FLUID = "fluid_id";
    private static final String AMOUNT = "amount_mb";

    private final BarometerGasCylinderState state;
    private final Predicate<FluidStack> acceptedFluid;
    private final Runnable changed;
    private final BarometerGasCylinderFluidAdapter adapter = new BarometerGasCylinderFluidAdapter();
    private FluidStack identity = FluidStack.EMPTY;

    BarometerGasCylinderFluidTank(
        BarometerGasCylinderState state, Predicate<FluidStack> acceptedFluid, Runnable changed
    ) {
        this.state = java.util.Objects.requireNonNull(state, "state");
        this.acceptedFluid = java.util.Objects.requireNonNull(acceptedFluid, "acceptedFluid");
        this.changed = java.util.Objects.requireNonNull(changed, "changed");
    }

    @Override public int getTanks() { return 1; }
    @Override public FluidStack getFluidInTank(int index) {
        requireTank(index);
        return state.contents().map(value -> identity.copyWithAmount(Math.toIntExact(value.amountMb()))).orElse(FluidStack.EMPTY);
    }
    @Override public int getTankCapacity(int index) { requireTank(index); return Math.toIntExact(state.limitMb()); }
    @Override public boolean isFluidValid(int index, FluidStack stack) {
        requireTank(index);
        return adapter.toCore(stack).isPresent() && acceptedFluid.test(stack)
            && (state.contents().isEmpty() || FluidStack.isSameFluidSameComponents(identity, stack));
    }
    @Override public int fill(FluidStack stack, FluidAction action) {
        if (!isFluidValid(0, stack)) return 0;
        FluidVolume offered = adapter.toCore(stack).orElseThrow();
        int accepted = Math.toIntExact(state.insert(offered, action == FluidAction.SIMULATE));
        if (accepted > 0 && action == FluidAction.EXECUTE) { identity = stack.copyWithAmount(1); changed.run(); }
        return accepted;
    }
    @Override public FluidStack drain(FluidStack requested, FluidAction action) {
        if (!FluidStack.isSameFluidSameComponents(identity, requested)) return FluidStack.EMPTY;
        Optional<FluidVolume> volume = adapter.toCore(requested);
        if (volume.isEmpty()) return FluidStack.EMPTY;
        long amount = state.extract(volume.orElseThrow().fluidId(), volume.orElseThrow().amountMb(), action == FluidAction.SIMULATE);
        if (amount == 0) return FluidStack.EMPTY;
        var result = identity.copyWithAmount(Math.toIntExact(amount));
        if (action == FluidAction.EXECUTE) {
            if (state.contents().isEmpty()) identity = FluidStack.EMPTY;
            changed.run();
        }
        return result;
    }
    @Override public FluidStack drain(int maximum, FluidAction action) {
        if (maximum <= 0 || state.contents().isEmpty()) return FluidStack.EMPTY;
        FluidVolume contents = state.contents().orElseThrow();
        long amount = state.extract(contents.fluidId(), maximum, action == FluidAction.SIMULATE);
        if (amount == 0) return FluidStack.EMPTY;
        var result = identity.copyWithAmount(Math.toIntExact(amount));
        if (action == FluidAction.EXECUTE) {
            if (state.contents().isEmpty()) identity = FluidStack.EMPTY;
            changed.run();
        }
        return result;
    }

    CompoundTag save() {
        return save(AdjustableFluidIdentity.registries());
    }
    CompoundTag save(net.minecraft.core.HolderLookup.Provider registries) {
        BarometerGasCylinderSnapshot snapshot = state.snapshot();
        CompoundTag tag = new CompoundTag();
        tag.putInt(SCHEMA, snapshot.schemaVersion());
        tag.putLong(LIMIT, snapshot.limitMb());
        snapshot.contents().ifPresent(contents -> {
            tag.putString(FLUID, contents.fluidId().toString());
            tag.putLong(AMOUNT, contents.amountMb());
        });
        AdjustableFluidIdentity.save(tag, identity, registries);
        return tag;
    }

    /** Validates and resolves all fields before passing a snapshot to the core state. */
    void load(CompoundTag tag) {
        load(tag, AdjustableFluidIdentity.registries());
    }
    void load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        if (!tag.contains(SCHEMA, Tag.TAG_INT) || !tag.contains(LIMIT, Tag.TAG_LONG)) {
            throw new IllegalArgumentException("Incomplete barometer gas cylinder persistent state");
        }
        boolean hasFluid = tag.contains(FLUID);
        boolean hasAmount = tag.contains(AMOUNT);
        if (hasFluid != hasAmount) throw new IllegalArgumentException("Incomplete barometer gas cylinder fluid state");
        if (hasFluid && (!tag.contains(FLUID, Tag.TAG_STRING)
                || !tag.contains(AMOUNT, Tag.TAG_LONG))) {
            throw new IllegalArgumentException("Wrong barometer gas cylinder fluid field type");
        }
        Optional<FluidVolume> contents = hasFluid
            ? Optional.of(new FluidVolume(FluidId.parse(tag.getString(FLUID)), tag.getLong(AMOUNT)))
            : Optional.empty();
        if (contents.isPresent()) {
            FluidVolume volume = contents.orElseThrow();
            if (!adapter.isResolvable(volume.fluidId()) || !acceptedFluid.test(adapter.toPlatform(volume))) {
                throw new IllegalArgumentException("Disallowed barometer gas cylinder fluid");
            }
        }
        var restoredIdentity = AdjustableFluidIdentity.read(tag, contents.orElse(null),
            contents.map(volume -> adapter.toPlatform(volume.withAmount(1))).orElse(FluidStack.EMPTY), registries);
        if (!restoredIdentity.isEmpty() && !acceptedFluid.test(restoredIdentity)) throw new IllegalArgumentException("Disallowed gas cylinder identity");
        state.restore(new BarometerGasCylinderSnapshot(tag.getInt(SCHEMA), tag.getLong(LIMIT), contents));
        identity = restoredIdentity;
    }

    private static void requireTank(int index) {
        if (index != 0) throw new IndexOutOfBoundsException("Fluid tank index: " + index);
    }
}
