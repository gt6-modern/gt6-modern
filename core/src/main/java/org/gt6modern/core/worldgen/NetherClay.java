// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import java.util.Set;
import org.gt6modern.core.registry.NamespacedId;

/**
 * T127G-W-I3 (D101): the Nether red-clay registration (legacy
 * {@code WorldgenNetherClay}, Loader_Worldgen.java L599, {@code GEN_NETHER}).
 *
 * <p>Legacy semantics (WorldgenNetherClay.java L47-L56): a single
 * {@code NoiseGenerator} instance per world; for every column whose noise at
 * {@code (x, 42, z, 8)} equals zero, the blocks at the lava-surface band
 * ({@code WD.waterLevel+3 .. WD.waterLevel+2}) that are netherrack are
 * replaced by {@code BlocksGT.Diggables} meta 3 (red clay). Legacy
 * {@code WD.waterLevel} in the skyless Nether is 31 (WD.java L429-L430, the
 * D100 constant), so the band is y33..y34.</p>
 *
 * <p>The modern port replays the per-column noise-zero predicate
 * deterministically from the world seed (the legacy per-world NoiseGenerator
 * was itself world-seeded). The legacy noise is Worley/cellular
 * (NoiseGenerator.java L52-L87: nearest-cell distance with hashed
 * per-cell vectors), so the {@code get(x, 42, z, 8) == 0} zero bucket is
 * spatially clustered, not uniformly spread, and its true density is not
 * exactly 1/8 of columns. The port therefore deliberately does NOT claim
 * legacy density: it uses a stable uniform 1-in-8 column predicate so the
 * audit expected-count budget (probability x chunks) is well defined, and
 * the exact noise texture (including its clustered zero bucket) is not
 * byte-reproduced (no legacy NoiseGenerator is ported). Both points are
 * recorded as intentional differences in D101(a).</p>
 */
public final class NetherClay {
    public static final NamespacedId CATALOG_ID = NamespacedId.parse(
        "gt6modern:nether_clay_red"
    );

    /** BlocksGT.Diggables meta 3 modern target, distinct from the feature id. */
    public static final NamespacedId TARGET_BLOCK_ID = NamespacedId.parse(
        "gt6modern:red_clay"
    );

    /**
     * Legacy {@code get(x, 42, z, 8)} option count 8; the modern uniform
     * 1-in-8 column predicate is an audit-budget approximation, not a
     * legacy density claim (legacy zero bucket is Worley-clustered).
     */
    public static final int NOISE_FREQUENCY = 8;

    /** Lava-surface band (y33..y34) anchor from {@code WD.waterLevel} = 31. */
    public static final int LOWER_Y = NetherWorldgenSemantics.WATER_LEVEL + 2; // 33
    public static final int UPPER_Y = NetherWorldgenSemantics.WATER_LEVEL + 3; // 34

    private NetherClay() {
    }

    /**
     * Deterministic per-column clay predicate mirroring the legacy
     * {@code NoiseGenerator.get(x, 42, z, 8) == 0} zero-crossing, replayed as a
     * stable 1-in-{@link #NOISE_FREQUENCY} column selection from the world seed.
     */
    public static boolean columnHasClay(long worldSeed, int blockX, int blockZ) {
        return columnHash(worldSeed, blockX, blockZ) % NOISE_FREQUENCY == 0;
    }

    private static long columnHash(long worldSeed, int blockX, int blockZ) {
        long hash = 0xcbf2_9ce4_8422_2325L
            ^ Long.rotateLeft(worldSeed, 17)
            ^ (long) blockX * 0x632b_e59b_d9b4_e019L
            ^ (long) blockZ * 0x9e37_79b9_7f4a_7c15L;
        return mix64(hash);
    }

    private static long mix64(long value) {
        long mixed = value;
        mixed = (mixed ^ (mixed >>> 30)) * 0xbf58_476d_1ce4_e5b9L;
        mixed = (mixed ^ (mixed >>> 27)) * 0x94d0_49bb_1331_11ebL;
        return mixed ^ (mixed >>> 31);
    }
}
