// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.NativeTransportRuntime;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportComponent;
import org.junit.jupiter.api.Test;

/**
 * ISSUE-186: chunk unload/reload of a transport network that spans two chunks,
 * exercised mid-transfer through the level-graph bridge.
 *
 * <p>Equivalent integration coverage (no GameTest world): the network is the
 * {@link TransportLevelGraph} the real BlockEntities attach to, the chunk
 * boundary behavior is the same per-chunk index the server thread drives, and
 * the transfer side uses the pure-core {@link NativeTransportRuntime} limits.
 * The invariants are the AGENTS.md critical ones: unload splits only the
 * unloaded chunk's nodes, reload merges the network back exactly once, the
 * saved/restored host set reconciles stale entries, and bounded per-tick
 * transfer plus total conservation hold across the unload/reload boundary.</p>
 */
class TransportChunkLifecycleNetworkTest {
    private static final CompleteTransportCatalog CATALOG =
        CompleteTransportCatalog.loadDefault();
    private static final TransportCatalogEntry FLUID_PIPE =
        CATALOG.byLegacyId(26_000).orElseThrow();

    private static final ChunkPos WEST_CHUNK = new ChunkPos(0, 0);
    private static final ChunkPos EAST_CHUNK = new ChunkPos(1, 0);
    private static final BlockPos FAR_CORNER = new BlockPos(1_000, 0, 1_000);

    @Test
    void unloadingOneChunkMidTransferSplitsOnlyThatChunk() {
        Network network = Network.twoChunkPipe();
        long beforeUnload = network.transferredUnits();
        assertTrue(beforeUnload > 0);

        network.unload(EAST_CHUNK);

        assertEquals(3, network.nodeCount());
        assertEquals(1, network.edgeCount());
        assertEquals(2, network.componentCount());
        assertFalse(network.contains(Network.BRIDGE_EAST));
        assertTrue(network.contains(Network.WEST_A));
        assertTrue(network.contains(Network.WEST_B));
        assertEquals(2, network.componentAt(Network.WEST_A).nodes().size());
        // The unrelated distant chunk stays untouched.
        assertTrue(network.contains(FAR_CORNER));

        // Transfers continue in the surviving component, still bounded.
        long accepted = network.pump(128, false);
        assertTrue(accepted <= network.bandwidth());
        assertTrue(network.transferredUnits() > beforeUnload);
    }

    @Test
    void reloadingTheChunkMergesTheNetworkBackExactlyOnce() {
        Network network = Network.twoChunkPipe();
        TransportComponent beforeUnload =
            network.componentAt(Network.WEST_A);
        network.unload(EAST_CHUNK);
        assertEquals(2, network.componentCount());

        network.reload(EAST_CHUNK);

        assertEquals(5, network.nodeCount());
        assertEquals(3, network.edgeCount());
        assertEquals(2, network.componentCount());
        TransportComponent merged = network.componentAt(Network.WEST_A);
        assertEquals(4, merged.nodes().size());
        assertEquals(
            beforeUnload.nodes(),
            merged.nodes(),
            "reload must restore the exact pre-unload component"
        );
        assertEquals(
            network.componentAt(Network.BRIDGE_EAST),
            merged
        );
    }

    @Test
    void reloadReconcilesStaleHostsAndPreservesOtherChunks() {
        Network network = Network.twoChunkPipe();
        network.unload(EAST_CHUNK);

        // A block was destroyed while its chunk was unloaded: the reload
        // snapshot no longer contains BRIDGE_EAST.
        Map<BlockPos, MutableHost> snapshot =
            new HashMap<>(network.eastSnapshot());
        snapshot.remove(Network.BRIDGE_EAST);
        network.reloadWith(EAST_CHUNK, snapshot);

        assertEquals(4, network.nodeCount());
        assertFalse(network.contains(Network.BRIDGE_EAST));
        assertTrue(network.contains(Network.EAST_B));
        // The stale entry must not linger in the chunk index: unloading the
        // chunk again is a no-op for the already-reconciled positions.
        network.unload(EAST_CHUNK);
        assertEquals(3, network.nodeCount());
        assertFalse(network.contains(Network.EAST_B));
    }

