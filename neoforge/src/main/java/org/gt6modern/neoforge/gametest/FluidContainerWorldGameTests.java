// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FluidContainerWorldGameTests {
    private static final String RAIN_BATCH = "fluid_container_rain";
    private static GameTestWeather.Snapshot savedWeather;

    @BeforeBatch(batch = RAIN_BATCH)
    public static void isolateWeatherBeforeBatch(ServerLevel level) {
        savedWeather = GameTestWeather.capture(level);
    }

    @AfterBatch(batch = RAIN_BATCH)
    public static void restoreWeatherAfterBatch(ServerLevel level) {
        GameTestWeather.restore(level, savedWeather);
        savedWeather = null;
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 660, batch = RAIN_BATCH)
    public void rainFillsExposedJugButNotRoofedJug(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos open = new BlockPos(1, 2, 1);
        BlockPos roofed = new BlockPos(3, 2, 1);
        var jug = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/32740")).get();
        helper.setBlock(open, jug);
        helper.setBlock(roofed, jug);
        BlockPos absoluteOpen = helper.absolutePos(open);
        for (int y = absoluteOpen.getY() + 1; y < level.getMaxBuildHeight(); y++) {
            level.removeBlock(new BlockPos(absoluteOpen.getX(), y, absoluteOpen.getZ()), false);
        }
        helper.setBlock(roofed.above(), Blocks.STONE);
        level.setWeatherParameters(0, 1200, true, false);
        level.setRainLevel(1.0F);
        helper.runAfterDelay(610, () -> {
            IFluidHandler exposedTank = level.getCapability(Capabilities.FluidHandler.BLOCK, absoluteOpen, Direction.UP);
            IFluidHandler coveredTank = level.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(roofed), Direction.UP);
            if (exposedTank == null || exposedTank.getFluidInTank(0).getAmount() <= 0) {
                throw new GameTestAssertException("Exposed ceramic jug did not collect real rain after a complete 600 tick period");
            }
            if (coveredTank == null || !coveredTank.getFluidInTank(0).isEmpty()) {
                throw new GameTestAssertException("Roofed ceramic jug collected rain");
            }
            helper.succeed();
        });
    }
}
