// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolCrucibleEnergyFamiliesGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void positiveKineticPacketsAddSourceAirInsteadOfHeat(GameTestHelper helper) {
        check(helper, new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, 100, 2), 129_729_600L, 0);
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void negativeKineticPacketsAreAcceptedWithoutAddingAirOrHeat(GameTestHelper helper) {
        check(helper, new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -100, 2), 0, 0);
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 20)
    public void ActualIgnisIdentityAddsAbsoluteMilliVisAsSourceHeat(GameTestHelper helper) {
        check(helper, new EnergyPacket(StarterEnergyTypes.VIS_IGNIS, 100, 2), 0, 200);
    }
    private static void check(GameTestHelper helper, EnergyPacket packet, long airAmount, long heatAmount) {
        BlockPos relative = new BlockPos(3, 1, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/tool_machine/1000")));
        BlockPos pos = helper.absolutePos(relative);
        var handler = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.DOWN);
        if (handler == null || !handler.acceptsEnergyType(packet.energyType())
            || handler.receive(packet, true).acceptedPackets() != 2) {
            throw new GameTestAssertException("actual crucible did not admit its source KU or VIS_IGNIS family");
        }
        var entity = helper.getLevel().getBlockEntity(pos);
        var simulated = entity.saveWithoutMetadata(helper.getLevel().registryAccess()).getCompound("gt6modern_smeltery").getCompound("thermal");
        if (simulated.getLong("heat") != 0 || !simulated.getList("contents", Tag.TAG_COMPOUND).isEmpty()) {
            throw new GameTestAssertException("family simulation changed heat or material contents");
        }
        if (handler.receive(packet, false).acceptedPackets() != 2) throw new GameTestAssertException("accepted family was rejected on execute");
        var result = entity.saveWithoutMetadata(helper.getLevel().registryAccess()).getCompound("gt6modern_smeltery").getCompound("thermal");
        var materials = result.getList("contents", Tag.TAG_COMPOUND);
        if (result.getLong("heat") != heatAmount || materials.size() != (airAmount == 0 ? 0 : 1)
            || airAmount > 0 && (!materials.getCompound(0).getString("material").equals("gt6modern:air")
                || materials.getCompound(0).getLong("amount") != airAmount)) {
            throw new GameTestAssertException("crucible confused signed kinetic air input with absolute ignis heat");
        }
        helper.succeed();
    }
}
