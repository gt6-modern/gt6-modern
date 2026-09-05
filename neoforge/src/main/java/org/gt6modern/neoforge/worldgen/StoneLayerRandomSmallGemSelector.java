// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.worldgen.RandomSmallGemOres;
import org.gt6modern.core.worldgen.WorldgenHashing;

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
    private static final long FEATURE_SALT = WorldgenHashing.stableIdHash(
        "gt6modern:stone_layer_random_small_gems"
    );

    private final long worldSeed;

    StoneLayerRandomSmallGemSelector(long worldSeed) {
        this.worldSeed = worldSeed;
    }

    @Override
    public MaterialId select(int x, int y, int z) {
        long seed = WorldgenHashing.mix64(worldSeed ^ FEATURE_SALT);
        seed = WorldgenHashing.mix64(seed ^ (long) x * 0x632b_e59b_d9b4_e019L);
        seed = WorldgenHashing.mix64(seed ^ (long) y * 0x94d0_49bb_1331_11ebL);
        seed = WorldgenHashing.mix64(seed ^ (long) z * 0x9e37_79b9_7f4a_7c15L);
        int index = (int) Math.floorMod(seed, (long) RandomSmallGemOres.MATERIALS.size());
        return RandomSmallGemOres.MATERIALS.get(index);
    }
}
