// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.transport.BrassItemPipeBlockEntity;
import org.gt6modern.neoforge.transport.CatalogItemPipeRuntime;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

public final class ExtenderTargetResolver {
    private ExtenderTargetResolver() {
    }

    public static Direction targetSide(Direction front, Direction second, Direction access) {
        return access == front ? second : front;
    }

    public static IItemHandler items(BlockEntity host, Direction front, Direction second, Direction access) {
        return itemsAt(host, targetSide(front, second, access));
    }

    public static IFluidHandler fluids(BlockEntity host, Direction front, Direction second, Direction access) {
        return fluidsAt(host, targetSide(front, second, access));
    }

    public static IItemHandler bridgeItems(BlockEntity host, Direction access) {
        return access == null ? null : itemsAt(host, access.getOpposite());
    }

    public static IFluidHandler bridgeFluids(BlockEntity host, Direction access) {
        return access == null ? null : fluidsAt(host, access.getOpposite());
    }

    /**
     * Whether {@code target} would be transparently delegated through for the
     * given relay profile. Mirrors the pinned delegation gate: the universal
     * extender/bridge profiles (the {@code EXTENDER_ALL} control modes) permit any
     * terminal block entity, the inventory and inventory+fluid profiles require a
     * true item-pipe terminal, and the fluid-only profiles never forward progress.
     */
    static boolean acceptsProgressTarget(ExtenderRuntime.Profile profile, BlockEntity target) {
        if (profile == null || target == null || target.isRemoved()) {
            return false;
        }
        if (profile == ExtenderRuntime.Profile.EXTENDER_UNIVERSAL
                || profile == ExtenderRuntime.Profile.BRIDGE_UNIVERSAL) {
            return true;
        }
        if (!profile.inventory) {
            return false;
        }
        if (target instanceof CatalogTransportBlockEntity catalog) {
            return catalog.definition().kind() == TransportKind.ITEM_PIPE;
        }
        return target instanceof BrassItemPipeBlockEntity;
    }

    /**
     * Resolve the extender/bridge one-hop progress target for {@code host}, where
     * {@code access} is the side on the relay (not the sensor input side). Returns
     * {@code null} when the host is null, has no attached extender runtime, or no
     * forwarding terminal is reachable at the resolved outbound side.
     */
    static Target progressTarget(MachineBlockEntity host, Direction access) {
        if (host == null || access == null) {
            return null;
        }
        ExtenderRuntime runtime = host.extender();
        if (runtime == null) {
            return null;
        }
        Direction outbound = runtime.isBridge()
                ? access.getOpposite()
                : targetSide(runtime.front(), runtime.second(), access);
        Target target = resolve(host, outbound);
        if (target == null || target.blockEntity() == null) {
            return null;
        }
        return acceptsProgressTarget(runtime.profile(), target.blockEntity()) ? target : null;
    }

    static IItemHandler items(Target target) {
        if (target == null) {
            return null;
        }
        BlockEntity targetBe = target.blockEntity();
        if (targetBe == null && target.state().hasBlockEntity()) {
            return null;
        }
        if (targetBe instanceof CatalogTransportBlockEntity catalog
                && catalog.definition().kind() == TransportKind.ITEM_PIPE) {
            return catalog.itemHandler(target.face());
        }
        if (targetBe instanceof BrassItemPipeBlockEntity brass) {
            return brass.itemHandler(target.face());
        }
        return CatalogItemPipeRuntime.loadedItemEndpoint(
                target.level(), target.pos(), target.face());
    }

    static IFluidHandler fluids(Target target) {
        if (target == null) {
            return null;
        }
        if (target.blockEntity() == null && target.state().hasBlockEntity()) {
            return null;
        }
        return target.level().getCapability(
                Capabilities.FluidHandler.BLOCK,
                target.pos(),
                target.state(),
                target.blockEntity(),
                target.face());
    }

    static Target sensorTarget(ServerLevel level, BlockPos neighbourPos, Direction from) {
        if (level == null || neighbourPos == null || from == null) {
            return null;
        }
        Target direct = loadedAt(level, neighbourPos, from);
        if (direct == null) {
            return null;
        }
        if (direct.blockEntity() instanceof MachineBlockEntity machine && machine.extender() != null) {
            return sensorTarget(machine, from);
        }
        return direct;
    }

