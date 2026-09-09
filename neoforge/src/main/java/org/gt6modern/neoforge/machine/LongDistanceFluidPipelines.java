// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.LongDistanceFluidPipelineNetwork;

/** Loaded-world adapter for the pure pipeline graph; never owns any fluid. */
@EventBusSubscriber(modid = "gt6modern")
public final class LongDistanceFluidPipelines {
    private static final Map<ServerLevel, LoadedNetwork> NETWORKS = new WeakHashMap<>();
    private LongDistanceFluidPipelines() {}

    public record PipelineInfo(Optional<BlockPos> sender, boolean hasLoadedTarget,
                               Optional<BlockPos> targetHint) {}

    /** Soft-hammer scan does not toggle stopped state or claim a receiver. */
    public static void rescan(LongDistanceFluidPipelineBlockEntity source) {
        if (source.isRemoved() || !(source.getLevel() instanceof ServerLevel level)) return;
        LoadedNetwork loaded = NETWORKS.computeIfAbsent(level, ignored -> new LoadedNetwork());
        if (!isLoaded(level, loaded, source.getBlockPos())
            || level.getBlockEntity(source.getBlockPos()) != source
            || loaded.network.sender(position(source.getBlockPos())).isPresent()
            || !loaded.active.add(source.getBlockPos())) return;
        try {
            discover(level, source, loaded);
            loaded.network.rescan(position(source.getBlockPos()));
            source.setTargetHint(loaded.network.targetHint(position(source.getBlockPos()))
                .map(LongDistanceFluidPipelines::blockPos).orElse(null));
        } finally {
            loaded.active.remove(source.getBlockPos());
        }
    }

    /** Magnifier checks endpoint connectivity, not the presence of a downstream tank. */
    public static PipelineInfo inspect(LongDistanceFluidPipelineBlockEntity source) {
        var empty = new PipelineInfo(Optional.empty(), false, Optional.empty());
        if (source.isRemoved() || !(source.getLevel() instanceof ServerLevel level)) return empty;
        LoadedNetwork loaded = NETWORKS.computeIfAbsent(level, ignored -> new LoadedNetwork());
        if (!isLoaded(level, loaded, source.getBlockPos())
            || level.getBlockEntity(source.getBlockPos()) != source
            || !loaded.active.add(source.getBlockPos())) return empty;
        try {
            var key = position(source.getBlockPos());
            var sender = loaded.network.sender(key).map(LongDistanceFluidPipelines::blockPos);
            if (sender.isPresent()) return new PipelineInfo(sender, false, Optional.empty());
            if (!source.stopped()) refreshDiscovery(level, source, loaded);
            var route = loaded.network.route(key);
            boolean connected = route.map(candidate -> {
                var target = blockPos(candidate.target());
                return isLoaded(level, loaded, target)
                    && level.getBlockEntity(target) instanceof LongDistanceFluidPipelineBlockEntity endpoint
                    && !endpoint.isRemoved();
            }).orElse(false);
            var discoveredHint = loaded.network.targetHint(key).map(LongDistanceFluidPipelines::blockPos);
            discoveredHint.ifPresent(source::setTargetHint);
            return new PipelineInfo(Optional.empty(), connected, discoveredHint.or(source::targetHint));
        } finally {
            loaded.active.remove(source.getBlockPos());
        }
    }

    static int fill(LongDistanceFluidPipelineBlockEntity source, FluidStack offered,
                    IFluidHandler.FluidAction action) {
        var fluid = CeramicJugFluidPolicy.classify(offered);
        if (fluid.isEmpty()) return 0;
        return query(source, fluid.get().temperatureKelvin(), 0, destination -> {
            int accepted = destination.fill(offered.copy(), action);
            return Math.max(0, Math.min(offered.getAmount(), accepted));
        });
    }

    static int tanks(LongDistanceFluidPipelineBlockEntity source) {
        return query(source, null, 0, IFluidHandler::getTanks);
    }

    static int capacity(LongDistanceFluidPipelineBlockEntity source, int tank) {
        return query(source, null, 0, destination -> tank >= 0 && tank < destination.getTanks()
            ? destination.getTankCapacity(tank) : 0);
    }

    static FluidStack fluidInTank(LongDistanceFluidPipelineBlockEntity source, int tank) {
        return query(source, null, FluidStack.EMPTY, destination -> tank >= 0 && tank < destination.getTanks()
            ? destination.getFluidInTank(tank).copy() : FluidStack.EMPTY);
    }

    static boolean valid(LongDistanceFluidPipelineBlockEntity source, int tank, FluidStack stack) {
        var fluid = CeramicJugFluidPolicy.classify(stack);
        return fluid.isPresent() && query(source, fluid.get().temperatureKelvin(), false,
            destination -> tank >= 0 && tank < destination.getTanks() && destination.isFluidValid(tank, stack.copy()));
    }

