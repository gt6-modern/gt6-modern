// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.storage;

import java.util.List;

public final class MassStoragePartialPlan {
    private MassStoragePartialPlan() {}

    public record Plan(List<Long> counts, long remainderUnits) {
        public Plan(List<Long> counts, long remainderUnits) {
            this.counts = List.copyOf(counts);
            this.remainderUnits = remainderUnits;
        }
    }

    public static Plan plan(long units, List<Long> denominations) {
        if (units < 0) {
            throw new IllegalArgumentException("units must be >= 0");
        }
        int n = denominations.size();
        Long[] zeros = new Long[n];
        for (int i = 0; i < n; i++) {
            long d = denominations.get(i);
            if (d <= 0) {
                throw new IllegalArgumentException("denomination must be > 0");
            }
            zeros[i] = 0L;
        }
        if (n == 0) {
            return new Plan(List.of(), units);
        }

        long gcd = 0;
        for (int i = 0; i < n; i++) {
            gcd = gcd(gcd, denominations.get(i));
        }

        long total = units / gcd;
        int[] coins = new int[n];
        int minIndex = 0;
        int maxIndex = 0;
        for (int i = 0; i < n; i++) {
            coins[i] = Math.toIntExact(denominations.get(i) / gcd);
            if (coins[i] < coins[minIndex]) minIndex = i;
            if (coins[i] > coins[maxIndex]) maxIndex = i;
        }
        long min = coins[minIndex];
        long max = coins[maxIndex];

        long bound = min * max;
        long bulk = total > bound ? (total - bound) / max : 0L;
        long reduced = total - bulk * max;

        int reducedInt = Math.toIntExact(reduced);
        int[] prev = new int[reducedInt + 1];
        java.util.Arrays.fill(prev, -1);
        prev[0] = -2;
        for (int a = 1; a <= reducedInt; a++) {
            for (int i = 0; i < n; i++) {
                int c = coins[i];
                if (c > a) continue;
                if (prev[a - c] != -1) {
                    prev[a] = i;
                    break;
                }
            }
        }

        int best = reducedInt;
        while (best > 0 && prev[best] == -1) {
            best--;
        }

        long representedReduced = best;
        Long[] counts = zeros.clone();
        counts[maxIndex] += bulk;

        int cur = best;
        while (cur > 0) {
            int i = prev[cur];
            counts[i] += 1;
            cur -= coins[i];
        }

        long represented = (bulk * max + representedReduced) * gcd;
        if (represented > units) {
            throw new IllegalStateException("represented exceeds units");
        }
        long remainder = units - represented;
        return new Plan(java.util.Arrays.asList(counts), remainder);
    }

    private static long gcd(long a, long b) {
        while (b != 0) {
            long t = a % b;
            a = b;
            b = t;
        }
        return a;
    }
}
