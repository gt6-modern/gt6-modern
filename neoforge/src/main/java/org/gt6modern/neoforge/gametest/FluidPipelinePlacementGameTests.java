// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Items;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FluidPipelinePlacementGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void actualEndpointItemPlacementUsesSourcePitchThresholdAndCompass(GameTestHelper helper) {
        float[] pitch = {65, -65, 64};
        Direction[] expected = {Direction.UP, Direction.DOWN, Direction.EAST};
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int index = 0; index < pitch.length; index++) {
            var anchor = new BlockPos(1 + index * 2, 1, 2);
            helper.setBlock(anchor, Blocks.STONE);
            var stack = new ItemStack(Gt6Items.catalogMachineBlockItems().get(
                ResourceLocation.parse("gt6modern:machine/fluid_tank/10061")).get());
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            player.setXRot(pitch[index]);
            player.setYRot(90);
            var absolute = helper.absolutePos(anchor);
            require(stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute).add(0, 0.5, 0), Direction.UP, absolute, false))).consumesAction(),
                "Endpoint item placement failed");
            require(helper.getBlockState(anchor.above()).getValue(BlockStateProperties.FACING) == expected[index],
                "Endpoint placement ignored source pitch/compass facing: " + pitch[index]);
        }
        helper.succeed();
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
