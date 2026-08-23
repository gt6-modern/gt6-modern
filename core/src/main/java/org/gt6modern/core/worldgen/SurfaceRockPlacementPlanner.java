// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import org.gt6modern.core.registry.NamespacedId;

/** Pure replay of the legacy surface-rock candidate, gate and payload draw order. */
public final class SurfaceRockPlacementPlanner {
    private static final long HASH_OFFSET = 0xcbf2_9ce4_8422_2325L;
    private static final long HASH_PRIME = 0x0000_0100_0000_01b3L;
    private static final long FEATURE_SALT = 0x572f_e3bd_23c1_9a47L;

    private SurfaceRockPlacementPlanner() {
    }

    public static List<SurfaceRockPlacement> plan(
        long worldSeed,
        NamespacedId dimensionId,
        int chunkX,
        int chunkZ,
        SurfaceRockDefinition definition,
        SurfaceProbe probe
    ) {
        Objects.requireNonNull(dimensionId, "dimensionId");
        Objects.requireNonNull(definition, "definition");
        long seed = identitySeed(worldSeed, dimensionId, definition.id(), chunkX, chunkZ);
        return plan(chunkX, chunkZ, definition, new StableRandom(seed), probe);
    }

    static List<SurfaceRockPlacement> plan(
        int chunkX,
        int chunkZ,
        SurfaceRockDefinition definition,
        RollSource random,
        SurfaceProbe probe
    ) {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(probe, "probe");
        boolean[][] targets = new boolean[16][16];
        for (int index = 0; index < definition.amount(); index++) {
            targets[random.nextInt(16)][random.nextInt(16)] = true;
        }

        int minimumX = Math.multiplyExact(chunkX, 16);
        int minimumZ = Math.multiplyExact(chunkZ, 16);
        List<SurfaceRockPlacement> placements = new ArrayList<>(definition.amount());
        for (int localX = 0; localX < 16; localX++) {
            for (int localZ = 0; localZ < 16; localZ++) {
                if (!targets[localX][localZ]
                    || random.nextInt(definition.probability()) != 0) {
                    continue;
                }
                int x = Math.addExact(minimumX, localX);
                int z = Math.addExact(minimumZ, localZ);
                OptionalInt placementY = Objects.requireNonNull(
                    probe.placementY(x, z),
                    "Surface probe result"
                );
                if (placementY.isEmpty()) {
                    continue;
                }
                placements.add(new SurfaceRockPlacement(
                    x,
                    placementY.getAsInt(),
                    z,
                    selectPayload(definition.amount(), random)
                ));
            }
        }
        return List.copyOf(placements);
    }

    static SurfaceRockPayload selectPayload(int amount, RollSource random) {
        if (amount < 1 || amount > SurfaceRockDefinition.MAX_AMOUNT) {
            throw new IllegalArgumentException(
                "Surface-rock amount must be between one and "
                    + SurfaceRockDefinition.MAX_AMOUNT
            );
        }
        Objects.requireNonNull(random, "random");
        if (random.nextInt(amount) != 0) {
            return SurfaceRockPayload.STONE_ROCK;
        }
        if (random.nextInt(12) != 0) {
            return SurfaceRockPayload.FLINT;
        }
        return random.nextInt(4) == 0
            ? SurfaceRockPayload.METEORIC_IRON_RAW_ORE
            : SurfaceRockPayload.METEORIC_IRON_ROCK;
    }

    static long identitySeed(
        long worldSeed,
        NamespacedId dimensionId,
        NamespacedId definitionId,
        int chunkX,
        int chunkZ
    ) {
        long seed = mix64(worldSeed ^ FEATURE_SALT ^ stableIdHash(dimensionId));
        seed = mix64(seed ^ Long.rotateLeft(stableIdHash(definitionId), 23));
        seed = mix64(seed ^ (long) chunkX * 0x632b_e59b_d9b4_e019L);
        return mix64(seed ^ (long) chunkZ * 0x9e37_79b9_7f4a_7c15L);
    }

    static long mix64(long value) {
        long mixed = value;
        mixed = (mixed ^ (mixed >>> 30)) * 0xbf58_476d_1ce4_e5b9L;
        mixed = (mixed ^ (mixed >>> 27)) * 0x94d0_49bb_1331_11ebL;
        return mixed ^ (mixed >>> 31);
    }

    private static long stableIdHash(NamespacedId id) {
        long hash = HASH_OFFSET;
        String value = id.toString();
        for (int index = 0; index < value.length(); index++) {
            hash ^= value.charAt(index);
            hash *= HASH_PRIME;
        }
        return hash;
    }

    @FunctionalInterface
    public interface SurfaceProbe {
        OptionalInt placementY(int blockX, int blockZ);
    }

    @FunctionalInterface
    interface RollSource {
        int nextInt(int bound);
    }

    private static final class StableRandom implements RollSource {
        private static final long GAMMA = 0x9e37_79b9_7f4a_7c15L;
        private long state;

        private StableRandom(long seed) {
            state = seed;
        }

        @Override
        public int nextInt(int bound) {
            if (bound <= 0) {
                throw new IllegalArgumentException("Random bound must be positive");
            }
            long mask = bound - 1L;
            long candidate = nextRaw() >>> 1;
            if ((bound & mask) == 0) {
                return (int)(candidate & mask);
            }
            long result = candidate % bound;
            while (candidate + mask - result < 0) {
                candidate = nextRaw() >>> 1;
                result = candidate % bound;
            }
            return Math.toIntExact(result);
        }

        private long nextRaw() {
            state += GAMMA;
            return mix64(state);
        }
    }
}
