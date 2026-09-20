// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.MeasuringPotState;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Server-owned state for the four cataloged measuring-pot blocks. */
public final class MeasuringPotBlockEntity extends BlockEntity
    implements FluidTapHost, FluidNozzleHost, FluidTapFillableHost, FluidFunnelHost {
    private static final String DATA = "gt6modern_measuring_pot";
    private static final String MACHINE_ID = "machine_id";
    private final NamespacedId machineId;
    private final MeasuringPotState state = new MeasuringPotState();
    private boolean attachmentSessionOpen;
    private final MeasuringPotFluidTank tank;

    public MeasuringPotBlockEntity(BlockPos pos, BlockState blockState) {
        super(Gt6BlockEntities.MEASURING_POT.get(), pos, blockState);
        this.machineId = ((MeasuringPotBlock) blockState.getBlock()).machineId();
        var entry = org.gt6modern.core.machine.MachineCatalog.loadDefault().entries().stream()
            .filter(value -> value.id().equals(machineId)).findFirst().orElseThrow();
        long melting = org.gt6modern.core.recipe.rule.RuleMaterialProfiles.require(
            org.gt6modern.core.material.MaterialId.parse(entry.materialId())).meltingPointKelvin();
        tank = new MeasuringPotFluidTank(state, this::setChanged, () -> !attachmentSessionOpen,
            stack -> CeramicJugFluidPolicy.classify(stack).filter(fluid ->
                org.gt6modern.core.machine.MeasuringPotFluidPolicy.allows(entry.legacyId(), melting, fluid)).isPresent());
    }

    public MeasuringPotState state() { return state; }
    public void writeToItem(net.minecraft.world.item.ItemStack stack) {
        AdjustableContainerItemFluidHandler.write(stack, this, DATA, machineId.toString(), tank.save(), state.contents().isPresent());
    }
    public boolean loadFromItem(net.minecraft.world.item.ItemStack stack) {
        if (attachmentSessionOpen) return false;
        boolean loaded = AdjustableContainerItemFluidHandler.read(stack, DATA, "gt6modern:measuring_pot", machineId.toString(), tank::load);
        if (loaded) setChanged();
        return loaded;
    }
    public IFluidHandler fluidHandler(Direction side) { return side == Direction.UP ? tank : null; }

    @Override
    public FluidTapTransactionalSource openFluidTapSource(Direction side) {
        return openDrainSession(side);
    }

    @Override
    public FluidTapTransactionalSource openFluidNozzleSource(Direction side) {
        // A measuring pot has one tank, so its tap and nozzle selectors intentionally coincide.
        return openDrainSession(side);
    }

    private FluidTapTransactionalSource openDrainSession(Direction side) {
        if (side == null || !side.getAxis().isHorizontal() || attachmentSessionOpen) return null;
        attachmentSessionOpen = true;
        return new DrainSession();
    }

    @Override
    public IFluidHandler fluidTapTarget(Direction side) {
        return side == Direction.UP && !attachmentSessionOpen ? tank : null;
    }

    @Override public FluidFunnelTransactionalTarget openFluidFunnelTarget(Direction side) {
        if (side != Direction.UP || attachmentSessionOpen) return null;
        attachmentSessionOpen = true;
        return new FunnelSession();
    }

    public long adjustLimit(boolean horizontalFace, boolean holdingItem, double hitY, boolean sneaking) {
        long before = state.limitMb();
        long result = state.adjustFromHit(horizontalFace, holdingItem, hitY, sneaking);
        if (before != result) setChanged();
        return result;
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = tank.save(registries);
        data.putString(MACHINE_ID, machineId.toString());
        tag.put(DATA, data);
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains(DATA, Tag.TAG_COMPOUND)) return;
        CompoundTag data = tag.getCompound(DATA);
        try {
            if (!data.contains(MACHINE_ID, Tag.TAG_STRING)
                    || !machineId.toString().equals(data.getString(MACHINE_ID))) {
                throw new IllegalArgumentException("Wrong measuring pot machine id");
            }
            tank.load(data, registries);
        } catch (IllegalArgumentException ignored) {
            // Fail closed: leave this freshly constructed state untouched and let the chunk load.
        }
    }

    private final class DrainSession implements FluidTapTransactionalSource {
        private final org.gt6modern.core.machine.MeasuringPotSnapshot openingSnapshot =
            state.snapshot();
        private final net.neoforged.neoforge.fluids.FluidStack openingIdentity = tank.getFluidInTank(0);
        private boolean closed;

        @Override public int getTanks() { requireOpen(); return tank.getTanks(); }
        @Override public net.neoforged.neoforge.fluids.FluidStack getFluidInTank(int index) {
            requireOpen(); return tank.getFluidInTank(index);
        }
        @Override public int getTankCapacity(int index) { requireOpen(); return tank.getTankCapacity(index); }
        @Override public boolean isFluidValid(int index, net.neoforged.neoforge.fluids.FluidStack stack) {
            requireOpen(); return false;
        }
        @Override public int fill(
            net.neoforged.neoforge.fluids.FluidStack stack, IFluidHandler.FluidAction action
        ) {
            requireOpen(); return 0;
        }
        @Override public net.neoforged.neoforge.fluids.FluidStack drain(
            net.neoforged.neoforge.fluids.FluidStack stack, IFluidHandler.FluidAction action
        ) {
            requireOpen(); return tank.drainForTap(stack, action);
        }
        @Override public net.neoforged.neoforge.fluids.FluidStack drain(
            int maximum, IFluidHandler.FluidAction action
        ) {
            requireOpen(); return tank.drainForTap(maximum, action);
        }
        @Override public void restoreExactly(net.neoforged.neoforge.fluids.FluidStack stack) {
            requireOpen();
            if (!net.neoforged.neoforge.fluids.FluidStack.isSameFluidSameComponents(openingIdentity, stack)) {
                throw new IllegalStateException("Tap rollback component identity changed");
            }
            tank.restoreForTapExactly(stack, openingSnapshot);
        }
        @Override public void close() {
            if (closed) return;
            closed = true;
            attachmentSessionOpen = false;
        }
        private void requireOpen() {
            if (closed || !attachmentSessionOpen) {
                throw new IllegalStateException("Closed fluid attachment source session");
            }
        }
    }

    private final class FunnelSession implements FluidFunnelTransactionalTarget {
        private final org.gt6modern.core.machine.MeasuringPotSnapshot openingSnapshot = state.snapshot();
        private final CompoundTag openingData = tank.save();
        private boolean used;
        private boolean closed;
        @Override public int fill(net.neoforged.neoforge.fluids.FluidStack stack, boolean simulate) {
            requireOpen();
            if (used) return 0;
            int filled = tank.fillInternal(stack, simulate
                ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE);
            if (!simulate && filled > 0) used = true;
            return filled;
        }
        @Override public net.neoforged.neoforge.fluids.FluidStack removeExactly(
            net.neoforged.neoforge.fluids.FluidStack stack
        ) {
            requireOpen();
            if (!used || stack.isEmpty()) return net.neoforged.neoforge.fluids.FluidStack.EMPTY;
            org.gt6modern.core.machine.MeasuringPotSnapshot current = state.snapshot();
            var opening = openingSnapshot.contents();
            var now = current.contents();
            if (openingSnapshot.limitMb() != current.limitMb() || now.isEmpty()) {
                return net.neoforged.neoforge.fluids.FluidStack.EMPTY;
            }
            // Rollback is exact: restore only if the state is opening contents plus this insertion.
            long before = opening.map(v -> v.amountMb()).orElse(0L);
            long expected = before + stack.getAmount();
            net.neoforged.neoforge.fluids.FluidStack currentStack = tank.getFluidInTank(0);
            if (now.orElseThrow().amountMb() != expected
                || !net.neoforged.neoforge.fluids.FluidStack.isSameFluidSameComponents(
                    currentStack, stack
                )) {
                return net.neoforged.neoforge.fluids.FluidStack.EMPTY;
            }
            tank.load(openingData);
            setChanged();
            used = false;
            return stack.copy();
        }
        @Override public void close() {
            if (closed) return;
            closed = true;
            attachmentSessionOpen = false;
        }
        private void requireOpen() {
            if (closed || !attachmentSessionOpen) {
                throw new IllegalStateException("Closed fluid funnel target session");
            }
        }
    }
}
