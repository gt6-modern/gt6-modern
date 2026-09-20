// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import static org.gt6modern.core.machine.LongDistanceFluidPipelineNetwork.Direction.*;

import org.gt6modern.core.machine.LongDistanceFluidPipelineNetwork.Position;
import org.gt6modern.core.machine.LongDistanceFluidPipelineNetwork.Segment;
import org.junit.jupiter.api.Test;

class LongDistanceFluidPipelineNetworkTest {
    private static final Position SOURCE = new Position(0, 0, 0);
    private static final Position TARGET = new Position(4, 0, 0);
    private static final Segment STEEL = new Segment("stainless_steel", 1811);

    // Catches routing from the source front, or selecting the wrong output side.
    @Test void routesFromSourceBackThroughTargetFrontToTargetBack() {
        var network = line();
        var route = network.resolve(SOURCE, 300).orElseThrow();
        assertEquals(TARGET, route.target());
        assertEquals(new Position(5, 0, 0), route.outputPosition());
        assertEquals(WEST, route.outputSide());
    }

    // Catches crossing a different material despite its sufficient temperature rating.
    @Test void doesNotCrossDifferentSegmentMaterial() {
        var network = line();
        assertTrue(network.resolve(SOURCE, 300).isPresent());
        network.putSegment(new Position(2, 0, 0), new Segment("tungsten", 3695));
        assertTrue(network.resolve(SOURCE, 300).isEmpty());
        network.putSegment(new Position(2, 0, 0), STEEL);
        assertTrue(network.resolve(SOURCE, 300).isPresent());
    }

    // Catches >= in the inlet temperature gate, and omitted temperature checking.
    @Test void permitsTemperatureLimitAndRejectsAboveLimit() {
        var network = line();
        assertTrue(network.resolve(SOURCE, 1811).isPresent());
        assertTrue(network.resolve(SOURCE, 1812).isEmpty());
    }

    @Test void wrongFacingTargetCannotReceive() {
        var network = line();
        network.putEndpoint(TARGET, EAST, false);
        assertTrue(network.resolve(SOURCE, 300).isEmpty());
    }

    // Catches checking target stopped state instead of source stopped state.
    @Test void stoppedTargetStillReceivesButStoppedSourceCannotSend() {
        var network = line();
        network.putEndpoint(TARGET, WEST, true);
        assertTrue(network.resolve(SOURCE, 300).isPresent());
        network.putEndpoint(SOURCE, WEST, true);
        assertTrue(network.resolve(SOURCE, 300).isEmpty());
        network.putEndpoint(SOURCE, WEST, false);
        assertTrue(network.resolve(SOURCE, 300).isPresent());
    }

    // remove is the adapter contract for both a broken block and a chunk unload.
    @Test void removedSegmentInvalidatesRouteAndReloadRestoresIt() {
        var network = line();
        assertTrue(network.resolve(SOURCE, 300).isPresent());
        network.remove(new Position(2, 0, 0));
        assertTrue(network.resolve(SOURCE, 300).isEmpty());
        network.putSegment(new Position(2, 0, 0), STEEL);
        assertTrue(network.resolve(SOURCE, 300).isPresent());
    }

    @Test void unloadedTargetCannotReceiveAndReloadRestoresIt() {
        var network = line();
        assertTrue(network.resolve(SOURCE, 300).isPresent());
        network.remove(TARGET);
        assertTrue(network.resolve(SOURCE, 300).isEmpty());
        network.putEndpoint(TARGET, WEST, false);
        assertTrue(network.resolve(SOURCE, 300).isPresent());
    }

    // Catches sender ownership being replaced on each call or stopped-state update.
    @Test void targetBelongsToOneSenderUntilSenderIsRemoved() {
        var network = line();
        var competitor = new Position(2, 0, -1);
        network.putEndpoint(competitor, NORTH, false);
        assertTrue(network.resolve(SOURCE, 300).isPresent());
        assertTrue(network.resolve(competitor, 300).isEmpty());
        network.putEndpoint(SOURCE, WEST, true);
        assertTrue(network.resolve(competitor, 300).isEmpty());
        network.putSegment(new Position(100, 0, 0), STEEL);
        assertTrue(network.resolve(competitor, 300).isEmpty());
        network.remove(SOURCE);
        assertTrue(network.resolve(competitor, 300).isPresent());
    }

    @Test void receivingEndpointCannotAlsoStartSending() {
        var network = line();
        network.putSegment(new Position(5, 0, 0), STEEL);
        network.putEndpoint(new Position(6, 0, 0), WEST, false);
        assertTrue(network.resolve(SOURCE, 300).isPresent());
        assertTrue(network.resolve(TARGET, 300).isEmpty());
    }

