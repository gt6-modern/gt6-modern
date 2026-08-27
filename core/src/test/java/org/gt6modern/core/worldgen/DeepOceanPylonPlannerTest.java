// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * T127G task 10 (D097): the prismarine pylon planner locked to
 * WorldgenDeepOcean.java L46-L101.
 */
class DeepOceanPylonPlannerTest {

    @Test
    void noiseBelowTwelvePlacesNothing() {
        // 0-7 and 8-11 both return F in legacy.
        for (int noise = 0; noise <= 11; noise++) {
            assertTrue(DeepOceanPylonPlanner.plan(noise, new Random(1)).isEmpty());
        }
    }

    @Test
    void darkPylonBodyMatchesLegacyCellCount() {
        // Body cells (without ore rolls): trunk 3 levels x 2 + 3x3 rings
        // 3x9x2 + 5x5 rings 3x25x2 + 7x7 rings 2x49x2 = 6+54+150+196 = 406.
        List<DeepOceanPylonPlanner.Placement> placements =
            DeepOceanPylonPlanner.plan(12, new Random(42));
        assertEquals(406, placements.size());
        assertTrue(placements.stream().allMatch(p -> p.darkPrismarine()));
        // The bidirectional mirror: the trunk's top cell appears at
        // dy +10 and dy -10 exactly once each.
        assertEquals(1, placements.stream()
            .filter(p -> p.dx() == 0 && p.dz() == 0 && p.dy() == 10).count());
        assertEquals(1, placements.stream()
            .filter(p -> p.dx() == 0 && p.dz() == 0 && p.dy() == -10).count());
    }

    @Test
    void oreRollsFollowLegacyRngOrder() {
        // One nextInt(8) per loop body: trunk 3 + 3x3 rings 27 + 5x5
        // rings 75 + 7x7 rings 98 = 203 rolls.
        CountingRandom random = new CountingRandom();
        List<DeepOceanPylonPlanner.Placement> placements =
            DeepOceanPylonPlanner.plan(12, random);
        assertEquals(203, random.rolls);
        long oreSites = placements.stream().filter(DeepOceanPylonPlanner.Placement::oreRoll).count();
        // With every roll returning 0 (== 0 passes), every body is an ore
        // site (the legacy would then place an ore block per body).
        assertEquals(203, oreSites);
        // The ore site is always the upper mirrored cell (dy > 0 except
        // the l=0 ring where the upper cell is dy=0).
        assertTrue(placements.stream()
            .filter(DeepOceanPylonPlanner.Placement::oreRoll)
            .allMatch(p -> p.dy() >= 0));
        assertEquals(
            DeepOceanPylonPlanner.plan(12, new Random(42)),
            DeepOceanPylonPlanner.plan(13, new Random(42))
        );
    }

    @Test
    void lightPylonMatchesIndependentSeededLegacyOracle() {
        // Legacy WorldgenDeepOcean.java L84-L96: 14/15 use the same 406-cell,
        // 203-roll sequence as 12/13. This independent literal loop oracle
        // catches a body-only implementation that retains the geometry but
        // skips all light-branch RNG consumption and ore sites.
        long seed = 0x5A17C0DEL;
        CountingSeededRandom random = new CountingSeededRandom(seed);
        List<DeepOceanPylonPlanner.Placement> actual =
            DeepOceanPylonPlanner.plan(14, random);

        List<DeepOceanPylonPlanner.Placement> expected = legacyLightOracle(seed);
        assertEquals(406, actual.size());
        assertEquals(203, random.rolls);
        assertEquals(expected, actual);
        assertTrue(actual.stream().noneMatch(DeepOceanPylonPlanner.Placement::darkPrismarine));
        assertEquals(
            expected.stream().filter(DeepOceanPylonPlanner.Placement::oreRoll).count(),
            actual.stream().filter(DeepOceanPylonPlanner.Placement::oreRoll).count()
        );
        assertEquals(DeepOceanPylonPlanner.plan(14, new Random(seed)),
            DeepOceanPylonPlanner.plan(15, new Random(seed)));
    }

    /** A nextInt that always returns 0 (every legacy roll passes). */
    private static final class CountingRandom extends Random {
        int rolls;

        @Override
        public int nextInt(int bound) {
            rolls++;
            return 0;
        }
    }

    private static final class CountingSeededRandom extends Random {
        int rolls;

        private CountingSeededRandom(long seed) {
            super(seed);
        }

        @Override
        public int nextInt(int bound) {
            rolls++;
            return super.nextInt(bound);
        }
    }

    private static List<DeepOceanPylonPlanner.Placement> legacyLightOracle(long seed) {
        Random random = new Random(seed);
        List<DeepOceanPylonPlanner.Placement> placements = new ArrayList<>();
        appendLegacyLightLayer(placements, random, 8, 11, 0);
        appendLegacyLightLayer(placements, random, 5, 8, 1);
        appendLegacyLightLayer(placements, random, 2, 5, 2);
        appendLegacyLightLayer(placements, random, 0, 2, 3);
        return placements;
    }

    private static void appendLegacyLightLayer(
        List<DeepOceanPylonPlanner.Placement> placements,
        Random random,
        int firstLevel,
        int exclusiveLastLevel,
        int radius
    ) {
        for (int l = firstLevel; l < exclusiveLastLevel; l++) {
            for (int m = -radius; m <= radius; m++) {
                for (int n = -radius; n <= radius; n++) {
                    boolean ore = random.nextInt(8) == 0;
                    placements.add(new DeepOceanPylonPlanner.Placement(m, l, n, false, ore));
                    placements.add(new DeepOceanPylonPlanner.Placement(m, -l, n, false, false));
                }
            }
        }
    }
}
