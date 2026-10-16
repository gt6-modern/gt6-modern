// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.machine.BatteryBoxBlockEntity;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.transport.BrassItemPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Finite, local ownership proof. Never follows capabilities, relay getters or delegate aliases. */
public final class RobotArmCoverHosts {
    private RobotArmCoverHosts() { }
    record Endpoint(IItemHandler handler, Set<BlockEntity> owners) {
        Endpoint { java.util.Objects.requireNonNull(handler); owners = Set.copyOf(owners); }
    }

    public static boolean isItemPipe(BlockEntity owner) {
        return owner != null && (owner.getClass() == BrassItemPipeBlockEntity.class
            || owner.getClass() == CatalogTransportBlockEntity.class
                && ((CatalogTransportBlockEntity) owner).definition().kind() == TransportKind.ITEM_PIPE
                && ((CatalogTransportBlockEntity) owner).itemHandler(null) != null);
    }
    public static boolean supports(BlockEntity owner) {
        if (owner == null) return false;
        if (isItemPipe(owner) || owner.getClass() == BatteryBoxBlockEntity.class) return true;
        if (owner.getClass() != MachineBlockEntity.class) return false;
        var machine = (MachineBlockEntity) owner;
        return machine.bookshelf() != null || machine.drawer() != null || machine.locker() != null
            || machine.hopper() != null || machine.massStorage() != null;
    }
    static boolean ready(ServerLevel level, Endpoint endpoint) {
        return endpoint != null && endpoint.owners().stream().allMatch(owner -> ConveyorCoverHosts.current(level, owner));
    }
    static boolean disjoint(Endpoint first, Endpoint second) {
        if (first == null || second == null) return false;
        for (var a : first.owners()) for (var b : second.owners()) if (a == b) return false;
        return true;
    }
    static Endpoint local(BlockEntity owner, Direction face, boolean designated, boolean extracting) {
        var handler = RobotArmItemEndpoints.local(owner, face, designated, extracting);
        return handler == null ? null : new Endpoint(handler, Set.of(owner));
    }
    static Endpoint adjacent(ServerLevel level, BlockPos pos, Direction face, boolean designated, boolean extracting) {
        var chunk = ConveyorCoverHosts.loadedChunk(level, pos);
        if (chunk == null) return null;
        var owner = chunk.getBlockEntities().get(pos);
        if (!ConveyorCoverHosts.current(level, owner)) return null;
        if (supports(owner)) return local(owner, face, designated, extracting);
        var state = chunk.getBlockState(pos);
        Container container;
        Set<BlockEntity> owners = Set.of(owner);
        if ((owner.getClass() == ChestBlockEntity.class || owner.getClass() == TrappedChestBlockEntity.class)
                && (state.is(Blocks.CHEST) && owner.getType() == BlockEntityType.CHEST
                    || state.is(Blocks.TRAPPED_CHEST) && owner.getType() == BlockEntityType.TRAPPED_CHEST)) {
            var chest = (ChestBlockEntity) owner;
            container = chest;
            ChestType type = state.getValue(ChestBlock.TYPE);
            if (type != ChestType.SINGLE) {
                var partnerPos = pos.relative(ChestBlock.getConnectedDirection(state));
                var partnerChunk = ConveyorCoverHosts.loadedChunk(level, partnerPos);
                if (partnerChunk == null) return null;
                var otherState = partnerChunk.getBlockState(partnerPos);
                if (otherState.getBlock() == state.getBlock()
                        && otherState.getValue(ChestBlock.TYPE) != ChestType.SINGLE
                        && otherState.getValue(ChestBlock.TYPE) != type
                        && otherState.getValue(ChestBlock.FACING) == state.getValue(ChestBlock.FACING)) {
                    var partner = partnerChunk.getBlockEntities().get(partnerPos);
                    if (!ConveyorCoverHosts.current(level, partner) || partner.getClass() != owner.getClass()
                            || partner.getType() != owner.getType()) return null;
                    owners = Set.of(owner, partner);
                    container = type == ChestType.RIGHT ? new CompoundContainer(chest, (ChestBlockEntity) partner)
                        : new CompoundContainer((ChestBlockEntity) partner, chest);
                }
            }
        } else if (owner.getClass() == BarrelBlockEntity.class && state.is(Blocks.BARREL)
                && owner.getType() == BlockEntityType.BARREL
                || owner.getClass() == HopperBlockEntity.class && state.is(Blocks.HOPPER)
                && owner.getType() == BlockEntityType.HOPPER
                || owner.getClass() == FurnaceBlockEntity.class && state.is(Blocks.FURNACE)
                && owner.getType() == BlockEntityType.FURNACE
                || owner.getClass() == BlastFurnaceBlockEntity.class && state.is(Blocks.BLAST_FURNACE)
                && owner.getType() == BlockEntityType.BLAST_FURNACE
                || owner.getClass() == SmokerBlockEntity.class && state.is(Blocks.SMOKER)
                && owner.getType() == BlockEntityType.SMOKER) {
            container = (Container) owner;
        } else return null;
        return new Endpoint(RobotArmItemEndpoints.vanilla(container, face, designated, extracting), owners);
    }
}
