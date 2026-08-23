// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.gt6modern.core.material.MaterialId;

/**
 * Pure planning of one bedrock-ore deposit footprint, mirroring the legacy
 * {@code WorldgenOresBedrock.generateVein} (WorldgenOresBedrock.java
 * L181-230) roll-for-roll. All coordinates are chunk-local (x/z in 0-15);
 * the caller supplies the absolute bedrock-floor anchor Y (legacy fixed Y=0
 * bedrock floor; 1.21.1 Overworld anchors at the dimension's minimum build
 * height, D091) and the sea level used by the upward small-ore trail.
 *
 * <p>The planner models every legacy block kind, including the two the
 * current platform adapter cannot place yet (the unminable bedrock-ore
 * floor blocks and the small-ore family). The deferral filtering happens in
 * the adapter so the core semantics stay complete and auditable.</p>
 */
public final class BedrockOrePlacementPlanner {
    /** Kind of one planned block, mapping the legacy placement calls 1:1. */
    public enum BlockKind {
        /** Legacy {@code BlocksGT.oreBedrock} in the bedrock floor (unminable). */
        FLOOR_LARGE,
        /** Legacy {@code BlocksGT.oreSmallBedrock} in the bedrock floor. */
        FLOOR_SMALL,
        /** Legacy {@code WD.setOre} normal ore inside the muffin blob. */
        ORE,
        /** Legacy {@code WD.setSmallOre} small ore (muffin blob + upward trail). */
        SMALL_ORE
    }

    /** One planned block position in chunk-local coordinates. */
    public record PlannedBlock(int localX, int y, int localZ, BlockKind kind) {
    }

    /** Planned deposit for one winning definition in one chunk. */
    public record PlannedDeposit(
        BedrockOreDefinition definition,
        List<PlannedBlock> blocks
    ) {
    }

    /** Legacy muffin band bounds (WorldgenOresBedrock.java L198-199). */
    private static final int[] BAND_MIN = {5, 4, 2, 1, 0, 2, 5};
    private static final int[] BAND_MAX = {11, 12, 14, 15, 16, 14, 11};

    private BedrockOrePlacementPlanner() {
    }

    public static PlannedDeposit plan(
        BedrockOreDefinition definition,
        int floorY,
        int seaLevel,
        BedrockOreCatalog.ChunkRollSource random
    ) {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(random, "random");
        MaterialId material = definition.primaryMaterial();
        List<PlannedBlock> blocks = new ArrayList<>();

        // Bedrock-floor footprint (legacy L187-192): 6x6 center area, roll 1/6
        // large + 2/6 small bedrock-ore blocks replacing bedrock.
        for (int localX = 5; localX < 11; localX++) {
            for (int localZ = 5; localZ < 11; localZ++) {
                switch (random.nextInt(6)) {
                    case 0 -> blocks.add(new PlannedBlock(
                        localX, floorY, localZ, BlockKind.FLOOR_LARGE
                    ));
                    case 1, 2 -> blocks.add(new PlannedBlock(
                        localX, floorY, localZ, BlockKind.FLOOR_SMALL
                    ));
                    default -> {
                    }
                }
            }
        }
        // At least one ore block must exist: force a large one near the center
        // (legacy L194).
        int forcedX = 6 + random.nextInt(4);
        int forcedZ = 6 + random.nextInt(4);
        blocks.add(new PlannedBlock(forcedX, floorY, forcedZ, BlockKind.FLOOR_LARGE));

        // Muffin-shaped ore blob above the floor (legacy L201-211): tY 1-6 with
        // the widening band bounds; roll 1/6 normal ore + 2/6 small ore.
        for (int yOffset = 1; yOffset < BAND_MIN.length; yOffset++) {
            for (int localX = BAND_MIN[yOffset]; localX < BAND_MAX[yOffset]; localX++) {
                for (int localZ = BAND_MIN[yOffset]; localZ < BAND_MAX[yOffset];
                     localZ++) {
                    switch (random.nextInt(6)) {
                        case 0 -> blocks.add(new PlannedBlock(
                            localX, floorY + yOffset, localZ, BlockKind.ORE
                        ));
                        case 1, 2 -> blocks.add(new PlannedBlock(
                            localX, floorY + yOffset, localZ, BlockKind.SMALL_ORE
                        ));
                        default -> {
                        }
                    }
                }
            }
        }

        // Upward small-ore trails toward the water level (legacy L213-225).
        // Legacy iterated absolute tY from tD1.length (7) because its floor sat
        // at Y=0; the modern floor sits at floorY, so the trails start at
        // floorY + 7 — directly above the muffin top (floorY + 6) — and walk
        // up to seaLevel (review round 1 fix of the original absolute-Y loop,
        // which would have left a floorY-sized gap between muffin and trails).
        int trails = 5 + random.nextInt(3);
        for (int trail = 0; trail < trails; trail++) {
            int localX = 5 + random.nextInt(6);
            int localZ = 5 + random.nextInt(6);
            for (int y = floorY + BAND_MIN.length; y < seaLevel; y++) {
                switch (random.nextInt(7)) {
                    case 0 -> localX++;
                    case 1 -> localX--;
                    case 2 -> localZ++;
                    case 3 -> localZ--;
                    default -> {
                    }
                }
                if (localX <= 0 || localX >= 15 || localZ <= 0 || localZ >= 15) {
                    blocks.add(new PlannedBlock(localX, y, localZ, BlockKind.SMALL_ORE));
                    break;
                }
                if (random.nextInt(3) != 0) {
                    blocks.add(new PlannedBlock(localX, y, localZ, BlockKind.SMALL_ORE));
                }
            }
        }

        return new PlannedDeposit(definition, List.copyOf(blocks));
    }
}
