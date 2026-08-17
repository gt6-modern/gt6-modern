// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.material.MaterialId;

/** Deterministic identity, footprint and ordered material attempts for one vein. */
public record OreVeinPlacement(
    OreVeinRegion region,
    OreVeinDefinition definition,
    long identitySeed,
    int baseY,
    int minimumX,
    int maximumX,
    int minimumZ,
    int maximumZ
) {
    private static final long BOTTOM_SALT = 0x0b2c_7a41_d16e_4a91L;
    private static final long TOP_SALT = 0x4dc9_e37b_82f1_650dL;
    private static final long BETWEEN_SALT = 0x797a_9f42_11bc_7737L;
    private static final long SPREAD_SALT = 0x6fe3_53a5_2a54_9b4fL;

    public OreVeinPlacement {
        Objects.requireNonNull(region, "region");
        Objects.requireNonNull(definition, "definition");
        if (minimumX > maximumX || minimumZ > maximumZ) {
            throw new IllegalArgumentException("Ore-vein footprint bounds are inverted");
        }
        if (!definition.heightRange().containsGeneratedLayerY(baseY - 1)
            || !definition.heightRange().containsGeneratedLayerY(baseY + 5)) {
            throw new IllegalArgumentException("Ore-vein base Y escapes its layer bounds");
        }
    }

    public boolean intersectsChunk(int chunkX, int chunkZ) {
        int chunkMinimumX = Math.multiplyExact(chunkX, 16);
        int chunkMinimumZ = Math.multiplyExact(chunkZ, 16);
        int chunkMaximumX = Math.addExact(chunkMinimumX, 15);
        int chunkMaximumZ = Math.addExact(chunkMinimumZ, 15);
        return minimumX <= chunkMaximumX && maximumX >= chunkMinimumX
            && minimumZ <= chunkMaximumZ && maximumZ >= chunkMinimumZ;
    }

    /**
     * Replays the legacy bottom/top/between/spread pass order, clipped to one
     * current chunk and to the supplied modern build-height interval.
     */
    public void forEachAttemptInChunk(
        int chunkX,
        int chunkZ,
        int minimumBuildYInclusive,
        int maximumBuildYExclusive,
        OreVeinBlockConsumer consumer
    ) {
        Objects.requireNonNull(consumer, "consumer");
        if (minimumBuildYInclusive >= maximumBuildYExclusive) {
            throw new IllegalArgumentException("Build-height interval must not be empty");
        }

        int chunkMinimumX = Math.multiplyExact(chunkX, 16);
        int chunkMinimumZ = Math.multiplyExact(chunkZ, 16);
        int startX = Math.max(minimumX, chunkMinimumX);
        int endX = Math.min(maximumX, Math.addExact(chunkMinimumX, 15));
        int startZ = Math.max(minimumZ, chunkMinimumZ);
        int endZ = Math.min(maximumZ, Math.addExact(chunkMinimumZ, 15));
        if (startX > endX || startZ > endZ) {
            return;
        }

        OreVeinMaterials materials = definition.materials();
        for (int x = startX; x <= endX; x++) {
            for (int z = startZ; z <= endZ; z++) {
                emitThreeLayers(
                    materials.bottom(),
                    x,
                    z,
                    baseY - 1,
                    BOTTOM_SALT,
                    minimumBuildYInclusive,
                    maximumBuildYExclusive,
                    consumer
                );
                emitThreeLayers(
                    materials.top(),
                    x,
                    z,
                    baseY + 3,
                    TOP_SALT,
                    minimumBuildYInclusive,
                    maximumBuildYExclusive,
                    consumer
                );
                if (materials.between().isPresent()) {
                    MaterialId material = materials.between().orElseThrow();
                    if (passesDensity(x, z, BETWEEN_SALT)) {
                        int y = baseY + 2 + bounded(
                            positionSeed(x, z, BETWEEN_SALT ^ 0x3b99_43aa_5185_01efL),
                            2
                        );
                        emitIfInsideBuildHeight(
                            x,
                            y,
                            z,
                            material,
                            minimumBuildYInclusive,
                            maximumBuildYExclusive,
                            consumer
                        );
                    }
                }
                if (materials.spread().isPresent()) {
                    MaterialId material = materials.spread().orElseThrow();
                    if (passesDensity(x, z, SPREAD_SALT)) {
                        int y = baseY - 1 + bounded(
                            positionSeed(x, z, SPREAD_SALT ^ 0x5f68_d23c_4807_fa11L),
                            7
                        );
                        emitIfInsideBuildHeight(
                            x,
                            y,
                            z,
                            material,
                            minimumBuildYInclusive,
                            maximumBuildYExclusive,
                            consumer
                        );
                    }
                }
            }
        }
    }

    private void emitThreeLayers(
        Optional<MaterialId> material,
        int x,
        int z,
        int firstY,
        long salt,
        int minimumBuildYInclusive,
        int maximumBuildYExclusive,
        OreVeinBlockConsumer consumer
    ) {
        material.ifPresent(value -> {
            for (int offset = 0; offset < 3; offset++) {
                int y = firstY + offset;
                if (passesDensity(x, z, salt + offset)) {
                    emitIfInsideBuildHeight(
                        x,
                        y,
                        z,
                        value,
                        minimumBuildYInclusive,
                        maximumBuildYExclusive,
                        consumer
                    );
                }
            }
        });
    }

    private void emitIfInsideBuildHeight(
        int x,
        int y,
        int z,
        MaterialId material,
        int minimumBuildYInclusive,
        int maximumBuildYExclusive,
        OreVeinBlockConsumer consumer
    ) {
        if (y >= minimumBuildYInclusive && y < maximumBuildYExclusive) {
            consumer.accept(x, y, z, material);
        }
    }

    private boolean passesDensity(int x, int z, long salt) {
        int zBound = Math.max(
            1,
            Math.max(Math.abs(minimumZ - z), Math.abs(maximumZ - z))
                / definition.density()
        );
        int xBound = Math.max(
            1,
            Math.max(Math.abs(minimumX - x), Math.abs(maximumX - x))
                / definition.density()
        );
        return bounded(positionSeed(x, z, salt), zBound) == 0
            || bounded(positionSeed(x, z, salt ^ 0x61c8_8646_80b5_83ebL), xBound) == 0;
    }

    private long positionSeed(int x, int z, long salt) {
        long mixedCoordinates = (long) x * 0x632b_e59b_d9b4_e019L
            ^ (long) z * 0x9e37_79b9_7f4a_7c15L;
        return OreVeinPlacementPlanner.mix64(identitySeed ^ mixedCoordinates ^ salt);
    }

    private static int bounded(long value, int bound) {
        return (int) Long.remainderUnsigned(value, Integer.toUnsignedLong(bound));
    }
}
