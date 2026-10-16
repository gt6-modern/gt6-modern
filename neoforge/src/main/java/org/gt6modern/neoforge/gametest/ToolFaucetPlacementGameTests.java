// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.ToolFaucetBlock;

/** Source Faucet placement faces the clicked host face, exactly like the working fluid taps. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolFaucetPlacementGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos SUPPORT = new BlockPos(3, 2, 3);

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void faucetPlacedAgainstEveryHorizontalHostFacePointsBackAtIt(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        var block = faucetBlock();
        var item = block.asItem();
        require(item instanceof BlockItem, "Source faucet has no actual BlockItem");
        for (var clicked : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            var support = helper.absolutePos(SUPPORT);
            var target = support.relative(clicked);
            level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
            player.setPos(support.getX() + 4, support.getY() + 1, support.getZ() + 4);
            var stack = new ItemStack(item);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            var hit = new BlockHitResult(Vec3.atCenterOf(support)
                .add(Vec3.atLowerCornerOf(clicked.getNormal()).scale(0.5)), clicked, support, false);
            require(((BlockItem) item).place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit))
                .consumesAction(), "Faucet placement failed against the " + clicked + " host face");
            BlockState state = level.getBlockState(target);
            require(state.getBlock() == block, "Wrong block placed against the " + clicked + " host face: " + state);
            require(state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                && state.getValue(BlockStateProperties.HORIZONTAL_FACING) == clicked.getOpposite(),
                "Faucet against the " + clicked + " host face must face " + clicked.getOpposite()
                    + " toward its feeding crucible");
            level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 20)
    public void verticalClickedFacesDoNotPlaceAFaucet(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        var block = faucetBlock();
        var item = block.asItem();
        require(item instanceof BlockItem, "Source faucet has no actual BlockItem");
        for (var clicked : new Direction[] {Direction.UP, Direction.DOWN}) {
            var support = helper.absolutePos(SUPPORT);
            var target = support.relative(clicked);
            level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
            player.setPos(support.getX() + 4, support.getY() + 1, support.getZ() + 4);
            var stack = new ItemStack(item);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            var hit = new BlockHitResult(Vec3.atCenterOf(support)
                .add(Vec3.atLowerCornerOf(clicked.getNormal()).scale(0.5)), clicked, support, false);
            require(!((BlockItem) item).place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit))
                .consumesAction(), "Faucet must not place against the vertical " + clicked + " face");
            require(level.getBlockState(target).isAir(),
                "Vertical " + clicked + " placement must leave the target cell empty");
            level.setBlockAndUpdate(support, Blocks.AIR.defaultBlockState());
        }
        helper.succeed();
    }

    private static ToolFaucetBlock faucetBlock() {
        return (ToolFaucetBlock) BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/1700"));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
