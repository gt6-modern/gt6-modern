// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * T127G task 10 (D097): the ground-log formation planner locked to
 * WorldgenLogDry/Rotten/Mossy/Frozen.java tryPlaceStuff.
 */
class GroundLogShapeTest {

    @Test
    void dryVerticalCaseMatchesLegacy() {
        // WorldgenLogDry L60-L66 with nextInt(3)=0, booleans true/true:
        // aY-1, aY..aY+2, aY+3 = 6 cells, all axis Y.
        Random random = new FixedRandom(0, true, true);
        var formation = GroundLogShape.plan(
            OverworldGroundLogs.Variant.DRY, random, 62, 63
        );
        assertEquals(5, formation.logs().size());
        assertTrue(formation.logs().stream()
            .allMatch(p -> p.axis() == GroundLogShape.Axis.Y));
        assertTrue(formation.mushrooms().isEmpty());
    }

    @Test
    void dryHorizontalCaseMatchesLegacy() {
        // WorldgenLogDry L67-L75 with nextInt(3)=1, booleans false/false:
        // the plain 4-cell X row at aY+1.
        Random random = new FixedRandom(1, false, false);
        var formation = GroundLogShape.plan(
            OverworldGroundLogs.Variant.DRY, random, 62, 63
        );
        assertEquals(3, formation.logs().size());
        assertTrue(formation.logs().stream()
            .allMatch(p -> p.axis() == GroundLogShape.Axis.X && p.dy() == 1));
    }

    @Test
    void rottenWaterLadderExtendsToWaterLevel() {
        // WorldgenLogRotten L66-L70, base aY=58 below water level 62:
        // aY<62 -> +3; aY<61 -> +4; aY<60 -> +5 rolls one boolean that
        // returns true: 4 base + 3 extensions = 7 cells.
        Random random = new FixedRandom(0, false, true);
        var formation = GroundLogShape.plan(
            OverworldGroundLogs.Variant.ROTTEN, random, 58, 62
        );
        assertEquals(6, formation.logs().size());
        assertEquals(3, formation.logs().stream()
            .filter(p -> p.dy() >= 3).count());
    }

    @Test
    void rottenOnLandKeepsPlainTopRoll() {
        // Base above the water level: the ladder collapses to the plain
        // optional top cell (the aY<tY disjunction short-circuits).
        Random random = new FixedRandom(0, false, true);
        var formation = GroundLogShape.plan(
            OverworldGroundLogs.Variant.ROTTEN, random, 70, 62
        );
        assertEquals(4, formation.logs().size());
    }

    @Test
    void mossyHorizontalCaseRollsThreeMushroomBooleans() {
        // WorldgenLogMossy L76-L90 with nextInt(3)=1, booleans
        // false,false,false (row), then true,true,true (mushrooms).
        Random random = new FixedRandom(
            1, false, false, true, true, true
        );
        var formation = GroundLogShape.plan(
            OverworldGroundLogs.Variant.MOSSY, random, 62, 63
        );
        assertEquals(3, formation.logs().size());
        assertEquals(3, formation.mushrooms().size());
        assertTrue(formation.mushrooms().stream()
            .allMatch(m -> m.dy() == 2));
    }

    @Test
    void zAxisCaseMatchesLegacy() {
        // WorldgenLogFrozen L78-L86 with nextInt(3)=2, booleans
        // true/true: 6 cells on the Z axis.
        Random random = new FixedRandom(2, true, true);
        var formation = GroundLogShape.plan(
            OverworldGroundLogs.Variant.FROZEN, random, 62, 63
        );
        assertEquals(5, formation.logs().size());
        assertTrue(formation.logs().stream()
            .allMatch(p -> p.axis() == GroundLogShape.Axis.Z));
    }

    /** A random with scripted nextInt(3) then boolean results. */
    private static final class FixedRandom extends Random {
        private final int firstInt;
        private final boolean[] booleans;
        private int booleanIndex;

        FixedRandom(int firstInt, boolean... booleans) {
            this.firstInt = firstInt;
            this.booleans = booleans;
        }

        @Override
        public int nextInt(int bound) {
            return firstInt;
        }

        @Override
        public boolean nextBoolean() {
            return booleans[Math.min(booleanIndex++, booleans.length - 1)];
        }
    }
}
