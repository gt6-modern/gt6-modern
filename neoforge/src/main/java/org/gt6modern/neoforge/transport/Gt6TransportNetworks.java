// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Bridges NeoForge server lifecycle events into per-dimension transport graphs. */
public final class Gt6TransportNetworks {
    private static final Map<ServerLevel, LevelState> LEVELS = new ConcurrentHashMap<>();

    private Gt6TransportNetworks() {
    }

    public static void bootstrap() {
        NeoForge.EVENT_BUS.addListener(Gt6TransportNetworks::onBlockPlaced);
        NeoForge.EVENT_BUS.addListener(Gt6TransportNetworks::onBlockBroken);
        NeoForge.EVENT_BUS.addListener(Gt6TransportNetworks::onNeighborNotify);
        NeoForge.EVENT_BUS.addListener(Gt6TransportNetworks::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(Gt6TransportNetworks::onChunkUnload);
        NeoForge.EVENT_BUS.addListener(Gt6TransportNetworks::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Gt6TransportNetworks::onLevelUnload);
    }

    private static void onBlockPlaced(BlockEvent.EntityPlaceEvent event) {
        if (!event.isCanceled() && event.getLevel() instanceof ServerLevel level) {
            queueNeighborhoodRefresh(level, event.getPos());
        }
    }

    private static void onBlockBroken(BlockEvent.BreakEvent event) {
        if (!event.isCanceled() && event.getLevel() instanceof ServerLevel level) {
            LevelState state = LEVELS.get(level);
            if (state != null && state.network != null) {
                state.network.remove(event.getPos());
            }
        }
    }

    private static void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (!event.isCanceled() && event.getLevel() instanceof ServerLevel level) {
            queueNeighborhoodRefresh(level, event.getPos());
        }
    }

    private static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level
            && event.getChunk() instanceof LevelChunk chunk) {
            state(level).pendingChunkLoads.put(chunk.getPos().toLong(), chunk);
        }
    }

    private static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LevelState state = LEVELS.get(level);
            if (state == null) {
                return;
            }
            long chunkKey = event.getChunk().getPos().toLong();
            state.pendingChunkLoads.remove(chunkKey);
            if (state.network != null) {
                state.network.chunkUnloaded(event.getChunk().getPos());
            }
        }
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        LevelState state = LEVELS.get(level);
        if (state == null
            || (state.pendingChunkLoads.isEmpty() && state.pendingRefreshes.isEmpty())) {
            return;
        }

        // Flush neighborhood refreshes queued by block events during this tick. Positions
        // queued by both EntityPlaceEvent and NeighborNotifyEvent in the same tick are
        // refreshed once; the refresh always observes the current world state, so merging
        // the duplicates preserves the semantics of both event paths.
        if (!state.pendingRefreshes.isEmpty()) {
            List<Long> refreshPositions = new ArrayList<>(state.pendingRefreshes);
            state.pendingRefreshes.clear();
            refreshPositions.sort(Long::compare);
            for (Long position : refreshPositions) {
                refreshNeighborhoodFromWorld(level, BlockPos.of(position));
            }
        }

        if (state.pendingChunkLoads.isEmpty()) {
            return;
        }
        List<LevelChunk> chunks = new ArrayList<>(state.pendingChunkLoads.values());
        state.pendingChunkLoads.clear();
        chunks.sort(Comparator.comparingLong(chunk -> chunk.getPos().toLong()));
        for (LevelChunk chunk : chunks) {
            Map<BlockPos, TransportNodeHost> hosts = transportHosts(chunk);
            if (!hosts.isEmpty() || state.network != null) {
                state.network(level).chunkLoaded(chunk.getPos(), hosts);
            }
        }
    }

    private static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LEVELS.remove(level);
        }
    }

    /** Queues one per-tick neighborhood refresh; duplicates within the tick collapse into one. */
    private static void queueNeighborhoodRefresh(ServerLevel level, BlockPos position) {
        state(level).pendingRefreshes.add(position.asLong());
    }

    private static void refreshNeighborhoodFromWorld(ServerLevel level, BlockPos center) {
        Map<BlockPos, TransportNodeHost> observed = new HashMap<>();
        observe(level, center, observed);
        for (Direction direction : Direction.values()) {
            observe(level, center.relative(direction), observed);
        }

        LevelState state = LEVELS.get(level);
        if (state == null && observed.isEmpty()) {
            return;
        }
        if (state == null) {
            state = state(level);
        }
        TransportLevelGraph network = state.network(level);
        List<BlockPos> positions = new ArrayList<>();
        positions.add(center.immutable());
        for (Direction direction : Direction.values()) {
            positions.add(center.relative(direction).immutable());
        }
        for (BlockPos position : positions) {
            TransportNodeHost host = observed.get(position);
            if (host == null) {
                network.remove(position);
            } else {
                network.place(position, host);
            }
        }
        network.neighborChanged(center);
    }

    private static void observe(
        ServerLevel level,
        BlockPos position,
        Map<BlockPos, TransportNodeHost> observed
    ) {
        if (!level.hasChunk(position.getX() >> 4, position.getZ() >> 4)) {
            return;
        }
        BlockEntity blockEntity = level.getBlockEntity(position);
        if (blockEntity instanceof TransportNodeHost host && !blockEntity.isRemoved()) {
            observed.put(position.immutable(), host);
        }
    }

    private static Map<BlockPos, TransportNodeHost> transportHosts(LevelChunk chunk) {
        Map<BlockPos, TransportNodeHost> hosts = new HashMap<>();
        for (Map.Entry<BlockPos, BlockEntity> entry : chunk.getBlockEntities().entrySet()) {
            if (entry.getValue() instanceof TransportNodeHost host
                && !entry.getValue().isRemoved()) {
                hosts.put(entry.getKey().immutable(), host);
            }
        }
        return hosts;
    }

    private static LevelState state(ServerLevel level) {
        return LEVELS.computeIfAbsent(level, ignored -> new LevelState());
    }

    static int loadedLevelCount() {
        return LEVELS.size();
    }

    static Optional<TransportLevelGraph> networkIfPresent(ServerLevel level) {
        LevelState state = LEVELS.get(level);
        return state == null ? Optional.empty() : Optional.ofNullable(state.network);
    }

    private static final class LevelState {
        private final Map<Long, LevelChunk> pendingChunkLoads = new ConcurrentHashMap<>();
        private final Set<Long> pendingRefreshes = ConcurrentHashMap.newKeySet();
        private TransportLevelGraph network;

        private TransportLevelGraph network(ServerLevel level) {
            if (network == null) {
                network = new TransportLevelGraph(level.dimension().location().toString());
            }
            return network;
        }
    }
}
