// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.control;

import org.gt6modern.core.machine.sensor.SensorReading;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UniversalControlRoutingTest {
    @Test void allFrontSecondAccessCombinationsIncludingEqualAndSwapped() {
        for (int front = 0; front < 6; front++) for (int second = 0; second < 6; second++) {
            for (int access = 0; access < 7; access++) {
                assertEquals(access == front ? second : front,
                    UniversalControlRouting.outbound(false, front, second, access));
                assertEquals(access == second ? front : second,
                    UniversalControlRouting.outbound(false, second, front, access));
            }
        }
    }
    @Test void bridgeOppositesAndUndefinedSelfRejection() {
        int[] expected = {1, 0, 3, 2, 5, 4, 6};
        for (int front = 0; front < 6; front++) for (int second = 0; second < 6; second++)
            for (int access = 0; access < 7; access++)
                assertEquals(expected[access], UniversalControlRouting.outbound(true, front, second, access));
    }
    @Test void malformedSidesDoNotBecomeAnArbitraryFace() {
        assertEquals(6, UniversalControlRouting.outbound(false, -1, 1, 6));
        assertEquals(6, UniversalControlRouting.outbound(false, 0, 6, 0));
        assertEquals(6, UniversalControlRouting.outbound(true, 0, 1, 7));
    }
    @Test void unsupportedPortIsFalseZeroAndDoesNotClaimSuccessfulMutation() {
        MachineControlPort port = new MachineControlPort() {};
        for (var feature : MachineControlPort.Feature.values()) assertFalse(port.supports(feature));
        assertFalse(port.runningPossible()); assertFalse(port.runningPassively());
        assertFalse(port.runningActively()); assertFalse(port.runningSuccessfully());
        assertFalse(port.on()); assertFalse(port.setOn(true));
        assertEquals(0, port.mode()); assertEquals(0, port.setMode(15));
        assertEquals(SensorReading.ZERO, port.progress());
    }
}
