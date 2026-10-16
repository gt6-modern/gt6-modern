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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolGrindstoneGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void sandstoneFillsTheActualEmptyGrindstoneOnlyOnce(GameTestHelper helper) {
        BlockPos relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/32703")));
        helper.setBlock(relative.above(), Blocks.AIR);
        var pos = helper.absolutePos(relative);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.getX() + 2, pos.getY() + 1, pos.getZ() + .5);
        ItemStack sandstone = new ItemStack(Items.SANDSTONE, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, sandstone);
        // Far top corner is outside both source facing-dependent recipe-view regions.
        var hit = new BlockHitResult(new Vec3(pos.getX() + .9, pos.getY() + 1, pos.getZ() + .9),
            Direction.UP, pos, false);
        player.gameMode.useItemOn(player, helper.getLevel(), sandstone, InteractionHand.MAIN_HAND, hit);
        if (player.getMainHandItem().getCount() != 1 || !helper.getLevel().getBlockState(pos.above()).isAir()) {
            throw new GameTestAssertException("actual grindstone did not consume sandstone as abrasive without placing a block");
        }
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        if (player.getMainHandItem().getCount() != 1 || !helper.getLevel().getBlockState(pos.above()).isAir()) {
            throw new GameTestAssertException("loaded grindstone consumed another abrasive or allowed placement fallback");
        }
        helper.succeed();
    }
}
