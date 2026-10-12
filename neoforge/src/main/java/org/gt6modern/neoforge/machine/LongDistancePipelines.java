// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.gt6modern.core.machine.LongDistancePipelineNetwork;
import org.gt6modern.core.machine.LongDistancePipelineNetwork.Medium;
import org.gt6modern.core.machine.LongDistancePipelineNetwork.Segment;

/** Shared loaded-world discovery for exactly the item and fluid long-distance pipelines. */
@EventBusSubscriber(modid = "gt6modern")
public final class LongDistancePipelines {
    private static final Map<ServerLevel, Map<Medium, LoadedNetwork>> NETWORKS = new WeakHashMap<>();
    private static final Segment ITEM_SEGMENT = new Segment(Medium.ITEM, "longdistpipe_01", -1);
    private LongDistancePipelines() {}

    record PipelineInfo(Optional<BlockPos> sender, boolean hasLoadedTarget, Optional<BlockPos> targetHint) {}
    record Destination(ServerLevel level, BlockPos position, Direction side) {}

    /** Soft-hammer scan does not toggle stopped state or claim a receiver. */
    static void rescan(BlockEntity source) {
        if (source.isRemoved() || !(source.getLevel() instanceof ServerLevel level)) return;
        LoadedNetwork loaded = network(level, medium(source));
        if (!isLoaded(level, loaded, source.getBlockPos())
            || level.getBlockEntity(source.getBlockPos()) != source
            || loaded.network.sender(position(source.getBlockPos())).isPresent()
            || !loaded.active.add(source.getBlockPos())) return;
        try {
            discover(level, source, loaded);
            loaded.network.rescan(position(source.getBlockPos()));
            setTargetHint(source, loaded.network.targetHint(position(source.getBlockPos()))
                .map(LongDistancePipelines::blockPos).orElse(null));
        } finally {
            loaded.active.remove(source.getBlockPos());
        }
    }

    /** Magnifier checks endpoint connectivity, independently of the downstream inventory/tank. */
    static PipelineInfo inspect(BlockEntity source) {
        var empty = new PipelineInfo(Optional.empty(), false, Optional.empty());
        if (source.isRemoved() || !(source.getLevel() instanceof ServerLevel level)) return empty;
        LoadedNetwork loaded = network(level, medium(source));
        if (!isLoaded(level, loaded, source.getBlockPos())
            || level.getBlockEntity(source.getBlockPos()) != source
            || !loaded.active.add(source.getBlockPos())) return empty;
        try {
            var key = position(source.getBlockPos());
            var sender = loaded.network.sender(key).map(LongDistancePipelines::blockPos);
            if (sender.isPresent()) return new PipelineInfo(sender, false, Optional.empty());
            if (!stopped(source)) refreshDiscovery(level, source, loaded);
            var route = loaded.network.route(key);
            boolean connected = route.map(candidate -> {
                var target = blockPos(candidate.target());
                return isLoaded(level, loaded, target)
                    && isEndpoint(level.getBlockEntity(target), loaded.medium);
            }).orElse(false);
            var discoveredHint = loaded.network.targetHint(key).map(LongDistancePipelines::blockPos);
            discoveredHint.ifPresent(hint -> setTargetHint(source, hint));
            return new PipelineInfo(Optional.empty(), connected, discoveredHint.or(() -> targetHint(source)));
        } finally {
            loaded.active.remove(source.getBlockPos());
        }
    }

