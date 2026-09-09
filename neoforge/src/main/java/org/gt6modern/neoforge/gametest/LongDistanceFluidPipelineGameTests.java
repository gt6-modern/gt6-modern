// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class LongDistanceFluidPipelineGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE)
    public void unconnectedRegisteredEndpointHasFillOnlyCapabilityWithoutStorage(GameTestHelper helper) {
        var pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, endpoint());
        var handler = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
            helper.absolutePos(pos), Direction.UP);
        require(handler != null, "Registered10061 has no real fluid capability");
        require(handler.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 0,
            "Unconnected endpoint stored fluid");
        require(handler.drain(1000, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "Pipeline allowed draining");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE)
    public void allFourRealFluidSegmentsAreRegistered(GameTestHelper helper) {
        for (String material : new String[]{"stainless_steel", "tungsten", "adamantium", "draconium"}) {
            require(BuiltInRegistries.BLOCK.containsKey(segmentId(material)), "Missing real fluid segment: " + material);
        }
        helper.succeed();
    }
    @GameTest(template = TEMPLATE)
    public void realSegmentsForwardSimulationAndBreakInvalidatesCachedRoute(GameTestHelper helper) {
        require(BuiltInRegistries.BLOCK.containsKey(segmentId("stainless_steel")), "Missing stainless segment fixture");
        var pipe = BuiltInRegistries.BLOCK.get(segmentId("stainless_steel"));
        var source = new BlockPos(1, 2, 1);
        var target = new BlockPos(4, 2, 1);
        var output = new BlockPos(5, 2, 1);
        helper.setBlock(source, endpoint().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(new BlockPos(2, 2, 1), pipe);
        helper.setBlock(new BlockPos(3, 2, 1), pipe);
        helper.setBlock(target, endpoint().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(output, Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/fluid_tank/32102")).get());
        var handler = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(source), Direction.UP);
        var receiver = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(output), Direction.WEST);
        require(handler != null && receiver != null, "Missing route endpoint/output capability");
        require(handler.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.SIMULATE) == 1000,
            "Connected route did not simulate exact downstream acceptance");
        require(receiver.getFluidInTank(0).isEmpty(), "Route simulation mutated receiver");
        require(handler.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 1000,
            "Real pipe route did not fill receiver");
        require(receiver.getFluidInTank(0).getAmount() == 1000, "Route did not conserve transferred amount");
        helper.setBlock(new BlockPos(3, 2, 1), Blocks.AIR);
        require(handler.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 0,
            "Removed segment left a cached live route");
        require(receiver.getFluidInTank(0).getAmount() == 1000, "Broken route mutated receiver");
        helper.succeed();
    }
    private static net.minecraft.world.level.block.Block endpoint() {
        return Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/10061")).get();
    }
    private static ResourceLocation segmentId(String material) {
        return ResourceLocation.parse("gt6modern:long_distance_fluid_pipeline/" + material);
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
