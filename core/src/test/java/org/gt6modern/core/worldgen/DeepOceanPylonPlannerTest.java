// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * T127G task 10 (D097): the prismarine pylon planner locked to
 * WorldgenDeepOcean.java L46-L97.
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
            DeepOceanPylonPlanner.planTower(true, new Random(42));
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
            DeepOceanPylonPlanner.planTower(true, random);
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
    }

    @Test
    void lightPylonBodyIsOrelessUntilMnO2Registers() {
        // D097: the 14/15 MnO2 (Pyrolusite) embedding is sliced off; the
        // tower body still places and consumes no RNG.
        CountingRandom random = new CountingRandom();
        List<DeepOceanPylonPlanner.Placement> placements =
            DeepOceanPylonPlanner.plan(14, random);
        assertEquals(0, random.rolls);
        assertEquals(406, placements.size());
        assertTrue(placements.stream().noneMatch(p -> p.darkPrismarine()));
        assertTrue(placements.stream().noneMatch(DeepOceanPylonPlanner.Placement::oreRoll));
        assertFalse(placements.isEmpty());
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
}
