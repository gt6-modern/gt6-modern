// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.worldgen.NetherRacks;
import org.gt6modern.neoforge.block.NetherRackBlock;
import org.gt6modern.neoforge.block.NetherRackVariant;
import org.junit.jupiter.api.Test;

class Gt6NetherRacksFeatureTest {
    private static final List<Block> ACCEPTED_SUPPORTS = List.of(
        Blocks.SOUL_SAND, Blocks.SOUL_SOIL, Blocks.GRAVEL, Blocks.NETHER_BRICKS,
        Blocks.NETHERRACK, Blocks.BEDROCK, Blocks.BASALT,
        Blocks.POLISHED_BASALT, Blocks.BLACKSTONE, Blocks.GILDED_BLACKSTONE,
        Blocks.MAGMA_BLOCK, Blocks.NETHER_GOLD_ORE, Blocks.NETHER_QUARTZ_ORE,
        Blocks.ANCIENT_DEBRIS, Blocks.CRIMSON_NYLIUM, Blocks.WARPED_NYLIUM
    );

    @Test
    void vanillaNetherUsesTheLogicalCeilingNotThePhysicalBuildCeiling() {
        assertEquals(127, Gt6NetherRacksFeature.logicalCeilingY(0, 128));
        assertFalse(Gt6NetherRacksFeature.logicalCeilingY(0, 128) == 255);
        assertEquals(63, Gt6NetherRacksFeature.logicalCeilingY(-64, 128));
        assertThrows(
            IllegalArgumentException.class,
            () -> Gt6NetherRacksFeature.logicalCeilingY(0, 0)
        );
    }

    @Test
    void ceilingProbeSelectsTheExactLegacyBands() {
        assertEquals(47, Gt6NetherRacksFeature.bandTop(new FixedRandom(0), true));
        assertEquals(246, Gt6NetherRacksFeature.bandTop(new FixedRandom(199), true));
        assertEquals(47, Gt6NetherRacksFeature.bandTop(new FixedRandom(0), false));
        assertEquals(126, Gt6NetherRacksFeature.bandTop(new FixedRandom(79), false));
    }

    @Test
    void descendingScanNeverExceedsFortyCellsOrCrossesTheMinimumBuildHeight() {
        assertEquals(246, Gt6NetherRacksFeature.scanStartY(256, 246));
        assertEquals(255, Gt6NetherRacksFeature.scanStartY(256, 999));
        for (int start : List.of(-63, 0, 47, 126, 246)) {
            int floor = Gt6NetherRacksFeature.scanFloorExclusive(-64, start);
            assertTrue(start - floor <= 40);
            assertTrue(floor >= -64);
        }
        assertEquals(7, Gt6NetherRacksFeature.scanFloorExclusive(0, 47));
    }

    @Test
    void explicitClassifierCoversReviewedTerrainAndRejectsShapeProxies() {
        assertContact(Blocks.SOUL_SAND.defaultBlockState(), NetherRacks.Contact.SOUL_SAND);
        assertContact(Blocks.SOUL_SOIL.defaultBlockState(), NetherRacks.Contact.SOUL_SAND);
        assertContact(Blocks.GRAVEL.defaultBlockState(), NetherRacks.Contact.GRAVEL);
        assertContact(Blocks.NETHER_BRICKS.defaultBlockState(), NetherRacks.Contact.NETHER_BRICK);
        for (Block natural : List.of(
                Blocks.NETHERRACK, Blocks.BEDROCK, Blocks.BASALT,
                Blocks.POLISHED_BASALT, Blocks.BLACKSTONE,
                Blocks.GILDED_BLACKSTONE, Blocks.MAGMA_BLOCK,
                Blocks.NETHER_GOLD_ORE, Blocks.NETHER_QUARTZ_ORE,
                Blocks.ANCIENT_DEBRIS, Blocks.CRIMSON_NYLIUM,
                Blocks.WARPED_NYLIUM)) {
            assertContact(natural.defaultBlockState(), NetherRacks.Contact.OTHER_ROCK);
        }
        for (Block rejected : List.of(
                Blocks.AIR, Blocks.CAVE_AIR, Blocks.VOID_AIR, Blocks.LAVA,
                Blocks.NETHER_WART_BLOCK, Blocks.WARPED_WART_BLOCK,
                Blocks.SHROOMLIGHT, Blocks.GLOWSTONE, Blocks.STONE_BRICKS,
                Blocks.IRON_BLOCK, Blocks.QUARTZ_BLOCK)) {
            assertTrue(NetherRackContacts.classify(rejected.defaultBlockState()).isEmpty());
        }
    }

