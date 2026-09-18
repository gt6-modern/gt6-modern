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
public final class ToolAutomaticVariantsGameTests {
    private static final int[] HAMMER_IDS = {15001, 15002, 15003, 15004};
    private static final long[] HAMMER_INPUTS = {8, 32, 128, 512};
    private static final int[] IGNITER_IDS = {15010, 15011, 15012, 15013, 15014, 15015};
    private static final long[] IGNITER_INPUTS = {8, 32, 128, 512, 2048, 8192};

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void allFourHammerVariantsKeepTheirCatalogInputAndRearOnlyKuContract(GameTestHelper helper) {
        BlockPos relative = new BlockPos(3, 1, 3);
        for (int variant = 0; variant < HAMMER_IDS.length; variant++) {
            helper.setBlock(relative, block(HAMMER_IDS[variant]));
            BlockPos pos = helper.absolutePos(relative);
            var rear = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                pos, Direction.SOUTH);
            var front = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                pos, Direction.NORTH);
            require(rear != null && front != null, "hammer variant omitted native KU capability " + HAMMER_IDS[variant]);
            var packet = new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, HAMMER_INPUTS[variant], 1);
            require(rear.receive(packet, true).acceptedPackets() == 1,
                "hammer simulation rejected catalog input " + HAMMER_IDS[variant]);
            require(saved(helper, pos).getLong("energy") == 0,
                "hammer simulation mutated energy " + HAMMER_IDS[variant]);
            require(front.receive(packet, false).acceptedPackets() == 0,
                "hammer accepted KU from its source front " + HAMMER_IDS[variant]);
            require(rear.receive(packet, false).acceptedPackets() == 1,
                "hammer execution rejected catalog input " + HAMMER_IDS[variant]);
            require(rear.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH,
                -HAMMER_INPUTS[variant], 1), false).acceptedPackets() == 1,
                "hammer rejected source negative return stroke " + HAMMER_IDS[variant]);
            var saved = saved(helper, pos);
            require(saved.getLong("input") == HAMMER_INPUTS[variant]
                && saved.getLong("energy") == HAMMER_INPUTS[variant] && saved.getBoolean("pulling_back"),
                "hammer did not persist its catalog-sized stroke " + HAMMER_IDS[variant]);
        }
        helper.succeed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace")
    public void allSixIgniterVariantsKeepTheirCatalogInputAndRejectOnlyTheFrontEuSide(GameTestHelper helper) {
        BlockPos relative = new BlockPos(3, 1, 3);
        for (int variant = 0; variant < IGNITER_IDS.length; variant++) {
            helper.setBlock(relative, block(IGNITER_IDS[variant]));
            BlockPos pos = helper.absolutePos(relative);
            var side = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                pos, Direction.SOUTH);
            var front = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                pos, Direction.NORTH);
            require(side != null && front != null, "igniter variant omitted native EU capability " + IGNITER_IDS[variant]);
            var packet = new EnergyPacket(StarterEnergyTypes.ELECTRICITY, IGNITER_INPUTS[variant], 1);
            require(side.receive(packet, true).acceptedPackets() == 1,
                "igniter simulation rejected catalog input " + IGNITER_IDS[variant]);
            require(saved(helper, pos).getLong("energy") == 0,
                "igniter simulation mutated energy " + IGNITER_IDS[variant]);
            require(front.receive(packet, false).acceptedPackets() == 0,
                "igniter accepted EU from its source front " + IGNITER_IDS[variant]);
            require(side.receive(packet, false).acceptedPackets() == 1,
                "igniter execution rejected catalog input " + IGNITER_IDS[variant]);
            var saved = saved(helper, pos);
            require(saved.getLong("input") == IGNITER_INPUTS[variant]
                && saved.getLong("energy") == IGNITER_INPUTS[variant] && !saved.getBoolean("pulling_back"),
                "igniter did not persist its catalog-sized packet " + IGNITER_IDS[variant]);
        }
        helper.succeed();
    }

    private static net.minecraft.world.level.block.Block block(int id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/autotool/" + id));
    }

    private static net.minecraft.nbt.CompoundTag saved(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getBlockEntity(pos).saveWithoutMetadata(helper.getLevel().registryAccess())
            .getCompound("gt6modern_auto_tool");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
