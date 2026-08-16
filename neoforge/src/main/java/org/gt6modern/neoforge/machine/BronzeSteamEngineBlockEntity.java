// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.machine.BronzeSteamEngine;
import org.gt6modern.core.machine.SteamEngineTickResult;
import org.gt6modern.neoforge.fluid.VersionedFluidTank;
import org.gt6modern.neoforge.fluid.FluidHandlerViews;
import org.gt6modern.neoforge.fluid.TransactionalFluidTransfer;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;

/** Server-authoritative platform owner for Bronze Steam Engine conversion and persistence. */
public final class BronzeSteamEngineBlockEntity extends BlockEntity {
    private static final String MACHINE_DATA = "gt6modern_machine";
    public static final int MAX_CONDENSATE_TRANSFER_PER_TICK_MB = 24;

    private final BronzeSteamEngine engine = new BronzeSteamEngine();
    private final VersionedFluidTank steamTank = new VersionedFluidTank(
        engine.steamTank(),
        this::setChanged,
        StarterFluids.STEAM::equals
    );
    private final VersionedFluidTank condensateTank = new VersionedFluidTank(
        engine.condensateTank(),
        this::setChanged,
        StarterFluids.DISTILLED_WATER::equals
    );
    private final IFluidHandler steamInput = FluidHandlerViews.fillOnly(steamTank);
    private final IFluidHandler condensateOutput = FluidHandlerViews.drainOnly(condensateTank);
    private long observedServerTicks;
    private boolean lastEmissionDelivered;
    private int lastCondensateTransferredMb;

    public BronzeSteamEngineBlockEntity(BlockPos pos, BlockState state) {
        this(Gt6BlockEntities.BRONZE_STEAM_ENGINE.get(), pos, state);
    }

    BronzeSteamEngineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public BronzeSteamEngine engine() {
        return engine;
    }

    public long observedServerTicks() {
        return observedServerTicks;
    }

    public boolean lastEmissionDelivered() {
        return lastEmissionDelivered;
    }

    public int lastCondensateTransferredMb() {
        return lastCondensateTransferredMb;
    }

    /** Server-only mutation reached through the validated payload handler. */
    public boolean toggleStoppedByPlayer() {
        boolean stopped = !engine.stopped();
        engine.setStopped(stopped);
        setChanged();
        return stopped;
    }

    public IFluidHandler fluidHandler(Direction side) {
        if (side == null) {
            return null;
        }
        Direction facing = getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        if (side == facing.getOpposite()) {
            return engine.stopped() ? null : steamInput;
        }
        return side == facing ? null : condensateOutput;
    }

    public static void serverTick(
        Level level,
        BlockPos pos,
        BlockState state,
        BronzeSteamEngineBlockEntity blockEntity
    ) {
        blockEntity.tickServer(level);
    }

    void tickServer() {
        observedServerTicks++;
        SteamEngineTickResult result = engine.tickConversion();
        lastCondensateTransferredMb = 0;
        if (result.converted()) {
            setChanged();
        }
    }

    void tickServer(Level level) {
        observedServerTicks++;
        SteamEngineTickResult result = engine.tickConversion();
        lastCondensateTransferredMb = pushCondensate(level);
        var offered = engine.emitKineticPacket();
        lastEmissionDelivered = false;
        if (offered.isPresent()) {
            Direction facing = getBlockState().getValue(HorizontalDirectionalBlock.FACING);
            var receiver = level.getCapability(
                Gt6EnergyCapabilities.KINETIC,
                getBlockPos().relative(facing),
                facing.getOpposite()
            );
            lastEmissionDelivered = receiver != null
                && receiver.receive(offered.orElseThrow(), false) == offered.orElseThrow().packetCount();
        }
        if (result.converted() || offered.isPresent() || lastCondensateTransferredMb > 0) {
            setChanged();
        }
    }

    private int pushCondensate(Level level) {
        Direction facing = getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        int remaining = MAX_CONDENSATE_TRANSFER_PER_TICK_MB;
        int moved = 0;
        for (Direction side : new Direction[] {
            Direction.UP,
            Direction.DOWN,
            facing.getClockWise(),
            facing.getCounterClockWise()
        }) {
            if (remaining <= 0) {
                break;
            }
            IFluidHandler destination = level.getCapability(
                Capabilities.FluidHandler.BLOCK,
                getBlockPos().relative(side),
                side.getOpposite()
            );
            if (destination != null) {
                int transferred = TransactionalFluidTransfer.move(
                    condensateTank,
                    destination,
                    remaining
                );
                moved += transferred;
                remaining -= transferred;
            }
        }
        return moved;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(MACHINE_DATA, SteamEngineSnapshotNbt.write(engine.snapshot()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(MACHINE_DATA, Tag.TAG_COMPOUND)) {
            engine.restore(SteamEngineSnapshotNbt.read(tag.getCompound(MACHINE_DATA)));
        }
    }

    CompoundTag saveMachineData() {
        return SteamEngineSnapshotNbt.write(engine.snapshot());
    }

    void loadMachineData(CompoundTag tag) {
        engine.restore(SteamEngineSnapshotNbt.read(tag));
    }
}
