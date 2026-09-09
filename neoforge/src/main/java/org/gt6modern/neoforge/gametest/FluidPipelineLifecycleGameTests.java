// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.LongDistanceFluidPipelineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FluidPipelineLifecycleGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE)
    public void rotatedReceiverInvalidatesAnAlreadyUsedRoute(GameTestHelper helper) {
        var handler = line(helper);
        require(fill(handler) == 100, "Initial fixture route did not transfer");
        var target = new BlockPos(4, 2, 1);
        helper.setBlock(target, endpoint().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        require(fill(handler) == 0, "Receiver rotation left stale route usable");
        require(cap(helper, new BlockPos(5, 2, 1)).getFluidInTank(0).getAmount() == 100,
            "Rotated route changed downstream contents");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE)
    public void stoppedSenderRejectsTransferAndPersistsAcrossActualBlockEntityNbt(GameTestHelper helper) {
        var handler = line(helper);
        require(fill(handler) == 100, "Initial fixture route did not transfer");
        var source = (LongDistanceFluidPipelineBlockEntity) helper.getBlockEntity(new BlockPos(1, 2, 1));
        source.setStopped(true);
        require(source.stopped(), "Sender did not enter stopped state");
        require(fill(handler) == 0, "Stopped sender still transferred");
        var registries = helper.getLevel().registryAccess();
        var saved = source.saveWithFullMetadata(registries);
        var restored = new LongDistanceFluidPipelineBlockEntity(source.getBlockPos(), source.getBlockState());
        restored.loadWithComponents(saved, registries);
        require(restored.stopped(), "Stopped state did not survive real NBT");
        require(restored.getBlockState().getValue(BlockStateProperties.FACING) == Direction.WEST,
            "Endpoint state lost its facing");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE)
    public void twoRealRoutesWhoseOutputsFeedEachOtherTerminateWithoutStoringFluid(GameTestHelper helper) {
        // Two disconnected segment components; each receiver's back touches the other sender.
        for (int x : new int[]{1, 2, 5, 6}) helper.setBlock(new BlockPos(x, 2, 2),
            endpoint().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(new BlockPos(3, 2, 2), segment());
        helper.setBlock(new BlockPos(4, 2, 2), segment());
        for (int x = 0; x <= 7; x++) helper.setBlock(new BlockPos(x, 2, 4), segment());
        for (int x : new int[]{0, 7}) {
            helper.setBlock(new BlockPos(x, 2, 2), segment());
            helper.setBlock(new BlockPos(x, 2, 3), segment());
        }
        try {
            require(fill(cap(helper, new BlockPos(2, 2, 2))) == 0, "Cyclic routes fabricated acceptance");
        } catch (StackOverflowError failure) {
            throw new GameTestAssertException("Two real pipeline routes recursively overflowed instead of rejecting the cycle");
        }
        helper.succeed();
    }
    private static IFluidHandler line(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 2, 1), endpoint().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(new BlockPos(2, 2, 1), segment());
        helper.setBlock(new BlockPos(3, 2, 1), segment());
        helper.setBlock(new BlockPos(4, 2, 1), endpoint().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(new BlockPos(5, 2, 1), Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/fluid_tank/32102")).get());
        return cap(helper, new BlockPos(1, 2, 1));
    }
    private static Block endpoint() {
        return Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/10061")).get();
    }
    private static Block segment() {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:long_distance_fluid_pipeline/stainless_steel"));
    }
    private static IFluidHandler cap(GameTestHelper helper, BlockPos pos) {
        var result = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(pos), Direction.UP);
        require(result != null, "Missing pipeline fixture capability");
        return result;
    }
    private static int fill(IFluidHandler handler) {
        return handler.fill(new FluidStack(Fluids.WATER, 100), IFluidHandler.FluidAction.EXECUTE);
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
