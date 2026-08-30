// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import org.gt6modern.core.registry.NamespacedId;

/**
 * T127G-W-I3 (D101): the Nether quartz scatter registration (legacy
 * {@code WorldgenNetherQuartz}, Loader_Worldgen.java L600, {@code GEN_NETHER}).
 *
 * <p>Legacy semantics (WorldgenNetherQuartz.java L47-L56): two independent
 * noise bands at {@code 40 + noise.get(x, 0|64, z, 200)}, where
 * {@code get(..., optionCount)} returns {@code 0..optionCount-1}
 * (NoiseGenerator.java L49-L51: {@code min(optionCount-1,
 * (noise+1)/2*optionCount)}) - i.e. y40..y239, an upward-only
 * {@code +0..199} offset from the y40 band anchor, never below it. At each
 * band column, if the block at that Y is netherrack it is replaced by
 * {@code BlocksGT.RockOres} meta 8 (Nether Quartz surface ore). The modern
 * port places the netherrack-hosted nether quartz ore block (the
 * single-block RockOres meta-8 equivalent, see D101), replaying the
 * two-band Y as a deterministic draw from the world seed.</p>
 */
public final class NetherQuartz {
    public static final NamespacedId CATALOG_ID = NamespacedId.parse(
        "gt6modern:nether_netherquartz"
    );

    /** Legacy {@code 40 + get(...,200)} band center. */
    public static final int BAND_CENTER_Y = 40;
    /** Legacy {@code get(..., 200)} option count: band Y = 40 + 0..199. */
    public static final int NOISE_FREQUENCY = 200;

    private NetherQuartz() {
    }

    /**
     * The two legacy band Y values (legacy {@code tY = 40 + get(x, 0, z, 200)}
     * and {@code 40 + get(x, 64, z, 200)}), replayed deterministically from
     * the world seed. Returns the two candidate Y coordinates for the column,
     * in legacy band order.
     */
    public static int[] bandYs(long worldSeed, int chunkX, int blockX, int blockZ) {
        return new int[] {
            bandY(worldSeed, chunkX, blockX, blockZ, 0),
            bandY(worldSeed, chunkX, blockX, blockZ, 64)
        };
    }

    private static int bandY(long worldSeed, int chunkX, int blockX, int blockZ, int salt) {
        long hash = 0xcbf2_9ce4_8422_2325L
            ^ Long.rotateLeft(worldSeed, 17)
            ^ (long) chunkX * 0x632b_e59b_d9b4_e019L
            ^ (long) blockX * 0x9e37_79b9_7f4a_7c15L
            ^ (long) blockZ * 0x8b9e_3779_b97f_4a1cL
            ^ (long) salt * 0x1b87_f4a7_c15d_9b40L;
        // Legacy get(x, 0|64, z, 200) returns 0..199 (NoiseGenerator.java
        // L49-L51: min(optionCount-1, (noise+1)/2*optionCount)); floorMod
        // keeps the band non-negative.
        long spread = Math.floorMod(mix64(hash), NOISE_FREQUENCY);
        return BAND_CENTER_Y + (int) spread;
    }

    private static long mix64(long value) {
        long mixed = value;
        mixed = (mixed ^ (mixed >>> 30)) * 0xbf58_476d_1ce4_e5b9L;
        mixed = (mixed ^ (mixed >>> 27)) * 0x94d0_49bb_1331_11ebL;
        return mixed ^ (mixed >>> 31);
    }
}