    static Target sensorTarget(MachineBlockEntity host, Direction access) {
        if (host == null || access == null || host.isRemoved()) {
            return null;
        }
        if (!(host.getLevel() instanceof ServerLevel level)) {
            return null;
        }
        BlockPos hostPos = host.getBlockPos();
        Target self = loadedAt(level, hostPos, access);
        if (self == null || self.blockEntity() != host) {
            return null;
        }
        ExtenderRuntime runtime = host.extender();
        if (runtime == null) {
            return null;
        }
        if (!runtime.profile().inventory) {
            return self;
        }
        Direction outbound = runtime.isBridge()
                ? access.getOpposite()
                : targetSide(runtime.front(), runtime.second(), access);
        Target target = loadedAt(level, hostPos.relative(outbound), outbound.getOpposite());
        if (runtime.profile() == ExtenderRuntime.Profile.EXTENDER_UNIVERSAL
                || runtime.profile() == ExtenderRuntime.Profile.BRIDGE_UNIVERSAL) {
            if (target == null) {
                return null;
            }
            if (isExtender(target.blockEntity())) {
                return new Target(target.level(), target.pos(), target.state(), null, target.face());
            }
            return target;
        }
        if (target != null && acceptsProgressTarget(runtime.profile(), target.blockEntity())) {
            return target;
        }
        return self;
    }

    static Target inventoryTarget(MachineBlockEntity host, Direction access) {
        if (host == null || access == null || host.isRemoved()) {
            return null;
        }
        if (!(host.getLevel() instanceof ServerLevel level)) {
            return null;
        }
        ExtenderRuntime runtime = host.extender();
        if (runtime == null || !runtime.profile().inventory) {
            return null;
        }
        Direction outbound = runtime.isBridge()
                ? access.getOpposite()
                : targetSide(runtime.front(), runtime.second(), access);
        Target target = resolve(host, outbound);
        if (target == null || target.blockEntity() == null) {
            return null;
        }
        return target;
    }

    private static IItemHandler itemsAt(BlockEntity host, Direction outbound) {
        return items(resolve(host, outbound));
    }

    private static IFluidHandler fluidsAt(BlockEntity host, Direction outbound) {
        return fluids(resolve(host, outbound));
    }

    private static Target loadedAt(ServerLevel level, BlockPos pos, Direction face) {
        if (level == null || pos == null || face == null) {
            return null;
        }
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) {
            return null;
        }
        BlockState state = chunk.getBlockState(pos);
        BlockEntity be = chunk.getBlockEntities().get(pos);
        if (be != null && be.isRemoved()) {
            return null;
        }
        if (state.hasBlockEntity() && be == null) {
            return null;
        }
        return new Target(level, pos, state, be, face);
    }

    private static Target resolve(BlockEntity host, Direction outbound) {
        if (host == null || outbound == null || host.isRemoved()) {
            return null;
        }
        if (!(host.getLevel() instanceof ServerLevel level)) {
            return null;
        }

        BlockPos hostPos = host.getBlockPos();
        LevelChunk hostChunk = level.getChunkSource().getChunkNow(hostPos.getX() >> 4, hostPos.getZ() >> 4);
        if (hostChunk == null || hostChunk.getBlockEntities().get(hostPos) != host) {
            return null;
        }

        Target target = loadedAt(level, hostPos.relative(outbound), outbound.getOpposite());
        if (target == null || isExtender(target.blockEntity())) {
            return null;
        }
        return target;
    }

    private static boolean isExtender(BlockEntity blockEntity) {
        if (!(blockEntity instanceof MachineBlockEntity machine)) {
            return false;
        }
        return switch (machine.entry().legacyClass()) {
            case "MultiTileEntityExtender",
                 "MultiTileEntityExtenderController",
                 "MultiTileEntityBridge",
                 "MultiTileEntityBridgeController",
                 "MultiTileEntityFilter",
                 "MultiTileEntityFilterPrefix" -> true;
            default -> machine.portal() != null && machine.portal().targetNodeId() != -1;
        };
    }

    record Target(ServerLevel level, BlockPos pos, BlockState state, BlockEntity blockEntity, Direction face) {
    }
}
