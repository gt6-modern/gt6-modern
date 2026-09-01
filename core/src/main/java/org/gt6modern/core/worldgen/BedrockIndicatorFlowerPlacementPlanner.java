// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Objects;

/**
 * Pure replay of the flower half of {@code WorldgenOresBedrock} L147-L177.
 *
 * <p>A successful deposit samples 4 positions in an 8x8 ring, 8 in a 16x16
 * ring, then 16 in a 32x32 ring. Each sampled column scans down from the
 * legacy surface ceiling and places the definition's exact flower on the
 * first safe supporting surface. Definitions that also enable indicator rocks
 * preserve the legacy 1-in-4 rock / 3-in-4 flower arbitration. The reserved
 * rock result remains empty until the separate rock surface is ported.</p>
 */
public final class BedrockIndicatorFlowerPlacementPlanner {
    public enum CellKind {
        LIQUID,
        FARMLAND,
        NON_OPAQUE,
        WOOD,
        LEAVES,
        OTHER_OPAQUE
    }

    @FunctionalInterface
    public interface RollSource {
        int nextInt(int bound);
    }

    public interface Access {
        /** Modern safety boundary: do not inspect or mutate another chunk. */
        boolean writableColumn(int x, int z);

        CellKind cell(int x, int y, int z);

        boolean replaceable(int x, int y, int z);

        /** Legacy {@code tContact != Blocks.dirt} flower-branch gate. */
        boolean flowerAttemptAllowed(int x, int y, int z);

        /** Palette-specific survival rule after the flower/rock arbitration. */
        boolean supports(BedrockIndicatorFlower flower, int x, int y, int z);

        void place(BedrockIndicatorFlower flower, int x, int y, int z);
    }

    private BedrockIndicatorFlowerPlacementPlanner() {
    }

    public static int place(
        BedrockOreDefinition.IndicatorFlower legacyIdentity,
        boolean indicatorRocks,
        Access access,
        int chunkMinX,
        int chunkMinZ,
        int maxBuildHeight,
        int waterSurfaceY,
        RollSource random
    ) {
        Objects.requireNonNull(legacyIdentity, "legacyIdentity");
        Objects.requireNonNull(access, "access");
        Objects.requireNonNull(random, "random");
        BedrockIndicatorFlower flower = BedrockIndicatorFlowers.find(legacyIdentity)
            .orElse(null);
        if (flower == null) {
            return 0;
        }

        int minimumScanY = Math.min(maxBuildHeight - 2, waterSurfaceY - 1);
        int maximumScanY = Math.min(
            maxBuildHeight - 1, minimumScanY * 2 + 16
        );
        int placed = 0;
        for (int distance = 4; distance <= 16; distance *= 2) {
            for (int attempt = 0; attempt < distance; attempt++) {
                int x = chunkMinX + random.nextInt(distance * 2) + 8 - distance;
                int z = chunkMinZ + random.nextInt(distance * 2) + 8 - distance;
                if (!access.writableColumn(x, z)) {
                    continue;
                }
                for (int y = maximumScanY; y > minimumScanY; y--) {
                    CellKind contact = access.cell(x, y, z);
                    if (contact == CellKind.LIQUID || contact == CellKind.FARMLAND) {
                        break;
                    }
                    if (contact == CellKind.NON_OPAQUE
                        || contact == CellKind.WOOD
                        || contact == CellKind.LEAVES) {
                        continue;
                    }
                    if (!access.replaceable(x, y + 1, z)) {
                        break;
                    }
                    if (!access.flowerAttemptAllowed(x, y, z)) {
                        break;
                    }
                    if (indicatorRocks && random.nextInt(4) == 0) {
                        // Preserve the legacy rock slot even though the rock
                        // block itself remains a deferred surface.
                        break;
                    }
                    if (access.supports(flower, x, y, z)) {
                        access.place(flower, x, y + 1, z);
                        placed++;
                    }
                    break;
                }
            }
        }
        return placed;
    }
}
