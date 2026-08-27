// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class FluidSpringGrassPlannerTest {
    @Test void samplesSixInteriorColumnsAndConsumesNineCoinsForEachHit() {
        Recording access = new Recording(FluidSpringGrassPlanner.CellKind.PLANTABLE_GRASS);
        CountingRandom random = new CountingRandom(1234L);
        FluidSpringGrassPlanner.place(access, 0, 0, 256, 63, 2, random);
        assertEquals(6, random.intBounds.stream().filter(bound -> bound == 8).count());
        assertEquals(54, random.booleans);
        assertEquals(2, access.types.getFirst());
    }

    @Test void scanStopsAndContinuesAtTheLegacyBranchBoundaries() {
        for (var kind : List.of(FluidSpringGrassPlanner.CellKind.LIQUID, FluidSpringGrassPlanner.CellKind.FARMLAND,
                FluidSpringGrassPlanner.CellKind.OTHER_OPAQUE)) {
            Recording access = new Recording(kind);
            CountingRandom random = new CountingRandom(1L);
            FluidSpringGrassPlanner.place(access, 0, 0, 80, 63, 1, random);
            assertEquals(0, random.booleans, kind.toString());
        }
        Recording nonOpaqueThenGrass = new Recording(FluidSpringGrassPlanner.CellKind.NON_OPAQUE,
            FluidSpringGrassPlanner.CellKind.PLANTABLE_GRASS);
        CountingRandom random = new CountingRandom(1L);
        FluidSpringGrassPlanner.place(nonOpaqueThenGrass, 0, 0, 80, 63, 3, random);
        assertEquals(54, random.booleans);
    }

    @Test void fixedSeedIsStableAndInvalidTypeConsumesNothing() {
        Recording first = new Recording(FluidSpringGrassPlanner.CellKind.PLANTABLE_GRASS);
        Recording second = new Recording(FluidSpringGrassPlanner.CellKind.PLANTABLE_GRASS);
        FluidSpringGrassPlanner.place(first, 0, 0, 256, 63, 1, new Random(42L));
        FluidSpringGrassPlanner.place(second, 0, 0, 256, 63, 1, new Random(42L));
        assertEquals(first.placements, second.placements);
        CountingRandom random = new CountingRandom(42L);
        FluidSpringGrassPlanner.place(first, 0, 0, 256, 63, 0, random);
        assertEquals(0, random.intBounds.size());
    }

    private static final class Recording implements FluidSpringGrassPlanner.Access {
        private final List<FluidSpringGrassPlanner.CellKind> kinds;
        private final List<String> placements = new ArrayList<>();
        private final List<Integer> types = new ArrayList<>();
        private int cellCalls;
        Recording(FluidSpringGrassPlanner.CellKind... kinds) { this.kinds = List.of(kinds); }
        @Override public FluidSpringGrassPlanner.CellKind cell(int x, int y, int z) {
            return kinds.get(Math.min(cellCalls++, kinds.size() - 1));
        }
        @Override public void placeIndicator(int x, int y, int z, int type) {
            placements.add(x + "," + y + "," + z); types.add(type);
        }
    }
    private static final class CountingRandom extends Random {
        final List<Integer> intBounds = new ArrayList<>(); int booleans;
        CountingRandom(long seed) { super(seed); }
        @Override public int nextInt(int bound) { intBounds.add(bound); return super.nextInt(bound); }
        @Override public boolean nextBoolean() { booleans++; return super.nextBoolean(); }
    }
}
