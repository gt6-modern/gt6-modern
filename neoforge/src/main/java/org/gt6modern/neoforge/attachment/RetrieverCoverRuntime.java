// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import java.util.ArrayList;
import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.RetrieverCoverProfile;
import org.gt6modern.core.attachment.RetrieverCoverState;
import org.gt6modern.neoforge.machine.FilterItemIdentities;
import org.gt6modern.neoforge.machine.HopperItemTransfer;
import org.gt6modern.neoforge.transport.RetrieverPipeNetwork;

/**1031 inbound scan: external source directly to covered neighbor; traversed-prefix cost. */
public final class RetrieverCoverRuntime {
    private RetrieverCoverRuntime() { }
    public static void tick(ServerLevel level, BlockEntity owner) {
        if (!(owner instanceof SideAttachmentHost host) || !ConveyorCoverHosts.isItemPipe(owner)
                || !ConveyorCoverHosts.current(level, owner)) return;
        long globalTick = level.getServer().getTickCount();
        for (AttachmentSide side : AttachmentSide.stableOrder()) {
            var installed = host.attachments().attachment(side).orElse(null);
            if (installed == null || !RetrieverCoverState.isRetriever(installed.id()) || !host.canInstallAttachment(side)) continue;
            var profile = RetrieverCoverProfile.find(installed.id()).orElseThrow();
            var attempt = profile.beginAttempt(globalTick, RetrieverCoverState.pending(installed), true,
                host.attachments().hostState().stopped(), true, RetrieverPipeNetwork.capacityAvailable(level, owner));
            if (!attempt.run()) continue;
            if (!host.attachments().updateRetriever(side, installed, RetrieverCoverState.pending(installed, attempt.pending()))) continue;
            // Consumed before scanning or target/sample lookup, including failed attempts.
            if (!RetrieverCoverSamples.valid(installed, level.registryAccess())) continue;
            Direction face = AttachmentDirections.direction(side);
            var targetPos = owner.getBlockPos().relative(face);
            var targetChunk = ConveyorCoverHosts.loadedChunk(level, targetPos);
            if (targetChunk == null) continue;
            var destination = RobotArmCoverHosts.adjacent(level, targetPos, face.getOpposite(), false, false);
            if (destination == null && !targetChunk.getBlockState(targetPos).hasBlockEntity()
                    && targetChunk.getBlockEntities().get(targetPos) == null) {
                var world = ConveyorCoverRuntime.worldTarget(level, targetPos);
                if (world != null) destination = new RobotArmCoverHosts.Endpoint(world, Set.of());
            }
            if (destination == null) continue;
            var config = new RetrieverCoverProfile.Configuration(RetrieverCoverState.sample(installed), RetrieverCoverState.inverted(installed));
            var prefix = new ArrayList<RetrieverPipeNetwork.Pipe>();
            boolean moved = false;
            for (var pipe : RetrieverPipeNetwork.scan(level, owner)) {
                prefix.add(pipe);
                for (Direction from : Direction.values()) {
                    if (pipe.owner() == owner && from == face || !pipe.canAcceptExternal(from)) continue;
                    var sourcePos = pipe.owner().getBlockPos().relative(from);
                    var sourceChunk = ConveyorCoverHosts.loadedChunk(level, sourcePos);
                    if (sourceChunk == null || ConveyorCoverHosts.isItemPipe(sourceChunk.getBlockEntities().get(sourcePos))) continue;
                    var source = RobotArmCoverHosts.adjacent(level, sourcePos, from.getOpposite(), false, true);
                    if (!RobotArmCoverHosts.ready(level, source) || !RobotArmCoverHosts.ready(level, destination)
                            || !RobotArmCoverHosts.disjoint(source, destination) || !RetrieverPipeNetwork.ready(level, prefix)) continue;
                    if (move(source.handler(), destination.handler(), config, level.registryAccess()) <= 0) continue;
                    for (var used : prefix) used.charge(level.getGameTime());
                    moved = true; break;
                }
                if (moved) break;
            }
        }
    }
    static int move(IItemHandler source, IItemHandler target, RetrieverCoverProfile.Configuration config,
            net.minecraft.core.HolderLookup.Provider registries) {
        for (int slot = 0; slot < source.getSlots(); slot++) {
            var candidate = source.getStackInSlot(slot);
            if (candidate.isEmpty()) continue;
            if (config.sample() != null) {
                var identity = FilterItemIdentities.metadataOnly(candidate, registries);
                if (identity.isEmpty() || !config.accepts(identity.orElseThrow())) continue;
            }
            int moved = HopperItemTransfer.moveConveyor(source, slot, target);
            if (moved > 0) return moved;
        }
        return 0;
    }
}
