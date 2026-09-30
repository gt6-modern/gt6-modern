// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.ToolSmelteryBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCrucibleColdEnergyGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void actualCryoReceptionKeepsSignedHeatAcrossBlockEntityReload(GameTestHelper helper) {
        BlockPos relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/1000")));
        BlockPos pos = helper.absolutePos(relative);
        var receiver = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.UP);
        var packet = new EnergyPacket(StarterEnergyTypes.CRYO, 100, 2);
        if (receiver == null || !receiver.acceptsEnergyType(StarterEnergyTypes.CRYO)
            || receiver.receive(packet, true).acceptedPackets() != 2 || heat(helper, pos) != 0) {
            throw new GameTestAssertException("crucible did not admit cryo separately from its primary heat identity without mutating on simulation");
        }
        var received = receiver.receive(packet, false);
        if (received.acceptedPackets() != 2 || received.storedUnits() != 0 || heat(helper, pos) != -200) {
            throw new GameTestAssertException("crucible lost signed cryo accounting behind its nonnegative buffer view");
        }
        var original = helper.getLevel().getBlockEntity(pos);
        var saved = original.saveWithoutMetadata(helper.getLevel().registryAccess());
        helper.getLevel().removeBlockEntity(pos);
        var restored = new ToolSmelteryBlockEntity(pos, original.getBlockState());
        restored.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.getLevel().setBlockEntity(restored);
        if (heat(helper, pos) != -200) throw new GameTestAssertException("crucible reload discarded signed cooling energy");
        helper.succeed();
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 30)
    public void existingCoolerWorldEmissionReachesTheMultiFamilyCrucible(GameTestHelper helper) {
        BlockPos relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/1000")));
        BlockPos pos = helper.absolutePos(relative);
        var receiver = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.WEST);
        if (receiver == null || !receiver.acceptsEnergyType(StarterEnergyTypes.CRYO)) {
            throw new GameTestAssertException("world route prerequisite: actual crucible must first admit cryo");
        }
        // This is a routing regression through the existing registered producer.
        // Its pre-existing generic fuel/conversion semantics are NOT E05 acceptance.
        // P12-E06 S4 made the cooler a real EU→CU converter, so the fixture faces
        // the crucible and receives one legal 32-EU feed packet before the pass.
        // The cooler sits west of the crucible, so its emission face (FACING) must
        // point EAST toward the crucible; the EU feed then enters through the
        // opposite (non-front) face so the doInject gate does not reject it.
        helper.setBlock(relative.west(), BuiltInRegistries.BLOCK.get(
                ResourceLocation.parse("gt6modern:machine/energy_converter/10161")).defaultBlockState()
            .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, Direction.EAST));
        var coolerRear = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            helper.absolutePos(relative.west()), Direction.WEST);
        if (coolerRear == null || coolerRear.receive(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), false).acceptedPackets() != 1) {
            throw new GameTestAssertException("cooler fixture did not accept its EU feed");
        }
        helper.startSequence().thenIdle(4).thenExecute(() -> {
            if (heat(helper, pos) >= 0) {
                throw new GameTestAssertException("real cooler world emission was filtered by the receiver primary type instead of multi-family admission");
            }
        }).thenSucceed();
    }
    private static long heat(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getBlockEntity(pos).saveWithoutMetadata(helper.getLevel().registryAccess())
            .getCompound("gt6modern_smeltery").getCompound("thermal").getLong("heat");
    }
}