    /** All operations, including information queries, share the medium's recursion scope. */
    static <T> T query(BlockEntity source, Long temperature, T missing, Function<Destination, T> operation) {
        if (source.isRemoved() || !(source.getLevel() instanceof ServerLevel level)) return missing;
        LoadedNetwork loaded = network(level, medium(source));
        if (!isLoaded(level, loaded, source.getBlockPos())
            || level.getBlockEntity(source.getBlockPos()) != source
            || !loaded.active.add(source.getBlockPos())) return missing;
        try {
            refreshDiscovery(level, source, loaded);
            var route = loaded.network.route(position(source.getBlockPos()));
            if (temperature != null) route = route.filter(candidate -> temperature <= candidate.maximumTemperatureK());
            var discoveredHint = loaded.network.targetHint(position(source.getBlockPos()))
                .map(LongDistancePipelines::blockPos);
            if (stopped(source)) discoveredHint.ifPresent(hint -> setTargetHint(source, hint));
            else setTargetHint(source, discoveredHint.orElse(null));
            if (route.isEmpty()) return missing;
            BlockPos target = blockPos(route.get().target());
            BlockPos output = blockPos(route.get().outputPosition());
            if (!isLoaded(level, loaded, target) || !isLoaded(level, loaded, output)
                || !isEndpoint(level.getBlockEntity(target), loaded.medium)) return missing;
            // Deliberately bypass the receiver's stop and cover gates: its BACK inventory is the target.
            return operation.apply(new Destination(level, output, Direction.valueOf(route.get().outputSide().name())));
        } finally {
            loaded.active.remove(source.getBlockPos());
        }
    }

    static void changed(Level world, BlockPos pos) {
        if (!(world instanceof ServerLevel level)) return;
        var networks = NETWORKS.get(level);
        if (networks == null) return;
        for (LoadedNetwork loaded : networks.values()) {
            invalidateDiscovery(loaded, pos);
            if (!isLoaded(level, loaded, pos)) {
                remove(loaded, pos);
                continue;
            }
            Segment segment = segment(level.getBlockState(pos).getBlock(), loaded.medium);
            if (segment != null) {
                loaded.network.putSegment(position(pos), segment);
                loaded.nodes.add(pos.immutable());
            } else if (isEndpoint(level.getBlockEntity(pos), loaded.medium)) {
                addEndpoint(loaded, level.getBlockEntity(pos));
            } else {
                remove(loaded, pos);
            }
        }
    }

    static void endpointChanged(BlockEntity endpoint) {
        if (!(endpoint.getLevel() instanceof ServerLevel level)) return;
        var networks = NETWORKS.get(level);
        if (networks == null) return;
        LoadedNetwork loaded = networks.get(medium(endpoint));
        if (loaded == null || !isLoaded(level, loaded, endpoint.getBlockPos())) return;
        addEndpoint(loaded, endpoint);
        invalidateDiscovery(loaded, endpoint.getBlockPos());
    }

    static void removed(Level world, BlockPos pos) {
        if (!(world instanceof ServerLevel level)) return;
        var networks = NETWORKS.get(level);
        if (networks != null) networks.values().forEach(loaded -> remove(loaded, pos));
    }

    private static void remove(LoadedNetwork loaded, BlockPos pos) {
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
        var networks = NETWORKS.get(level);
        if (networks == null) return;
        long chunk = event.getChunk().getPos().toLong();
        for (LoadedNetwork loaded : networks.values()) {
            // Notification can precede physical eviction: never rediscover still-visible unloaded blocks.
            loaded.unloadedChunks.add(chunk);
            loaded.nodes.removeIf(pos -> {
                if (chunkKey(pos) != chunk) return false;
                loaded.network.remove(position(pos));
                return true;
            });
            invalidateChunkDiscovery(loaded, chunk);
        }
    }

    @SubscribeEvent
    public static void chunkLoaded(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var networks = NETWORKS.get(level);
        if (networks == null) return;
        long chunk = event.getChunk().getPos().toLong();
        for (LoadedNetwork loaded : networks.values()) {
            loaded.unloadedChunks.remove(chunk);
            invalidateChunkDiscovery(loaded, chunk);
        }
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

    private static void refreshDiscovery(ServerLevel level, BlockEntity source, LoadedNetwork loaded) {
        // Ticket accessibility can recover without a physical ChunkEvent.Load.
        // Recheck only the unavailable frontier of this source's previous discovery.
        var frontier = loaded.unavailable.get(source.getBlockPos());
        if (frontier != null && frontier.stream().anyMatch(pos -> isLoaded(level, loaded, pos))) {
            loaded.scanned.remove(source.getBlockPos());
        }
        if (!loaded.scanned.containsKey(source.getBlockPos())) discover(level, source, loaded);
    }

    private static void discover(ServerLevel level, BlockEntity source, LoadedNetwork loaded) {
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
        Block material = level.getBlockState(start).getBlock();
        Segment description = segment(material, loaded.medium);
        if (description == null) {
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
                loaded.network.putSegment(position(pos), description);
                loaded.nodes.add(pos.immutable());
                for (Direction side : Direction.values()) pending.addLast(pos.relative(side));
            } else if (isEndpoint(level.getBlockEntity(pos), loaded.medium)) {
                addEndpoint(loaded, level.getBlockEntity(pos));
            }
        }
    }

