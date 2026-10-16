// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.attachment.ConveyorCoverHosts;

/** Loaded, capacity-eligible inbound scan used only by Item Retriever 1031. */
public final class RetrieverPipeNetwork {
    private RetrieverPipeNetwork() { }

    // The source sorts costs from a HashMap, leaving equal-cost order unspecified.
    // Coordinate order makes that tie deterministic without changing route costs.
    private static final Comparator<Pipe> ORDER = Comparator.comparingLong(Pipe::cost)
        .thenComparingInt(pipe -> pipe.owner().getBlockPos().getX())
        .thenComparingInt(pipe -> pipe.owner().getBlockPos().getY())
        .thenComparingInt(pipe -> pipe.owner().getBlockPos().getZ());

    public static boolean capacityAvailable(ServerLevel level, BlockEntity owner) {
        if (!ConveyorCoverHosts.current(level, owner)) return false;
        long time = level.getGameTime();
        if (owner instanceof BrassItemPipeBlockEntity pipe) {
            return !pipe.hasUnreadableRetrieverSnapshot() && pipe.capacityAvailable(time);
        }
        if (owner instanceof CatalogTransportBlockEntity pipe
                && pipe.definition().kind() == TransportKind.ITEM_PIPE) {
            return !pipe.hasUnreadableRetrieverSnapshot()
                && pipe.itemPipeRuntime().state().capacityAvailable(time);
        }
        return false;
    }

    /**
     * Equivalent to scanPipes(suckItems=true, ignoreCapacity=false): each visited
     * pipe contributes its own step cost, including the Retriever's owning pipe.
     * Starter Brass and catalog pipes retain their separate connection families.
     * No inventory direction masks, received-from state or settling rules apply.
     */
    public static List<Pipe> scan(ServerLevel level, BlockEntity owner) {
        if (!capacityAvailable(level, owner)) return List.of();
        Map<BlockEntity, Long> costs = new IdentityHashMap<>();
        PriorityQueue<Pipe> pending = new PriorityQueue<>(ORDER);
        Pipe first = new Pipe(owner, stepCost(owner));
        costs.put(owner, first.cost());
        pending.add(first);
        List<Pipe> result = new ArrayList<>();
        while (!pending.isEmpty()) {
            Pipe pipe = pending.remove();
            if (costs.get(pipe.owner()) != pipe.cost() || !pipe.capacityAvailable(level)) continue;
            result.add(pipe);
            for (Direction side : Direction.values()) {
                if (!pipe.canAcceptExternal(side)) continue;
                var position = pipe.owner().getBlockPos().relative(side);
                var chunk = ConveyorCoverHosts.loadedChunk(level, position);
                if (chunk == null) continue;
                BlockEntity neighbor = chunk.getBlockEntities().get(position);
                if (!capacityAvailable(level, neighbor)) continue;
                Pipe next = new Pipe(neighbor, 0);
                // Inbound traversal: this pipe accepts; the upstream pipe emits
                // toward it. Legacy's null sender means emit has no origin gate.
                if (!next.canAcceptExternal(side.getOpposite())
                        || !((TransportNodeHost) pipe.owner()).canConnectTransport(side, (TransportNodeHost) neighbor)
                        || !((TransportNodeHost) neighbor).canConnectTransport(side.getOpposite(), (TransportNodeHost) pipe.owner())) continue;
                long cost = Math.addExact(pipe.cost(), stepCost(neighbor));
                Long previous = costs.get(neighbor);
                if (previous == null || cost < previous) {
                    costs.put(neighbor, cost);
                    pending.add(new Pipe(neighbor, cost));
                }
            }
        }
        result.sort(ORDER);
        return List.copyOf(result);
    }

    /** Recheck the entire visited prefix immediately before each transfer attempt. */
    public static boolean ready(ServerLevel level, List<Pipe> visited) {
        for (Pipe pipe : visited) {
            if (!pipe.capacityAvailable(level)) return false;
        }
        return true;
    }

    private static long stepCost(BlockEntity owner) {
        return owner instanceof BrassItemPipeBlockEntity ? BrassItemPipeBlockEntity.STEP_SIZE
            : ((CatalogTransportBlockEntity) owner).definition().routingCost();
    }

    /** A visited pipe, not a path: a successful move charges every visited prefix member. */
    public record Pipe(BlockEntity owner, long cost) {
        public boolean capacityAvailable(ServerLevel level) {
            return RetrieverPipeNetwork.capacityAvailable(level, owner);
        }

        public boolean canAcceptExternal(Direction side) {
            if (side == null || !(owner.getLevel() instanceof ServerLevel level)
                    || !ConveyorCoverHosts.current(level, owner)) return false;
            var property = TransportConnectionGeometry.property(side);
            // External endpoints use connected(side), not pipe-to-pipe attachment policy.
            // In particular ItemFilter1023 can keep an inventory arm while forbidding pipe links.
            var chunk = ConveyorCoverHosts.loadedChunk(level, owner.getBlockPos());
            if (chunk == null) return false;
            // onPlace may refresh arms reentrantly before LevelChunk installs the
            // original state into the BE cache; the loaded world state is authoritative.
            var state = chunk.getBlockState(owner.getBlockPos());
            return state.hasProperty(property) && state.getValue(property);
        }

        /** Call only after a successful move, once for each pipe in the visited prefix. */
        public void charge(long gameTime) {
            if (!(owner.getLevel() instanceof ServerLevel level) || !capacityAvailable(level)) {
                throw new IllegalStateException("Retriever prefix changed during transfer");
            }
            if (owner instanceof BrassItemPipeBlockEntity pipe) {
                pipe.incrementTransferCounter(gameTime);
            } else if (!((CatalogTransportBlockEntity) owner).itemPipeRuntime().recordTransfer(gameTime)) {
                throw new IllegalStateException("Retriever prefix capacity changed during transfer");
            }
        }
    }
}
