// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen.dungeon;

import java.util.List;
import java.util.random.RandomGenerator;

/**
 * The dungeon coin-pile plan (P12-G08 S8; pinned legacy {@code 3703e403},
 * {@code WorldgenDungeonGT} L195 and {@code DungeonData.coins} L169-173):
 * the coin material pool and the per-cell stack-size roll of the sixteen
 * 4x4 pile cells.
 */
public final class DungeonCoinPlan {
    /** legacy L195: Cu, Cu, Cu, Ag, Ag, Au, Au, Pt. */
    public static final List<String> COIN_MATERIAL_POOL =
        List.of("copper", "copper", "copper", "silver", "silver", "gold", "gold", "platinum");

    public static final int CELLS = 16;
    public static final int MAX_PER_CELL = 8;

    /** legacy L195 material draw. */
    public static String coinMaterial(RandomGenerator random) {
        return COIN_MATERIAL_POOL.get(random.nextInt(COIN_MATERIAL_POOL.size()));
    }

    /**
     * legacy DungeonData.coins L170-171: each of the 16 cells rolls
     * 1-in-3 for next(8) coins; one random cell is guaranteed 1 + next(8).
     */
    public static int[] rollPileCounts(RandomGenerator random) {
        int[] counts = new int[CELLS];
        for (int i = 0; i < CELLS; i++) {
            counts[i] = random.nextInt(3) == 0 ? random.nextInt(MAX_PER_CELL) : 0;
        }
        counts[random.nextInt(CELLS)] = 1 + random.nextInt(MAX_PER_CELL);
        return counts;
    }

    private DungeonCoinPlan() {}
}
