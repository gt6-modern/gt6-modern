// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * T127G task 10 (D097): the nine tree shapes locked to
 * BlockTreeSaplingAB.java L60-L269 and BlockTreeSaplingCD.java L59-L92.
 */
class TreeShapePlannerTest {

    @Test
    void rubberShapeMatchesLegacyCellCounts() {
        // AB case 0 with available height 7 (minimum): H = 7 + rnd(1) = 7.
        // Trunk dy 0..6 (7 logs); leaves: 2 center + 8 ring at H-1 + 12
        // cells |i*j|<2 at H-2 + 2x16 cells |i*j|<4 at H-3/H-4 + 24 cells
        // at H-5.
        var plan = TreeShapePlanner.plan(
            OverworldTrees.Species.RUBBER, 7, new Random(7)
        );
        assertNotNull(plan);
        assertEquals(7, count(plan, TreeShapePlanner.Kind.LOG));
        // |i*j|<2 over the 5x5 ring: products 0 (8 edge cells) and 1 (4
        // cells) = 12; |i*j|<4: products 0..3 = 20 per layer, twice.
        assertEquals(2 + 8 + 12 + 40 + 24, count(plan, TreeShapePlanner.Kind.LEAVES));
        // Preconditions: the 3x3 ring at H-5 (8 cells, AB L73).
        assertEquals(8, plan.preconditions().size());
    }

    @Test
    void hazelShapeIsFixedAtHeightFour() {
        // AB case 4: no height roll; 3 trunk logs (dy 0..2). The exact
        // effective leaf layers exclude the trunk axis from each ring.
        var plan = TreeShapePlanner.plan(
            OverworldTrees.Species.HAZEL, 4, new Random(1)
        );
        assertNotNull(plan);
        assertEquals(3, count(plan, TreeShapePlanner.Kind.LOG));
        assertEquals(97, count(plan, TreeShapePlanner.Kind.LEAVES));
        assertEquals(Set.of(1, 2, 3, 4), leafLayers(plan).keySet());
        assertEquals(square(1, (i, j) -> true), leafLayer(plan, 4));
        assertEquals(square(2, (i, j) -> i != 0 || j != 0), leafLayer(plan, 2));
        assertEquals(square(2, (i, j) -> (i != 0 || j != 0)
            && Math.abs(i * j) < 4), leafLayer(plan, 3));
        assertEquals(square(3, (i, j) -> (i != 0 || j != 0)
            && Math.abs(i * j) < 9), leafLayer(plan, 1));
        // The precondition sweep is the 5x5 ring at dy2 (24 cells, L190).
        assertEquals(24, plan.preconditions().size());
    }

    @Test
    void cinnamonAndRainbowoodLockEveryProductFilteredCanopyCoordinate() {
        assertCinnamonLikeShape(OverworldTrees.Species.CINNAMON, 6);
        assertCinnamonLikeShape(OverworldTrees.Species.RAINBOWOOD, 7);
    }

    @Test
    void bluespruceShapeMatchesLegacy() {
        // CD case 0 with available 16 (cap): H = 16 - rnd(3).
        var plan = TreeShapePlanner.plan(
            OverworldTrees.Species.BLUESPRUCE, 16, new Random(3)
        );
        assertNotNull(plan);
        int logs = count(plan, TreeShapePlanner.Kind.LOG);
        assertTrue(logs == 14 || logs == 15 || logs == 16);
        // The podzol skirt: i*i+j*j <= 30 over the 13x13 ring minus the
        // center (CD L82-84): |i|<=2 rows carry |j|<=5, |i|=3/4/5 rows
        // carry |j|<=4/3/2 -> 97 cells - the center = 96.
        assertEquals(96, plan.dirtConversions().size());
        // Preconditions: the 7x7 ring at H-5 (48 cells, CD L65).
        assertEquals(48, plan.preconditions().size());
    }

    @Test
    void minimumHeightsRejectBelowLegacyMinimums() {
        assertNull(TreeShapePlanner.plan(
            OverworldTrees.Species.RUBBER, 6, new Random(1)));
        assertNull(TreeShapePlanner.plan(
            OverworldTrees.Species.MAPLE, 8, new Random(1)));
        assertNull(TreeShapePlanner.plan(
            OverworldTrees.Species.WILLOW, 4, new Random(1)));
        assertNull(TreeShapePlanner.plan(
            OverworldTrees.Species.BLUEMAHOE, 3, new Random(1)));
        assertNull(TreeShapePlanner.plan(
            OverworldTrees.Species.HAZEL, 3, new Random(1)));
        assertNull(TreeShapePlanner.plan(
            OverworldTrees.Species.CINNAMON, 5, new Random(1)));
        assertNull(TreeShapePlanner.plan(
            OverworldTrees.Species.COCONUT, 7, new Random(1)));
        assertNull(TreeShapePlanner.plan(
            OverworldTrees.Species.RAINBOWOOD, 6, new Random(1)));
        assertNull(TreeShapePlanner.plan(
            OverworldTrees.Species.BLUESPRUCE, 15, new Random(1)));
    }

