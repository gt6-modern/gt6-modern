// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.RotationalPumpBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class PumpFluidPipelineGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    @GameTest(template = TEMPLATE) public void smallPumpFeedsNewPipeline(GameTestHelper helper) { verify(helper, 16001, 32, 256); }
    @GameTest(template = TEMPLATE) public void mediumPumpFeedsNewPipeline(GameTestHelper helper) { verify(helper, 16002, 128, 64); }
    @GameTest(template = TEMPLATE) public void largePumpFeedsNewPipeline(GameTestHelper helper) { verify(helper, 16003, 512, 16); }
    @GameTest(template = TEMPLATE) public void hugePumpFeedsNewPipeline(GameTestHelper helper) { verify(helper, 16004, 2048, 4); }
    private static void verify(GameTestHelper helper, int id, long packetSize, long packetCount) {
        var pumpPos = new BlockPos(1, 2, 2);
        helper.setBlock(pumpPos, Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_pump/" + id)).get());
        helper.setBlock(pumpPos.north(), Blocks.WATER);
        var level = helper.getLevel();
        var energy = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, helper.absolutePos(pumpPos), Direction.SOUTH);
        require(energy != null && energy.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, packetSize, packetCount), false)
            .acceptedPackets() == packetCount, "Pump did not accept its source tier RU packets");
        helper.startSequence().thenIdle(4).thenExecute(() -> {
            var pump = (RotationalPumpBlockEntity) helper.getBlockEntity(pumpPos);
            require(helper.getBlockState(pumpPos.north()).isAir(), "Pump did not collect actual finite source");
            require(pump.state().storedRu() == 6144, "Source collection did not spend exactly2048RU");
            helper.useBlock(pumpPos, helper.makeMockPlayer(GameType.SURVIVAL));
            var endpoint = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/10061")).get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST);
            helper.setBlock(pumpPos.east(), endpoint);
            helper.setBlock(pumpPos.east(2), BuiltInRegistries.BLOCK.get(ResourceLocation.parse(
                "gt6modern:long_distance_fluid_pipeline/stainless_steel")));
            helper.setBlock(pumpPos.east(3), endpoint);
            helper.setBlock(pumpPos.east(4), Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/32070")).get());
        }).thenIdle(3).thenExecute(() -> {
            var pump = (RotationalPumpBlockEntity) helper.getBlockEntity(pumpPos);
            var buffer = level.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(pumpPos), Direction.EAST);
            var receiver = level.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(pumpPos.east(4)), Direction.UP);
            require(pump.state().stopped() && buffer != null && buffer.getFluidInTank(0).isEmpty(),
                "Stopped pump did not export its complete buffered source");
            require(receiver != null && receiver.getFluidInTank(0).getAmount() == 1000,
                "Actual pump and new pipeline did not conserve one source bucket");
        }).thenSucceed();
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
