// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class BedrockIndicatorFlowerPlacementPlannerTest {
    private static final BedrockOreDefinition.IndicatorFlower FLOWER =
        new BedrockOreDefinition.IndicatorFlower(
            BedrockOreDefinition.IndicatorFlower.Palette.FLOWERS_A, 7
        );

    @Test
    void replaysThreeRingDrawsAndClipsNeighbourChunkColumns() {
        Access access = new Access();
        int[] draws = {0};
        int placed = BedrockIndicatorFlowerPlacementPlanner.place(
            FLOWER, true, access, 0, 0, 320, 62,
            bound -> {
                draws[0]++;
                return bound == 4 ? 1 : 0;
            }
        );

        // 28 attempts x two draws. With zero draws the 4- and 8-distance
        // samples remain in this chunk; the 16-distance sample is at -8,-8.
        // The 12 writable contacts also consume the legacy rock arbitration.
        assertEquals(68, draws[0]);
        assertEquals(12, placed);
        assertEquals(12, access.placements.size());
        assertEquals("4,63,4", access.placements.get(0));
        assertEquals("0,63,0", access.placements.get(4));
    }

    @Test
    void preservesLegacyOneInFourRockSlotsWhileRocksRemainDeferred() {
        Access access = new Access();
        int[] draws = {0};
        int placed = BedrockIndicatorFlowerPlacementPlanner.place(
            FLOWER, true, access, 0, 0, 320, 62,
            bound -> {
                draws[0]++;
                return 0;
            }
        );

        assertEquals(68, draws[0]);
        assertEquals(0, placed);
        assertEquals(List.of(), access.placements);
    }

    @Test
    void rejectsUnsafeSurfaceWithoutPlacingOrFallingThrough() {
        Access unsupported = new Access();
        unsupported.supported = false;
        assertEquals(0, place(unsupported));

        Access occupiedAbove = new Access();
        occupiedAbove.replaceable = false;
        assertEquals(0, place(occupiedAbove));

        Access liquid = new Access();
        liquid.surface = BedrockIndicatorFlowerPlacementPlanner.CellKind.LIQUID;
        assertEquals(0, place(liquid));

        Access farmland = new Access();
        farmland.surface = BedrockIndicatorFlowerPlacementPlanner.CellKind.FARMLAND;
        assertEquals(0, place(farmland));
    }

    @Test
    void flowerlessSentinelConsumesNoDraws() {
        int[] draws = {0};
        int placed = BedrockIndicatorFlowerPlacementPlanner.place(
            BedrockOreDefinition.IndicatorFlower.none(), true, new Access(),
            0, 0, 320, 62, bound -> {
                draws[0]++;
                return 0;
            }
        );
        assertEquals(0, placed);
        assertEquals(0, draws[0]);
    }

    private static int place(Access access) {
        return BedrockIndicatorFlowerPlacementPlanner.place(
            FLOWER, false, access, 0, 0, 320, 62, bound -> 0
        );
    }

    private static final class Access
        implements BedrockIndicatorFlowerPlacementPlanner.Access {
        private final List<String> placements = new ArrayList<>();
        private boolean replaceable = true;
        private boolean supported = true;
        private BedrockIndicatorFlowerPlacementPlanner.CellKind surface =
            BedrockIndicatorFlowerPlacementPlanner.CellKind.OTHER_OPAQUE;

        @Override
        public boolean writableColumn(int x, int z) {
            return x >= 0 && x < 16 && z >= 0 && z < 16;
        }

        @Override
        public BedrockIndicatorFlowerPlacementPlanner.CellKind cell(int x, int y, int z) {
            return y == 62
                ? surface
                : BedrockIndicatorFlowerPlacementPlanner.CellKind.NON_OPAQUE;
        }

        @Override
        public boolean replaceable(int x, int y, int z) {
            return replaceable;
        }

        @Override
        public boolean flowerAttemptAllowed(int x, int y, int z) {
            return true;
        }

        @Override
        public boolean supports(BedrockIndicatorFlower flower, int x, int y, int z) {
            return supported;
        }

        @Override
        public void place(BedrockIndicatorFlower flower, int x, int y, int z) {
            placements.add(x + "," + y + "," + z);
        }
    }
}
