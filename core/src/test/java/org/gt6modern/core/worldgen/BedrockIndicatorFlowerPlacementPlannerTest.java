// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class BedrockIndicatorFlowerPlacementPlannerTest {
    private static final BedrockOreDefinition.IndicatorFlower FLOWER =
        new BedrockOreDefinition.IndicatorFlower(
            BedrockOreDefinition.IndicatorFlower.Palette.FLOWERS_A, 7
        );
    private static final MaterialId VEIN_MATERIAL = MaterialId.gt6Modern("malachite");

    @Test
    void replaysThreeRingDrawsAndClipsNeighbourChunkColumns() {
        Access access = new Access();
        int[] draws = {0};
        int placed = place(access, Optional.of(VEIN_MATERIAL), bound -> {
            draws[0]++;
            return bound == 4 ? 1 : 0;
        });

        // 28 attempts x two draws. With zero draws the 4- and 8-distance
        // samples remain in this chunk; the 16-distance sample is at -8,-8.
        // The 12 writable contacts also consume the legacy rock arbitration.
        assertEquals(68, draws[0]);
        assertEquals(12, placed);
        assertEquals(12, access.flowers.size());
        assertEquals(0, access.rocks.size());
        assertEquals("4,63,4", access.flowers.get(0));
        assertEquals("0,63,0", access.flowers.get(4));
    }

    @Test
    void rockWinsTheLegacyOneInFourArbitrationWithTheDepositPayload() {
        Access access = new Access();
        int[] draws = {0};
        int placed = place(access, Optional.of(VEIN_MATERIAL), bound -> {
            draws[0]++;
            return 0;
        });

        assertEquals(68, draws[0]);
        assertEquals(12, placed);
        assertEquals(List.of(), access.flowers);
        assertEquals(12, access.rocks.size());
        for (String rock : access.rocks) {
            assertTrue(rock.endsWith("|" + VEIN_MATERIAL), rock);
            assertEquals("63", rock.split(",")[1], rock);
        }
        assertEquals("4,63,4|" + VEIN_MATERIAL, access.rocks.get(0));
    }

    @Test
    void rocksAndFlowersStayMutuallyExclusiveAtTheLegacyOneInFourRatio() {
        Access access = new Access();
        access.wide = true;
        Random random = new Random(0x5eed_0319_1b4d_0007L);
        for (int chunk = 0; chunk < 600; chunk++) {
            BedrockIndicatorFlowerPlacementPlanner.place(
                FLOWER, Optional.of(VEIN_MATERIAL), access,
                chunk * 1024, chunk * 1024, 320, 62, random::nextInt
            );
        }
        int rocks = access.rocks.size();
        int flowers = access.flowers.size();
        assertTrue(rocks > 0 && flowers > 0, "both branches must run: " + rocks + "/" + flowers);
        double rockShare = rocks / (double) (rocks + flowers);
        assertTrue(Math.abs(rockShare - 0.25) < 0.02,
            "legacy 1-in-4 rock arbitration drifted: rocks=" + rocks
                + " flowers=" + flowers + " share=" + rockShare);
    }

    /**
     * Mutual exclusion is per arbitration: one sampled column resolves to the
     * flower branch or to the rock branch, never both. (Legacy may sample one
     * column more than once per pass, and the later placement overwrites, so
     * this is asserted with scripted rolls rather than by position bookkeeping.)
     */
    @Test
    void oneArbitrationNeverProducesBothBranches() {
        Access rocksOnly = new Access();
        place(rocksOnly, Optional.of(VEIN_MATERIAL), bound -> 0);
        assertEquals(12, rocksOnly.rocks.size());
        assertEquals(List.of(), rocksOnly.flowers);

        Access flowersOnly = new Access();
        place(flowersOnly, Optional.of(VEIN_MATERIAL), bound -> bound == 4 ? 1 : 0);
        assertEquals(12, flowersOnly.flowers.size());
        assertEquals(List.of(), flowersOnly.rocks);
    }

    @Test
    void fixedSeedReplaysByteForByteIdenticalPlacements() {
        Access first = new Access();
        Access second = new Access();
        for (int chunk = 0; chunk < 24; chunk++) {
            place(first, Optional.of(VEIN_MATERIAL), new Random(4711L + chunk)::nextInt);
            place(second, Optional.of(VEIN_MATERIAL), new Random(4711L + chunk)::nextInt);
        }
        assertEquals(first.flowers, second.flowers);
        assertEquals(first.rocks, second.rocks);
        assertTrue(!first.rocks.isEmpty() && !first.flowers.isEmpty());
    }

    @Test
    void absentPayloadKeepsTheLegacyNoRollNoRockLane() {
        Access access = new Access();
        int[] draws = {0};
        int placed = place(access, Optional.empty(), bound -> {
            draws[0]++;
            return 0;
        });

        // Legacy tRocks == false short-circuits the arbitration roll entirely.
        assertEquals(56, draws[0]);
        assertEquals(12, placed);
        assertEquals(12, access.flowers.size());
        assertEquals(List.of(), access.rocks);
    }

    @Test
    void rockSlotWithoutALegacyGroundSurfaceIsNotPlaced() {
        Access access = new Access();
        access.rockSurface = false;
        int[] draws = {0};
        int placed = place(access, Optional.of(VEIN_MATERIAL), bound -> {
            draws[0]++;
            return 0;
        });

        assertEquals(68, draws[0]);
        assertEquals(0, placed);
        assertEquals(List.of(), access.flowers);
        assertEquals(List.of(), access.rocks);
    }

    @Test
    void rejectsUnsafeSurfaceWithoutPlacingOrFallingThrough() {
        // Rock payload absent: the flower half alone must reject every unsafe
        // surface (the rock half has its own legacy ground gate below).
        Access unsupported = new Access();
        unsupported.supported = false;
        assertEquals(0, place(unsupported, Optional.empty(), bound -> 0));

        Access occupiedAbove = new Access();
        occupiedAbove.replaceable = false;
        assertEquals(0, place(occupiedAbove, Optional.empty(), bound -> 0));

        Access liquid = new Access();
        liquid.surface = BedrockIndicatorFlowerPlacementPlanner.CellKind.LIQUID;
        assertEquals(0, place(liquid, Optional.empty(), bound -> 0));

        Access farmland = new Access();
        farmland.surface = BedrockIndicatorFlowerPlacementPlanner.CellKind.FARMLAND;
        assertEquals(0, place(farmland, Optional.empty(), bound -> 0));

        // An unsafe flower surface does not stop the independent rock half.
        Access rockOnly = new Access();
        rockOnly.supported = false;
        assertEquals(12, place(rockOnly, Optional.of(VEIN_MATERIAL), bound -> 0));
        assertEquals(12, rockOnly.rocks.size());
    }

    @Test
    void flowerlessSentinelStillPlacesRocksFromItsPayload() {
        Access rocks = new Access();
        int placed = BedrockIndicatorFlowerPlacementPlanner.place(
            BedrockOreDefinition.IndicatorFlower.none(), Optional.of(VEIN_MATERIAL),
            rocks, 0, 0, 320, 62, bound -> 0
        );
        assertEquals(12, placed);
        assertEquals(12, rocks.rocks.size());
        assertEquals(List.of(), rocks.flowers);

        int[] draws = {0};
        int empty = BedrockIndicatorFlowerPlacementPlanner.place(
            BedrockOreDefinition.IndicatorFlower.none(), Optional.empty(), new Access(),
            0, 0, 320, 62, bound -> {
                draws[0]++;
                return 0;
            }
        );
        assertEquals(0, empty);
        assertEquals(0, draws[0]);
    }

    @Test
    void rockOnlyPlacementIsRejectedWhenTheCarrierRefusesThePayload() {
        Access access = new Access();
        access.rockCarried = false;
        int[] draws = {0};
        int placed = place(access, Optional.of(VEIN_MATERIAL), bound -> {
            draws[0]++;
            return 0;
        });

        assertEquals(68, draws[0]);
        assertEquals(0, placed, "a refused payload must not count as placed");
        assertEquals(List.of(), access.rocks);
        assertTrue(access.rockAttempts > 0, "the carrier seam must still be consulted");
    }

    private static int place(
        Access access,
        Optional<MaterialId> payload,
        BedrockIndicatorFlowerPlacementPlanner.RollSource random
    ) {
        return BedrockIndicatorFlowerPlacementPlanner.place(
            FLOWER, payload, access, 0, 0, 320, 62, random
        );
    }

    private static final class Access
        implements BedrockIndicatorFlowerPlacementPlanner.Access {
        private final List<String> flowers = new ArrayList<>();
        private final List<String> rocks = new ArrayList<>();
        private boolean replaceable = true;
        private boolean supported = true;
        private boolean rockSurface = true;
        private boolean rockCarried = true;
        private boolean wide;
        private int rockAttempts;
        private BedrockIndicatorFlowerPlacementPlanner.CellKind surface =
            BedrockIndicatorFlowerPlacementPlanner.CellKind.OTHER_OPAQUE;

        @Override
        public boolean writableColumn(int x, int z) {
            return wide || (x >= 0 && x < 16 && z >= 0 && z < 16);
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
            flowers.add(x + "," + y + "," + z);
        }

        @Override
        public boolean rockSurfaceSupported(int x, int y, int z) {
            return rockSurface;
        }

        @Override
        public boolean placeRock(MaterialId payload, int x, int y, int z) {
            rockAttempts++;
            if (!rockCarried) {
                return false;
            }
            rocks.add(x + "," + y + "," + z + "|" + payload);
            return true;
        }
    }

    @Test
    void rockSurfaceGateIsAskedAtTheContactRow() {
        Access access = new Access();
        List<Integer> queriedRows = new ArrayList<>();
        BedrockIndicatorFlowerPlacementPlanner.Access spy =
            new BedrockIndicatorFlowerPlacementPlanner.Access() {
                @Override
                public boolean writableColumn(int x, int z) {
                    return access.writableColumn(x, z);
                }

                @Override
                public BedrockIndicatorFlowerPlacementPlanner.CellKind cell(
                    int x, int y, int z
                ) {
                    return access.cell(x, y, z);
                }

                @Override
                public boolean replaceable(int x, int y, int z) {
                    return access.replaceable(x, y, z);
                }

                @Override
                public boolean flowerAttemptAllowed(int x, int y, int z) {
                    return access.flowerAttemptAllowed(x, y, z);
                }

                @Override
                public boolean supports(BedrockIndicatorFlower flower, int x, int y, int z) {
                    return access.supports(flower, x, y, z);
                }

                @Override
                public void place(BedrockIndicatorFlower flower, int x, int y, int z) {
                    access.place(flower, x, y, z);
                }

                @Override
                public boolean rockSurfaceSupported(int x, int y, int z) {
                    queriedRows.add(y);
                    return access.rockSurfaceSupported(x, y, z);
                }

                @Override
                public boolean placeRock(MaterialId payload, int x, int y, int z) {
                    return access.placeRock(payload, x, y, z);
                }
            };
        int placed = BedrockIndicatorFlowerPlacementPlanner.place(
            FLOWER, Optional.of(VEIN_MATERIAL), spy, 0, 0, 320, 62, bound -> 0
        );

        assertEquals(12, placed);
        assertFalse(queriedRows.isEmpty());
        for (int row : queriedRows) {
            assertEquals(62, row, "the rock gate must be evaluated on the contact block");
        }
        for (String rock : access.rocks) {
            assertEquals("63", rock.split(",")[1], rock);
        }
    }
}
