// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

/**
 * Deterministic add-with-carry style RNG shared by the worldgen planners.
 * Verbatim merge of the previously duplicated private {@code StableRandom}
 * copies in {@link OreVeinPlacementPlanner} and
 * {@link SurfaceRockPlacementPlanner}; the draw sequence for any seed is
 * unchanged.
 */
final class StableRandom implements SurfaceRockPlacementPlanner.RollSource {
    private static final long GAMMA = 0x9e37_79b9_7f4a_7c15L;
    private long state;

    StableRandom(long seed) {
        state = seed;
    }

    long nextRaw() {
        state += GAMMA;
        return WorldgenHashing.mix64(state);
    }

    @Override
    public int nextInt(int bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("Random bound must be positive");
        }
        long mask = bound - 1L;
        long candidate = nextRaw() >>> 1;
        if ((bound & mask) == 0) {
            return (int) (candidate & mask);
        }
        long result = candidate % bound;
        while (candidate + mask - result < 0) {
            candidate = nextRaw() >>> 1;
            result = candidate % bound;
        }
        return Math.toIntExact(result);
    }

    long nextLong(long bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("Random bound must be positive");
        }
        long mask = bound - 1;
        long candidate = nextRaw() >>> 1;
        if ((bound & mask) == 0) {
            return candidate & mask;
        }
        long result = candidate % bound;
        while (candidate + mask - result < 0) {
            candidate = nextRaw() >>> 1;
            result = candidate % bound;
        }
        return result;
    }
}