    @Test
    void productionPlacementAndSurvivalAcceptEveryReviewedNaturalContact() {
        NetherRackBlock rack = org.gt6modern.neoforge.registration.Gt6Blocks
            .NETHER_ROCK_INDICATOR.get();
        for (Block support : ACCEPTED_SUPPORTS) {
            FakeAccess access = new FakeAccess(support.defaultBlockState());
            assertTrue(Gt6NetherRacksFeature.placeRackOnContact(
                access, 3, 63, 5, rack, new FixedRandom(0)
            ));
            assertTrue(NetherRackBlock.canSurviveOn(support.defaultBlockState(), false));
            assertSame(
                NetherRackVariant.NETHER_QUARTZ_GEM,
                NetherRackBlock.variant(access.writtenState)
            );
            assertEquals(64, access.writtenY);
        }
    }

    @Test
    void productionSchedulerLocksGateAttemptsDrawOrderLogicalProbeAndDebrisRoll() {
        ScheduleObservation observation = runSuccessfulSchedule(true, 2, 0);
        assertTrue(observation.placed());
        assertEquals(16, observation.access().writes);
        assertEquals(16, observation.access().ceilingProbes);
        assertEquals(expectedBedrockDebrisTrace(), observation.trace());
    }

    @Test
    void productionSchedulerGateShortCircuitsAllLaterDrawsAndWorldReads() {
        List<String> trace = new ArrayList<>();
        RecordingRandom random = new RecordingRandom(
            trace, List.of(true), List.of()
        );
        TracingScheduleAccess access = new TracingScheduleAccess(trace, true, true);
        assertFalse(Gt6NetherRacksFeature.placeRacksInChunk(
            access, 0, 0, 0, 256, 128, rack(), random
        ));
        assertEquals(List.of("random:boolean=true"), trace);
        assertEquals(0, access.ceilingProbes);
        assertEquals(0, access.writes);
    }

    @Test
    void productionSchedulerUsesTheNonBedrockBandAndCapsEveryScanAtFortyCells() {
        ScheduleObservation nonBedrock = runSuccessfulSchedule(false, 0, null);
        assertTrue(nonBedrock.placed());
        assertEquals(16, nonBedrock.trace().stream()
            .filter("random:int(80)=0"::equals).count());
        assertEquals(0, nonBedrock.trace().stream()
            .filter(event -> event.startsWith("random:int(200)=")).count());

        List<String> trace = new ArrayList<>();
        List<Integer> draws = new ArrayList<>();
        for (int attempt = 0; attempt < 16; attempt++) {
            Collections.addAll(draws, 0, 0, 199);
        }
        RecordingRandom random = new RecordingRandom(
            trace, List.of(false), draws
        );
        TracingScheduleAccess airOnly = new TracingScheduleAccess(trace, true, false);
        assertFalse(Gt6NetherRacksFeature.placeRacksInChunk(
            airOnly, 0, 0, 0, 256, 128, rack(), random
        ));
        assertEquals(16, airOnly.ceilingProbes);
        assertEquals(16 * 40, airOnly.scanYs.size());
        assertTrue(airOnly.scanYs.stream().allMatch(y -> y >= 207 && y <= 246));
        assertEquals(0, airOnly.writes);
    }

    @Test
    void scheduleOracleRejectsGateAttemptOrderPhysicalCeilingAndPayloadMutations() {
        List<String> expected = expectedBedrockDebrisTrace();
        List<String> actual = runSuccessfulSchedule(true, 2, 0).trace();
        assertEquals(expected, actual);

        List<List<String>> mutants = new ArrayList<>();
        mutants.add(mutate(actual, 0, "random:boolean=true"));

        List<String> fifteenAttempts = new ArrayList<>(actual);
        fifteenAttempts.subList(fifteenAttempts.size() - 12, fifteenAttempts.size()).clear();
        mutants.add(fifteenAttempts);

        List<String> swappedCoordinates = new ArrayList<>(actual);
        Collections.swap(swappedCoordinates, 1, 2);
        mutants.add(swappedCoordinates);

        int ceilingProbe = actual.indexOf("state(1,127,2)");
        mutants.add(mutate(actual, ceilingProbe, "state(1,255,2)"));

        int rawPayload = actual.indexOf("set(1,48,2,ANCIENT_DEBRIS_RAW_ORE)");
        mutants.add(mutate(actual, rawPayload, "set(1,48,2,ANCIENT_DEBRIS_ROCK)"));

        for (List<String> mutant : mutants) {
            assertThrows(AssertionError.class, () -> assertEquals(expected, mutant));
        }
    }

