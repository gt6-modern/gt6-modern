// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Direct coverage for the ISSUE-176 shared whole-packet receiver skeleton: the packet-limit
 * validation, the remaining-capacity whole-packet clamp, the simulate/non-simulate bookkeeping
 * and the has/remove helpers. The concrete buffers are tested elsewhere; this pins the shared
 * behaviour none of them exercises directly.
 */
class AbstractWholePacketEnergyBufferTest {
    private static final class TestBuffer extends AbstractWholePacketEnergyBuffer {
        TestBuffer(long min, long rec, long max, long capacity) {
            super(min, rec, max, capacity, "invalid limits");
        }

        long accept(long packetSize, long packetCount, boolean simulate) {
            return acceptWholePackets(packetSize, packetCount, simulate);
        }

        boolean has(long units) {
            return hasUnits(units);
        }

        void remove(long units) {
            removeUnits(units);
        }
    }

    @Test
    void rejectsInvalidLimits() {
        assertThrows(IllegalArgumentException.class, () -> new TestBuffer(0, 10, 20, 100));
        assertThrows(IllegalArgumentException.class, () -> new TestBuffer(5, 4, 20, 100));
        assertThrows(IllegalArgumentException.class, () -> new TestBuffer(5, 10, 9, 100));
        assertThrows(IllegalArgumentException.class, () -> new TestBuffer(5, 10, 20, 0));
    }

    @Test
    void validLimitsStartEmptyAtCapacity() {
        TestBuffer buffer = new TestBuffer(5, 10, 20, 100);
        assertEquals(100, buffer.capacityUnits());
        assertEquals(0, buffer.storedUnits());
    }

    @Test
    void acceptClampsToRemainingWholePacketsAndAccumulates() {
        TestBuffer buffer = new TestBuffer(5, 10, 20, 100);
        assertEquals(7, buffer.accept(10, 7, false));
        assertEquals(70, buffer.storedUnits());
        assertEquals(3, buffer.accept(10, 5, false));
        assertEquals(100, buffer.storedUnits());
        assertEquals(0, buffer.accept(10, 5, false));
        assertEquals(100, buffer.storedUnits());
    }

    @Test
    void simulateDoesNotMutateStoredUnits() {
        TestBuffer buffer = new TestBuffer(5, 10, 20, 100);
        assertEquals(5, buffer.accept(10, 5, true));
        assertEquals(0, buffer.storedUnits());
    }

    @Test
    void packetLargerThanRemainingAcceptsZero() {
        TestBuffer buffer = new TestBuffer(5, 10, 20, 100);
        assertEquals(10, buffer.accept(10, 10, false));
        assertEquals(0, buffer.accept(20, 1, false));
        assertEquals(100, buffer.storedUnits());
    }

    @Test
    void partialPacketRemainderIsNotStored() {
        // 100 / 15 = 6 whole packets (90 stored); the remaining 10 is not a whole packet.
        TestBuffer buffer = new TestBuffer(5, 10, 20, 100);
        assertEquals(6, buffer.accept(15, 10, false));
        assertEquals(90, buffer.storedUnits());
        assertEquals(0, buffer.accept(20, 1, false));
        assertEquals(90, buffer.storedUnits());
    }

    @Test
    void hasUnitsAndRemoveUnits() {
        TestBuffer buffer = new TestBuffer(5, 10, 20, 100);
        buffer.accept(10, 3, false);
        assertTrue(buffer.has(30));
        assertTrue(buffer.has(0));
        assertFalse(buffer.has(31));
        buffer.remove(10);
        assertEquals(20, buffer.storedUnits());
    }
}