    @Test
    void everySpeciesPlacesLogColumnAndLeaves() {
        int[] minimums = {7, 9, 5, 4, 4, 6, 8, 7, 16};
        var species = OverworldTrees.SPECIES;
        for (int i = 0; i < species.size(); i++) {
            var plan = TreeShapePlanner.plan(species.get(i), minimums[i], new Random(i + 1));
            assertNotNull(plan, species.get(i).name());
            assertTrue(count(plan, TreeShapePlanner.Kind.LOG) >= 3, species.get(i).name());
            assertTrue(count(plan, TreeShapePlanner.Kind.LEAVES) > 0, species.get(i).name());
            // The trunk is an unbroken column from dy 0.
            Set<String> logs = cellSet(plan, TreeShapePlanner.Kind.LOG);
            int dy = 0;
            while (logs.contains("0," + dy + ",0")) {
                dy++;
            }
            assertEquals(count(plan, TreeShapePlanner.Kind.LOG), dy, species.get(i).name());
        }
    }

    @Test
    void sticksMultiplierMatchesLegacyLadder() {
        // WorldgenSticks L52-L60.
        assertEquals(3, OverworldSurfacePlants.sticksMultiplier(true, true, true));
        assertEquals(3, OverworldSurfacePlants.sticksMultiplier(true, false, false));
        assertEquals(2, OverworldSurfacePlants.sticksMultiplier(false, true, true));
        assertEquals(1, OverworldSurfacePlants.sticksMultiplier(false, false, true));
        assertEquals(0, OverworldSurfacePlants.sticksMultiplier(false, false, false));
    }

    private static int count(
        TreeShapePlanner.TreePlan plan, TreeShapePlanner.Kind kind
    ) {
        return (int) plan.placements().stream()
            .filter(p -> p.kind() == kind).count();
    }

    private static Set<String> cellSet(
        TreeShapePlanner.TreePlan plan, TreeShapePlanner.Kind kind
    ) {
        Set<String> cells = new HashSet<>();
        plan.placements().stream()
            .filter(p -> p.kind() == kind)
            .forEach(p -> cells.add(p.dx() + "," + p.dy() + "," + p.dz()));
        return cells;
    }

    private static void assertCinnamonLikeShape(
        OverworldTrees.Species species, int height
    ) {
        var plan = TreeShapePlanner.plan(species, height, new Random(1));
        assertNotNull(plan);
        assertEquals(height, count(plan, TreeShapePlanner.Kind.LOG));
        assertEquals(271, count(plan, TreeShapePlanner.Kind.LEAVES));
        assertEquals(
            Set.of(height - 4, height - 3, height - 2, height - 1,
                height, height + 1, height + 2),
            leafLayers(plan).keySet()
        );
        assertEquals(square(2, (i, j) -> i != 0 || j != 0),
            leafLayer(plan, height - 4));
        for (int dy = height - 3; dy <= height - 1; dy++) {
            assertEquals(square(3, (i, j) -> (i != 0 || j != 0)
                && Math.abs(i * j) < 9), leafLayer(plan, dy), species + " dy=" + dy);
        }
        assertEquals(square(3, (i, j) -> Math.abs(i * j) < 9),
            leafLayer(plan, height));
        assertEquals(square(3, (i, j) -> Math.abs(i * j) < 9),
            leafLayer(plan, height + 1));
        assertEquals(square(2, (i, j) -> true), leafLayer(plan, height + 2));
    }

    private static Map<Integer, Set<String>> leafLayers(TreeShapePlanner.TreePlan plan) {
        return plan.placements().stream()
            .filter(placement -> placement.kind() == TreeShapePlanner.Kind.LEAVES)
            .collect(Collectors.groupingBy(
                TreeShapePlanner.Placement::dy,
                Collectors.mapping(
                    placement -> placement.dx() + "," + placement.dz(),
                    Collectors.toSet()
                )
            ));
    }

    private static Set<String> leafLayer(TreeShapePlanner.TreePlan plan, int dy) {
        return leafLayers(plan).getOrDefault(dy, Set.of());
    }

    private static Set<String> square(int radius, BiPredicate<Integer, Integer> included) {
        Set<String> coordinates = new HashSet<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (included.test(dx, dz)) {
                    coordinates.add(dx + "," + dz);
                }
            }
        }
        return Set.copyOf(coordinates);
    }
}
