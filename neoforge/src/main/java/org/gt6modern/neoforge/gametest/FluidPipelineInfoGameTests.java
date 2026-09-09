// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class FluidPipelineInfoGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE)
    public void connectedTankInformationAndComponentIdentityComeFromActualReceiver(GameTestHelper helper) {
        var source = line(helper, 32102);
        var named = new FluidStack(Fluids.WATER, 750);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("pipeline component identity"));
        require(source.fill(named, IFluidHandler.FluidAction.EXECUTE) == 750, "Named route fixture did not transfer");
        require(source.getTanks() == 1, "Connected endpoint did not expose receiver tank count");
        require(source.getTankCapacity(0) == 64000, "Connected endpoint did not expose receiver capacity");
        require(source.getFluidInTank(0).getAmount() == 750
            && FluidStack.isSameFluidSameComponents(named, source.getFluidInTank(0)), "Endpoint view lost full downstream identity");
        require(source.isFluidValid(0, named), "Connected canFill lost matching downstream acceptance");
        require(!source.isFluidValid(0, new FluidStack(Fluids.WATER, 1)), "Connected canFill ignored downstream component mismatch");
        require(source.drain(1000, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "Tank information enabled forbidden drain");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE)
    public void sourcePipeTemperatureRejectsFluidThatTheRealOutputWouldAccept(GameTestHelper helper) {
        var source = line(helper, 32064);
        var molten = new FluidStack(Gt6Fluids.source(FluidId.gt6Modern("molten_chromium")).get(), 1000);
        var receiver = cap(helper, helper.absolutePos(new BlockPos(5, 2, 1)));
        require(receiver.fill(molten, IFluidHandler.FluidAction.SIMULATE) == 1000, "Thermal output control rejected fixture");
        require(source.fill(molten, IFluidHandler.FluidAction.EXECUTE) == 0, "Stainless segment forwarded above its melting limit");
        require(receiver.getFluidInTank(0).isEmpty(), "Thermal rejection mutated downstream storage");
        helper.succeed();
    }
    @GameTest(template = TEMPLATE)
    public void realChunkLifecycleEventsInvalidateMiddleSegmentsAndLoadCanRediscover(GameTestHelper helper) {
        // Event-level lifecycle coverage, distinct from physically evicting a server chunk.
        var level = helper.getLevel();
        var origin = helper.absolutePos(BlockPos.ZERO);
        var sourcePos = new BlockPos((origin.getX() >> 4) * 16 + 2, origin.getY() + 2, (origin.getZ() >> 4) * 16 + 1026);
        var receiverPos = sourcePos.offset(48, 0, 0);
        for (int x = 0; x <= 49; x++) level.getChunkAt(sourcePos.offset(x, 0, 0));
        level.setBlockAndUpdate(sourcePos, endpoint().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        for (int x = 1; x < 48; x++) level.setBlockAndUpdate(sourcePos.offset(x, 0, 0), segment().defaultBlockState());
        level.setBlockAndUpdate(receiverPos, endpoint().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        level.setBlockAndUpdate(receiverPos.east(), block(32102).defaultBlockState());
        var source = cap(helper, sourcePos);
        var middle = level.getChunkAt(sourcePos.offset(24, 0, 0));
        try {
            require(source.fill(new FluidStack(Fluids.WATER, 100), IFluidHandler.FluidAction.EXECUTE) == 100, "Cross-chunk fixture route failed");
            NeoForge.EVENT_BUS.post(new ChunkEvent.Unload(middle));
            require(source.fill(new FluidStack(Fluids.WATER, 100), IFluidHandler.FluidAction.EXECUTE) == 0,
                "Middle chunk unload event left cached route usable");
            NeoForge.EVENT_BUS.post(new ChunkEvent.Load(middle, false));
            require(source.fill(new FluidStack(Fluids.WATER, 100), IFluidHandler.FluidAction.EXECUTE) == 100,
                "Chunk load failed to permit loaded-only rediscovery");
        } finally {
            NeoForge.EVENT_BUS.post(new ChunkEvent.Load(middle, false));
            for (int x = 0; x <= 49; x++) level.setBlockAndUpdate(sourcePos.offset(x, 0, 0), Blocks.AIR.defaultBlockState());
        }
        helper.succeed();
    }
    private static IFluidHandler line(GameTestHelper helper, int output) {
        helper.setBlock(new BlockPos(1, 2, 1), endpoint().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(new BlockPos(2, 2, 1), segment());
        helper.setBlock(new BlockPos(3, 2, 1), segment());
        helper.setBlock(new BlockPos(4, 2, 1), endpoint().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(new BlockPos(5, 2, 1), block(output));
        return cap(helper, helper.absolutePos(new BlockPos(1, 2, 1)));
    }
    private static IFluidHandler cap(GameTestHelper helper, BlockPos absolute) {
        var handler = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, absolute, Direction.UP);
        require(handler != null, "Missing pipeline fixture capability");
        return handler;
    }
    private static Block block(int id) { return Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/" + id)).get(); }
    private static Block endpoint() { return block(10061); }
    private static Block segment() { return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:long_distance_fluid_pipeline/stainless_steel")); }
    private static void require(boolean condition, String message) { if (!condition) throw new GameTestAssertException(message); }
}
