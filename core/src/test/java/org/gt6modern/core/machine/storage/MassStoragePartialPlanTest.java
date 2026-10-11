// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.storage;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MassStoragePartialPlanTest {
    private static final List<Long> INGOTS = List.of(36L, 24L, 9L, 4L);

    private static long sum(List<Long> denoms, MassStoragePartialPlan.Plan p) {
        long s = 0;
        for (int i = 0; i < denoms.size(); i++) {
            s += denoms.get(i) * p.counts().get(i);
        }
        return s;
    }

    @Test void remaindersMirrorSource() {
        assertEquals(1, MassStoragePartialPlan.plan(1, INGOTS).remainderUnits());
        var p37 = MassStoragePartialPlan.plan(37, INGOTS);
        assertEquals(0, p37.remainderUnits());
        assertEquals(37, sum(INGOTS, p37));
        assertEquals(0, MassStoragePartialPlan.plan(13, INGOTS).remainderUnits());
        assertEquals(0, MassStoragePartialPlan.plan(12, INGOTS).remainderUnits());
    }

    @Test void dustAllAmounts() {
        List<Long> d = List.of(648L, 72L, 18L, 8L, 1L);
        for (long a = 0; a <= 720; a++) {
            var p = MassStoragePartialPlan.plan(a, d);
            assertEquals(0, p.remainderUnits(), "a=" + a);
            assertEquals(a, sum(d, p), "a=" + a);
        }
    }

    @Test void bigIntWithIngots() {
        long a = 1_000_000_037L;
        var p = MassStoragePartialPlan.plan(a, INGOTS);
        assertEquals(0, p.remainderUnits());
        assertEquals(a, sum(INGOTS, p));
    }

    @Test void arbitraryDenominationOrder() {
        var p = MassStoragePartialPlan.plan(37, List.of(4L, 9L, 24L, 36L));
        assertEquals(0, p.remainderUnits());
        assertEquals(37, sum(List.of(4L, 9L, 24L, 36L), p));
    }

    @Test void emptyDenomsLeavesAll() {
        var p = MassStoragePartialPlan.plan(7, List.of());
        assertTrue(p.counts().isEmpty());
        assertEquals(7, p.remainderUnits());
    }

    @Test void invalidInputsThrow() {
        assertThrows(IllegalArgumentException.class, () -> MassStoragePartialPlan.plan(-1, INGOTS));
        assertThrows(IllegalArgumentException.class, () -> MassStoragePartialPlan.plan(5, List.of(0L)));
    }

    @Test void bruteForceOracle() {
        boolean[] reachable = new boolean[1001];
        reachable[0] = true;
        for (int n = 1; n <= 1000; n++) {
            for (long c : INGOTS) {
                if (n >= c && reachable[(int) (n - c)]) { reachable[n] = true; break; }
            }
        }
        for (int n = 0; n <= 1000; n++) {
            int largest = n;
            while (largest > 0 && !reachable[largest]) largest--;
            var p = MassStoragePartialPlan.plan(n, INGOTS);
            assertEquals(n - largest, p.remainderUnits(), "n=" + n);
            assertEquals(n, sum(INGOTS, p) + p.remainderUnits(), "n=" + n);
        }
    }
}