    @Test
    void productionPlacementFailsClosedForTargetWriteLiquidAndContactMutations() {
        NetherRackBlock rack = org.gt6modern.neoforge.registration.Gt6Blocks
            .NETHER_ROCK_INDICATOR.get();
        FakeAccess blocked = new FakeAccess(Blocks.NETHERRACK.defaultBlockState());
        blocked.target = Blocks.FIRE.defaultBlockState();
        assertFalse(Gt6NetherRacksFeature.placeRackOnContact(
            blocked, 0, 63, 0, rack, new FixedRandom(0)
        ));

        FakeAccess unwritable = new FakeAccess(Blocks.NETHERRACK.defaultBlockState());
        unwritable.writable = false;
        assertFalse(Gt6NetherRacksFeature.placeRackOnContact(
            unwritable, 0, 63, 0, rack, new FixedRandom(0)
        ));

        FakeAccess liquid = new FakeAccess(Blocks.SOUL_SAND.defaultBlockState());
        liquid.liquidNeighbor = true;
        assertFalse(Gt6NetherRacksFeature.placeRackOnContact(
            liquid, 0, 63, 0, rack, new FixedRandom(0)
        ));
        assertFalse(NetherRackBlock.canSurviveOn(
            Blocks.SOUL_SAND.defaultBlockState(), true
        ));

        FakeAccess rejected = new FakeAccess(Blocks.STONE_BRICKS.defaultBlockState());
        assertFalse(Gt6NetherRacksFeature.placeRackOnContact(
            rejected, 0, 63, 0, rack, new FixedRandom(0)
        ));
        assertFalse(NetherRackBlock.canSurviveOn(
            Blocks.STONE_BRICKS.defaultBlockState(), false
        ));
    }

    private static void assertContact(BlockState state, NetherRacks.Contact expected) {
        assertSame(expected, NetherRackContacts.classify(state).orElseThrow());
        assertSame(expected, Gt6NetherRacksFeature.classifyContact(state));
    }

    private static NetherRackBlock rack() {
        return org.gt6modern.neoforge.registration.Gt6Blocks
            .NETHER_ROCK_INDICATOR.get();
    }

    private static ScheduleObservation runSuccessfulSchedule(
        boolean ceilingBedrock,
        int branch,
        Integer debrisRoll
    ) {
        List<String> trace = new ArrayList<>();
        List<Integer> draws = new ArrayList<>();
        for (int attempt = 0; attempt < 16; attempt++) {
            Collections.addAll(draws, 1, 2, 0, branch);
            if (debrisRoll != null) {
                draws.add(debrisRoll);
            }
        }
        RecordingRandom random = new RecordingRandom(
            trace, List.of(false), draws
        );
        TracingScheduleAccess access = new TracingScheduleAccess(
            trace, ceilingBedrock, true
        );
        boolean placed = Gt6NetherRacksFeature.placeRacksInChunk(
            access, 0, 0, 0, 256, 128, rack(), random
        );
        random.assertExhausted();
        return new ScheduleObservation(placed, List.copyOf(trace), access);
    }

    private static List<String> expectedBedrockDebrisTrace() {
        List<String> expected = new ArrayList<>();
        expected.add("random:boolean=false");
        for (int attempt = 0; attempt < 16; attempt++) {
            Collections.addAll(
                expected,
                "random:int(16)=1",
                "random:int(16)=2",
                "state(1,127,2)",
                "random:int(200)=0",
                "state(1,47,2)",
                "state(1,47,2)",
                "state(1,48,2)",
                "write(1,48,2)",
                "liquid(1,48,2)",
                "random:int(24)=2",
                "random:int(4)=0",
                "set(1,48,2,ANCIENT_DEBRIS_RAW_ORE)"
            );
        }
        return List.copyOf(expected);
    }

    private static List<String> mutate(List<String> source, int index, String replacement) {
        List<String> mutant = new ArrayList<>(source);
        mutant.set(index, replacement);
        return mutant;
    }

