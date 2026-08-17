// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.registry.NamespacedId;

/** Pure, order-independent selection and footprint planning for large veins. */
public final class OreVeinPlacementPlanner {
    private static final long HASH_OFFSET = 0xcbf2_9ce4_8422_2325L;
    private static final long HASH_PRIME = 0x0000_0100_0000_01b3L;

    private OreVeinPlacementPlanner() {
    }

    public static Optional<OreVeinPlacement> plan(
        long worldSeed,
        NamespacedId dimensionId,
        NamespacedId catalogId,
        OreVeinRegion region,
        OreVeinCatalog catalog,
        WorldgenLocation location,
        int gridSpacingChunks,
        int spawnX,
        int spawnZ
    ) {
        Objects.requireNonNull(dimensionId, "dimensionId");
        Objects.requireNonNull(catalogId, "catalogId");
        Objects.requireNonNull(region, "region");
        Objects.requireNonNull(catalog, "catalog");
        Objects.requireNonNull(location, "location");
        if (gridSpacingChunks <= 0) {
            throw new IllegalArgumentException("Grid spacing must be positive");
        }
        if (!dimensionId.equals(location.dimensionId())) {
            throw new IllegalArgumentException(
                "Planner dimension must match the adapted worldgen location"
            );
        }

        long totalWeight = catalog.defaultSelectionWeight(location);
        if (totalWeight == 0) {
            return Optional.empty();
        }

        long identitySeed = identitySeed(
            worldSeed,
            dimensionId,
            catalogId,
            region,
            gridSpacingChunks
        );
        StableRandom random = new StableRandom(identitySeed);
        OreVeinDefinition definition;
        try {
            definition = catalog.selectDefault(location, random.nextLong(totalWeight));
        } catch (NoSuchElementException exception) {
            return Optional.empty();
        }

        int originX = region.originBlockX(gridSpacingChunks);
        int originZ = region.originBlockZ(gridSpacingChunks);
        int distance = definition.minimumDistanceFromSpawnBlocks();
        if (distance > 0
            && Math.abs((long) originX - spawnX) <= distance
            && Math.abs((long) originZ - spawnZ) <= distance) {
            return Optional.empty();
        }

        OreVeinHeightRange height = definition.heightRange();
        long baseYChoices = (long) height.baseYUpperBoundExclusive()
            - height.minimumBaseYInclusive();
        int baseY = Math.toIntExact(
            (long) height.minimumBaseYInclusive() + random.nextLong(baseYChoices)
        );
        int size = definition.horizontalSizeBlocks();
        int minimumX = Math.subtractExact(originX, random.nextInt(size));
        int maximumX = Math.addExact(Math.addExact(originX, 16), random.nextInt(size));
        int minimumZ = Math.subtractExact(originZ, random.nextInt(size));
        int maximumZ = Math.addExact(Math.addExact(originZ, 16), random.nextInt(size));

        return Optional.of(new OreVeinPlacement(
            region,
            definition,
            identitySeed,
            baseY,
            minimumX,
            maximumX,
            minimumZ,
            maximumZ
        ));
    }

    static long mix64(long value) {
        long mixed = value;
        mixed = (mixed ^ (mixed >>> 30)) * 0xbf58_476d_1ce4_e5b9L;
        mixed = (mixed ^ (mixed >>> 27)) * 0x94d0_49bb_1331_11ebL;
        return mixed ^ (mixed >>> 31);
    }

    private static long identitySeed(
        long worldSeed,
        NamespacedId dimensionId,
        NamespacedId catalogId,
        OreVeinRegion region,
        int gridSpacingChunks
    ) {
        long seed = mix64(worldSeed ^ stableIdHash(dimensionId));
        seed = mix64(seed ^ Long.rotateLeft(stableIdHash(catalogId), 23));
        seed = mix64(seed ^ (long) gridSpacingChunks * 0xd6e8_feb8_6659_fd93L);
        seed = mix64(seed ^ (long) region.x() * 0x632b_e59b_d9b4_e019L);
        return mix64(seed ^ (long) region.z() * 0x9e37_79b9_7f4a_7c15L);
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

    private static final class StableRandom {
        private static final long GAMMA = 0x9e37_79b9_7f4a_7c15L;
        private long state;

        private StableRandom(long seed) {
            state = seed;
        }

        private long nextRaw() {
            state += GAMMA;
            return mix64(state);
        }

        private int nextInt(int bound) {
            return Math.toIntExact(nextLong(bound));
        }

        private long nextLong(long bound) {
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
}
