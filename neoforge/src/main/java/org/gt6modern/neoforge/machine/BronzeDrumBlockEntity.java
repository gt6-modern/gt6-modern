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
import org.gt6modern.core.machine.BronzeDrumSnapshot;
import org.gt6modern.core.machine.BronzeDrumState;
import org.gt6modern.core.machine.BronzeDrumDefinition;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Server-authoritative tank and cap-nozzle target for the first metal-drum family. */
public final class BronzeDrumBlockEntity extends BlockEntity implements FluidCapNozzleHost {
    private static final String DATA = "gt6modern_bronze_drum", MACHINE_ID = "machine_id";
    private final NamespacedId machineId;
    private final BronzeDrumState state;
    private final BronzeDrumFluidTank tank;
    public BronzeDrumBlockEntity(BlockPos pos, BlockState blockState) {
        super(Gt6BlockEntities.BRONZE_DRUM.get(), pos, blockState);
        machineId = ((BronzeDrumBlock) blockState.getBlock()).machineId();
        var definition = BronzeDrumDefinition.forLegacyId(Integer.parseInt(machineId.path().substring(machineId.path().lastIndexOf('/') + 1)));
        state = new BronzeDrumState(definition);
        tank = new BronzeDrumFluidTank(state, definition, this::setChanged);
    }
    /** Legacy barrel exposes its one tank on all six faces and through unsided automation. */
    public IFluidHandler fluidHandler(Direction ignored) { return tank; }
    @Override public FluidCapNozzleTransactionalTarget openFluidCapNozzleTarget(Direction side) {
        Object session = tank.beginCapNozzleSession();
        if (session == null) return null;
        BronzeDrumSnapshot opening = tank.snapshotFor(session);
        FluidStack identity = tank.identitySnapshotFor(session);
        return new FluidCapNozzleTransactionalTarget() {
            private boolean terminal;
            @Override public int capnozzleFill(FluidStack stack, boolean simulate) {
                return terminal ? 0 : tank.transactionFill(session, stack,
                    simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE);
            }
            @Override public void commit() { if (!terminal) { tank.commit(session); terminal = true; } }
            @Override public void rollbackExactly() { if (!terminal) { tank.rollback(session, opening, identity); terminal = true; } }
            @Override public void close() {
                rollbackExactly();
            }
        };
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) { super.saveAdditional(tag, registries); CompoundTag data = tank.save(registries); data.putString(MACHINE_ID, machineId.toString()); tag.put(DATA, data); }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) { super.loadAdditional(tag, registries); if (!tag.contains(DATA, Tag.TAG_COMPOUND)) return; CompoundTag data = tag.getCompound(DATA); try { if (!data.contains(MACHINE_ID, Tag.TAG_STRING) || !machineId.toString().equals(data.getString(MACHINE_ID))) throw new IllegalArgumentException("Wrong bronze drum machine id"); tank.load(data, registries); } catch (RuntimeException ignored) { } }
}
