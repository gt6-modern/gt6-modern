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
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.machine.BronzeSteamEngine;
import org.gt6modern.core.machine.SteamEngineTickResult;
import org.gt6modern.neoforge.fluid.VersionedFluidTank;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;

/** Server-authoritative platform owner for Bronze Steam Engine conversion and persistence. */
public final class BronzeSteamEngineBlockEntity extends BlockEntity {
    private static final String MACHINE_DATA = "gt6modern_machine";

    private final BronzeSteamEngine engine = new BronzeSteamEngine();
    private final VersionedFluidTank steamTank = new VersionedFluidTank(
        engine.steamTank(),
        this::setChanged,
        StarterFluids.STEAM::equals
    );
    private long observedServerTicks;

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

    public IFluidHandler fluidHandler(Direction side) {
        if (engine.stopped() || side == null) {
            return null;
        }
        Direction facing = getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        return side == facing.getOpposite() ? steamTank : null;
    }

    public static void serverTick(
        Level level,
        BlockPos pos,
        BlockState state,
        BronzeSteamEngineBlockEntity blockEntity
    ) {
        blockEntity.tickServer();
    }

    void tickServer() {
        observedServerTicks++;
        SteamEngineTickResult result = engine.tickConversion();
        if (result.converted()) {
            setChanged();
        }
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