    /** A null thermal probe requests tank information; all queries share the same recursion scope. */
    private static <T> T query(LongDistanceFluidPipelineBlockEntity source, Long temperature,
                               T missing, Function<IFluidHandler, T> operation) {
        if (source.isRemoved() || !(source.getLevel() instanceof ServerLevel level)) return missing;
        LoadedNetwork loaded = NETWORKS.computeIfAbsent(level, ignored -> new LoadedNetwork());
        if (!isLoaded(level, loaded, source.getBlockPos())
            || level.getBlockEntity(source.getBlockPos()) != source
            || !loaded.active.add(source.getBlockPos())) return missing;
        try {
            refreshDiscovery(level, source, loaded);
            var route = temperature == null ? loaded.network.route(position(source.getBlockPos()))
                : loaded.network.resolve(position(source.getBlockPos()), temperature);
            var discoveredHint = loaded.network.targetHint(position(source.getBlockPos()))
                .map(LongDistanceFluidPipelines::blockPos);
            if (source.stopped()) discoveredHint.ifPresent(source::setTargetHint);
            else source.setTargetHint(discoveredHint.orElse(null));
            if (route.isEmpty()) return missing;
            BlockPos target = blockPos(route.get().target());
            BlockPos output = blockPos(route.get().outputPosition());
            if (!isLoaded(level, loaded, target) || !isLoaded(level, loaded, output)
                || !(level.getBlockEntity(target) instanceof LongDistanceFluidPipelineBlockEntity endpoint)
                || endpoint.isRemoved()) return missing;
            var destination = level.getCapability(Capabilities.FluidHandler.BLOCK, output,
                Direction.valueOf(route.get().outputSide().name()));
            return destination == null ? missing : operation.apply(destination);
        } finally {
            loaded.active.remove(source.getBlockPos());
        }
    }

    static void changed(Level world, BlockPos pos) {
        if (!(world instanceof ServerLevel level)) return;
        LoadedNetwork loaded = NETWORKS.get(level);
        if (loaded == null) return;
        invalidateDiscovery(loaded, pos);
        if (!isLoaded(level, loaded, pos)) {
            removed(level, pos);
            return;
        }
        var block = level.getBlockState(pos).getBlock();
        if (block instanceof LongDistanceFluidPipelineSegmentBlock segment) {
            loaded.network.putSegment(position(pos), new LongDistanceFluidPipelineNetwork.Segment(
                segment.materialKey(), segment.maximumTemperatureK()));
            loaded.nodes.add(pos.immutable());
        } else if (level.getBlockEntity(pos) instanceof LongDistanceFluidPipelineBlockEntity endpoint) {
            addEndpoint(loaded, endpoint);
        } else {
            removed(level, pos);
        }
    }

    static void endpointChanged(LongDistanceFluidPipelineBlockEntity endpoint) {
        if (!(endpoint.getLevel() instanceof ServerLevel level)) return;
        LoadedNetwork loaded = NETWORKS.get(level);
        if (loaded == null || !isLoaded(level, loaded, endpoint.getBlockPos())) return;
        addEndpoint(loaded, endpoint);
        invalidateDiscovery(loaded, endpoint.getBlockPos());
    }

    static void removed(Level world, BlockPos pos) {
        if (!(world instanceof ServerLevel level)) return;
        LoadedNetwork loaded = NETWORKS.get(level);
        if (loaded == null) return;
        loaded.network.remove(position(pos));
        loaded.nodes.remove(pos);
        invalidateDiscovery(loaded, pos);
    }

    private static void invalidateDiscovery(LoadedNetwork loaded, BlockPos changed) {
        loaded.scanned.entrySet().removeIf(entry -> {
            if (!entry.getValue().contains(changed)) return false;
            loaded.unavailable.remove(entry.getKey());
            return true;
        });
    }

    @SubscribeEvent
    public static void chunkUnloaded(ChunkEvent.Unload event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        LoadedNetwork loaded = NETWORKS.get(level);
        if (loaded == null) return;
        long chunk = event.getChunk().getPos().toLong();
        // Unload notification may precede physical eviction: do not rediscover the still-visible blocks.
        loaded.unloadedChunks.add(chunk);
        loaded.nodes.removeIf(pos -> {
            if (chunkKey(pos) != chunk) return false;
            loaded.network.remove(position(pos));
            return true;
        });
        invalidateChunkDiscovery(loaded, chunk);
    }

    @SubscribeEvent
    public static void chunkLoaded(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        LoadedNetwork loaded = NETWORKS.get(level);
        if (loaded == null) return;
        long chunk = event.getChunk().getPos().toLong();
        loaded.unloadedChunks.remove(chunk);
        invalidateChunkDiscovery(loaded, chunk);
    }

