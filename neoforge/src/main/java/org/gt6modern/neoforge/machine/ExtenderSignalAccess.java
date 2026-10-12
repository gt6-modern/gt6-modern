// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Loaded-only signal inputs; signal relay chains do not use inventory delegation policy. */
public final class ExtenderSignalAccess {
    private ExtenderSignalAccess() {}

    static boolean current(MachineBlockEntity host) {
        if (host == null || host.isRemoved() || !(host.getLevel() instanceof ServerLevel level)) return false;
        LevelChunk chunk = loadedChunk(level, host.getBlockPos());
        return chunk != null && chunk.getBlockEntities().get(host.getBlockPos()) == host
            && chunk.getBlockState(host.getBlockPos()).getBlock() == host.getBlockState().getBlock();
    }

    static int redstoneIncoming(MachineBlockEntity host, Direction physicalInput) {
        if (!current(host)) return 0;
        // All pinned installed-cover getRedstoneIn implementations inherit the ordinary
        // incoming signal. Input is independent of item/fluid cover access restrictions.
        return bounded(CatalogTransportBlockEntity.loadedSignalView(host.getLevel())
            .getSignal(host.getBlockPos().relative(physicalInput), physicalInput));
    }

    static int comparatorIncoming(MachineBlockEntity host, Direction physicalInput) {
        if (!current(host)) return 0;
        ServerLevel level = (ServerLevel) host.getLevel();
        BlockPos inputPos = host.getBlockPos().relative(physicalInput);
        LevelChunk chunk = loadedChunk(level, inputPos);
        if (chunk == null) return 0;
        BlockState state = chunk.getBlockState(inputPos);
        BlockEntity be = chunk.getBlockEntities().get(inputPos);
        if ((be != null && be.isRemoved()) || (state.hasBlockEntity() && be == null)) return 0;
        if (be instanceof MachineBlockEntity machine && machine.extender() != null) {
            // Legacy getComparatorIncoming passes the physical face on the neighbour.
            return machine.extender().comparatorOn(physicalInput.getOpposite());
        }
        if (!state.hasAnalogOutputSignal()) return redstoneIncoming(host, physicalInput);
        // Vanilla double-chest analog reads its partner through Level. Check that partner
        // before calling it, so this relay cannot create/load a missing neighbour chunk.
        if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            BlockPos partner = inputPos.relative(ChestBlock.getConnectedDirection(state));
            LevelChunk partnerChunk = loadedChunk(level, partner);
            if (partnerChunk == null) return 0;
            BlockEntity partnerBe = partnerChunk.getBlockEntities().get(partner);
            if (partnerBe == null || partnerBe.isRemoved()) return 0;
        }
        return bounded(state.getAnalogOutputSignal(level, inputPos));
    }

    /** Vanilla comparator call-site adapter; all unrelated analog producers remain untouched. */
    public static int comparatorForConsumer(BlockState state, Level level, BlockPos pos, Direction queryDirection) {
        if (level instanceof ServerLevel server) {
            LevelChunk chunk = loadedChunk(server, pos);
            if (chunk != null && chunk.getBlockEntities().get(pos) instanceof MachineBlockEntity machine
                    && machine.extender() != null && machine.extender().supportsRedstone()) {
                return machine.extender().comparatorOn(queryDirection.getOpposite());
            }
        }
        return state.getAnalogOutputSignal(level, pos);
    }

    private static LevelChunk loadedChunk(ServerLevel level, BlockPos pos) {
        return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
    }

    private static int bounded(int value) { return Math.max(0, Math.min(15, value)); }
}
