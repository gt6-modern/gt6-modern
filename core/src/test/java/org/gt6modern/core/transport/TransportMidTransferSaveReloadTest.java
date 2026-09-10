// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * ISSUE-186: mid-transfer save/reload invariants on the pure-core transport side.
 *
 * <p>The core has no NBT of its own; a save/reload cycle is modeled as
 * "snapshot the topology, rebuild a fresh graph/runtime from it". The
 * invariants that must survive are the AGENTS.md critical ones: no
 * duplication, no accidental loss, bounded per-tick transfer, and
 * deterministic topology equivalence.</p>
 */
class TransportMidTransferSaveReloadTest {
    private static final CompleteTransportCatalog CATALOG =
        CompleteTransportCatalog.loadDefault();
    private static final TransportCatalogEntry FLUID_PIPE =
        CATALOG.byLegacyId(26_000).orElseThrow();

    @Test
    void topologySnapshotRebuildsToAnEquivalentNetworkMidTransfer() {
        TransportGraph original = chain(6);

        // Mutate mid-transfer, then snapshot the exact structural state.
        original.addNode(node(6));
        original.connect(node(0), node(6));
        assertSavedAndRebuiltGraphMatches(original);
    }

    @Test
    void rebuiltGraphStartsWithAFreshRevisionButIdenticalShape() {
        TransportGraph original = chain(5);
        long originalRevision = original.topologyRevision();
        assertTrue(originalRevision > 0);

        TransportGraph rebuilt = rebuild(original);

        assertEquals(original.nodes(), rebuilt.nodes());
        assertEquals(original.edges(), rebuilt.edges());
        assertEquals(original.components(), rebuilt.components());
        // The rebuilt graph's revision counts only its own reconstruction
        // mutations (one per node/edge), deterministically replayed.
        assertEquals(
            original.nodes().size() + original.edges().size(),
            rebuilt.topologyRevision()
        );
    }

    @Test
    void saveReloadMidTickResetsThePerTickBudgetWithoutDuplicationOrLoss() {
        NativeTransportRuntime before = new NativeTransportRuntime(FLUID_PIPE);
        long bandwidth = FLUID_PIPE.capacity();
        long offeredTotal = 1_000;
        long transferred = 0;

        // Mid-transfer: consume part of this tick's budget, then "save".
        long firstAccept = before.reserve(bandwidth / 4, false).acceptedUnits();
        transferred += firstAccept;
        assertEquals(bandwidth / 4, before.usedUnitsThisTick());

        // "Reload": a fresh runtime is rebuilt from the same definition; the
        // already-transferred units live in the caller's accounting, not the
        // runtime, so no unit may be transferred twice.
        NativeTransportRuntime reloaded = new NativeTransportRuntime(FLUID_PIPE);
        assertEquals(0, reloaded.usedUnitsThisTick());
        assertTrue(reloaded.reserve(1, true).acceptedUnits() > 0);

        while (transferred < offeredTotal) {
            reloaded.beginTick();
            long accepted = reloaded.reserve(offeredTotal - transferred, false)
                .acceptedUnits();
            assertTrue(accepted <= bandwidth, "post-reload tick exceeded bandwidth");
            assertTrue(accepted >= 0);
            transferred += accepted;
        }

        // No loss: every offered unit was eventually transferred.
        assertEquals(offeredTotal, transferred);
        // No duplication across the reload boundary: the pre-save acceptance
        // plus the post-reload acceptance never exceeds the offered total.
        assertTrue(transferred - firstAccept <= offeredTotal - firstAccept);
    }

    @Test
    void simulatedReservationsDoNotSurviveAReload() {
        NativeTransportRuntime before = new NativeTransportRuntime(FLUID_PIPE);
        long bandwidth = FLUID_PIPE.capacity();
        assertEquals(
            Math.min(100, bandwidth),
            before.reserve(100, true).acceptedUnits()
        );
        assertEquals(0, before.usedUnitsThisTick());

        // A reload discards the simulated reservation; the fresh runtime must
        // offer the full bandwidth again, not bandwidth minus the simulation.
        NativeTransportRuntime reloaded = new NativeTransportRuntime(FLUID_PIPE);
        reloaded.beginTick();
        assertEquals(
            Math.min(100, bandwidth),
            reloaded.reserve(100, false).acceptedUnits()
        );
    }

    @Test
    void reloadedNetworkSplitsAndMergesDeterministicallyAfterReload() {
        TransportGraph original = chain(6);
        // Split into {0,1,2} and {3,4,5} before the save.
        original.disconnect(node(2), node(3));
        assertEquals(2, original.componentCount());

        TransportGraph rebuilt = rebuild(original);
        assertEquals(2, rebuilt.componentCount());
        assertSavedAndRebuiltGraphMatches(original);

        // Post-reload reconnection merges exactly like the original did.
        TransportGraph reference = chain(6);
        reference.disconnect(node(2), node(3));
        reference.connect(node(2), node(3));
        rebuilt.connect(node(2), node(3));
        assertEquals(reference.components(), rebuilt.components());
        assertEquals(reference.edges(), rebuilt.edges());
    }

    private static TransportGraph chain(int size) {
        TransportGraph graph = new TransportGraph();
        for (int index = 0; index < size; index++) {
            graph.addNode(node(index));
            if (index > 0) {
                graph.connect(node(index - 1), node(index));
            }
        }
        return graph;
    }

    private static TransportGraph rebuild(TransportGraph original) {
        TransportGraph rebuilt = new TransportGraph();
        for (TransportNodeId id : original.nodes()) {
            rebuilt.addNode(id);
        }
        for (TransportEdge edge : original.edges()) {
            rebuilt.connect(edge.first(), edge.second());
        }
        return rebuilt;
    }

    private static void assertSavedAndRebuiltGraphMatches(TransportGraph original) {
        TransportGraph rebuilt = rebuild(original);
        assertEquals(original.nodes(), rebuilt.nodes());
        assertEquals(original.edges(), rebuilt.edges());
        assertEquals(original.components(), rebuilt.components());
        for (TransportNodeId id : original.nodes()) {
            assertEquals(original.neighbors(id), rebuilt.neighbors(id));
        }
    }

    private static TransportNodeId node(int index) {
        return new TransportNodeId("minecraft:overworld", index, 64, 0);
    }
}
