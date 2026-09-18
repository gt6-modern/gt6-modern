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

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCrucibleHeatGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void realCrucibleAcceptsHeatWithoutSimulationMutatingStoredEnergy(GameTestHelper helper) {
        BlockPos relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/1000")));
        BlockPos pos = helper.absolutePos(relative);
        var handler = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.DOWN);
        var packet = new EnergyPacket(StarterEnergyTypes.HEAT, 100, 2);
        if (handler == null || handler.receive(packet, true).acceptedPackets() != 2) {
            throw new GameTestAssertException("real crucible did not expose source heat packet admission");
        }
        var blockEntity = helper.getLevel().getBlockEntity(pos);
        long simulated = blockEntity.saveWithoutMetadata(helper.getLevel().registryAccess())
            .getCompound("gt6modern_smeltery").getCompound("thermal").getLong("heat");
        if (simulated != 0 || handler.receive(packet, false).acceptedPackets() != 2) {
            throw new GameTestAssertException("crucible heat simulation changed state or execute rejected the admitted packet");
        }
        long stored = blockEntity.saveWithoutMetadata(helper.getLevel().registryAccess())
            .getCompound("gt6modern_smeltery").getCompound("thermal").getLong("heat");
        if (stored != 200) throw new GameTestAssertException("crucible did not store both real 100 HU packets");
        helper.succeed();
    }
}
