// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SignalGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.PumpCoverProfile;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.machine.BronzeDrumBlockEntity;
import org.gt6modern.neoforge.machine.CatalogFluidStorageBlockEntity;
import org.gt6modern.neoforge.machine.FluidTapHost;
import org.gt6modern.neoforge.machine.FluidTapTransactionalSource;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.transport.BronzeFluidPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
import org.gt6modern.neoforge.transport.TransportNodeHost;

/** Finite local-fluid ownership boundary. A relay capability is not proof of separate storage. */
public final class PumpCoverHosts {
    private PumpCoverHosts() { }

    public static boolean isFluidPipe(BlockEntity entity) {
        return entity instanceof BronzeFluidPipeBlockEntity
            || entity instanceof CatalogTransportBlockEntity pipe && pipe.definition().kind() == TransportKind.FLUID_PIPE;
    }

    public static boolean supports(BlockEntity entity) {
        return isFluidPipe(entity) || entity instanceof MachineBlockEntity machine
            && (machine.basicProcessing() != null || machine.entry().legacyId() == 1202);
    }

    public static boolean hasPump(SideAttachmentHost host) {
        for (AttachmentSide side : AttachmentSide.values()) {
            var installed = host.attachments().attachment(side).orElse(null);
            if (installed != null && PumpCoverProfile.find(installed.id()).isPresent()) return true;
        }
        return false;
    }

    public static SignalGetter signalView(Level level, SideAttachmentHost host) {
        return hasPump(host) ? CatalogTransportBlockEntity.loadedSignalView(level) : level;
    }

    public static LevelChunk loadedChunk(ServerLevel level, BlockPos position) {
        return level.getChunkSource().getChunkNow(position.getX() >> 4, position.getZ() >> 4);
    }

    public static boolean current(ServerLevel level, BlockEntity owner) {
        if (owner == null || owner.isRemoved() || owner.getLevel() != level) return false;
        var chunk = loadedChunk(level, owner.getBlockPos());
        return chunk != null && chunk.getBlockEntities().get(owner.getBlockPos()) == owner;
    }

    /** Resolves a real loaded BE and both transport connection gates without a capability cache. */
    static BlockEntity adjacent(ServerLevel level, BlockEntity owner, Direction side) {
        if (!current(level, owner)) return null;
        BlockPos position = owner.getBlockPos().relative(side);
        var chunk = loadedChunk(level, position);
        if (chunk == null) return null;
        var neighbor = chunk.getBlockEntities().get(position);
        if (!current(level, neighbor) || neighbor == owner) return null;
        if (owner instanceof TransportNodeHost from && neighbor instanceof TransportNodeHost to
                && !(from.canConnectTransport(side, to) && to.canConnectTransport(side.getOpposite(), from))) return null;
        return neighbor;
    }

    /** Non-null side is mandatory: Pump never bypasses cover/face policy. */
    static IFluidHandler destination(BlockEntity entity, Direction face) {
        if (face == null || entity == null || entity.isRemoved()) return null;
        if (entity instanceof CatalogTransportBlockEntity pipe && isFluidPipe(pipe)) return pipe.fluidHandler(face);
        if (entity instanceof BronzeFluidPipeBlockEntity pipe) return pipe.fluidHandler(face);
        if (entity instanceof MachineBlockEntity machine && supports(machine)) return machine.fluidHandler(face);
        if (entity instanceof CatalogFluidStorageBlockEntity storage) return storage.fluidHandler(face);
        if (entity instanceof BronzeDrumBlockEntity storage) return storage.fluidHandler(face);
        return null;
    }

    /** Opens actual owned rollback providers. Unknown and relayed storage remains unsupported. */
    static FluidTapTransactionalSource source(BlockEntity entity, Direction face) {
        if (face == null || entity == null || entity.isRemoved()) return null;
        if (entity instanceof CatalogTransportBlockEntity pipe && isFluidPipe(pipe)) return pipe.pumpSource(face);
        if (entity instanceof BronzeFluidPipeBlockEntity pipe) return pipe.pumpSource(face);
        if (entity instanceof MachineBlockEntity machine && supports(machine)) return machine.pumpSource(face);
        if ((entity instanceof CatalogFluidStorageBlockEntity || entity instanceof BronzeDrumBlockEntity)
                && entity instanceof FluidTapHost owned) return owned.openFluidTapSource(face);
        return null;
    }
}