    private static Segment segment(Block block, Medium medium) {
        if (medium == Medium.ITEM && block instanceof LongDistanceItemPipelineSegmentBlock) return ITEM_SEGMENT;
        if (medium == Medium.FLUID && block instanceof LongDistanceFluidPipelineSegmentBlock segment) {
            return new Segment(Medium.FLUID, segment.materialKey(), segment.maximumTemperatureK());
        }
        return null;
    }

    private static boolean isEndpoint(BlockEntity endpoint, Medium medium) {
        return endpoint != null && !endpoint.isRemoved() && (medium == Medium.ITEM
            ? endpoint instanceof LongDistanceItemPipelineBlockEntity
            : endpoint instanceof LongDistanceFluidPipelineBlockEntity);
    }

    private static Medium medium(BlockEntity endpoint) {
        if (endpoint instanceof LongDistanceItemPipelineBlockEntity) return Medium.ITEM;
        if (endpoint instanceof LongDistanceFluidPipelineBlockEntity) return Medium.FLUID;
        throw new IllegalArgumentException("Not a long-distance pipeline endpoint");
    }

    private static boolean stopped(BlockEntity endpoint) {
        if (endpoint instanceof LongDistanceItemPipelineBlockEntity item) return item.stopped();
        return ((LongDistanceFluidPipelineBlockEntity) endpoint).stopped();
    }

    private static Optional<BlockPos> targetHint(BlockEntity endpoint) {
        if (endpoint instanceof LongDistanceItemPipelineBlockEntity item) return item.targetHint();
        return ((LongDistanceFluidPipelineBlockEntity) endpoint).targetHint();
    }

    private static void setTargetHint(BlockEntity endpoint, BlockPos hint) {
        if (endpoint instanceof LongDistanceItemPipelineBlockEntity item) item.setTargetHint(hint);
        else ((LongDistanceFluidPipelineBlockEntity) endpoint).setTargetHint(hint);
    }

    private static void addEndpoint(LoadedNetwork loaded, BlockEntity endpoint) {
        loaded.nodes.add(endpoint.getBlockPos().immutable());
        loaded.network.putEndpoint(position(endpoint.getBlockPos()), loaded.medium,
            LongDistancePipelineNetwork.Direction.valueOf(endpoint.getBlockState()
                .getValue(BlockStateProperties.FACING).name()), stopped(endpoint));
    }

    private static LoadedNetwork network(ServerLevel level, Medium medium) {
        return NETWORKS.computeIfAbsent(level, ignored -> new EnumMap<>(Medium.class))
            .computeIfAbsent(medium, LoadedNetwork::new);
    }

    private static LongDistancePipelineNetwork.Position position(BlockPos pos) {
        return new LongDistancePipelineNetwork.Position(pos.getX(), pos.getY(), pos.getZ());
    }

    private static BlockPos blockPos(LongDistancePipelineNetwork.Position pos) {
        return new BlockPos(pos.x(), pos.y(), pos.z());
    }

    private static final class LoadedNetwork {
        private final Medium medium;
        private final LongDistancePipelineNetwork network = new LongDistancePipelineNetwork();
        private final Map<BlockPos, Set<BlockPos>> scanned = new HashMap<>();
        private final Map<BlockPos, Set<BlockPos>> unavailable = new HashMap<>();
        private final Set<BlockPos> nodes = new HashSet<>();
        private final Set<BlockPos> active = new HashSet<>();
        private final Set<Long> unloadedChunks = new HashSet<>();
        private LoadedNetwork(Medium medium) { this.medium = medium; }
    }
}