    // MultiTileEntityLongDistancePipelineFluid.java:118-139: checkTarget reuses a cached outgoing
    // route; only scanPipes blocks a receiver's new scan.
    // Two disconnected segment components lie on opposite sides of the middle endpoint.
    @Test void existingOutgoingRouteSurvivesBecomingAReceiver() {
        var network = line();
        var farTarget = new Position(6, 0, 0);
        network.putSegment(new Position(5, 0, 0), STEEL);
        network.putEndpoint(farTarget, WEST, false);
        assertEquals(farTarget, network.resolve(TARGET, 300).orElseThrow().target());
        assertEquals(TARGET, network.resolve(SOURCE, 300).orElseThrow().target());
        assertTrue(network.resolve(TARGET, 300).isPresent());
    }

    @Test void cyclesTerminateAndRemainConnectedAfterOneBranchBreaks() {
        var network = line();
        network.putSegment(new Position(1, 0, 1), STEEL);
        network.putSegment(new Position(2, 0, 1), STEEL);
        network.putSegment(new Position(3, 0, 1), STEEL);
        assertTrue(network.resolve(SOURCE, 300).isPresent());
        network.remove(new Position(2, 0, 0));
        assertTrue(network.resolve(SOURCE, 300).isPresent());
        network.remove(new Position(2, 0, 1));
        assertTrue(network.resolve(SOURCE, 300).isEmpty());
    }

    // Legacy scanPipes:141-144 stores self as the failed-scan sentinel, not an absent hint.
    // Catches conflating a performed negative scan with a never-scanned endpoint.
    @Test void manualScanWithoutPipeRecordsSelfHint() {
        var network = new LongDistanceFluidPipelineNetwork();
        network.putEndpoint(SOURCE, WEST, false);
        assertTrue(network.targetHint(SOURCE).isEmpty());
        network.rescan(SOURCE);
        assertEquals(SOURCE, network.targetHint(SOURCE).orElseThrow());
        assertTrue(network.route(SOURCE).isEmpty());
    }

    // Legacy scanPipes:138-185 ignores stopped; checkTarget:119 alone gates transmission.
    // Catches implementing rescan by route(), which would skip stopped sources or claim a target.
    @Test void stoppedManualScanFindsCandidateWithoutClaimingOrStarting() {
        var network = line();
        network.putEndpoint(SOURCE, WEST, true);
        network.rescan(SOURCE);
        assertEquals(TARGET, network.targetHint(SOURCE).orElseThrow());
        assertTrue(network.sender(TARGET).isEmpty());
        assertTrue(network.route(SOURCE).isEmpty());
        assertEquals(TARGET, network.targetHint(SOURCE).orElseThrow());
        network.putEndpoint(SOURCE, WEST, false);
        assertEquals(TARGET, network.route(SOURCE).orElseThrow().target());
        assertEquals(SOURCE, network.sender(TARGET).orElseThrow());
    }

    // Legacy magnifier:105 checks a live sender whose candidate actually points back here.
    // Catches reporting an unclaimed scan candidate as a sender, or retaining a removed sender.
    @Test void senderInformationAppearsOnlyAfterClaimAndDisappearsOnRemoval() {
        var network = line();
        network.rescan(SOURCE);
        assertTrue(network.sender(TARGET).isEmpty());
        assertTrue(network.route(SOURCE).isPresent());
        assertEquals(SOURCE, network.sender(TARGET).orElseThrow());
        network.remove(SOURCE);
        assertTrue(network.sender(TARGET).isEmpty());
    }

    // Legacy scanPipes:139 returns before touching any state when the endpoint is a receiver.
    // Catches remove/re-add or unconditional outgoing-cache clearing during a receiver's tool scan.
    @Test void receiverManualScanPreservesIncomingSenderAndCachedOutgoingCandidate() {
        var freshReceiver = line();
        freshReceiver.putSegment(new Position(5, 0, 0), STEEL);
        freshReceiver.putEndpoint(new Position(6, 0, 0), WEST, false);
        assertTrue(freshReceiver.route(SOURCE).isPresent());
        freshReceiver.rescan(TARGET);
        assertTrue(freshReceiver.targetHint(TARGET).isEmpty());
        assertTrue(freshReceiver.route(TARGET).isEmpty());

        var network = line();
        var farTarget = new Position(6, 0, 0);
        network.putSegment(new Position(5, 0, 0), STEEL);
        network.putEndpoint(farTarget, WEST, false);
        assertEquals(farTarget, network.route(TARGET).orElseThrow().target());
        assertEquals(TARGET, network.route(SOURCE).orElseThrow().target());
        network.rescan(TARGET);
        assertEquals(SOURCE, network.sender(TARGET).orElseThrow());
        assertEquals(farTarget, network.targetHint(TARGET).orElseThrow());
        assertEquals(farTarget, network.route(TARGET).orElseThrow().target());
        assertEquals(TARGET, network.sender(farTarget).orElseThrow());
    }

    private static LongDistanceFluidPipelineNetwork line() {
        var network = new LongDistanceFluidPipelineNetwork();
        network.putEndpoint(SOURCE, WEST, false);
        network.putEndpoint(TARGET, WEST, false);
        network.putSegment(new Position(1, 0, 0), STEEL);
        network.putSegment(new Position(2, 0, 0), STEEL);
        network.putSegment(new Position(3, 0, 0), STEEL);
        return network;
    }
}
