// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolMoldSideInteractionGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void ordinaryBlockItemCanPlaceBelowMoldThroughItsNoninteractiveBottom(GameTestHelper helper) {
        checkPlacement(helper, 1055, new BlockPos(3, 2, 3), Direction.DOWN);
    }
    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void ordinaryBlockItemCanPlaceBesideBasinThroughItsNoninteractiveSide(GameTestHelper helper) {
        checkPlacement(helper, 1755, new BlockPos(3, 1, 3), Direction.NORTH);
    }
    private static void checkPlacement(GameTestHelper helper, int id, BlockPos relative, Direction side) {
        helper.setBlock(relative, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/tool_machine/" + id)).get().defaultBlockState());
        helper.setBlock(relative.relative(side), Blocks.AIR);
        var absolute = helper.absolutePos(relative);
        var player = org.gt6modern.neoforge.gametest.GameTestPlayers.create(helper);
        player.setPos(absolute.getX() + 2, absolute.getY(), absolute.getZ() + .5);
        var block = new ItemStack(Items.COBBLESTONE);
        player.setItemInHand(InteractionHand.MAIN_HAND, block);
        var hit = new BlockHitResult(Vec3.atCenterOf(absolute).add(side.getStepX() * .5, side.getStepY() * .5, side.getStepZ() * .5), side, absolute, false);
        player.gameMode.useItemOn(player, helper.getLevel(), block, InteractionHand.MAIN_HAND, hit);
        if (!helper.getLevel().getBlockState(absolute.relative(side)).is(Blocks.COBBLESTONE))
            throw new GameTestAssertException("noninteractive thermal vessel face swallowed ordinary BlockItem placement instead of passing through");
        helper.succeed();
    }
}
