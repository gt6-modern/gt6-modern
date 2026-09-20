// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class PlacedFluidDrinkGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void placedContainersFeedPlayerWithOneServingAndJugOnlyFromTop(GameTestHelper helper) {
        int[] ids = {32740, 32739, 32737};
        var fluidId = Gt6Fluids.catalog().resolveLegacyName("coconutmilk").orElseThrow().id();
        for (int index = 0; index < ids.length; index++) {
            var pos = new BlockPos(1 + index * 2, 2, 2);
            helper.setBlock(pos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/" + ids[index])).get());
            var tank = tank(helper, pos);
            require(tank != null, "Placed drink fixture has no authorized fill route " + ids[index]);
            int filled = tank.fill(new FluidStack(Gt6Fluids.source(fluidId).get(), 250), IFluidHandler.FluidAction.EXECUTE);
            require(filled == 250, "Placed drink fixture failed fill " + ids[index] + ": " + filled);
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.getFoodData().setFoodLevel(10);
            var absolute = helper.absolutePos(pos);
            if (ids[index] == 32740) {
                helper.getBlockState(pos).useWithoutItem(helper.getLevel(), player,
                    new BlockHitResult(Vec3.atCenterOf(absolute), Direction.NORTH, absolute, false));
                require(tank.getFluidInTank(0).getAmount() == 250 && player.getFoodData().getFoodLevel() == 10,
                    "Jug incorrectly allowed drinking through its side");
            }
            Direction side = ids[index] == 32740 ? Direction.UP : Direction.NORTH;
            helper.getBlockState(pos).useWithoutItem(helper.getLevel(), player,
                new BlockHitResult(Vec3.atCenterOf(absolute), side, absolute, false));
            require(player.getFoodData().getFoodLevel() == 16, "Placed container did not feed player " + ids[index]);
            require(tank(helper, pos).getFluidInTank(0).isEmpty(), "Placed drink did not consume exactly250mB " + ids[index]);
        }
        helper.succeed();
    }
    private static IFluidHandler tank(GameTestHelper helper, BlockPos pos) {
        // Thermos deliberately has no generic capability; use its actual guarded top-fill entry.
        if (helper.getBlockEntity(pos) instanceof org.gt6modern.neoforge.machine.ThermosBlockEntity thermos) {
            return thermos.fluidTapTarget(Direction.UP);
        }
        return helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(pos), Direction.UP);
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
