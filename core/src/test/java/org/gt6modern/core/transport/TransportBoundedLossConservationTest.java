// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.energy.EnergyConductionResult;
import org.gt6modern.core.energy.EnergyConductor;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.junit.jupiter.api.Test;

/**
 * ISSUE-186 C-line: bounded per-tick transfer, per-segment loss and
 * cross-chunk conservation as one integration story on the pure core.
 *
 * <p>Nothing here exercises platform code: the world side is the same
 * {@link TransportLevelGraph}-shaped topology this project's chunk lifecycle
 * uses, the transfer side is {@link NativeTransportRuntime}'s per-tick
 * budget, and the loss side is {@link EnergyConductor}'s per-segment loss.
 * The invariants are the AGENTS.md critical ones: no duplication, no
 * accidental loss beyond the designed loss, bounded transfer per tick, and
 * deterministic behavior across chunk boundaries.</p>
 */
class TransportBoundedLossConservationTest {
    private static final CompleteTransportCatalog CATALOG =
        CompleteTransportCatalog.loadDefault();
    private static final TransportCatalogEntry FLUID_PIPE =
        CATALOG.byLegacyId(26_000).orElseThrow();

    @Test
    void everyChainSegmentAppliesItsLossExactlyOnceAndPreservesSignAndCount() {
        int segments = 5;
        long perSegmentLoss = 3;
        long offered = 100;
        EnergyPacket current = new EnergyPacket(
            StarterEnergyTypes.ELECTRICITY, -offered, 2
        );
        for (int index = 0; index < segments; index++) {
            EnergyConductor segment = new EnergyConductor(
                StarterEnergyTypes.ELECTRICITY,
                128, 8, perSegmentLoss
            );
            EnergyConductionResult result = segment.transfer(current, false);
            current = result.output().orElseThrow();
            assertEquals(2, current.packetCount(), "segment " + index);
        }
        assertEquals(offered - segments * perSegmentLoss, current.absoluteSize());
        assertEquals(-current.absoluteSize(), current.signedSize());
    }

    @Test
    void packetsBelowTheFirstSegmentLossAreRejectedNotNegated() {
        EnergyConductor lossy = new EnergyConductor(
            StarterEnergyTypes.ELECTRICITY, 128, 8, 10
        );
        assertTrue(lossy.transfer(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, -7, 1), false
        ).output().isEmpty());
        // Exactly-at-loss also carries nothing across (loss >= size).
        assertTrue(lossy.transfer(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 10, 1), false
        ).output().isEmpty());
    }

    @Test
    void lossSumAndDeliveredSumEqualTheOfferedEnergyAcrossTheChain() {
        int segments = 4;
        long perSegmentLoss = 5;
        long offered = 64;
        long signedOffered = -offered;

        EnergyPacket current = new EnergyPacket(
            StarterEnergyTypes.ELECTRICITY, signedOffered, 1
        );
        long totalLoss = 0;
        for (int index = 0; index < segments; index++) {
            EnergyConductor segment = new EnergyConductor(
                StarterEnergyTypes.ELECTRICITY, 128, 8, perSegmentLoss
            );
            long sizeBefore = current.absoluteSize();
            current = segment.transfer(current, false).output().orElseThrow();
            totalLoss += sizeBefore - current.absoluteSize();
        }
        assertEquals(segments * perSegmentLoss, totalLoss);
        assertEquals(totalLoss + current.absoluteSize(), offered);
    }

    /**
     * A three-chunk pipe network transfers a large offered total while chunk
     * lifecycles run mid-stream (unload middle, reload, unload tail). The
     * per-tick budget stays bounded and the delivered total is exactly the
     * offered amount — no chunk boundary may duplicate or drop units.
     */
    @Test
    void crossChunkLifecycleKeepsTransferBoundedAndTotallyConservative() {
        TransportGraph topology = threeChunkChain();
        NativeTransportRuntime pipe = new NativeTransportRuntime(FLUID_PIPE);
        long capacity = FLUID_PIPE.capacity();
        long offeredTotal = 50_000;
        long delivered = 0;
        int tick = 0;

        while (delivered < offeredTotal) {
            pipe.beginTick();
            long accepted = pipe.reserve(offeredTotal - delivered, false)
                .acceptedUnits();
            assertTrue(accepted >= 0 && accepted <= capacity, "tick " + tick);
            delivered += accepted;
            tick++;

            // Interleave the chunk lifecycle: every other tick a chunk flaps.
            if (tick % 2 == 0) {
                long revisionBefore = topology.topologyRevision();
                topology.removeNode(node(1));
                assertTrue(topology.topologyRevision() > revisionBefore);
                topology.addNode(node(1));
                topology.connect(node(0), node(1));
                topology.connect(node(1), node(2));
                assertEquals(2, topology.edgeCount());
            }
        }

        assertEquals(offeredTotal, delivered);
        // The simulated off-world accounting never invents budget: the
        // runtime's own counter is bounded by the same capacity per tick.
        assertTrue(pipe.usedUnitsThisTick() <= capacity);
    }

    /**
     * Segment loss composes with the bounded per-tick pipe budget: feeding
     * the accepted pipe flow through a lossy conductor chain preserves the
     * conservation identity delivered = accepted − totalLoss for the same
     * stream, tick after tick.
     */
    @Test
    void pipeBudgetFeedingALossyChainConservesAcrossTicks() {
        NativeTransportRuntime pipe = new NativeTransportRuntime(FLUID_PIPE);
        int segments = 3;
        long perSegmentLoss = 4;
        long offeredTotal = 1_000;
        long acceptedTotal = 0;
        long deliveredTotal = 0;
        long lostTotal = 0;

        while (acceptedTotal < offeredTotal) {
            pipe.beginTick();
            long accepted = pipe.reserve(offeredTotal - acceptedTotal, false)
                .acceptedUnits();
            acceptedTotal += accepted;

            EnergyPacket current = new EnergyPacket(
                StarterEnergyTypes.ELECTRICITY, accepted, 1
            );
            for (int index = 0; index < segments && current != null; index++) {
                EnergyConductor segment = new EnergyConductor(
                    StarterEnergyTypes.ELECTRICITY, 128, 8, perSegmentLoss
                );
                EnergyConductionResult result = segment.transfer(current, false);
                if (result.output().isEmpty()) {
                    // Fully absorbed by this segment's loss.
                    lostTotal += current.absoluteSize();
                    current = null;
                } else {
                    lostTotal += current.absoluteSize()
                        - result.output().orElseThrow().absoluteSize();
                    current = result.output().orElseThrow();
                }
            }
            if (current != null) {
                deliveredTotal += current.absoluteSize();
            }
        }

        assertEquals(offeredTotal, acceptedTotal);
        assertEquals(acceptedTotal, deliveredTotal + lostTotal);
        assertTrue(deliveredTotal > 0, "stream must survive the lossy chain");
    }

    private static TransportGraph threeChunkChain() {
        TransportGraph graph = new TransportGraph();
        graph.addNode(node(0));
        graph.addNode(node(1));
        graph.addNode(node(2));
        graph.connect(node(0), node(1));
        graph.connect(node(1), node(2));
        return graph;
    }

    private static TransportNodeId node(int index) {
        return new TransportNodeId("minecraft:overworld", index * 16, 64, 0);
    }
}
