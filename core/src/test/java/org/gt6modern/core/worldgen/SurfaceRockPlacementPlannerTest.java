// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

class SurfaceRockPlacementPlannerTest {
    private static final NamespacedId OVERWORLD = new NamespacedId(
        "minecraft",
        "overworld"
    );

    @Test
    void replacementSamplingCollapsesDuplicatesBeforeTheProbabilityGate() {
        ScriptedRolls rolls = new ScriptedRolls(
            List.of(4, 7, 4, 7, 0, 1),
            List.of(16, 16, 16, 16, 3, 2)
        );

        List<SurfaceRockPlacement> placements = SurfaceRockPlacementPlanner.plan(
            3,
            -2,
            OverworldSurfaceRocks.DEFINITION,
            rolls,
            (x, z) -> OptionalInt.of(80)
        );

        assertEquals(
            List.of(new SurfaceRockPlacement(52, 80, -25, SurfaceRockPayload.STONE_ROCK)),
            placements
        );
        rolls.assertExhausted();
    }

    @Test
    void xThenZTraversalConsumesPayloadOnlyAfterTerrainProbeSucceeds() {
        ScriptedRolls rolls = new ScriptedRolls(
            List.of(5, 9, 2, 3, 0, 0, 0, 0, 0),
            List.of(16, 16, 16, 16, 3, 3, 2, 12, 4)
        );
        List<String> probes = new ArrayList<>();

        List<SurfaceRockPlacement> placements = SurfaceRockPlacementPlanner.plan(
            0,
            0,
            OverworldSurfaceRocks.DEFINITION,
            rolls,
            (x, z) -> {
                probes.add(x + "," + z);
                return x == 2 && z == 3 ? OptionalInt.empty() : OptionalInt.of(64);
            }
        );

        assertEquals(List.of("2,3", "5,9"), probes);
        assertEquals(
            List.of(new SurfaceRockPlacement(
                5,
                64,
                9,
                SurfaceRockPayload.METEORIC_IRON_RAW_ORE
            )),
            placements
        );
        rolls.assertExhausted();
    }

    @Test
    void defaultPayloadTreeHasTheExactNinetySixWayLegacyDistribution() {
        Map<SurfaceRockPayload, Integer> counts = new EnumMap<>(SurfaceRockPayload.class);
        for (int amountRoll = 0; amountRoll < 2; amountRoll++) {
            for (int rareRoll = 0; rareRoll < 12; rareRoll++) {
                for (int rawRoll = 0; rawRoll < 4; rawRoll++) {
                    int[] values = {amountRoll, rareRoll, rawRoll};
                    int[] cursor = {0};
                    SurfaceRockPayload payload = SurfaceRockPlacementPlanner.selectPayload(
                        2,
                        bound -> values[cursor[0]++]
                    );
                    counts.merge(payload, 1, Integer::sum);
                }
            }
        }

        assertEquals(48, counts.get(SurfaceRockPayload.STONE_ROCK));
        assertEquals(44, counts.get(SurfaceRockPayload.FLINT));
        assertEquals(3, counts.get(SurfaceRockPayload.METEORIC_IRON_ROCK));
        assertEquals(1, counts.get(SurfaceRockPayload.METEORIC_IRON_RAW_ORE));
    }

    @Test
    void fixedSeedPlansAreRepeatableAndIndependentOfChunkTraversalOrder() {
        List<Chunk> chunks = List.of(
            new Chunk(-8, 5),
            new Chunk(0, 0),
            new Chunk(17, -31),
            new Chunk(2, 9)
        );
        List<SurfaceRockPlacement> forward = plan(chunks);
        List<Chunk> reverseChunks = new ArrayList<>(chunks);
        Collections.reverse(reverseChunks);
        List<SurfaceRockPlacement> reverse = plan(reverseChunks);

        assertEquals(forward, reverse);
        assertEquals(forward, plan(chunks));
        assertNotEquals(
            SurfaceRockPlacementPlanner.identitySeed(
                602_214_076_000L,
                OVERWORLD,
                OverworldSurfaceRocks.ID,
                0,
                0
            ),
            SurfaceRockPlacementPlanner.identitySeed(
                602_214_076_000L,
                new NamespacedId("example", "mining"),
                OverworldSurfaceRocks.ID,
                0,
                0
            )
        );
    }

    @Test
    void reviewedSeedFreezesCoordinatesHeightAndPayload() {
        assertEquals(
            -5_267_401_844_345_679_559L,
            SurfaceRockPlacementPlanner.identitySeed(
                602_214_076_000L,
                OVERWORLD,
                OverworldSurfaceRocks.ID,
                0,
                4
            )
        );
        assertEquals(
            List.of(new SurfaceRockPlacement(
                5,
                78,
                71,
                SurfaceRockPayload.METEORIC_IRON_ROCK
            )),
            SurfaceRockPlacementPlanner.plan(
                602_214_076_000L,
                OVERWORLD,
                0,
                4,
                OverworldSurfaceRocks.DEFINITION,
                (x, z) -> OptionalInt.of(70 + Math.floorMod(x + z, 17))
            )
        );
    }

    @Test
    void definitionsAndHarvestRollsFailClosed() {
        assertThrows(IllegalArgumentException.class, () -> new SurfaceRockDefinition(
            OverworldSurfaceRocks.ID,
            0,
            3
        ));
        assertThrows(IllegalArgumentException.class, () -> new SurfaceRockDefinition(
            OverworldSurfaceRocks.ID,
            2,
            0
        ));
        assertEquals(1, SurfaceRockHarvest.breakDropCount(0, 0));
        assertEquals(4, SurfaceRockHarvest.breakDropCount(3, 3));
        assertThrows(
            IllegalArgumentException.class,
            () -> SurfaceRockHarvest.breakDropCount(1, 2)
        );
    }

    private static List<SurfaceRockPlacement> plan(List<Chunk> chunks) {
        List<SurfaceRockPlacement> placements = new ArrayList<>();
        for (Chunk chunk : chunks) {
            placements.addAll(SurfaceRockPlacementPlanner.plan(
                602_214_076_000L,
                OVERWORLD,
                chunk.x,
                chunk.z,
                OverworldSurfaceRocks.DEFINITION,
                (x, z) -> OptionalInt.of(70 + Math.floorMod(x + z, 17))
            ));
        }
        placements.sort(SurfaceRockPlacement::compareTo);
        return List.copyOf(placements);
    }

    private record Chunk(int x, int z) {
    }

    private static final class ScriptedRolls
            implements SurfaceRockPlacementPlanner.RollSource {
        private final ArrayDeque<Integer> values;
        private final ArrayDeque<Integer> bounds;

        private ScriptedRolls(List<Integer> values, List<Integer> bounds) {
            this.values = new ArrayDeque<>(values);
            this.bounds = new ArrayDeque<>(bounds);
        }

        @Override
        public int nextInt(int bound) {
            assertEquals(bounds.removeFirst(), bound, "random bound");
            int value = values.removeFirst();
            if (value < 0 || value >= bound) {
                throw new AssertionError("Scripted roll " + value + " outside bound " + bound);
            }
            return value;
        }

        private void assertExhausted() {
            assertEquals(List.of(), List.copyOf(values));
            assertEquals(List.of(), List.copyOf(bounds));
        }
    }
}
