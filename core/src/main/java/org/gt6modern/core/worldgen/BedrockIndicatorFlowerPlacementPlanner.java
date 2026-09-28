// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.material.MaterialId;

/**
 * Pure replay of both halves of the legacy {@code WorldgenOresBedrock}
 * L147-L177 indicator pass.
 *
 * <p>A successful deposit samples 4 positions in an 8x8 ring, 8 in a 16x16
 * ring, then 16 in a 32x32 ring. Each sampled column scans down from the
 * legacy surface ceiling and places the definition's exact flower on the
 * first safe supporting surface. Definitions that also enable indicator rocks
 * preserve the legacy 1-in-4 rock / 3-in-4 flower arbitration: when the rock
 * wins, the deposit's vein material is placed as the legacy
 * {@code 32757} marker payload on a legacy-allowed ground surface instead of
 * a flower.</p>
 *
 * <p>The two halves stay mutually exclusive because one arbitration decides
 * between them per sampled column, exactly like the legacy
 * {@code tFlowers && tContact != dirt && (!tRocks || nextInt(4) > 0)}
 * short-circuit: the rock roll is consumed only while flowers are enabled
 * above non-dirt ground, and a deposit whose payload cannot be carried
 * behaves like the legacy {@code tRocks == false} (no roll, flowers only).</p>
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

        /**
         * Legacy rock-branch contact gate: the support block's material is
         * grass, ground, sand or rock.
         */
        boolean rockSurfaceSupported(int x, int y, int z);

        /**
         * Writes one payload-carrying indicator rock. Returns false without
         * mutating the world when the material has no modern carrier form.
         */
        boolean placeRock(MaterialId payload, int x, int y, int z);
    }

    private BedrockIndicatorFlowerPlacementPlanner() {
    }

    /**
     * @param legacyIdentity the definition's legacy flower identity
     * @param rockPayload    the deposit's vein material when this deposit's
     *                       indicator rocks are enabled and the material is
     *                       carried; empty reproduces legacy {@code tRocks == false}
     */
    public static int place(
        BedrockOreDefinition.IndicatorFlower legacyIdentity,
        Optional<MaterialId> rockPayload,
        Access access,
        int chunkMinX,
        int chunkMinZ,
        int maxBuildHeight,
        int waterSurfaceY,
        RollSource random
    ) {
        Objects.requireNonNull(legacyIdentity, "legacyIdentity");
        Objects.requireNonNull(rockPayload, "rockPayload");
        Objects.requireNonNull(access, "access");
        Objects.requireNonNull(random, "random");
        BedrockIndicatorFlower flower = BedrockIndicatorFlowers.find(legacyIdentity)
            .orElse(null);
        boolean rocksEnabled = rockPayload.isPresent();
        if (flower == null && !rocksEnabled) {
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
                    // Legacy L162: the arbitration roll exists only when the
                    // flower branch is reachable and rocks are actually carried.
                    boolean flowerBranch = flower != null
                        && access.flowerAttemptAllowed(x, y, z);
                    if (flowerBranch && (!rocksEnabled || random.nextInt(4) > 0)) {
                        if (access.supports(flower, x, y, z)) {
                            access.place(flower, x, y + 1, z);
                            placed++;
                        }
                        break;
                    }
                    // Legacy L167: dirt is flower-excluded but still counts as
                    // the legacy Material.ground for the rock branch.
                    if (rocksEnabled
                        && access.rockSurfaceSupported(x, y, z)
                        && access.placeRock(rockPayload.orElseThrow(), x, y + 1, z)) {
                        placed++;
                    }
                    break;
                }
            }
        }
        return placed;
    }
}
