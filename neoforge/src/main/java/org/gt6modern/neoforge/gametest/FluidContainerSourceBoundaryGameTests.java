// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Items;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FluidContainerSourceBoundaryGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE)
    public void riverAtSeaLevelIsNonConsumingAndAllowsPartialTopUp(GameTestHelper helper) {
        var level = helper.getLevel();
        var reference = helper.absolutePos(new BlockPos(2, 2, 2));
        var source = new BlockPos(reference.getX(), level.getSeaLevel(), reference.getZ());
        // BiomeManager samples neighboring quart cells, not necessarily this block's own cell.
        String from = (source.getX() - 8) + " " + (source.getY() - 8) + " " + (source.getZ() - 8);
        String to = (source.getX() + 8) + " " + (source.getY() + 8) + " " + (source.getZ() + 8);
        level.getServer().getCommands().performPrefixedCommand(
            level.getServer().createCommandSourceStack().withLevel(level).withPermission(4),
            "fillbiome " + from + " " + to + " minecraft:river");
        require(level.getBiome(source).is(Biomes.RIVER), "River biome fixture was not installed");
        level.setBlockAndUpdate(source.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(source, Blocks.WATER.defaultBlockState());
        var jug = jug();
        var tank = FluidUtil.getFluidHandler(jug).orElseThrow();
        int partial = tank.getTankCapacity(0) - 250;
        require(tank.fill(new FluidStack(Fluids.WATER, partial), IFluidHandler.FluidAction.EXECUTE) == partial,
            "Fixture partial jug fill failed");
        useAt(helper, source, jug);
        require(tank.getFluidInTank(0).getAmount() == tank.getTankCapacity(0), "Infinite river did not permit partial top-up");
        require(level.getBlockState(source).is(Blocks.WATER) && level.getFluidState(source).isSource(),
            "Infinite river source was consumed");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE)
    public void finiteSourceCannotPartiallyFillJug(GameTestHelper helper) {
        var reference = helper.absolutePos(new BlockPos(2, 2, 2));
        // Outside the source's seaLevel-15..seaLevel infinite-water interval, even in a river biome.
        var source = new BlockPos(reference.getX(), helper.getLevel().getSeaLevel() + 32, reference.getZ());
        helper.getLevel().setBlockAndUpdate(source.below(), Blocks.STONE.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(source, Blocks.WATER.defaultBlockState());
        var jug = jug();
        var tank = FluidUtil.getFluidHandler(jug).orElseThrow();
        int partial = tank.getTankCapacity(0) - 250;
        require(tank.fill(new FluidStack(Fluids.WATER, partial), IFluidHandler.FluidAction.EXECUTE) == partial,
            "Fixture partial jug fill failed");
        useAt(helper, source, jug);
        require(tank.getFluidInTank(0).getAmount() == partial, "Finite source was only partially collected");
        require(helper.getLevel().getFluidState(source).isSource(), "Rejected finite source was removed");
        helper.succeed();
    }
    private static void useAt(GameTestHelper helper, BlockPos source, ItemStack jug) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(source.getX() + 0.5, source.getY() + 1.1, source.getZ() + 0.5);
        player.setXRot(90.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, jug);
        jug.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    }
    private static ItemStack jug() {
        return new ItemStack(Gt6Items.catalogMachineBlockItems().get(
            ResourceLocation.parse("gt6modern:machine/fluid_tank/32740")).get());
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
