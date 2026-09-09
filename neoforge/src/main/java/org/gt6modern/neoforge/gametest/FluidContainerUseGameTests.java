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
import net.minecraft.world.level.block.LayeredCauldronBlock;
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
public final class FluidContainerUseGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE)
    public void jugPicksUpOneFiniteWaterSourceThroughActualItemUse(GameTestHelper helper) {
        BlockPos source = new BlockPos(2, 2, 2);
        helper.setBlock(source.below(), Blocks.STONE);
        helper.setBlock(source, Blocks.WATER);
        for (Direction side : Direction.Plane.HORIZONTAL) helper.setBlock(source.relative(side), Blocks.STONE);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos absolute = helper.absolutePos(source);
        player.setPos(absolute.getX() + 0.5, absolute.getY() + 1.1, absolute.getZ() + 0.5);
        player.setXRot(90.0F);
        player.setYRot(0.0F);
        ItemStack jug = jug();
        player.setItemInHand(InteractionHand.MAIN_HAND, jug);
        jug.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        var stored = FluidUtil.getFluidHandler(jug).orElseThrow().getFluidInTank(0);
        require(stored.is(Fluids.WATER) && stored.getAmount() == 1000, "Actual jug use did not collect a finite source");
        require(helper.getBlockState(source).isAir(), "Collected finite source was not removed");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE)
    public void jugWaterFillsCauldronWithExactOneBucketCost(GameTestHelper helper) {
        BlockPos cauldron = new BlockPos(2, 2, 2);
        helper.setBlock(cauldron, Blocks.CAULDRON);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack jug = jug();
        var tank = FluidUtil.getFluidHandler(jug).orElseThrow();
        require(tank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 1000, "Fixture jug fill failed");
        player.setItemInHand(InteractionHand.MAIN_HAND, jug);
        BlockPos absolute = helper.absolutePos(cauldron);
        jug.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false)));
        var actual = helper.getBlockState(cauldron);
        require(actual.is(Blocks.WATER_CAULDRON) && actual.getValue(LayeredCauldronBlock.LEVEL) == 3,
            "Jug did not fill empty cauldron to three levels");
        require(tank.getFluidInTank(0).isEmpty(), "Cauldron fill did not consume exactly 1000 mB");
        helper.succeed();
    }
    private static ItemStack jug() {
        return new ItemStack(Gt6Items.catalogMachineBlockItems().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/32740")).get());
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
