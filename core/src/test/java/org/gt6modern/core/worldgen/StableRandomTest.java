// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Direct coverage for {@link StableRandom}, the deterministic RNG both worldgen planners share.
 * The exact draw sequence is pinned: changing these constants would shift worldgen placement, so
 * this test is the intended tripwire for that class of change. */
class StableRandomTest {
    @Test
    void pinsDrawSequenceForSeedZero() {
        StableRandom random = new StableRandom(0);
        assertEquals(0xE220A8397B1DCDAFL, random.nextRaw());
        assertEquals(0x6E789E6AA1B965F4L, random.nextRaw());
        assertEquals(0x06C45D188009454FL, random.nextRaw());
        assertEquals(0xF88BB8A8724C81ECL, random.nextRaw());
    }

    @Test
    void pinsDrawSequenceForSeedFortyTwo() {
        StableRandom random = new StableRandom(42);
        assertEquals(0xBDD732262FEB6E95L, random.nextRaw());
        assertEquals(0x28EFE333B266F103L, random.nextRaw());
        assertEquals(0x47526757130F9F52L, random.nextRaw());
        assertEquals(0x581CE1FF0E4AE394L, random.nextRaw());
    }

    @Test
    void sameSeedProducesIdenticalSequence() {
        StableRandom a = new StableRandom(7);
        StableRandom b = new StableRandom(7);
        for (int i = 0; i < 10; i++) {
            assertEquals(a.nextRaw(), b.nextRaw());
        }
    }

    @Test
    void differentSeedsDiverge() {
        assertNotEquals(new StableRandom(1).nextRaw(), new StableRandom(2).nextRaw());
    }

    @Test
    void nextIntStaysWithinAPositiveBound() {
        for (int bound : new int[] { 1, 2, 3, 10, 16, Integer.MAX_VALUE }) {
            StableRandom random = new StableRandom(12345);
            for (int i = 0; i < 50; i++) {
                int value = random.nextInt(bound);
                assertTrue(value >= 0 && value < bound, "bound=" + bound + " value=" + value);
            }
        }
    }

    @Test
    void nextIntRejectsNonPositiveBound() {
        StableRandom random = new StableRandom(1);
        assertThrows(IllegalArgumentException.class, () -> random.nextInt(0));
        assertThrows(IllegalArgumentException.class, () -> random.nextInt(-5));
    }

    @Test
    void nextLongStaysWithinAPositiveBound() {
        for (long bound : new long[] { 1L, 2L, 10L, 16L, Long.MAX_VALUE }) {
            StableRandom random = new StableRandom(999);
            for (int i = 0; i < 50; i++) {
                long value = random.nextLong(bound);
                assertTrue(value >= 0 && value < bound, "bound=" + bound + " value=" + value);
            }
        }
    }

    @Test
    void nextLongRejectsNonPositiveBound() {
        StableRandom random = new StableRandom(1);
        assertThrows(IllegalArgumentException.class, () -> random.nextLong(0));
        assertThrows(IllegalArgumentException.class, () -> random.nextLong(-3));
    }

    @Test
    void boundOneIsAlwaysZero() {
        StableRandom random = new StableRandom(5);
        assertEquals(0, random.nextInt(1));
        assertEquals(0L, random.nextLong(1));
    }
}
