// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import java.util.function.BooleanSupplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.machine.MeasuringPotSnapshot;
import org.gt6modern.core.machine.MeasuringPotState;

/** Platform handler and strict NBT adapter for a {@link MeasuringPotState}. */
final class MeasuringPotFluidTank implements IFluidHandler {
    private static final String SCHEMA = "schema_version";
    private static final String LIMIT = "limit_mb";
    private static final String FLUID = "fluid_id";
    private static final String AMOUNT = "amount_mb";

    private final MeasuringPotState state;
    private final Runnable changed;
    private final BooleanSupplier externalAccessAllowed;
    private final java.util.function.Predicate<FluidStack> acceptedFluid;
    private final MeasuringPotFluidAdapter adapter = new MeasuringPotFluidAdapter();
    private FluidStack identity = FluidStack.EMPTY;

    MeasuringPotFluidTank(MeasuringPotState state, Runnable changed) {
        this(state, changed, () -> true);
    }

    MeasuringPotFluidTank(
        MeasuringPotState state,
        Runnable changed,
        BooleanSupplier externalAccessAllowed
    ) {
        this(state, changed, externalAccessAllowed, stack -> CeramicJugFluidPolicy.classify(stack)
            .filter(fluid -> fluid.phase() == org.gt6modern.core.machine.CeramicJugFluid.Phase.LIQUID).isPresent());
    }
    MeasuringPotFluidTank(MeasuringPotState state, Runnable changed, BooleanSupplier externalAccessAllowed,
                          java.util.function.Predicate<FluidStack> acceptedFluid) {
        this.state = state;
        this.changed = changed;
        this.externalAccessAllowed = externalAccessAllowed;
        this.acceptedFluid = acceptedFluid;
    }

    @Override public int getTanks() { return 1; }
    @Override public FluidStack getFluidInTank(int index) {
        requireTank(index);
        return state.contents().map(value -> identity.copyWithAmount(Math.toIntExact(value.amountMb()))).orElse(FluidStack.EMPTY);
    }
    @Override public int getTankCapacity(int index) {
        requireTank(index);
        return Math.toIntExact(state.limitMb());
    }
    @Override public boolean isFluidValid(int index, FluidStack stack) {
        requireTank(index);
        return adapter.toCore(stack).isPresent()
            && acceptedFluid.test(stack)
            && (state.contents().isEmpty() || FluidStack.isSameFluidSameComponents(identity, stack));
    }
    @Override public int fill(FluidStack stack, FluidAction action) {
        if (!externalAccessAllowed.getAsBoolean()) return 0;
        return fillInternal(stack, action);
    }
    int fillInternal(FluidStack stack, FluidAction action) {
        if (!isFluidValid(0, stack)) return 0;
        Optional<FluidVolume> volume = adapter.toCore(stack);
        if (volume.isEmpty()) return 0;
        int accepted = Math.toIntExact(state.insert(volume.orElseThrow(), action == FluidAction.SIMULATE));
        if (accepted > 0 && action == FluidAction.EXECUTE) {
            identity = stack.copyWithAmount(1);
            changed.run();
        }
        return accepted;
    }
    @Override public FluidStack drain(FluidStack stack, FluidAction action) {
        if (!externalAccessAllowed.getAsBoolean()) return FluidStack.EMPTY;
        return drainInternal(stack, action);
    }
    private FluidStack drainInternal(FluidStack stack, FluidAction action) {
        if (!FluidStack.isSameFluidSameComponents(identity, stack)) return FluidStack.EMPTY;
        Optional<FluidVolume> requested = adapter.toCore(stack);
        if (requested.isEmpty()) return FluidStack.EMPTY;
        FluidVolume volume = requested.orElseThrow();
        long drained = state.extract(volume.fluidId(), volume.amountMb(), action == FluidAction.SIMULATE);
        FluidStack result = drained == 0 ? FluidStack.EMPTY : identity.copyWithAmount(Math.toIntExact(drained));
        if (drained > 0 && action == FluidAction.EXECUTE) {
            if (state.contents().isEmpty()) identity = FluidStack.EMPTY;
            changed.run();
        }
        return result;
    }
    @Override public FluidStack drain(int maxDrain, FluidAction action) {
        if (!externalAccessAllowed.getAsBoolean()) return FluidStack.EMPTY;
        return drainInternal(maxDrain, action);
    }
    private FluidStack drainInternal(int maxDrain, FluidAction action) {
        if (maxDrain <= 0 || state.contents().isEmpty()) return FluidStack.EMPTY;
        FluidVolume contents = state.contents().orElseThrow();
        long requested = Math.min(maxDrain, contents.amountMb());
        // Resolve the returned platform stack before mutating core state: a bad identity may fail,
        // but it must never turn a successful drain into an empty result after deleting contents.
        FluidStack result = identity.copyWithAmount(Math.toIntExact(requested));
        long drained = state.extract(contents.fluidId(), requested, action == FluidAction.SIMULATE);
        if (drained > 0 && action == FluidAction.EXECUTE) {
            if (state.contents().isEmpty()) identity = FluidStack.EMPTY;
            changed.run();
        }
        return drained == 0 ? FluidStack.EMPTY : result;
    }

