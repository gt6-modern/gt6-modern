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
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCrucibleThermalTickGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void actualOverheatedStoneCrucibleBecomesSourceFlowingLava(GameTestHelper helper) {
        BlockPos relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/1000")));
        BlockPos pos = helper.absolutePos(relative);
        var handler = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.DOWN);
        if (handler == null || handler.receive(new EnergyPacket(StarterEnergyTypes.HEAT, 50_000, 1), false).acceptedPackets() != 1) {
            throw new GameTestAssertException("meltdown prerequisite: actual heat was not accepted");
        }
        helper.runAfterDelay(2, () -> {
            var block = helper.getLevel().getBlockState(pos);
            if (!block.is(net.minecraft.world.level.block.Blocks.LAVA)
                || block.getValue(net.minecraft.world.level.block.LiquidBlock.LEVEL) != 1) {
                throw new GameTestAssertException("actual overtemperature destroyed core state but did not replace the vessel with source flowing lava");
            }
            helper.succeed();
        });
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void acceptedHeatActuallyRaisesCrucibleTemperatureOnWorldTick(GameTestHelper helper) {
        checkConversion(helper, StarterEnergyTypes.HEAT, 1);
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void acceptedCryoActuallyLowersCrucibleTemperatureOnWorldTick(GameTestHelper helper) {
        checkConversion(helper, StarterEnergyTypes.CRYO, -1);
    }

    private static void checkConversion(GameTestHelper helper, EnergyTypeId type, int sign) {
        BlockPos relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/tool_machine/1000")));
        BlockPos pos = helper.absolutePos(relative);
        var handler = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.DOWN);
        if (handler == null || handler.receive(new EnergyPacket(type, 100, 1), false).acceptedPackets() != 1) {
            throw new GameTestAssertException("thermal tick prerequisite: actual packet was not accepted");
        }
        var entity = helper.getLevel().getBlockEntity(pos);
        var before = entity.saveWithoutMetadata(helper.getLevel().registryAccess())
            .getCompound("gt6modern_smeltery").getCompound("thermal");
        long initialTemperature = before.getLong("temperature");
        if (before.getLong("heat") != sign * 100L) {
            throw new GameTestAssertException("thermal tick prerequisite: signed input was not conserved");
        }
        // Source Smeltery301–313 converts signed stored energy into vessel temperature;
        // keeping the accepted packet forever in an otherwise idle buffer must fail.
        helper.runAfterDelay(2, () -> {
            var after = entity.saveWithoutMetadata(helper.getLevel().registryAccess())
                .getCompound("gt6modern_smeltery").getCompound("thermal");
            if (Long.compare(after.getLong("temperature"), initialTemperature) != sign
                || Math.abs(after.getLong("heat")) >= 100) {
                throw new GameTestAssertException("actual crucible tick stored the packet without converting signed heat to temperature");
            }
            helper.succeed();
        });
    }
}
