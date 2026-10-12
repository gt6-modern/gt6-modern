// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import static org.gt6modern.core.machine.LongDistancePipelineNetwork.Direction.*;
import static org.gt6modern.core.machine.LongDistancePipelineNetwork.Medium.*;

import org.gt6modern.core.machine.LongDistancePipelineNetwork.Direction;
import org.gt6modern.core.machine.LongDistancePipelineNetwork.Position;
import org.gt6modern.core.machine.LongDistancePipelineNetwork.Segment;
import org.junit.jupiter.api.Test;

class LongDistancePipelineNetworkTest {
    private static final Position SOURCE = new Position(0, 0, 0);
    private static final Position TARGET = new Position(4, 0, 0);
    private static final Segment ITEM_PIPE = new Segment(ITEM, "longdistpipe_01", -1);
    private static final Segment FLUID_PIPE = new Segment(FLUID, "stainless_steel", 1811);

    @Test void oneSegmentConnectsInAllSixDirectionsWithoutAThermalOrDistanceGate() {
        for (Direction facing : Direction.values()) {
            var network = new LongDistancePipelineNetwork();
            var segment = SOURCE.offset(facing.opposite());
            var target = segment.offset(facing.opposite());
            network.putEndpoint(SOURCE, ITEM, facing, false);
            network.putSegment(segment, ITEM_PIPE);
            network.putEndpoint(target, ITEM, facing, false);
            var route = network.route(SOURCE).orElseThrow();
            assertEquals(target, route.target());
            assertEquals(target.offset(facing.opposite()), route.outputPosition());
            assertEquals(facing, route.outputSide());
            assertEquals(SOURCE, network.sender(target).orElseThrow());
        }
    }

    @Test void onlySourceBackAndReceiverFrontConnect() {
        var network = line();
        network.putEndpoint(SOURCE, ITEM, EAST, false);
        assertTrue(network.route(SOURCE).isEmpty());
        network.putEndpoint(SOURCE, ITEM, WEST, false);
        network.putEndpoint(TARGET, ITEM, EAST, false);
        assertTrue(network.route(SOURCE).isEmpty());
        network.putEndpoint(TARGET, ITEM, WEST, false);
        assertEquals(TARGET, network.route(SOURCE).orElseThrow().target());
    }

    @Test void mixedSegmentsAndEndpointMediaCannotBridgeEitherDirection() {
        var network = line();
        assertTrue(network.route(SOURCE).isPresent());
        network.putSegment(new Position(2, 0, 0), FLUID_PIPE);
        assertTrue(network.route(SOURCE).isEmpty());
        network.putSegment(new Position(2, 0, 0), ITEM_PIPE);
        network.putEndpoint(TARGET, FLUID, WEST, false);
        assertTrue(network.route(SOURCE).isEmpty());
        network.putEndpoint(SOURCE, FLUID, WEST, false);
        assertTrue(network.route(SOURCE).isEmpty(), "fluid endpoints cannot use item segments");
        for (int x = 1; x < 4; x++) network.putSegment(new Position(x, 0, 0), FLUID_PIPE);
        assertTrue(network.route(SOURCE).isPresent());
        network.putEndpoint(TARGET, ITEM, WEST, false);
        assertTrue(network.route(SOURCE).isEmpty(), "fluid segments cannot lead to an item endpoint");
    }

    @Test void materialIdentityStillMattersWithinEachMedium() {
        var network = line();
        network.putSegment(new Position(2, 0, 0), new Segment(ITEM, "different_item_segment", -1));
        assertTrue(network.route(SOURCE).isEmpty());
        network.putSegment(new Position(2, 0, 0), ITEM_PIPE);
        assertTrue(network.route(SOURCE).isPresent());
        // Equal material names do not erase medium identity.
        network.putSegment(new Position(2, 0, 0), new Segment(FLUID, "longdistpipe_01", 1811));
        assertTrue(network.route(SOURCE).isEmpty());
    }

    @Test void receiverStopDoesNotGateIncomingAndSourceStopRetainsClaim() {
        var network = line();
        var competitor = new Position(2, 0, -1);
        network.putEndpoint(competitor, ITEM, NORTH, false);
        network.putEndpoint(TARGET, ITEM, WEST, true);
        assertEquals(TARGET, network.route(SOURCE).orElseThrow().target());
        network.putEndpoint(SOURCE, ITEM, WEST, true);
        assertTrue(network.route(SOURCE).isEmpty());
        assertEquals(SOURCE, network.sender(TARGET).orElseThrow());
        assertTrue(network.route(competitor).isEmpty());
        network.putEndpoint(SOURCE, ITEM, WEST, false);
        assertTrue(network.route(SOURCE).isPresent());
        network.remove(SOURCE);
        assertEquals(TARGET, network.route(competitor).orElseThrow().target());
    }

    @Test void receiverCannotStartNewScanButItsOldOutboundRouteRemainsReusable() {
        var farTarget = new Position(6, 0, 0);
        var fresh = line();
        fresh.putSegment(new Position(5, 0, 0), ITEM_PIPE);
        fresh.putEndpoint(farTarget, ITEM, WEST, false);
        assertTrue(fresh.route(SOURCE).isPresent());
        fresh.rescan(TARGET);
        assertTrue(fresh.targetHint(TARGET).isEmpty());
        assertTrue(fresh.route(TARGET).isEmpty());

        var cached = line();
        cached.putSegment(new Position(5, 0, 0), ITEM_PIPE);
        cached.putEndpoint(farTarget, ITEM, WEST, false);
        assertEquals(farTarget, cached.route(TARGET).orElseThrow().target());
        assertEquals(TARGET, cached.route(SOURCE).orElseThrow().target());
        cached.rescan(TARGET);
        assertEquals(farTarget, cached.route(TARGET).orElseThrow().target());
        assertEquals(SOURCE, cached.sender(TARGET).orElseThrow());
        assertEquals(TARGET, cached.sender(farTarget).orElseThrow());
    }

