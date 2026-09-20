// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class ToolAutomaticGameTests {
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", timeoutTicks = 40)
    public void acceptedElectricPacketIgnitesTheRealFrontBlock(GameTestHelper helper) {
        // AutoToolIgniter.onTick2: accumulated energy is used on the ten-tick boundary.
        BlockPos pos = new BlockPos(3, 2, 3);
        BlockPos front = pos.north();
        helper.setBlock(front.below(), Blocks.STONE);
        helper.setBlock(front, Blocks.AIR);
        helper.setBlock(pos, Gt6Blocks.machineBlocks().get(
            ResourceLocation.parse("gt6modern:machine/autotool/15011")
        ).get().defaultBlockState());
        var input = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            helper.absolutePos(pos), Direction.SOUTH);
        if (input == null || input.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), false)
            .acceptedPackets() != 1) {
            throw new GameTestAssertException("automatic igniter did not accept its real rear 32-EU packet");
        }
        helper.startSequence().thenIdle(10).thenExecute(() -> {
            if (!helper.getBlockState(front).is(Blocks.FIRE)) {
                throw new GameTestAssertException("automatic igniter consumed energy without igniting its front block");
            }
        }).thenSucceed();
    }
}
