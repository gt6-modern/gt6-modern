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
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolAutomaticHammerGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 30)
    public void realHammerStrikesGlassOnlyAfterTheNegativeReturnStroke(GameTestHelper helper) {
        BlockPos relative = new BlockPos(3, 2, 3);
        helper.setBlock(relative, BuiltInRegistries.BLOCK.get(
            ResourceLocation.parse("gt6modern:machine/autotool/15001")));
        helper.setBlock(relative.north(), Blocks.GLASS);
        var handler = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            helper.absolutePos(relative), Direction.SOUTH);
        if (handler == null || handler.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, 8, 2), false)
            .acceptedPackets() != 2) throw new GameTestAssertException("actual hammer rejected its two rear 8 KU packets");
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            if (!helper.getBlockState(relative.north()).is(Blocks.GLASS)) {
                throw new GameTestAssertException("hammer struck before its negative return stroke");
            }
            if (handler.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -8, 1), false)
                .acceptedPackets() != 1) throw new GameTestAssertException("hammer rejected its negative return stroke");
        }).thenIdle(2).thenExecute(() -> {
            // Source: glass is hammer-minable; 0.3 hardness * 50 <= stored 16 KU.
            if (!helper.getBlockState(relative.north()).isAir()) {
                throw new GameTestAssertException("actual automatic hammer never executed its powered return stroke against glass");
            }
        }).thenSucceed();
    }
}
