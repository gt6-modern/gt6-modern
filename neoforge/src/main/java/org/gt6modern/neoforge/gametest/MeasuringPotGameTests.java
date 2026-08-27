// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Runtime coverage for registered top-port capability and real bucket transfer. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class MeasuringPotGameTests {
    private static final String EMPTY_TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    @GameTest(template = EMPTY_TEMPLATE)
    public void registeredTopCapabilityConservesWaterBucketRoundTrip(GameTestHelper helper) {
        BlockPos potPos = new BlockPos(3, 1, 3);
        helper.setBlock(potPos, Gt6Blocks.machineBlocks().get(
            net.minecraft.resources.ResourceLocation.parse("gt6modern:machine/fluid_tank/32738")
        ).get().defaultBlockState());

        BlockPos absolutePotPos = helper.absolutePos(potPos);
        IFluidHandler top = helper.getLevel().getCapability(
            Capabilities.FluidHandler.BLOCK, absolutePotPos, Direction.UP
        );
        if (top == null) throw new GameTestAssertException("Expected registered UP fluid capability");
        if (helper.getLevel().getCapability(
                Capabilities.FluidHandler.BLOCK, absolutePotPos, Direction.NORTH
            ) != null) {
            throw new GameTestAssertException("Measuring pot must not expose a horizontal fluid capability");
        }

        Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(potPos, player);
        assertStack(player.getMainHandItem(), Items.BUCKET, "water bucket should empty into pot");
        assertFluid(top, 1_000, "pot should contain exactly one bucket after fill");

        helper.useBlock(potPos, player);
        assertStack(player.getMainHandItem(), Items.WATER_BUCKET, "bucket should refill from pot");
        if (!top.getFluidInTank(0).isEmpty()) {
            throw new GameTestAssertException("pot should be empty after refilling the bucket");
        }
        helper.succeed();
    }

    private static void assertStack(ItemStack stack, net.minecraft.world.item.Item item, String message) {
        if (!stack.is(item) || stack.getCount() != 1) {
            throw new GameTestAssertException(message + ": " + stack);
        }
    }

    private static void assertFluid(IFluidHandler handler, int amount, String message) {
        FluidStack fluid = handler.getFluidInTank(0);
        if (!fluid.is(net.minecraft.world.level.material.Fluids.WATER) || fluid.getAmount() != amount) {
            throw new GameTestAssertException(message + ": " + fluid);
        }
    }
}
