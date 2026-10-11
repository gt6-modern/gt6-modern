// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.junit.jupiter.api.Test;

class LaserWireStateTest {

    private static EnergyPacket lu(long signedSize, long packetCount) {
        return new EnergyPacket(StarterEnergyTypes.LIGHT, signedSize, packetCount);
    }

    @Test
    void positiveAndNegativeSizeDoNotLoseAmount() {
        LaserWireState state = new LaserWireState();
        state.advanceTick(0);
        assertEquals(3L, state.accountAccepted(lu(5L, 3L), 3L, false));
        assertEquals(15L, state.transferredThisTick());
        state = new LaserWireState();
        state.advanceTick(0);
        assertEquals(3L, state.accountAccepted(lu(-5L, 3L), 3L, false));
        assertEquals(15L, state.transferredThisTick());
    }

    @Test
    void partialAcceptOnlyCountsAcceptedPortion() {
        LaserWireState state = new LaserWireState();
        state.advanceTick(0);
        assertEquals(2L, state.accountAccepted(lu(7L, 5L), 2L, false));
        assertEquals(14L, state.transferredThisTick());
    }

    @Test
    void simulateDoesNotMutate() {
        LaserWireState state = new LaserWireState();
        state.advanceTick(0);
        assertEquals(4L, state.accountAccepted(lu(4L, 9L), 4L, true));
        assertEquals(0L, state.transferredThisTick());
    }

    @Test
    void rejectsOutOfRangeAcceptance() {
        LaserWireState state = new LaserWireState();
        state.advanceTick(0);
        assertEquals(0L, state.accountAccepted(lu(4L, 3L), -1L, false));
        assertEquals(0L, state.accountAccepted(lu(4L, 3L), 4L, false));
        assertEquals(0L, state.transferredThisTick());
    }

    @Test
    void rejectsWrongFamily() {
        LaserWireState state = new LaserWireState();
        state.advanceTick(0);
        EnergyPacket other = new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 1L, 1L);
        assertEquals(0L, state.accountAccepted(other, 1L, false));
        assertEquals(0L, state.transferredThisTick());
    }

    @Test
    void nullPacketIsRejected() {
        LaserWireState state = new LaserWireState();
        state.advanceTick(0);
        assertEquals(0L, state.accountAccepted(null, 1L, false));
        assertEquals(0L, state.transferredThisTick());
    }

    @Test
    void sameTickIsIdempotent() {
        LaserWireState state = new LaserWireState();
        state.advanceTick(10L);
        state.accountAccepted(lu(2L, 1L), 1L, false);
        assertEquals(2L, state.transferredThisTick());
        state.advanceTick(10L);
        assertEquals(2L, state.transferredThisTick());
    }

    @Test
    void nextTickRollsPreviousTransferred() {
        LaserWireState state = new LaserWireState();
        state.advanceTick(1L);
        state.accountAccepted(lu(6L, 1L), 1L, false);
        state.advanceTick(2L);
        assertEquals(6L, state.lastTransferred());
        assertEquals(0L, state.transferredThisTick());
    }

    @Test
    void gapResetsLastTransferred() {
        LaserWireState state = new LaserWireState();
        state.advanceTick(1L);
        state.accountAccepted(lu(6L, 1L), 1L, false);
        state.advanceTick(5L);
        assertEquals(0L, state.lastTransferred());
    }

    @Test
    void backwardTickClearsCurrentAndLastTransferred() {
        LaserWireState state = new LaserWireState();
        state.advanceTick(5L);
        state.accountAccepted(lu(3L, 1L), 1L, false);
        state.advanceTick(4L);
        assertEquals(0L, state.transferredThisTick());
        assertEquals(0L, state.lastTransferred());
    }

    @Test
    void firstAnchorPreservesPriorAccounting() {
        LaserWireState state = new LaserWireState();
        state.accountAccepted(lu(5L, 1L), 1L, false);
        assertEquals(5L, state.transferredThisTick());
        state.advanceTick(0L);
        assertEquals(5L, state.transferredThisTick());
        assertEquals(0L, state.lastTransferred());
    }

    @Test
    void zeroAndNewStateStartEmpty() {
        LaserWireState state = new LaserWireState();
        assertEquals(0L, state.transferredThisTick());
        assertEquals(0L, state.lastTransferred());
        state.advanceTick(0L);
        assertEquals(0L, state.transferredThisTick());
        assertEquals(0L, state.lastTransferred());
    }

    @Test
    void saturatesOnOverflow() {
        LaserWireState state = new LaserWireState();
        state.advanceTick(0);
        state.accountAccepted(lu(Long.MAX_VALUE, 1), 1, false);
        state.accountAccepted(lu(1, 1), 1, false);
        assertEquals(Long.MAX_VALUE, state.transferredThisTick());
    }
}
