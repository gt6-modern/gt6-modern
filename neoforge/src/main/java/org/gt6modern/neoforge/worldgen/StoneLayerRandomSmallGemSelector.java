// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.RandomSmallGemOres;

/**
 * Per-position deterministic candidate selector for the stone-layer
 * random-small-gem fallback. This substitutes legacy global {@code RNGSUS}
 * without advancing the worldgen feature's RNG stream.
 *
 * <p>The mixing family and constants match the stable seed/dimension/feature
 * scheduling used by the existing worldgen features; this variant mixes the
 * block position because the legacy fallback runs per block.</p>
 */
final class StoneLayerRandomSmallGemSelector implements RandomSmallGemOres.CandidateSelector {
    private static final long HASH_OFFSET = 0xcbf2_9ce4_8422_2325L;
    private static final long HASH_PRIME = 0x0000_0100_0000_01b3L;
    private static final long FEATURE_SALT = stableIdHash(
        "gt6modern:stone_layer_random_small_gems"
    );

    private final long worldSeed;

    StoneLayerRandomSmallGemSelector(long worldSeed) {
        this.worldSeed = worldSeed;
    }

    @Override
    public MaterialId select(int x, int y, int z) {
        long seed = mix64(worldSeed ^ FEATURE_SALT);
        seed = mix64(seed ^ (long) x * 0x632b_e59b_d9b4_e019L);
        seed = mix64(seed ^ (long) y * 0x94d0_49bb_1331_11ebL);
        seed = mix64(seed ^ (long) z * 0x9e37_79b9_7f4a_7c15L);
        int index = (int) Math.floorMod(seed, (long) RandomSmallGemOres.MATERIALS.size());
        return RandomSmallGemOres.MATERIALS.get(index);
    }

    private static long mix64(long value) {
        long mixed = value;
        mixed = (mixed ^ (mixed >>> 30)) * 0xbf58_476d_1ce4_e5b9L;
        mixed = (mixed ^ (mixed >>> 27)) * 0x94d0_49bb_1331_11ebL;
        return mixed ^ (mixed >>> 31);
    }

    private static long stableIdHash(String value) {
        long hash = HASH_OFFSET;
        for (int index = 0; index < value.length(); index++) {
            hash ^= value.charAt(index);
            hash *= HASH_PRIME;
        }
        return hash;
    }
}