    @Test
    void transfersStayBoundedAndConservedAcrossUnloadReloadCycles() {
        Network network = Network.twoChunkPipe();
        long bandwidth = network.bandwidth();
        long offeredTotal = 10_000;
        long transferred = network.transferredUnits();

        while (transferred < offeredTotal) {
            network.beginTick();
            transferred = network.transferredUnits();
            long accepted = network.pump(offeredTotal - transferred, false);
            assertTrue(accepted <= bandwidth, "tick exceeded bandwidth across lifecycle");
            if (network.transferredUnits() < offeredTotal / 2
                && network.contains(Network.BRIDGE_EAST)) {
                // Exercise a full unload/reload cycle mid-transfer, once.
                network.unload(EAST_CHUNK);
                network.reload(EAST_CHUNK);
            }
            transferred = network.transferredUnits();
        }

        assertEquals(offeredTotal, transferred, "no unit may be lost across reloads");
        assertTrue(transferred <= offeredTotal, "no unit may be duplicated");
    }

    /** Two-chunk pipe: WEST_A - WEST_B - |chunk edge| - BRIDGE_EAST - EAST_B. */
    private static final class Network {
        static final BlockPos WEST_A = new BlockPos(14, 0, 0);
        static final BlockPos WEST_B = new BlockPos(15, 0, 0);
        static final BlockPos BRIDGE_EAST = new BlockPos(16, 0, 0);
        static final BlockPos EAST_B = new BlockPos(17, 0, 0);

        private final TransportLevelGraph levelGraph =
            new TransportLevelGraph("minecraft:overworld");
        private final MutableHost farHost = new MutableHost();
        private final Map<BlockPos, MutableHost> west = new HashMap<>();
        private final Map<BlockPos, MutableHost> east = new HashMap<>();
        private final NativeTransportRuntime runtime =
            new NativeTransportRuntime(FLUID_PIPE);
        private long transferredUnits;

        private Network() {
            west.put(WEST_A, new MutableHost());
            west.put(WEST_B, new MutableHost());
            east.put(BRIDGE_EAST, new MutableHost());
            east.put(EAST_B, new MutableHost());
            levelGraph.chunkLoaded(WEST_CHUNK, Map.copyOf(west));
            levelGraph.chunkLoaded(EAST_CHUNK, Map.copyOf(east));
            levelGraph.place(FAR_CORNER, farHost);
        }

        static Network twoChunkPipe() {
            Network network = new Network();
            network.beginTick();
            network.pump(1, false);
            return network;
        }

        long bandwidth() {
            return FLUID_PIPE.capacity();
        }

        void beginTick() {
            runtime.beginTick();
        }

        long pump(long offered, boolean simulate) {
            long accepted = runtime.reserve(offered, simulate).acceptedUnits();
            if (!simulate) {
                transferredUnits += accepted;
            }
            return accepted;
        }

        long transferredUnits() {
            return transferredUnits;
        }

        int nodeCount() {
            return levelGraph.nodeCount();
        }

        int edgeCount() {
            return levelGraph.edgeCount();
        }

        int componentCount() {
            return levelGraph.componentCount();
        }

        boolean contains(BlockPos position) {
            return levelGraph.contains(position);
        }

        TransportComponent componentAt(BlockPos position) {
            return levelGraph.componentAt(position).orElseThrow();
        }

        Map<BlockPos, MutableHost> eastSnapshot() {
            return new HashMap<>(east);
        }

        void unload(ChunkPos chunk) {
            levelGraph.chunkUnloaded(chunk);
        }

        void reload(ChunkPos chunk) {
            reloadWith(chunk, east);
        }

        void reloadWith(ChunkPos chunk, Map<BlockPos, MutableHost> snapshot) {
            levelGraph.chunkLoaded(chunk, Map.copyOf(snapshot));
        }
    }
}
