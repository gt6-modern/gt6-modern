// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
    void productionPlacementAndSurvivalAcceptSoulSandAndSoulSoil() {
        NetherRackBlock rack = org.gt6modern.neoforge.registration.Gt6Blocks
            .NETHER_ROCK_INDICATOR.get();
        for (Block support : List.of(Blocks.SOUL_SAND, Blocks.SOUL_SOIL)) {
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
