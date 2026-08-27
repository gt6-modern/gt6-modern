// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.BronzeDrumState;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Server-authoritative tank and cap-nozzle target for exact legacy entry 32102. */
public final class BronzeDrumBlockEntity extends BlockEntity implements FluidCapNozzleHost {
    private static final String DATA = "gt6modern_bronze_drum", MACHINE_ID = "machine_id";
    private final NamespacedId machineId;
    private final BronzeDrumState state = new BronzeDrumState();
    private final BronzeDrumFluidTank tank = new BronzeDrumFluidTank(state, this::setChanged);
    public BronzeDrumBlockEntity(BlockPos pos, BlockState blockState) { super(Gt6BlockEntities.BRONZE_DRUM.get(), pos, blockState); machineId = ((BronzeDrumBlock) blockState.getBlock()).machineId(); }
    /** Legacy barrel exposes its one tank on all six faces and through unsided automation. */
    public IFluidHandler fluidHandler(Direction ignored) { return tank; }
    public BronzeDrumState state() { return state; }
    @Override public FluidCapNozzleTransactionalTarget openFluidCapNozzleTarget(Direction side) {
        tank.lockTransaction();
        var opening = tank.snapshot();
        FluidStack identity = tank.identitySnapshot();
        return new FluidCapNozzleTransactionalTarget() {
            private boolean committed;
            private boolean closed;
            @Override public int capnozzleFill(FluidStack stack, boolean simulate) { return tank.fill(stack, simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE); }
            @Override public void commit() { if (!closed) committed = true; }
            @Override public void rollbackExactly() { if (!closed && !committed) tank.restore(opening, identity); }
            @Override public void close() {
                if (closed) return;
                try { if (!committed) rollbackExactly(); }
                finally { closed = true; tank.unlockTransaction(); }
            }
        };
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) { super.saveAdditional(tag, registries); CompoundTag data = tank.save(registries); data.putString(MACHINE_ID, machineId.toString()); tag.put(DATA, data); }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) { super.loadAdditional(tag, registries); if (!tag.contains(DATA, Tag.TAG_COMPOUND)) return; CompoundTag data = tag.getCompound(DATA); try { if (!data.contains(MACHINE_ID, Tag.TAG_STRING) || !machineId.toString().equals(data.getString(MACHINE_ID))) throw new IllegalArgumentException("Wrong bronze drum machine id"); tank.load(data, registries); } catch (RuntimeException ignored) { } }
}
