// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.transport.TransportComponent;
import org.gt6modern.core.transport.TransportEdge;
import org.gt6modern.core.transport.TransportGraph;
import org.gt6modern.core.transport.TransportNodeId;

/**
 * Maps the currently loaded transport BlockEntities in one dimension to the
 * pure core graph.
 *
 * <p>All mutation methods are expected on the owning server level thread.
 * Chunk operations use an explicit per-chunk index and never scan a level.</p>
 */
public final class TransportLevelGraph {
    private static final Comparator<BlockPos> POSITION_ORDER = Comparator
        .comparingInt((BlockPos position) -> position.getX())
        .thenComparingInt(BlockPos::getY)
        .thenComparingInt(BlockPos::getZ);

    private final NamespacedId dimensionId;
    private final TransportGraph topology = new TransportGraph();
    private final Map<BlockPos, TransportNodeHost> hostsByPosition = new HashMap<>();
    private final Map<Long, Set<BlockPos>> positionsByChunk = new HashMap<>();
    private int lastLifecycleNodeVisits;

    public TransportLevelGraph(String dimensionId) {
        this(NamespacedId.parse(dimensionId));
    }

    public TransportLevelGraph(NamespacedId dimensionId) {
        this.dimensionId = Objects.requireNonNull(dimensionId, "dimensionId");
    }

    public void place(BlockPos position, TransportNodeHost host) {
        BlockPos immutablePosition = immutable(position);
        Objects.requireNonNull(host, "host");
        lastLifecycleNodeVisits = 1;
        hostsByPosition.put(immutablePosition, host);
        positionsByChunk.computeIfAbsent(chunkKey(immutablePosition), ignored -> new TreeSet<>(
            POSITION_ORDER
        )).add(immutablePosition);
        topology.addNode(nodeId(immutablePosition));
        refreshNeighborhood(immutablePosition);
    }

    public boolean remove(BlockPos position) {
        BlockPos immutablePosition = immutable(position);
        lastLifecycleNodeVisits = hostsByPosition.containsKey(immutablePosition) ? 1 : 0;
        if (hostsByPosition.remove(immutablePosition) == null) {
            return false;
        }
        long chunkKey = chunkKey(immutablePosition);
        Set<BlockPos> chunkPositions = positionsByChunk.get(chunkKey);
        if (chunkPositions != null) {
            chunkPositions.remove(immutablePosition);
            if (chunkPositions.isEmpty()) {
                positionsByChunk.remove(chunkKey);
            }
        }
        return topology.removeNode(nodeId(immutablePosition));
    }

    public void neighborChanged(BlockPos position) {
        lastLifecycleNodeVisits = 0;
        refreshNeighborhood(immutable(position));
    }

    public void chunkLoaded(
        ChunkPos chunkPosition,
        Map<BlockPos, ? extends TransportNodeHost> loadedHosts
    ) {
        Objects.requireNonNull(chunkPosition, "chunkPosition");
        Objects.requireNonNull(loadedHosts, "loadedHosts");
        lastLifecycleNodeVisits = 0;

        Set<BlockPos> snapshotPositions = new TreeSet<>(POSITION_ORDER);
        for (BlockPos position : loadedHosts.keySet()) {
            BlockPos immutablePosition = immutable(position);
            if (chunkKey(immutablePosition) != chunkPosition.toLong()) {
                throw new IllegalArgumentException(
                    "Transport host is outside loaded chunk: " + immutablePosition
                );
            }
            snapshotPositions.add(immutablePosition);
        }

        Set<BlockPos> tracked = positionsByChunk.get(chunkPosition.toLong());
        if (tracked != null) {
            for (BlockPos stale : List.copyOf(tracked)) {
                if (!snapshotPositions.contains(stale)) {
                    remove(stale);
                }
            }
        }

        List<BlockPos> ordered = new ArrayList<>(snapshotPositions);
        ordered.sort(POSITION_ORDER);
        for (BlockPos position : ordered) {
            place(position, Objects.requireNonNull(loadedHosts.get(position), "loaded host"));
        }
        lastLifecycleNodeVisits = ordered.size();
    }

    public void chunkUnloaded(ChunkPos chunkPosition) {
        Objects.requireNonNull(chunkPosition, "chunkPosition");
        Set<BlockPos> tracked = positionsByChunk.get(chunkPosition.toLong());
        if (tracked == null) {
            lastLifecycleNodeVisits = 0;
            return;
        }
        List<BlockPos> positions = new ArrayList<>(tracked);
        positions.sort(POSITION_ORDER);
        for (BlockPos position : positions) {
            remove(position);
        }
        lastLifecycleNodeVisits = positions.size();
    }

    public NamespacedId dimensionId() {
        return dimensionId;
    }

    public int nodeCount() {
        return topology.nodeCount();
    }

    public int edgeCount() {
        return topology.edgeCount();
    }

    public int componentCount() {
        return topology.componentCount();
    }

    public long topologyRevision() {
        return topology.topologyRevision();
    }

    public NavigableSet<TransportNodeId> nodes() {
        return topology.nodes();
    }

    public NavigableSet<TransportEdge> edges() {
        return topology.edges();
    }

    public Optional<TransportComponent> componentAt(BlockPos position) {
        return topology.componentOf(nodeId(immutable(position)));
    }

    public TransportNodeId nodeIdAt(BlockPos position) {
        return nodeId(immutable(position));
    }

    public boolean contains(BlockPos position) {
        return hostsByPosition.containsKey(immutable(position));
    }

    public int lastLifecycleNodeVisits() {
        return lastLifecycleNodeVisits;
    }

    private void refreshNeighborhood(BlockPos center) {
        refreshNode(center);
        for (Direction direction : Direction.values()) {
            refreshNode(center.relative(direction));
        }
    }

    private void refreshNode(BlockPos position) {
        TransportNodeHost host = hostsByPosition.get(position);
        if (host == null) {
            return;
        }
        lastLifecycleNodeVisits++;
        TransportNodeId node = nodeId(position);
        for (Direction direction : Direction.values()) {
            BlockPos neighborPosition = position.relative(direction);
            TransportNodeHost neighbor = hostsByPosition.get(neighborPosition);
            if (neighbor == null) {
                continue;
            }
            TransportNodeId neighborNode = nodeId(neighborPosition);
            boolean connected = host.canConnectTransport(direction, neighbor)
                && neighbor.canConnectTransport(direction.getOpposite(), host);
            if (connected) {
                topology.connect(node, neighborNode);
            } else {
                topology.disconnect(node, neighborNode);
            }
        }
    }

    private TransportNodeId nodeId(BlockPos position) {
        return new TransportNodeId(
            dimensionId,
            position.getX(),
            position.getY(),
            position.getZ()
        );
    }

    private static BlockPos immutable(BlockPos position) {
        return Objects.requireNonNull(position, "position").immutable();
    }

    private static long chunkKey(BlockPos position) {
        return ChunkPos.asLong(position.getX() >> 4, position.getZ() >> 4);
    }
}
