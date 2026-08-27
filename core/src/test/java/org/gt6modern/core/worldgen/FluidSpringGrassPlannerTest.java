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
        assertEquals(12, random.intBounds.stream().filter(bound -> bound == 8).count());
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

    @Test void literalLegacyWindowIs138DownThrough62AndAllSurfaceBranchesAreDistinct() {
        WindowAccess access = new WindowAccess();
        FluidSpringGrassPlanner.place(access, 0, 0, 256, 62, 1,
            new ScriptedRandom(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0));
        assertEquals(138, access.probedY.getFirst());
        assertEquals(62, access.probedY.get(76));
        assertEquals(6 * 77, access.probedY.size());
        for (var kind : List.of(FluidSpringGrassPlanner.CellKind.WOOD, FluidSpringGrassPlanner.CellKind.LEAVES)) {
            WindowAccess continued = new WindowAccess(kind, FluidSpringGrassPlanner.CellKind.PLANTABLE_GRASS);
            CountingRandom random = new CountingRandom(2L);
            FluidSpringGrassPlanner.place(continued, 0, 0, 80, 62, 1, random);
            assertEquals(54, random.booleans, kind.toString());
        }
    }

    @Test void mutableIndicatorCellsRemainPlantableAndCoinsPrecedeNeighbourEligibility() {
        MutableGrass access = new MutableGrass();
        // x/z always center (4,4); every coin is true, so attempt two revisits
        // the indicator planted by attempt one and must still spend nine coins.
        ScriptedRandom random = new ScriptedRandom(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        FluidSpringGrassPlanner.place(access, 0, 0, 80, 62, 2, random);
        assertEquals(54, random.booleanCalls);
        assertEquals(2, access.lastType);
        assertEquals(60, access.neighbourChecksAfterCoin);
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
    private static final class ScriptedRandom extends Random {
        private final int[] values; private int index; int booleanCalls;
        ScriptedRandom(int... values) { this.values = values; }
        @Override public int nextInt(int bound) { return values[index++ % values.length]; }
        @Override public boolean nextBoolean() { booleanCalls++; return true; }
    }
    private static final class WindowAccess implements FluidSpringGrassPlanner.Access {
        private final List<FluidSpringGrassPlanner.CellKind> kinds; private int calls;
        final List<Integer> probedY = new ArrayList<>();
        WindowAccess(FluidSpringGrassPlanner.CellKind... kinds) {
            this.kinds = kinds.length == 0
                ? List.of(FluidSpringGrassPlanner.CellKind.OTHER_OPAQUE) : List.of(kinds);
        }
        @Override public FluidSpringGrassPlanner.CellKind cell(int x, int y, int z) {
            probedY.add(y);
            if (kinds.size() == 1 && kinds.getFirst() == FluidSpringGrassPlanner.CellKind.OTHER_OPAQUE) {
                return y > 62 ? FluidSpringGrassPlanner.CellKind.NON_OPAQUE : kinds.getFirst();
            }
            return kinds.get(Math.min(calls++, kinds.size() - 1));
        }
        @Override public void placeIndicator(int x, int y, int z, int type) { }
    }
    private static final class MutableGrass implements FluidSpringGrassPlanner.Access {
        final java.util.Set<String> indicators = new java.util.HashSet<>(); int lastType; int neighbourChecksAfterCoin;
        @Override public FluidSpringGrassPlanner.CellKind cell(int x, int y, int z) {
            neighbourChecksAfterCoin++;
            // The center is revisited by the scripted samples after it has
            // become an indicator; both legacy grass identities remain valid.
            return FluidSpringGrassPlanner.CellKind.PLANTABLE_GRASS;
        }
        @Override public void placeIndicator(int x, int y, int z, int type) { indicators.add(x + "," + y + "," + z); lastType = type; }
    }
}
