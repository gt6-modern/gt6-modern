// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.FluidSpringDefinition;
import org.gt6modern.core.worldgen.NetherLavaSprings;
import org.junit.jupiter.api.Test;

class Gt6NetherLavaSpringFeatureTest {
    @Test
    void onlyTheNetherDimensionIsAccepted() {
        assertTrue(Gt6NetherLavaSpringFeature.supportsDimension(Level.NETHER));
        assertFalse(Gt6NetherLavaSpringFeature.supportsDimension(Level.OVERWORLD));
        assertFalse(Gt6NetherLavaSpringFeature.supportsDimension(Level.END));
    }

    @Test
    void floorGateReadsOnlyTheChunkCenterAtMinimumBuildHeight() {
        FakeAccess access = new FakeAccess();
        access.floorState = Blocks.BEDROCK.defaultBlockState();

        assertTrue(Gt6NetherLavaSpringFeature.hasBedrockFloor(access, 16, -32, -64));
        assertEquals("24,-64,-24", access.lastBedrockRead);
        assertEquals(1, access.bedrockReads);

        access.floorState = Blocks.NETHERRACK.defaultBlockState();
        assertFalse(Gt6NetherLavaSpringFeature.hasBedrockFloor(access, 16, -32, -64));
    }

    @Test
    void exactFloorAndSealStatesUseVanillaBlockIdentities() {
        assertTrue(Gt6NetherLavaSpringFeature.isExactBedrock(
            Blocks.BEDROCK.defaultBlockState()
        ));
        for (BlockState rejected : List.of(
                Blocks.AIR.defaultBlockState(),
                Blocks.CAVE_AIR.defaultBlockState(),
                Blocks.VOID_AIR.defaultBlockState(),
                Blocks.NETHERRACK.defaultBlockState(),
                Blocks.BASALT.defaultBlockState(),
                Blocks.BLACKSTONE.defaultBlockState(),
                Blocks.STONE.defaultBlockState(),
                Blocks.DEEPSLATE.defaultBlockState())) {
            assertFalse(Gt6NetherLavaSpringFeature.isExactBedrock(rejected));
        }

        BlockState seal = Gt6NetherLavaSpringFeature.netherrackSealState();
        assertSame(Blocks.NETHERRACK, seal.getBlock());
        assertEquals(
            "minecraft:netherrack",
            BuiltInRegistries.BLOCK.getKey(seal.getBlock()).toString()
        );
        assertFalse(seal.is(Blocks.DEEPSLATE));
    }

    @Test
    void probabilityIsOneInOneHundredWithOneDraw() {
        FixedRandom hit = new FixedRandom(0);
        assertTrue(Gt6NetherLavaSpringFeature.passesProbability(hit, 100));
        assertEquals(1, hit.draws);
        assertEquals(100, hit.lastBound);

        FixedRandom miss = new FixedRandom(99);
        assertFalse(Gt6NetherLavaSpringFeature.passesProbability(miss, 100));
        assertEquals(1, miss.draws);
        assertEquals(100, miss.lastBound);
    }

    @Test
    void bodyAndNetherrackSealUseTheExactShrinkingFloorFootprint() {
        FakeAccess access = new FakeAccess();
        BlockState lava = Blocks.LAVA.defaultBlockState();

        assertTrue(Gt6NetherLavaSpringFeature.placeBody(
            access, 0, 15, 0, 15, 0, lava
        ));

        assertEquals(556, access.bodyWrites);
        assertEquals(812, access.sealWrites);
        assertEquals(556, access.finalBlocks.values().stream()
            .filter(state -> state.is(Blocks.LAVA)).count());
        assertEquals(256, access.finalBlocks.values().stream()
            .filter(state -> state.is(Blocks.NETHERRACK)).count());
        assertSame(Blocks.NETHERRACK, access.finalBlocks.get("0,1,0").getBlock());
        assertSame(Blocks.LAVA, access.finalBlocks.get("1,1,1").getBlock());
        assertSame(Blocks.NETHERRACK, access.finalBlocks.get("6,7,6").getBlock());
        assertNull(access.finalBlocks.get("5,7,5"));
        assertTrue(access.finalBlocks.values().stream()
            .noneMatch(state -> state.is(Blocks.DEEPSLATE)));
    }

    @Test
    void unwritableOrFailedBodyWritesReturnFalse() {
        FakeAccess unwritable = new FakeAccess();
        unwritable.writable = false;
        assertFalse(Gt6NetherLavaSpringFeature.placeBody(
            unwritable, 0, 15, 0, 15, 0, Blocks.LAVA.defaultBlockState()
        ));
        assertTrue(unwritable.finalBlocks.isEmpty());

        FakeAccess failed = new FakeAccess();
        failed.bodyWriteSucceeds = false;
        assertFalse(Gt6NetherLavaSpringFeature.placeBody(
            failed, 0, 15, 0, 15, 0, Blocks.LAVA.defaultBlockState()
        ));
    }