    private static final class FixedRandom extends Random {
        private final int value;

        private FixedRandom(int value) {
            this.value = value;
        }

        @Override
        public int nextInt(int bound) {
            if (value < 0 || value >= bound) {
                throw new AssertionError("fixed value " + value + " outside bound " + bound);
            }
            return value;
        }
    }

    private static final class RecordingRandom extends Random {
        private final List<String> trace;
        private final Deque<Boolean> booleans;
        private final Deque<Integer> integers;

        private RecordingRandom(
            List<String> trace,
            List<Boolean> booleans,
            List<Integer> integers
        ) {
            this.trace = trace;
            this.booleans = new ArrayDeque<>(booleans);
            this.integers = new ArrayDeque<>(integers);
        }

        @Override
        public boolean nextBoolean() {
            if (booleans.isEmpty()) {
                throw new AssertionError("unexpected nextBoolean()");
            }
            boolean value = booleans.removeFirst();
            trace.add("random:boolean=" + value);
            return value;
        }

        @Override
        public int nextInt(int bound) {
            if (integers.isEmpty()) {
                throw new AssertionError("unexpected nextInt(" + bound + ")");
            }
            int value = integers.removeFirst();
            if (value < 0 || value >= bound) {
                throw new AssertionError("scripted value " + value + " outside " + bound);
            }
            trace.add("random:int(" + bound + ")=" + value);
            return value;
        }

        private void assertExhausted() {
            assertTrue(booleans.isEmpty(), "unconsumed boolean draws");
            assertTrue(integers.isEmpty(), "unconsumed integer draws: " + integers);
        }
    }

    private static final class TracingScheduleAccess
            implements Gt6NetherRacksFeature.RackPlacementAccess {
        private final List<String> trace;
        private final boolean ceilingBedrock;
        private final boolean contactAtBand;
        private final List<Integer> scanYs = new ArrayList<>();
        private int ceilingProbes;
        private int writes;

        private TracingScheduleAccess(
            List<String> trace,
            boolean ceilingBedrock,
            boolean contactAtBand
        ) {
            this.trace = trace;
            this.ceilingBedrock = ceilingBedrock;
            this.contactAtBand = contactAtBand;
        }

        @Override
        public BlockState blockState(int x, int y, int z) {
            trace.add("state(" + x + "," + y + "," + z + ")");
            if (y == 127) {
                ceilingProbes++;
                return ceilingBedrock
                    ? Blocks.BEDROCK.defaultBlockState()
                    : Blocks.NETHERRACK.defaultBlockState();
            }
            if (contactAtBand && y == 47) {
                return Blocks.NETHERRACK.defaultBlockState();
            }
            if (!contactAtBand) {
                scanYs.add(y);
            }
            return Blocks.AIR.defaultBlockState();
        }

        @Override
        public boolean canWrite(int x, int y, int z) {
            trace.add("write(" + x + "," + y + "," + z + ")");
            return true;
        }

        @Override
        public boolean hasLiquidNeighbor(int x, int y, int z) {
            trace.add("liquid(" + x + "," + y + "," + z + ")");
            return false;
        }

        @Override
        public boolean setBlock(int x, int y, int z, BlockState state) {
            trace.add("set(" + x + "," + y + "," + z + ","
                + NetherRackBlock.variant(state).name() + ")");
            writes++;
            return true;
        }
    }

    private record ScheduleObservation(
        boolean placed,
        List<String> trace,
        TracingScheduleAccess access
    ) {
    }

    private static final class FakeAccess
            implements Gt6NetherRacksFeature.RackPlacementAccess {
        private final BlockState support;
        private BlockState target = Blocks.AIR.defaultBlockState();
        private boolean writable = true;
        private boolean liquidNeighbor;
        private BlockState writtenState;
        private int writtenY;

        private FakeAccess(BlockState support) {
            this.support = support;
        }

        @Override
        public BlockState blockState(int x, int y, int z) {
            return y == 63 ? support : target;
        }

        @Override
        public boolean canWrite(int x, int y, int z) {
            return writable;
        }

        @Override
        public boolean hasLiquidNeighbor(int x, int y, int z) {
            return liquidNeighbor;
        }

        @Override
        public boolean setBlock(int x, int y, int z, BlockState state) {
            writtenY = y;
            writtenState = state;
            return true;
        }
    }
}
