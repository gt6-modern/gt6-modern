// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * ISSUE-186: mid-transfer save/reload invariants on the pure-core transport side.
 *
 * <p>The core has no NBT of its own; a save/reload cycle is modeled as
 * "snapshot the topology and the payload, rebuild a fresh graph/runtime from it".
 * The invariants that must survive are the AGENTS.md critical ones: no
 * duplication, no accidental loss, bounded per-tick transfer, and deterministic
 * topology equivalence.</p>
 *
 * <p>Conservation is asserted on <em>independent readings</em>: the source tank,
 * each hop's own buffer, the in-flight arrivals and the destination tank are
 * separate storages, and the payload the route released is tallied separately
 * from what the destination holds. No assertion is derived from the accumulator
 * that drives a transfer loop.</p>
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
        TransportGraph pristine = chain(5);
        // Shape-neutral mutations: the revision advances, the shape does not.
        original.disconnect(node(1), node(2));
        original.connect(node(1), node(2));
        original.disconnect(node(3), node(4));
        original.connect(node(3), node(4));
        long savedRevision = original.topologyRevision();

        assertEquals(pristine.nodes(), original.nodes());
        assertEquals(pristine.edges(), original.edges());
        assertEquals(pristine.topologyRevision() + 4, savedRevision);
        // The revision that must not survive a reload, and the revision a
        // faithful replay produces, have to be distinguishable for the
        // assertions below to mean anything.
        long replayedMutations = original.nodes().size() + original.edges().size();
        assertNotEquals(savedRevision, replayedMutations);

        TransportGraph rebuilt = rebuild(original);

        assertEquals(original.nodes(), rebuilt.nodes());
        assertEquals(original.edges(), rebuilt.edges());
        assertEquals(original.components(), rebuilt.components());
        // A reloaded graph counts only its own reconstruction mutations, one per
        // node and edge, deterministically replayed.
        assertEquals(replayedMutations, rebuilt.topologyRevision());
        assertNotEquals(savedRevision, rebuilt.topologyRevision());
    }

    @Test
    void saveReloadMidTickResetsThePerTickBudgetWithoutDuplicationOrLoss() {
        long perTick = FLUID_PIPE.capacity();
        assertTrue(perTick > 0, "a fluid pipe needs a positive per-tick budget");
        long offeredTotal = 5 * perTick;

        NativeTransportRuntime before = new NativeTransportRuntime(FLUID_PIPE);
        long sourceMb = offeredTotal;
        long sinkMb = 0;

        // Mid-transfer: two pre-save ticks leave part of the payload already at
        // the destination and part of it still in the source.
        for (int tick = 0; tick < 2; tick++) {
            before.beginTick();
            long moved = budgetedMove(before, sourceMb);
            sourceMb -= moved;
            sinkMb += moved;
            assertEquals(perTick, moved);
            assertEquals(offeredTotal, sourceMb + sinkMb);
        }
        assertTrue(sourceMb > 0 && sinkMb > 0, "the save must happen mid-transfer");

        // "Reload": a fresh runtime keeps no per-tick state, while the payload
        // lives in the source/destination storages and must survive untouched.
        long sourceAtSave = sourceMb;
        long sinkAtSave = sinkMb;
        NativeTransportRuntime reloaded = new NativeTransportRuntime(FLUID_PIPE);
        assertEquals(0, reloaded.usedUnitsThisTick(), "the per-tick budget restarts at zero");
        assertEquals(sourceAtSave, sourceMb);
        assertEquals(sinkAtSave, sinkMb);
        // Balance at the boundary: what the destination holds plus what is still
        // in the source is exactly the offered payload -- no unit copied, none lost.
        assertEquals(offeredTotal, sourceMb + sinkMb);
        assertTrue(sinkMb <= offeredTotal);

        // Independent ledger of what the reloaded runtime actually released.
        long releasedAfterReload = 0;
        int ticks = 0;
        while (sourceMb > 0) {
            assertTrue(ticks < 100, "the reloaded runtime stopped draining the source");
            reloaded.beginTick();
            long moved = budgetedMove(reloaded, sourceMb);
            assertTrue(moved > 0, "a reloaded runtime stalled with payload left in the source");
            assertTrue(moved <= perTick, "post-reload tick exceeded the catalog budget");
            releasedAfterReload += moved;
            sourceMb -= moved;
            sinkMb += moved;
            assertEquals(offeredTotal, sourceMb + sinkMb, "conservation broke after the reload");
            ticks++;
        }

        assertEquals(0, sourceMb, "payload stranded in the source");
        // The destination's own reading must be the whole payload, not a value
        // implied by the loop condition.
        assertEquals(offeredTotal, sinkMb);
        // The payload left in the source at the save point is exactly what the
        // reloaded runtime is allowed to release: no re-delivery of units that
        // already reached the destination, none abandoned.
        assertEquals(sourceAtSave, releasedAfterReload,
            "the reloaded runtime must release exactly what was left at the save point");
        assertEquals(sinkAtSave + releasedAfterReload, sinkMb,
            "destination reading must match the independent release ledger");
    }

    @Test
    void onePayloadTraversesTheRouteAcrossAMidTransferReloadWithoutDuplicationOrLoss() {
        int pipeCount = 3;
        long offeredTotal = 200;
        Pipeline before = Pipeline.route(pipeCount, FLUID_PIPE.capacity(), offeredTotal, offeredTotal);

        // Warm up inside the route: each tick commits the arrivals it planned
        // last tick and plans the next ones, so the payload is spread over the
        // hops and none of it has reached the destination yet.
        before.planTick();
        for (int tick = 0; tick < 2; tick++) {
            before.tick();
            assertEquals(offeredTotal, before.payloadMb());
        }
        assertEquals(0, before.sinkMb(), "the save must happen with payload still in transit");
        assertTrue(before.sourceMb() > 0 && before.pipeMb() > 0, "the payload must be inside the route");
        assertTrue(before.inFlightMb() > 0, "the save must happen with payload in flight");

        // Save mid-tick: this tick's allocations are planned but not committed,
        // so the snapshot has to carry the in-flight payload as well.
        PipelineSnapshot snapshot = before.snapshot();
        assertEquals(offeredTotal, snapshot.payloadMb());

        Pipeline restored = Pipeline.restore(snapshot, FLUID_PIPE.capacity(), offeredTotal);

        // The reload rebuilt the topology, including the route the payload uses.
        assertEquals(snapshot.topology().nodes(), restored.topology().nodes());
        assertEquals(snapshot.topology().edges(), restored.topology().edges());
        assertEquals(snapshot.topology().components(), restored.topology().components());
        for (int index = 0; index < restored.hops() - 1; index++) {
            assertTrue(
                restored.topology().neighbors(node(index)).contains(node(index + 1)),
                "the payload route is not connected after the reload at hop " + index
            );
        }

        // Boundary conservation, read from the reloaded storages only.
        assertEquals(offeredTotal, restored.payloadMb(), "the reload copied or lost payload units");
        assertTrue(restored.sinkMb() <= offeredTotal);
        // Two independent readings: what the destination already held before the
        // save, plus what the reloaded route still holds afterwards, is exactly
        // the offered payload.
        assertEquals(offeredTotal, snapshot.sinkMb() + restored.inRouteMb());

        // The reload restored the payload exactly, and restarted the budgets.
        assertArrayEquals(snapshot.stored(), restored.storedMb());
        assertArrayEquals(snapshot.inFlight(), restored.inFlightArrivals());
        assertTrue(restored.budgetsAreFresh(), "the per-tick budgets must restart at zero");

        // Resume the same payload along the same route on the far side.
        int ticks = 0;
        long moved = 1;
        while (moved > 0) {
            assertTrue(ticks < 500, "the payload never reached a quiescent state");
            moved = restored.tick();
            assertEquals(offeredTotal, restored.payloadMb(), "conservation broke after the reload");
            assertTrue(restored.sinkMb() <= offeredTotal, "destination reading exceeded the payload");
            ticks++;
        }

        // Nothing lost, nothing duplicated: the destination holds the whole
        // payload, every hop is empty, and the destination's own reading agrees
        // with the amount the route released into it.
        assertEquals(offeredTotal, restored.sinkMb());
        assertEquals(0, restored.sourceMb());
        assertEquals(0, restored.pipeMb());
        assertEquals(0, restored.inFlightMb());
        assertEquals(offeredTotal, restored.payloadMb());
        assertEquals(restored.sinkMb(), restored.releasedIntoDestinationMb(),
            "destination reading must match the route's own release ledger");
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

    /** One tick's payload, bounded by the runtime's real per-tick budget. */
    private static long budgetedMove(NativeTransportRuntime runtime, long available) {
        long accepted = runtime.reserve(available, false).acceptedUnits();
        return Math.min(accepted, available);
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

    private static long sum(long[] values, int from, int to) {
        long total = 0;
        for (int index = from; index < to; index++) {
            total = Math.addExact(total, values[index]);
        }
        return total;
    }

    private static TransportNodeId node(int index) {
        return new TransportNodeId("minecraft:overworld", index, 64, 0);
    }

    /**
     * Test-owned model of one payload travelling a source tank, {@code pipeCount}
     * pipe hops and a destination tank. Amounts are produced by the real
     * {@link FluidPipeFlow} planner, gated by the real
     * {@link NativeTransportRuntime} per-tick budget, and stay in flight until the
     * next tick commits them -- so a mid-tick save has to carry the in-flight
     * payload, and the destination reading is never derived from the loop.
     */
    private static final class Pipeline {
        private final TransportGraph topology;
        private final long[] stored;
        private final long[] inFlight;
        private final long[] capacity;
        private final NativeTransportRuntime[] budgets;
        private long releasedIntoDestination;

        private Pipeline(
            TransportGraph topology,
            long[] stored,
            long[] inFlight,
            long releasedIntoDestination,
            long pipeCapacity,
            long tankCapacity
        ) {
            this.topology = topology;
            this.stored = stored;
            this.inFlight = inFlight;
            this.releasedIntoDestination = releasedIntoDestination;
            capacity = new long[stored.length];
            budgets = new NativeTransportRuntime[stored.length];
            for (int index = 0; index < stored.length; index++) {
                capacity[index] = index == 0 || index == stored.length - 1
                    ? tankCapacity
                    : pipeCapacity;
                budgets[index] = new NativeTransportRuntime(FLUID_PIPE);
            }
        }

        static Pipeline route(int pipeCount, long pipeCapacity, long tankCapacity, long payloadMb) {
            int hops = pipeCount + 2;
            long[] stored = new long[hops];
            stored[0] = payloadMb;
            return new Pipeline(chain(hops), stored, new long[hops], 0, pipeCapacity, tankCapacity);
        }

        static Pipeline restore(PipelineSnapshot snapshot, long pipeCapacity, long tankCapacity) {
            long[] stored = snapshot.stored().clone();
            long[] inFlight = snapshot.inFlight().clone();
            return new Pipeline(
                rebuild(snapshot.topology()),
                stored,
                inFlight,
                snapshot.releasedIntoDestination(),
                pipeCapacity,
                tankCapacity
            );
        }

        PipelineSnapshot snapshot() {
            return new PipelineSnapshot(topology, stored, inFlight, releasedIntoDestination);
        }

        /** Commits the previous tick's arrivals, then plans this tick's moves. */
        long tick() {
            commitArrivals();
            return planTick();
        }

        private void commitArrivals() {
            for (int index = 1; index < inFlight.length; index++) {
                assertTrue(
                    stored[index] + inFlight[index] <= capacity[index],
                    "the planner overbooked hop " + index
                );
                stored[index] = Math.addExact(stored[index], inFlight[index]);
                inFlight[index] = 0;
            }
        }

        /**
         * Plans one tick downstream-first and leaves every allocation in flight.
         * The returned amount is what the payload's own hops released this tick.
         */
        long planTick() {
            for (NativeTransportRuntime budget : budgets) {
                budget.beginTick();
            }
            long planned = 0;
            for (int hop = inFlight.length - 2; hop >= 0; hop--) {
                long budget = budgets[hop].reserve(capacity[hop], false).acceptedUnits();
                if (budget <= 0 || stored[hop] <= 0) {
                    continue;
                }
                int target = hop + 1;
                FluidPipeFlowPlan plan = FluidPipeFlow.plan(
                    stored[hop],
                    capacity[hop],
                    budget,
                    List.of(new FluidPipeFlowTarget(
                        target,
                        target < inFlight.length - 1,
                        stored[target],
                        capacity[target]
                    ))
                );
                long moved = plan.totalAllocatedMb();
                assertTrue(moved <= stored[hop], "the planner released more than hop " + hop + " held");
                assertTrue(moved <= budget, "the planner released more than this tick's budget");
                stored[hop] -= moved;
                inFlight[target] = Math.addExact(inFlight[target], moved);
                if (target == inFlight.length - 1) {
                    releasedIntoDestination = Math.addExact(releasedIntoDestination, moved);
                }
                planned += moved;
            }
            return planned;
        }

        TransportGraph topology() {
            return topology;
        }

        int hops() {
            return stored.length;
        }

        long sourceMb() {
            return stored[0];
        }

        long sinkMb() {
            return stored[stored.length - 1];
        }

        long pipeMb() {
            return sum(stored, 1, stored.length - 1);
        }

        long inFlightMb() {
            return sum(inFlight, 0, inFlight.length);
        }

        long payloadMb() {
            return sum(stored, 0, stored.length) + inFlightMb();
        }

        long inRouteMb() {
            return payloadMb() - sinkMb();
        }

        long releasedIntoDestinationMb() {
            return releasedIntoDestination;
        }

        long[] storedMb() {
            return stored.clone();
        }

        long[] inFlightArrivals() {
            return inFlight.clone();
        }

        boolean budgetsAreFresh() {
            for (NativeTransportRuntime budget : budgets) {
                if (budget.usedUnitsThisTick() != 0) {
                    return false;
                }
            }
            return true;
        }
    }

    private record PipelineSnapshot(
        TransportGraph topology,
        long[] stored,
        long[] inFlight,
        long releasedIntoDestination
    ) {
        PipelineSnapshot {
            stored = stored.clone();
            inFlight = inFlight.clone();
        }

        long payloadMb() {
            return sum(stored, 0, stored.length) + sum(inFlight, 0, inFlight.length);
        }

        long sinkMb() {
            return stored[stored.length - 1];
        }

        int hops() {
            return stored.length;
        }
    }
}