    @Test
    void bodyLookupAcceptsOnlyTheConfiguredVanillaLavaIdentity() {
        assertSame(
            Blocks.LAVA,
            Gt6NetherLavaSpringFeature.resolveBodyBlock(NetherLavaSprings.LAVA)
        );
        FluidSpringDefinition unknownVanilla = spring(
            NamespacedId.parse("minecraft:water")
        );
        assertNull(Gt6NetherLavaSpringFeature.resolveBodyBlock(unknownVanilla));
        FluidSpringDefinition unknownGt6 = spring(
            NamespacedId.parse("gt6modern:not_registered")
        );
        assertNull(Gt6NetherLavaSpringFeature.resolveBodyBlock(unknownGt6));
    }

    @Test
    void productionBodyLoopConsumesAll216RollsBeforeEachBedrockProbeInIXZOrder() {
        SpringAccess access = new SpringAccess();
        access.floorState = Blocks.BEDROCK.defaultBlockState();
        FixedRandom rolls = new FixedRandom(0, access.events);
        assertTrue(Gt6NetherLavaSpringFeature.placeBody(access, 0, 15, 0, 15, 0,
            Blocks.LAVA.defaultBlockState(), rolls, NetherLavaSprings.LAVA));
        assertEquals(216, rolls.draws);
        assertEquals(100, access.springPositions.size(), "overlapping floors are replaced only once");
        assertEquals(432, access.events.size());
        for (int index = 0; index < 216; index++) {
            assertEquals("roll:16", access.events.get(index * 2));
            assertTrue(access.events.get(index * 2 + 1).startsWith("probe:"));
        }
        assertEquals("3,0,3", access.springPositions.getFirst());
        assertEquals("3,0,12", access.springPositions.get(9));
        assertEquals("4,0,3", access.springPositions.get(10));
        assertEquals("12,0,12", access.springPositions.getLast());
    }

    private static FluidSpringDefinition spring(NamespacedId bodyBlock) {
        FluidId lava = new FluidId("minecraft", "lava");
        return new FluidSpringDefinition(
            "fixture", 100, lava, bodyBlock, lava, 500, 1
        );
    }

    private static final class FixedRandom extends Random {
        private final int value;
        private final List<String> events;
        private int draws;
        private int lastBound;

        private FixedRandom(int value) {
            this(value, null);
        }
        private FixedRandom(int value, List<String> events) {
            this.value = value;
            this.events = events;
        }

        @Override
        public int nextInt(int bound) {
            draws++;
            lastBound = bound;
            if (events != null) events.add("roll:" + bound);
            return value;
        }
    }

    private static class FakeAccess
            implements Gt6NetherLavaSpringFeature.LavaPlacementAccess {
        protected BlockState floorState = Blocks.NETHERRACK.defaultBlockState();
        private boolean writable = true;
        private boolean bodyWriteSucceeds = true;
        private int bedrockReads;
        private String lastBedrockRead;
        private int sealWrites;
        private int bodyWrites;
        protected final Map<String, BlockState> finalBlocks = new HashMap<>();

        @Override
        public BlockState blockState(int x, int y, int z) {
            bedrockReads++;
            lastBedrockRead = key(x, y, z);
            return floorState;
        }

        @Override
        public boolean isSolid(int x, int y, int z) {
            return false;
        }

        @Override
        public boolean canWrite(int x, int y, int z) {
            return writable;
        }

        @Override
        public boolean setSeal(
            int x,
            int y,
            int z,
            BlockState sealState
        ) {
            sealWrites++;
            finalBlocks.put(key(x, y, z), sealState);
            return true;
        }

        @Override
        public boolean setBody(int x, int y, int z, BlockState bodyState) {
            bodyWrites++;
            if (bodyWriteSucceeds) {
                finalBlocks.put(key(x, y, z), bodyState);
            }
            return bodyWriteSucceeds;
        }

        protected static String key(int x, int y, int z) {
            return x + "," + y + "," + z;
        }
    }

    private static final class SpringAccess extends FakeAccess
            implements Gt6NetherLavaSpringFeature.WorldGenSpringAccess {
        private final java.util.ArrayList<String> springPositions = new java.util.ArrayList<>();
        private final java.util.ArrayList<String> events = new java.util.ArrayList<>();

        @Override public BlockState blockState(int x, int y, int z) {
            events.add("probe:" + key(x, y, z));
            return finalBlocks.getOrDefault(key(x, y, z), floorState);
        }

        @Override
        public void placeSpring(int x, int y, int z, FluidSpringDefinition spring) {
            springPositions.add(key(x, y, z));
            finalBlocks.put(key(x, y, z), Blocks.END_PORTAL_FRAME.defaultBlockState());
        }
    }
}
