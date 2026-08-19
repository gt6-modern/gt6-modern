// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen.audit;

/** One bounded chunk-generation and scan timing sample. */
public record WorldgenChunkTiming(
    int chunkX,
    int chunkZ,
    long generationNanos,
    long scanNanos
) implements Comparable<WorldgenChunkTiming> {
    public WorldgenChunkTiming {
        if (generationNanos < 0 || scanNanos < 0) {
            throw new IllegalArgumentException("Worldgen audit timings must not be negative");
        }
    }

    public long totalNanos() {
        return Math.addExact(generationNanos, scanNanos);
    }

    @Override
    public int compareTo(WorldgenChunkTiming other) {
        int xOrder = Integer.compare(chunkX, other.chunkX);
        return xOrder != 0 ? xOrder : Integer.compare(chunkZ, other.chunkZ);
    }
}