    FluidStack drainForTap(FluidStack stack, FluidAction action) {
        return drainInternal(stack, action);
    }

    FluidStack drainForTap(int maximum, FluidAction action) {
        return drainInternal(maximum, action);
    }

    void restoreForTapExactly(FluidStack stack, MeasuringPotSnapshot openingSnapshot) {
        Optional<FluidVolume> restored = adapter.toCore(stack);
        if (restored.isEmpty() || stack.isEmpty()) {
            throw new IllegalArgumentException("Tap rollback requires a resolvable non-empty fluid");
        }
        FluidVolume volume = restored.orElseThrow();
        if (openingSnapshot == null
            || openingSnapshot.schemaVersion() != MeasuringPotSnapshot.CURRENT_SCHEMA_VERSION
            || openingSnapshot.contents().isEmpty()
            || openingSnapshot.limitMb() != state.limitMb()) {
            throw new IllegalStateException("Measuring pot tap transaction snapshot changed");
        }
        FluidVolume opening = openingSnapshot.contents().orElseThrow();
        FluidVolume current = state.contents().orElse(null);
        if (!opening.fluidId().equals(volume.fluidId())
            || (current != null && !current.fluidId().equals(volume.fluidId()))) {
            throw new IllegalStateException("Measuring pot tap rollback fluid identity changed");
        }
        long currentAmount = current == null ? 0 : current.amountMb();
        long restoredAmount = Math.addExact(currentAmount, volume.amountMb());
        if (restoredAmount > opening.amountMb()
            || restoredAmount > MeasuringPotState.MAXIMUM_LIMIT_MB) {
            throw new IllegalStateException("Measuring pot tap rollback exceeds its opening snapshot");
        }
        // A measuring pot may legally hold more than its subsequently lowered adjustable
        // limit. Rollback restores that valid snapshot-derived state directly instead of
        // using ordinary insertion, while the immutable 1000 mB physical ceiling remains.
        state.restore(new MeasuringPotSnapshot(
            MeasuringPotSnapshot.CURRENT_SCHEMA_VERSION,
            state.limitMb(),
            Optional.of(volume.withAmount(restoredAmount))
        ));
        identity = stack.copyWithAmount(1);
        changed.run();
    }

    CompoundTag save() {
        return save(AdjustableFluidIdentity.registries());
    }
    CompoundTag save(net.minecraft.core.HolderLookup.Provider registries) {
        MeasuringPotSnapshot snapshot = state.snapshot();
        CompoundTag tag = new CompoundTag();
        tag.putInt(SCHEMA, snapshot.schemaVersion());
        tag.putLong(LIMIT, snapshot.limitMb());
        snapshot.contents().ifPresent(volume -> {
            tag.putString(FLUID, volume.fluidId().toString());
            tag.putLong(AMOUNT, volume.amountMb());
        });
        AdjustableFluidIdentity.save(tag, identity, registries);
        return tag;
    }

    void load(CompoundTag tag) {
        load(tag, AdjustableFluidIdentity.registries());
    }
    void load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        if (!tag.contains(SCHEMA, Tag.TAG_INT) || !tag.contains(LIMIT, Tag.TAG_LONG)) {
            throw new IllegalArgumentException("Incomplete measuring pot persistent state");
        }
        boolean hasFluid = tag.contains(FLUID);
        boolean hasAmount = tag.contains(AMOUNT);
        if (hasFluid != hasAmount) throw new IllegalArgumentException("Incomplete measuring pot fluid state");
        if (hasFluid && (!tag.contains(FLUID, Tag.TAG_STRING) || !tag.contains(AMOUNT, Tag.TAG_LONG))) {
            throw new IllegalArgumentException("Wrong measuring pot fluid field type");
        }
        Optional<FluidVolume> contents = hasFluid
            ? Optional.of(new FluidVolume(FluidId.parse(tag.getString(FLUID)), tag.getLong(AMOUNT)))
            : Optional.empty();
        if (contents.isPresent() && !adapter.isResolvable(contents.orElseThrow().fluidId())) {
            throw new IllegalArgumentException("Unknown measuring pot fluid");
        }
        var restoredIdentity = AdjustableFluidIdentity.read(tag, contents.orElse(null),
            contents.map(volume -> adapter.toPlatform(volume.withAmount(1))).orElse(FluidStack.EMPTY), registries);
        if (!restoredIdentity.isEmpty() && !acceptedFluid.test(restoredIdentity)) throw new IllegalArgumentException("Disallowed measuring pot fluid");
        state.restore(new MeasuringPotSnapshot(tag.getInt(SCHEMA), tag.getLong(LIMIT), contents));
        identity = restoredIdentity;
    }

    private static void requireTank(int index) {
        if (index != 0) throw new IndexOutOfBoundsException("Fluid tank index: " + index);
    }
}
