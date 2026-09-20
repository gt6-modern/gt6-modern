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
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Items;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ExistingDrumPortableGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void existingThreeDrumsHaveTheSameFilledItemPlaceAndCloneContract(GameTestHelper helper) {
        int[] ids = {32102, 32064, 32716};
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int index = 0; index < ids.length; index++) {
            var stack = new ItemStack(Gt6Items.catalogMachineBlockItems().get(
                ResourceLocation.parse("gt6modern:machine/fluid_tank/" + ids[index])).get());
            var handler = FluidUtil.getFluidHandler(stack).orElseThrow(() ->
                new GameTestAssertException("Existing metal drum has no item fluid capability"));
            require(handler.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 1000,
                "Existing drum item did not accept1000mB");
            require(stack.getMaxStackSize() == 1, "Filled old drum remained stackable");
            var anchor = new BlockPos(1 + index * 2, 1, 2);
            helper.setBlock(anchor, Blocks.STONE);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            var absolute = helper.absolutePos(anchor);
            require(stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute).add(0, 0.5, 0), Direction.UP, absolute, false))).consumesAction(),
                "Existing filled drum item did not place");
            var placed = anchor.above();
            var state = helper.getBlockState(placed);
            var clone = state.getBlock().getCloneItemStack(helper.getLevel(), helper.absolutePos(placed), state);
            require(FluidUtil.getFluidHandler(clone).orElseThrow().drain(1000,
                IFluidHandler.FluidAction.EXECUTE).getAmount() == 1000, "Existing drum placement/clone lost contents");
        }
        helper.succeed();
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