    @SubscribeEvent
    public static void levelUnloaded(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) NETWORKS.remove(level);
    }

    private static void invalidateChunkDiscovery(LoadedNetwork loaded, long chunk) {
        loaded.scanned.entrySet().removeIf(entry -> {
            if (entry.getValue().stream().noneMatch(pos -> chunkKey(pos) == chunk)) return false;
            loaded.unavailable.remove(entry.getKey());
            return true;
        });
    }

    private static boolean isLoaded(ServerLevel level, LoadedNetwork loaded, BlockPos pos) {
        return !loaded.unloadedChunks.contains(chunkKey(pos)) && level.hasChunkAt(pos);
    }

    private static long chunkKey(BlockPos pos) {
        return ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);
    }

    private static void refreshDiscovery(ServerLevel level, LongDistanceFluidPipelineBlockEntity source,
                                         LoadedNetwork loaded) {
        // Ticket accessibility can recover without a new physical ChunkEvent.Load.
        // Recheck only the unavailable frontier of this source's previous discovery.
        var frontier = loaded.unavailable.get(source.getBlockPos());
        if (frontier != null && frontier.stream().anyMatch(pos -> isLoaded(level, loaded, pos))) {
            loaded.scanned.remove(source.getBlockPos());
        }
        if (!loaded.scanned.containsKey(source.getBlockPos())) discover(level, source, loaded);
    }

    private static void discover(ServerLevel level, LongDistanceFluidPipelineBlockEntity source,
                                 LoadedNetwork loaded) {
        addEndpoint(loaded, source);
        BlockPos start = source.getBlockPos().relative(source.getBlockState()
            .getValue(BlockStateProperties.FACING).getOpposite());
        Set<BlockPos> seen = new HashSet<>();
        Set<BlockPos> unavailable = new HashSet<>();
        seen.add(source.getBlockPos());
        loaded.scanned.put(source.getBlockPos().immutable(), seen);
        loaded.unavailable.put(source.getBlockPos().immutable(), unavailable);
        if (!isLoaded(level, loaded, start)) {
            seen.add(start);
            unavailable.add(start);
            return;
        }
        if (!(level.getBlockState(start).getBlock() instanceof LongDistanceFluidPipelineSegmentBlock material)) {
            seen.add(start);
            return;
        }
        var pending = new ArrayDeque<BlockPos>();
        pending.add(start);
        while (!pending.isEmpty()) {
            BlockPos pos = pending.removeFirst();
            if (!seen.add(pos)) continue;
            if (!isLoaded(level, loaded, pos)) {
                unavailable.add(pos);
                continue;
            }
            var block = level.getBlockState(pos).getBlock();
            if (block == material) {
                loaded.network.putSegment(position(pos), new LongDistanceFluidPipelineNetwork.Segment(
                    material.materialKey(), material.maximumTemperatureK()));
                loaded.nodes.add(pos.immutable());
                for (Direction side : Direction.values()) pending.addLast(pos.relative(side));
            } else if (block instanceof LongDistanceFluidPipelineBlock
                && level.getBlockEntity(pos) instanceof LongDistanceFluidPipelineBlockEntity endpoint) {
                addEndpoint(loaded, endpoint);
            }
        }
    }

    private static void addEndpoint(LoadedNetwork loaded, LongDistanceFluidPipelineBlockEntity endpoint) {
        loaded.nodes.add(endpoint.getBlockPos().immutable());
        loaded.network.putEndpoint(position(endpoint.getBlockPos()),
            LongDistanceFluidPipelineNetwork.Direction.valueOf(endpoint.getBlockState()
                .getValue(BlockStateProperties.FACING).name()), endpoint.stopped());
    }

    private static LongDistanceFluidPipelineNetwork.Position position(BlockPos pos) {
        return new LongDistanceFluidPipelineNetwork.Position(pos.getX(), pos.getY(), pos.getZ());
    }

    private static BlockPos blockPos(LongDistanceFluidPipelineNetwork.Position pos) {
        return new BlockPos(pos.x(), pos.y(), pos.z());
    }

    private static final class LoadedNetwork {
        private final LongDistanceFluidPipelineNetwork network = new LongDistanceFluidPipelineNetwork();
        private final Map<BlockPos, Set<BlockPos>> scanned = new HashMap<>();
        private final Map<BlockPos, Set<BlockPos>> unavailable = new HashMap<>();
        private final Set<BlockPos> nodes = new HashSet<>();
        private final Set<BlockPos> active = new HashSet<>();
        private final Set<Long> unloadedChunks = new HashSet<>();
    }
}
