// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.audit;

/** Inclusive chunk bounds plus the signed half-open build-height interval. */
public record WorldgenAuditBounds(
    int minimumChunkX,
    int maximumChunkX,
    int minimumChunkZ,
    int maximumChunkZ,
    int minimumBuildY,
    int maximumBuildYExclusive
) {
    public static final int MAXIMUM_CHUNKS = 1024;

    public WorldgenAuditBounds {
        if (minimumChunkX > maximumChunkX || minimumChunkZ > maximumChunkZ) {
            throw new IllegalArgumentException("Worldgen audit chunk bounds are inverted");
        }
        if (minimumBuildY >= maximumBuildYExclusive) {
            throw new IllegalArgumentException("Worldgen audit build-height range is empty");
        }
        long width = (long) maximumChunkX - minimumChunkX + 1;
        long depth = (long) maximumChunkZ - minimumChunkZ + 1;
        long chunks = Math.multiplyExact(width, depth);
        if (chunks > MAXIMUM_CHUNKS) {
            throw new IllegalArgumentException(
                "Worldgen audit exceeds the " + MAXIMUM_CHUNKS + " chunk safety limit"
            );
        }
    }

    public int chunkCount() {
        long width = (long) maximumChunkX - minimumChunkX + 1;
        long depth = (long) maximumChunkZ - minimumChunkZ + 1;
        return Math.toIntExact(Math.multiplyExact(width, depth));
    }

    public boolean containsBlock(int x, int y, int z) {
        return Math.floorDiv(x, 16) >= minimumChunkX
            && Math.floorDiv(x, 16) <= maximumChunkX
            && Math.floorDiv(z, 16) >= minimumChunkZ
            && Math.floorDiv(z, 16) <= maximumChunkZ
            && y >= minimumBuildY
            && y < maximumBuildYExclusive;
    }
}
