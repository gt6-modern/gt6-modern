// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport.energy;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RotationalAxleStateTest {
    @Test void genuineSpinUpAndPublicationHaveSeparateBoundaries() {
        var state = new RotationalAxleState(64, 4);
        assertFalse(state.ready());
        state.tick();
        assertTrue(state.spinningUp());
        state.rotate(-16, false);
        assertEquals(2, state.account(-16, 2, 2));
        assertEquals(0, state.transferredLast());
        assertEquals(2, state.transferredPower());
        state.tick();
        assertFalse(state.spinningUp());
        assertEquals(32, state.transferredLast());
        assertEquals(0, state.transferredPower());
        state.rotate(16, true);
        assertEquals(1, state.rotation());
        assertEquals(1, state.account(16, 3, 1));
        assertEquals(32, state.transferredLast());
        state.tick();
        assertEquals(16, state.transferredLast());
        state.tick();
        assertEquals(0, state.transferredLast());
    }
    @Test void overloadUsesRealAcceptedPowerButConsumesOriginalOffer() {
        var state = new RotationalAxleState(64, 2);
        state.tick();
        assertEquals(2, state.account(64, 2, 2));
        assertFalse(state.broken());
        assertEquals(9, state.account(-16, 9, 1));
        assertTrue(state.broken());
        assertEquals(0, state.account(16, 1, 1));
    }
    @Test void overspeedAtZeroDownstreamPowerStillMatchesActualSourceCondition() {
        var state = new RotationalAxleState(16, 1);
        state.tick();
        assertEquals(3, state.account(17, 3, 0));
        assertTrue(state.broken());
        state.tick();
        assertEquals(0, state.transferredLast());
    }
    @Test void saveLatchCannotRestoreEnergyOrTransferAuthority() {
        var state = new RotationalAxleState(64, 4);
        state.tick(); state.rotate(-16, true); state.account(-16, 2, 2); state.tick();
        assertEquals(32, state.transferredLast());
        state.restoreRotation(2);
        assertEquals(2, state.rotation());
        assertEquals(0, state.transferredLast());
        assertEquals(0, state.transferredPower());
        assertFalse(state.ready());
        assertTrue(state.spinningUp());
        for (int i = 0; i < 6; i++) state.tick();
        assertEquals(0, state.rotation());
    }
    @Test void malformedArithmeticCannotMutateState() {
        var state = new RotationalAxleState(16, 1); state.tick();
        assertThrows(ArithmeticException.class, () -> state.account(Long.MAX_VALUE, 2, 1));
        assertThrows(IllegalArgumentException.class, () -> state.account(Long.MIN_VALUE, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> state.account(16, 1, 2));
        assertThrows(IllegalArgumentException.class, () -> state.restoreRotation(3));
        assertFalse(state.broken()); assertEquals(0, state.transferredPower());
    }
}
