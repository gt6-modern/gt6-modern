// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * T127G task 10 (D097): pure planner for the legacy
 * {@code WorldgenDeepOcean} prismarine pylons (WorldgenDeepOcean.java
 * L46-L101).
 *
 * <p>Legacy semantics: at the chunk-local anchor {@code (3+rnd(9),
 * 30+rnd(9), 3+rnd(9))} that must sit in water, a cellular noise value at
 * {@code NoiseGenerator(minX+8, 32, minZ+8, 16)} selects the variant:
 * 0-7 nothing, 8-11 "corals maybe?" (nothing), 12/13 dark prismarine
 * double-pyramid with per-body 1/8 Garnierite rolls, 14/15 light prismarine
 * double-pyramid with per-body 1/8 MnO2 rolls. The roll follows the two
 * mirrored {@code WD.set}s of each loop body (one roll per body, never per
 * cell) and the ore block itself is placed at the upper mirrored cell.</p>
 *
 * <p>The tower is a bidirectional truncated double pyramid: the trunk
 * levels 8..10 are 1x1, then 3x3 for levels 5..7, 5x5 for 2..4 and 7x7
 * for 0..1, each mirrored above and below the anchor Y.</p>
 */
public final class DeepOceanPylonPlanner {
    /** One planned placement relative to the anchor position. */
    public record Placement(int dx, int dy, int dz, boolean darkPrismarine, boolean oreRoll) {
    }

    /**
     * Plans the placements of one pylon in the exact legacy RNG order.
     *
     * @param noiseValue the cellular noise value 0-15
     *        ({@code NoiseGenerator(minX+8, 32, minZ+8, 16)})
     * @param random the legacy roll family ({@code nextInt(8) == 0} per
     *        loop body)
     * @return the placements (empty for noise 0-11)
     */
    public static List<Placement> plan(int noiseValue, Random random) {
        if (noiseValue == 12 || noiseValue == 13) {
            return planTower(true, random);
        }
        if (noiseValue == 14 || noiseValue == 15) {
            // Legacy WorldgenDeepOcean.java L84-L96: the light branch has
            // the identical double-pyramid body and one nextInt(8) per
            // body as the dark branch. Only the platform ore target differs
            // (MnO2/Pyrolusite instead of Garnierite).
            return planTower(false, random);
        }
        // 0-7: "Keep Deep Ocean Normal."; 8-11: "Corals maybe?" - both
        // return F in legacy.
        return List.of();
    }

    /** The full legacy dark tower (Garnierite 1/8 rolls preserved). */
    static List<Placement> planTower(boolean dark, Random random) {
        List<Placement> placements = new ArrayList<>();
        // Legacy L61-L65: trunk levels, two sets then one roll per level.
        for (int l = 8; l < 11; l++) {
            placements.add(new Placement(0, +l, 0, dark, false));
            int upper = placements.size();
            placements.add(new Placement(0, -l, 0, dark, false));
            roll(placements, random, upper - 1);
        }
        // Legacy L66-L71 / L72-L77 / L78-L83: the widening rings.
        ring(placements, random, dark, 5, 8, 1);
        ring(placements, random, dark, 2, 5, 2);
        ring(placements, random, dark, 0, 2, 3);
        return placements;
    }

    /**
     * One legacy ring segment: levels {@code [lFrom, lTo)} with the
     * {@code (2*radius+1)^2} footprint, each cell mirrored up/down and
     * followed by the single per-body 1/8 ore roll on the upper cell.
     */
    private static void ring(
        List<Placement> placements, Random random, boolean dark,
        int lFrom, int lTo, int radius
    ) {
        for (int l = lFrom; l < lTo; l++) {
            for (int m = -radius; m <= radius; m++) {
                for (int n = -radius; n <= radius; n++) {
                    placements.add(new Placement(m, +l, n, dark, false));
                    int upper = placements.size() - 1;
                    placements.add(new Placement(m, -l, n, dark, false));
                    roll(placements, random, upper);
                }
            }
        }
    }

    /**
     * The legacy per-body ore roll ({@code aRandom.nextInt(8) == 0}):
     * consumes exactly one roll and marks the upper mirrored placement as
     * the ore site when it passes (legacy places the ore at
     * {@code (i+m, j+l, k+n)} - the upper cell).
     */
    private static void roll(List<Placement> placements, Random random, int upperIndex) {
        if (random.nextInt(8) == 0) {
            Placement upper = placements.get(upperIndex);
            placements.set(
                upperIndex,
                new Placement(
                    upper.dx(), upper.dy(), upper.dz(),
                    upper.darkPrismarine(), true
                )
            );
        }
    }

    private DeepOceanPylonPlanner() {
    }
}
