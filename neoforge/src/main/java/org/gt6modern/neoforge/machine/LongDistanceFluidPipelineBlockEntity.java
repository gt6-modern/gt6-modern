// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

public final class LongDistanceFluidPipelineBlockEntity extends BlockEntity {
    private static final String DATA = "gt6modern_pipeline";
    private boolean stopped;
    private BlockPos targetHint;
    private final IFluidHandler handler = new IFluidHandler() {
        @Override public int getTanks() {
            return LongDistanceFluidPipelines.tanks(LongDistanceFluidPipelineBlockEntity.this);
        }
        @Override public FluidStack getFluidInTank(int tank) {
            return LongDistanceFluidPipelines.fluidInTank(LongDistanceFluidPipelineBlockEntity.this, tank);
        }
        @Override public int getTankCapacity(int tank) {
            return LongDistanceFluidPipelines.capacity(LongDistanceFluidPipelineBlockEntity.this, tank);
        }
        @Override public boolean isFluidValid(int tank, FluidStack stack) {
            return LongDistanceFluidPipelines.valid(LongDistanceFluidPipelineBlockEntity.this, tank, stack);
        }
        @Override public int fill(FluidStack stack, FluidAction action) {
            return LongDistanceFluidPipelines.fill(LongDistanceFluidPipelineBlockEntity.this, stack, action);
        }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) { return FluidStack.EMPTY; }
        @Override public FluidStack drain(int amount, FluidAction action) { return FluidStack.EMPTY; }
    };
    public LongDistanceFluidPipelineBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.LONG_DISTANCE_FLUID_PIPELINE.get(), pos, state);
    }
    public IFluidHandler fluidHandler(Direction side) { return handler; }
    public boolean stopped() { return stopped; }
    Optional<BlockPos> targetHint() { return Optional.ofNullable(targetHint); }
    void setTargetHint(BlockPos targetHint) {
        BlockPos immutable = targetHint == null ? null : targetHint.immutable();
        if (java.util.Objects.equals(this.targetHint, immutable)) return;
        this.targetHint = immutable;
        setChanged();
    }
    public void setStopped(boolean stopped) {
        if (level != null && level.isClientSide || this.stopped == stopped) return;
        this.stopped = stopped;
        setChanged();
        LongDistanceFluidPipelines.endpointChanged(this);
    }
    @Override public void onLoad() {
        super.onLoad();
        LongDistanceFluidPipelines.endpointChanged(this);
    }
    @Override public void setRemoved() {
        super.setRemoved();
        LongDistanceFluidPipelines.removed(level, worldPosition);
    }
    @Override public void setBlockState(BlockState state) {
        BlockState previous = getBlockState();
        super.setBlockState(state);
        if (previous.hasProperty(BlockStateProperties.FACING) && state.hasProperty(BlockStateProperties.FACING)
            && previous.getValue(BlockStateProperties.FACING) != state.getValue(BlockStateProperties.FACING)) {
            setTargetHint(null);
        }
        LongDistanceFluidPipelines.endpointChanged(this);
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var data = new CompoundTag();
        data.putInt("schema_version", 2);
        data.putBoolean("stopped", stopped);
        data.putBoolean("has_target_hint", targetHint != null);
        if (targetHint != null) {
            data.putInt("target_x", targetHint.getX());
            data.putInt("target_y", targetHint.getY());
            data.putInt("target_z", targetHint.getZ());
        }
        tag.put(DATA, data);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains(DATA, Tag.TAG_COMPOUND)) return;
        var data = tag.getCompound(DATA);
        if (!data.contains("schema_version", Tag.TAG_INT) || !data.contains("stopped", Tag.TAG_BYTE)) return;
        int schema = data.getInt("schema_version");
        boolean restoredStopped = data.getBoolean("stopped");
        BlockPos restoredHint = null;
        if (schema == 2) {
            if (!data.contains("has_target_hint", Tag.TAG_BYTE)) return;
            if (data.getBoolean("has_target_hint")) {
                if (!data.contains("target_x", Tag.TAG_INT) || !data.contains("target_y", Tag.TAG_INT)
                    || !data.contains("target_z", Tag.TAG_INT)) return;
                restoredHint = new BlockPos(data.getInt("target_x"), data.getInt("target_y"), data.getInt("target_z"));
            }
        } else if (schema != 1) {
            return;
        }
        stopped = restoredStopped;
        targetHint = restoredHint;
        LongDistanceFluidPipelines.endpointChanged(this);
    }
}
