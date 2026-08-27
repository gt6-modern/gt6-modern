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
    implements FluidTapHost, FluidNozzleHost, FluidTapFillableHost {
    private static final String DATA = "gt6modern_measuring_pot";
    private static final String MACHINE_ID = "machine_id";
    private final NamespacedId machineId;
    private final MeasuringPotState state = new MeasuringPotState();
    private boolean attachmentSessionOpen;
    private final MeasuringPotFluidTank tank = new MeasuringPotFluidTank(
        state, this::setChanged, () -> !attachmentSessionOpen
    );

    public MeasuringPotBlockEntity(BlockPos pos, BlockState blockState) {
        super(Gt6BlockEntities.MEASURING_POT.get(), pos, blockState);
        this.machineId = ((MeasuringPotBlock) blockState.getBlock()).machineId();
    }

    public MeasuringPotState state() { return state; }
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

    public long adjustLimit(boolean horizontalFace, boolean holdingItem, double hitY, boolean sneaking) {
        long before = state.limitMb();
        long result = state.adjustFromHit(horizontalFace, holdingItem, hitY, sneaking);
        if (before != result) setChanged();
        return result;
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = tank.save();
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
            tank.load(data);
        } catch (IllegalArgumentException ignored) {
            // Fail closed: leave this freshly constructed state untouched and let the chunk load.
        }
    }

    private final class DrainSession implements FluidTapTransactionalSource {
        private final org.gt6modern.core.machine.MeasuringPotSnapshot openingSnapshot =
            state.snapshot();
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
            requireOpen(); tank.restoreForTapExactly(stack, openingSnapshot);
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
}
