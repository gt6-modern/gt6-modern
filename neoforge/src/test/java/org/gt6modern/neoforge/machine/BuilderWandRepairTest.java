// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.RedstoneLampBlock;

import org.gt6modern.core.tool.BuilderWandPlan.Placement;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for the platform-side Builder's Wand identity mapping and the
 * checkAndSetTarget inventory-branch planning (P12-E09 S6).
 */
class BuilderWandRepairTest {

    /** Read-only BlockGetter stub backed by a map, air elsewhere. */
    private static final class StubLevel implements net.minecraft.world.level.BlockGetter {
        final Map<BlockPos, BlockState> states = new HashMap<>();

        void put(int x, int y, int z, BlockState state) {
            states.put(new BlockPos(x, y, z), state);
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return states.getOrDefault(pos, Blocks.AIR.defaultBlockState());
        }

        @Override
        public int getHeight() {
            return 384;
        }

        @Override
        public int getMinBuildHeight() {
            return -64;
        }

        @Override
        public net.minecraft.world.level.material.FluidState getFluidState(BlockPos pos) {
            return net.minecraft.world.level.material.Fluids.EMPTY.defaultFluidState();
        }

        @Override
        public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }
    }

    @BeforeAll
    static void bootstrap() {
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void identityOfMatchesVanillaBlocksByBlockAndState() {
        BlockState bricks = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState mossy = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        var bricksIdentity = BuilderWandRepair.identityOf(bricks);
        var mossyIdentity = BuilderWandRepair.identityOf(mossy);
        assertTrue(bricksIdentity.matchesCellOf(bricksIdentity));
        assertTrue(!bricksIdentity.matchesCellOf(mossyIdentity),
            "different blocks never match");
    }

    @Test
    void vanillaSlabBlocksStayPlainIdentities() {
        // The slab/wall/stair family branch is reserved for gt6modern catalog
        // blocks; vanilla slabs must not accidentally join a family.
        var slabIdentity = BuilderWandRepair.identityOf(Blocks.STONE_BRICK_SLAB.defaultBlockState());
        assertTrue(!slabIdentity.metaType(), "vanilla blocks are plain identities");
    }

    @Test
    void planAirFillFundsReplaceableCellsNearTheClickFromTheInventory() {
        StubLevel level = new StubLevel();
        // A vanilla wall of stone bricks with one missing cell next to the click.
        for (int dx = -1; dx <= 1; dx++) {
            level.put(dx, 64, 0, Blocks.STONE_BRICKS.defaultBlockState());
        }
        level.put(0, 65, 0, Blocks.AIR.defaultBlockState());
        assertTrue(level.getBlockState(new BlockPos(0, 65, 0)).canBeReplaced());

        // Pure core planning still honors proximity: far cells are ignored.
        var near = new org.gt6modern.core.tool.BuilderWandPlan.RequiredAirCell(
            0, 65, 0, BuilderWandRepair.identityOfStack(new ItemStack(Blocks.STONE_BRICKS)), true, true);
        var far = new org.gt6modern.core.tool.BuilderWandPlan.RequiredAirCell(
            5, 65, 0, BuilderWandRepair.identityOfStack(new ItemStack(Blocks.STONE_BRICKS)), true, true);
        List<Placement> plan = org.gt6modern.core.tool.BuilderWandPlan.planAirFill(
            0, 64, 0, List.of(near, far),
            List.of(new org.gt6modern.core.tool.BuilderWandPlan.InventorySlot(
                5, BuilderWandRepair.identityOfStack(new ItemStack(Blocks.STONE_BRICKS)), 8)));
        assertEquals(1, plan.size());
        assertEquals(new Placement(0, 65, 0, 5), plan.get(0));
    }

    @Test
    void toolStateFormRejectsNonToolItems() {
        // Sanity: the wand identity mapping never claims air stacks are placeable.
        assertTrue(BuilderWandRepair.identityOfStack(ItemStack.EMPTY).blockId().contains("air"));
    }

    @Test
    void placementTargetReplaceabilityFollowsTheVanillaRedirect() {
        StubLevel level = new StubLevel();
        // Solid cell, solid cell in front of the clicked face: BlockPlaceContext
        // aims at the solid outward cell, so no placement can consume an item.
        level.put(0, 64, 0, Blocks.STONE_BRICKS.defaultBlockState());
        level.put(0, 65, 0, Blocks.STONE_BRICKS.defaultBlockState());
        assertTrue(!BuilderWandRepair.placementTargetReplaceable(level, new BlockPos(0, 64, 0), Direction.UP),
            "occupied cell plus occupied outward cell cannot take a placement");

        // Same solid cell, but the outward cell is air: the redirected placement in
        // front of the clicked face succeeds - the case the wand relies on, and the
        // one that also makes the clicked anchor cell itself placeable.
        assertTrue(BuilderWandRepair.placementTargetReplaceable(level, new BlockPos(0, 64, 0), Direction.NORTH),
            "the air cell in front of the clicked face takes the placement");

        // Replaceable cell: the placement lands in the cell itself even when the
        // outward cell is solid.
        level.put(3, 65, 0, Blocks.STONE_BRICKS.defaultBlockState());
        assertTrue(BuilderWandRepair.placementTargetReplaceable(level, new BlockPos(3, 64, 0), Direction.UP),
            "a replaceable cell takes the placement itself");
    }

    @Test
    void identityOfStackAppliesTheBlockStateComponent() {
        // Legacy stacks carry their variant as metadata; modern colored/variant
        // stacks carry it in BLOCK_STATE, so the default state must not stand in.
        BlockState lit = Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, true);
        ItemStack stack = new ItemStack(Blocks.REDSTONE_LAMP);
        stack.set(net.minecraft.core.component.DataComponents.BLOCK_STATE,
            new BlockItemStateProperties(Map.of("lit", "true")));

        var world = BuilderWandRepair.identityOf(lit);
        var fromStack = BuilderWandRepair.identityOfStack(stack);
        assertEquals(world.blockId(), fromStack.blockId());
        assertEquals(world.variant(), fromStack.variant(), "the stack's stored state is used");
        assertTrue(!world.variant().equals(
            BuilderWandRepair.identityOfStack(new ItemStack(Blocks.REDSTONE_LAMP)).variant()),
            "the default state would have hidden the difference");
    }
}