    @Test void stoppedManualScanOnlyFindsCandidateAndDoesNotClaimOrStart() {
        var network = line();
        network.putEndpoint(SOURCE, ITEM, WEST, true);
        network.rescan(SOURCE);
        assertEquals(TARGET, network.targetHint(SOURCE).orElseThrow());
        assertTrue(network.sender(TARGET).isEmpty());
        assertTrue(network.route(SOURCE).isEmpty());
        network.putEndpoint(SOURCE, ITEM, WEST, false);
        assertTrue(network.route(SOURCE).isPresent());
        assertEquals(SOURCE, network.sender(TARGET).orElseThrow());
    }

    @Test void failedScanHasOnlyASelfHintAndCannotAuthorizeARoute() {
        var network = new LongDistancePipelineNetwork();
        network.putEndpoint(SOURCE, ITEM, WEST, false);
        assertTrue(network.targetHint(SOURCE).isEmpty());
        network.rescan(SOURCE);
        assertEquals(SOURCE, network.targetHint(SOURCE).orElseThrow());
        assertTrue(network.route(SOURCE).isEmpty());
        assertTrue(network.sender(SOURCE).isEmpty());
        network.putSegment(new Position(1, 0, 0), ITEM_PIPE);
        network.putEndpoint(new Position(2, 0, 0), ITEM, WEST, false);
        assertEquals(new Position(2, 0, 0), network.route(SOURCE).orElseThrow().target());
    }

    @Test void removingMiddleTargetAndSourceInvalidatesAndRestorationRebuildsClaims() {
        var middle = new Position(2, 0, 0);
        var network = line();
        assertTrue(network.route(SOURCE).isPresent());
        network.remove(middle);
        assertTrue(network.sender(TARGET).isEmpty());
        assertTrue(network.route(SOURCE).isEmpty());
        network.putSegment(middle, ITEM_PIPE);
        assertTrue(network.route(SOURCE).isPresent());
        network.remove(TARGET);
        assertTrue(network.route(SOURCE).isEmpty());
        network.putEndpoint(TARGET, ITEM, WEST, false);
        assertTrue(network.route(SOURCE).isPresent());
        network.remove(SOURCE);
        assertTrue(network.sender(TARGET).isEmpty());
        assertTrue(network.route(SOURCE).isEmpty());
        network.putEndpoint(SOURCE, ITEM, WEST, false);
        assertTrue(network.route(SOURCE).isPresent());
    }

    @Test void unrelatedChangesDoNotReleaseReceiverOwnership() {
        var network = line();
        var competitor = new Position(2, 0, -1);
        network.putEndpoint(competitor, ITEM, NORTH, false);
        assertTrue(network.route(SOURCE).isPresent());
        network.putSegment(new Position(100, 50, -100), ITEM_PIPE);
        network.putEndpoint(new Position(200, 0, 0), FLUID, UP, false);
        assertEquals(SOURCE, network.sender(TARGET).orElseThrow());
        assertTrue(network.route(competitor).isEmpty());
    }

    @Test void disconnectedCyclesTerminateAndRepairedBranchCanReachTarget() {
        var network = line();
        network.putSegment(new Position(1, 0, 1), ITEM_PIPE);
        network.putSegment(new Position(2, 0, 1), ITEM_PIPE);
        network.putSegment(new Position(3, 0, 1), ITEM_PIPE);
        network.remove(TARGET);
        assertTrue(network.route(SOURCE).isEmpty());
        network.putEndpoint(TARGET, ITEM, WEST, false);
        assertTrue(network.route(SOURCE).isPresent());
        network.remove(new Position(2, 0, 0));
        assertTrue(network.route(SOURCE).isPresent());
        network.remove(new Position(2, 0, 1));
        assertTrue(network.route(SOURCE).isEmpty());
    }

    @Test void candidateOrderIsDeterministicAndDoesNotRotatePastAClaimedFirstTarget() {
        var network = new LongDistancePipelineNetwork();
        var first = new Position(1, 0, -1);
        var second = new Position(2, 0, 0);
        network.putEndpoint(SOURCE, ITEM, WEST, false);
        network.putSegment(new Position(1, 0, 0), ITEM_PIPE);
        network.putEndpoint(first, ITEM, SOUTH, false);
        network.putEndpoint(second, ITEM, WEST, false);
        assertEquals(first, network.route(SOURCE).orElseThrow().target());
        var competitor = new Position(1, 1, 0);
        network.putEndpoint(competitor, ITEM, UP, false);
        // The topology change invalidates the first scan; reclaim it before the competitor queries.
        assertEquals(first, network.route(SOURCE).orElseThrow().target());
        assertTrue(network.route(competitor).isEmpty());
        assertTrue(network.sender(second).isEmpty());
    }

    private static LongDistancePipelineNetwork line() {
        var network = new LongDistancePipelineNetwork();
        network.putEndpoint(SOURCE, ITEM, WEST, false);
        network.putEndpoint(TARGET, ITEM, WEST, false);
        for (int x = 1; x < 4; x++) network.putSegment(new Position(x, 0, 0), ITEM_PIPE);
        return network;
    }
}
