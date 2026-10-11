// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

class MassStorageStateTest {

    @Test
    void freshInsertSimulateExecuteAndModeReset() {
        MassStorageState<String> s = new MassStorageState<>(10);
        assertEquals(4, s.insert("dust", 72, 4, false, true));
        assertEquals(0, s.snapshot().wholeCount());
        assertEquals(4, s.insert("dust", 72, 4, false, false));
        assertEquals(0, s.insert("stone", 0, 3, false, false));
        assertEquals(4, s.extract(4, false));
        assertEquals("dust", s.filter());
        assertEquals(0, s.mode());
        s.setMode(MassStorageState.MODE_RESET_FILTER);
        assertNull(s.filter());
    }

    @Test
    void pendingConversionRetainsIdentity() {
        MassStorageState<String> s = new MassStorageState<>(10);
        s.insert("dust", 72, 9, false, false);
        assertEquals(64, s.insert("block", 648, 64, true, false));
        assertEquals(10, s.wholeCount());
        assertEquals(41400, s.partialUnits());
        assertEquals(575 * 72, s.partialUnits());
        assertEquals("dust", s.filter());
        assertEquals(0, s.insert("block", 648, 64, true, false));
        assertEquals(10, s.extract(10, false));
        assertEquals(0, s.wholeCount());
        assertEquals(41400, s.partialUnits());
        assertEquals("dust", s.filter());
        assertEquals(10, s.normalize());
        assertEquals(40680, s.partialUnits());
    }

    @Test
    void fractionsAndResetFiltering() {
        MassStorageState<String> s = new MassStorageState<>(10);
        s.setMode(MassStorageState.MODE_RESET_FILTER);
        s.insert("dust", 72, 1, false, false);
        s.insert("tiny", 8, 1, true, false);
        assertEquals(1, s.extract(1, false));
        assertEquals(0, s.wholeCount());
        assertEquals(8, s.partialUnits());
        assertEquals("dust", s.filter());
        s.insert("tiny", 8, 8, true, false);
        assertEquals(1, s.wholeCount());
        assertEquals(0, s.partialUnits());
        assertEquals(1, s.extract(1, false));
        assertNull(s.filter());
    }

    @Test
    void capacityHeadroomOverflowAndOutput() {
        MassStorageState<String> s = new MassStorageState<>(10);
        assertEquals(10, s.maxContent());
        s.setMode(MassStorageState.MODE_OVERFLOW);
        assertEquals(266, s.maxContent());
        assertEquals(266, s.insert("any", 0, 300, false, false));
        s.setMode(0);
        assertEquals(266, s.wholeCount());
        assertEquals(10, s.maxContent());

        MassStorageState.Snapshot<String> snap = s.snapshot();
        MassStorageState<String> restored = new MassStorageState<>(10);
        restored.restore(snap);
        assertEquals(266, restored.wholeCount());

        assertEquals(0, s.outputLimit(64));
        s.setMode(MassStorageState.MODE_AUTO_OUTPUT);
        assertEquals(64, s.outputLimit(64));
        s.setMode(MassStorageState.MODE_OVERFLOW);
        assertEquals(64, s.outputLimit(64));
        s.setMode(MassStorageState.MODE_SEALED);
        assertEquals(0, s.outputLimit(64));
        assertEquals(0, s.insert("any", 0, 1, false, false));
        assertEquals(0, s.extract(1, false));
        assertTrue(!s.canInsertFromBottom());
    }

    @Test
    void malformedRestoreIsAtomic() {
        MassStorageState<String> s = new MassStorageState<>(10);
        s.insert("dust", 72, 1, false, false);
        MassStorageState.Snapshot<String> good = s.snapshot();
        assertThrows(IllegalArgumentException.class, () -> s.restore(
                new MassStorageState.Snapshot<>(2, 10, "dust", 72, 1, 0, 0)));
        assertEquals(good, s.snapshot());
        assertThrows(IllegalArgumentException.class, () -> s.restore(
                new MassStorageState.Snapshot<>(1, 11, "dust", 72, 1, 0, 0)));
        assertEquals(good, s.snapshot());
        assertThrows(IllegalArgumentException.class, () -> s.restore(
                new MassStorageState.Snapshot<>(1, 10, "dust", 72, 267, 0, 0)));
        assertEquals(good, s.snapshot());
        assertThrows(IllegalArgumentException.class, () -> s.restore(
                new MassStorageState.Snapshot<>(1, 10, "dust", 72, 1, -1, 0)));
        assertEquals(good, s.snapshot());
        assertThrows(IllegalArgumentException.class, () -> s.restore(
                new MassStorageState.Snapshot<>(1, 10, null, 0, 1, 0, 0)));
        assertEquals(good, s.snapshot());
        assertThrows(IllegalArgumentException.class, () -> s.restore(
                new MassStorageState.Snapshot<>(1, 10, "dust", 0, 0, 1, 0)));
        assertEquals(good, s.snapshot());
    }

    @Test
    void checkedOverflowRejectsRequest() {
        MassStorageState<String> s = new MassStorageState<>(10);
        s.insert("dust", 72, 1, false, false);
        MassStorageState.Snapshot<String> before = s.snapshot();
        assertEquals(0, s.insert("other", Long.MAX_VALUE, 2, true, false));
        assertEquals(before, s.snapshot());
    }

    @Test
    void randomizedConservation() {
        MassStorageState<String> s = new MassStorageState<>(20);
        s.setMode(MassStorageState.MODE_OVERFLOW);
        s.insert("dust", 72, 1, false, false);
        long balance = 72L;
        Random r = new Random(4);
        for (int i = 0; i < 200; i++) {
            int op = r.nextInt(3);
            if (op == 0) {
                int c = r.nextInt(9) + 1;
                balance += 72L * s.insert("dust", 72, c, false, false);
            } else if (op == 1) {
                int c = r.nextInt(9) + 1;
                balance += 8L * s.insert("tiny", 8, c, true, false);
            } else if (op == 2) {
                int c = r.nextInt(9) + 1;
                balance += 648L * s.insert("block", 648, c, true, false);
            }
            int taken = s.extract(r.nextInt(9) + 1, false);
            balance -= 72L * taken;
            if (i % 7 == 0) {
                s.normalize();
            }
            if (i % 11 == 0) {
                MassStorageState.Snapshot<String> snap = s.snapshot();
                MassStorageState<String> other = new MassStorageState<>(20);
                other.restore(snap);
                s.restore(other.snapshot());
            }
            assertEquals(balance, 72L * s.wholeCount() + s.partialUnits());
            assertEquals("dust", s.filter());
        }
    }
}
