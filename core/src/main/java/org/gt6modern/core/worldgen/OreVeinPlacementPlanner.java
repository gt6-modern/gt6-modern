// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.registry.NamespacedId;

/** Pure, order-independent selection and footprint planning for large veins. */
public final class OreVeinPlacementPlanner {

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

    private static long identitySeed(
        long worldSeed,
        NamespacedId dimensionId,
        NamespacedId catalogId,
        OreVeinRegion region,
        int gridSpacingChunks
    ) {
        long seed = WorldgenHashing.mix64(worldSeed ^ WorldgenHashing.stableIdHash(dimensionId));
        seed = WorldgenHashing.mix64(
            seed ^ Long.rotateLeft(WorldgenHashing.stableIdHash(catalogId), 23)
        );
        seed = WorldgenHashing.mix64(seed ^ (long) gridSpacingChunks * 0xd6e8_feb8_6659_fd93L);
        seed = WorldgenHashing.mix64(seed ^ (long) region.x() * 0x632b_e59b_d9b4_e019L);
        return WorldgenHashing.mix64(seed ^ (long) region.z() * 0x9e37_79b9_7f4a_7c15L);
    }
}
