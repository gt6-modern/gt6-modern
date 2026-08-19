// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.List;

/** Stable grid-cell identity used by one large-vein candidate. */
public record OreVeinRegion(int x, int z) implements Comparable<OreVeinRegion> {
    public static final int LEGACY_GRID_SPACING_CHUNKS = 3;

    public int originChunkX(int gridSpacingChunks) {
        return originChunk(x, gridSpacingChunks);
    }

    public int originChunkZ(int gridSpacingChunks) {
        return originChunk(z, gridSpacingChunks);
    }

    public int originBlockX(int gridSpacingChunks) {
        return Math.multiplyExact(originChunkX(gridSpacingChunks), 16);
    }

    public int originBlockZ(int gridSpacingChunks) {
        return Math.multiplyExact(originChunkZ(gridSpacingChunks), 16);
    }

    /**
     * Finds every candidate whose maximum possible footprint can touch a chunk.
     * The returned order is stable and does not depend on chunk generation order.
     */
    public static List<OreVeinRegion> candidatesIntersectingChunk(
        int chunkX,
        int chunkZ,
        int maximumHorizontalSizeBlocks,
        int gridSpacingChunks
    ) {
        if (maximumHorizontalSizeBlocks <= 0) {
            throw new IllegalArgumentException("Maximum horizontal size must be positive");
        }
        validateGridSpacing(gridSpacingChunks);

        int radiusChunks = Math.floorDiv(maximumHorizontalSizeBlocks - 1, 16) + 1;
        int originChunkOffset = Math.floorDiv(gridSpacingChunks, 2);
        List<OreVeinRegion> candidates = new ArrayList<>();
        for (long candidateChunkX = (long) chunkX - radiusChunks;
             candidateChunkX <= (long) chunkX + radiusChunks;
             candidateChunkX++) {
            if (Math.floorMod(candidateChunkX, gridSpacingChunks) != originChunkOffset) {
                continue;
            }
            for (long candidateChunkZ = (long) chunkZ - radiusChunks;
                 candidateChunkZ <= (long) chunkZ + radiusChunks;
                 candidateChunkZ++) {
                if (Math.floorMod(candidateChunkZ, gridSpacingChunks)
                    != originChunkOffset) {
                    continue;
                }
                long regionX = Math.floorDiv(
                    candidateChunkX - originChunkOffset,
                    gridSpacingChunks
                );
                long regionZ = Math.floorDiv(
                    candidateChunkZ - originChunkOffset,
                    gridSpacingChunks
                );
                candidates.add(new OreVeinRegion(
                    Math.toIntExact(regionX),
                    Math.toIntExact(regionZ)
                ));
            }
        }
        return List.copyOf(candidates);
    }

    @Override
    public int compareTo(OreVeinRegion other) {
        int xOrder = Integer.compare(x, other.x);
        return xOrder != 0 ? xOrder : Integer.compare(z, other.z);
    }

    private static int originChunk(int regionCoordinate, int gridSpacingChunks) {
        validateGridSpacing(gridSpacingChunks);
        return Math.toIntExact(
            (long) regionCoordinate * gridSpacingChunks + Math.floorDiv(gridSpacingChunks, 2)
        );
    }

    private static void validateGridSpacing(int gridSpacingChunks) {
        if (gridSpacingChunks <= 0) {
            throw new IllegalArgumentException("Grid spacing must be positive");
        }
    }
}
