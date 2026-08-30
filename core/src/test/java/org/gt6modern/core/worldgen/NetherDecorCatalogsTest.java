// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

/**
 * T127G-W-I3a (D101): value locks for the three Nether decoration
 * registrations (Loader_Worldgen.java L599/L600/L797).
 */
class NetherDecorCatalogsTest {
    @Test
    void redClayBandAndFrequencyAreLocked() {
        // Legacy WorldgenNetherClay L36-L37: waterLevel+3 .. waterLevel+2
        // with WD.waterLevel = 31 (D100).
        assertEquals(33, NetherClay.LOWER_Y);
        assertEquals(34, NetherClay.UPPER_Y);
        // Legacy noise.get(x, 42, z, 8): option count 8; the modern uniform
        // 1-in-8 predicate is an audit-budget approximation (legacy zero
        // bucket is Worley-clustered, see NetherClay / D101(a)).
        assertEquals(8, NetherClay.NOISE_FREQUENCY);
        assertEquals("gt6modern:nether_clay_red", NetherClay.CATALOG_ID.toString());
        assertEquals("gt6modern:red_clay", NetherClay.TARGET_BLOCK_ID.toString());
        // The stable column predicate is deterministic: the same world seed
        // and column always resolve the same way (replaces the former
        // x != x tautology, which could never fail).
        assertTrue(NetherClay.columnHasClay(42L, 0, 0) == NetherClay.columnHasClay(42L, 0, 0));
        // Fixed-value lock: seed 42, column (0, 0) and column (1, 0) are
        // both non-clay under the stable hash (verified against the
        // production mix64/FNV column hash).
        assertFalse(NetherClay.columnHasClay(42L, 0, 0));
        assertFalse(NetherClay.columnHasClay(42L, 1, 0));
        int hits = 0;
        for (int x = 0; x < 400; x++) {
            for (int z = 0; z < 400; z++) {
                if (NetherClay.columnHasClay(42L, x, z)) {
                    hits++;
                }
            }
        }
        // 160k columns at 1/8 -> [18k, 22k] (generous but real lock).
        assertTrue(hits > 18_000 && hits < 22_000, "hits=" + hits);
    }

    @Test
    void quartzBandsStayInLegacyRange() {
        // Legacy WorldgenNetherQuartz L39-L44: tY = 40 + get(x, 0|64, z, 200)
        // with get returning 0..199 (NoiseGenerator L49-L51) -> 40..239.
        for (int i = 0; i < 1_000; i++) {
            int[] ys = NetherQuartz.bandYs(12345L, i, i * 7, i * 13);
            assertEquals(2, ys.length);
            for (int y : ys) {
                assertTrue(y >= 40 && y <= 239, "y=" + y);
            }
            // Deterministic replay.
            assertTrue(Arrays.equals(ys, NetherQuartz.bandYs(12345L, i, i * 7, i * 13)));
        }
    }

    @Test
    void lavaSpringValuesAreVerbatim() {
        // Loader_Worldgen.java L797: nether.fluid.lava, T, Blocks.lava, 0,
        // 100, 1, FL.Lava.make(500), GEN_NETHER.
        assertEquals(1, NetherLavaSprings.springs().size());
        FluidSpringDefinition lava = NetherLavaSprings.springs().get(0);
        assertEquals("nether.fluid.lava", lava.springId());
        assertEquals(100, lava.probability());
        assertEquals(new org.gt6modern.core.fluid.FluidId("minecraft", "lava"), lava.springFluid());
        assertEquals(500, lava.springFluidAmountMb());
        assertEquals(1, lava.indicatorType());
        assertEquals("minecraft", lava.bodyBlock().namespace());
        assertEquals("lava", lava.bodyBlock().path());
    }
}
