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
public final class ToolAutomaticLifecycleGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final BlockPos RELATIVE = new BlockPos(3, 2, 3);

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void stoppedIgniterRejectsActualPacketsAndRetainsTheStateAcrossReload(GameTestHelper helper) {
        BlockPos pos = place(helper, 15011);
        var entity = helper.getLevel().getBlockEntity(pos);
        var saved = entity.saveWithoutMetadata(helper.getLevel().registryAccess());
        var data = saved.getCompound("gt6modern_auto_tool");
        data.putBoolean("stopped", true);
        saved.put("gt6modern_auto_tool", data);
        entity.loadWithComponents(saved, helper.getLevel().registryAccess());
        var input = handler(helper, pos);
        require(input.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), false).acceptedPackets() == 0,
            "stopped source igniter accepted a real energy packet");
        var roundTrip = entity.saveWithoutMetadata(helper.getLevel().registryAccess())
            .getCompound("gt6modern_auto_tool");
        require(roundTrip.getBoolean("stopped") && roundTrip.getLong("energy") == 0,
            "stopped igniter state did not survive actual block-entity persistence");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 125)
    public void igniterRejectsStorageDuringItsTenStepCooldownThenAcceptsAgain(GameTestHelper helper) {
        BlockPos pos = place(helper, 15011);
        BlockPos front = pos.north();
        helper.getLevel().setBlock(front.below(), Blocks.STONE.defaultBlockState(), 3);
        var input = handler(helper, pos);
        input.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), false);
        helper.startSequence().thenIdle(10).thenExecute(() -> {
            input.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), false);
            require(saved(helper, pos).getLong("energy") == 0 && saved(helper, pos).getInt("cooldown") > 0,
                "igniter stored energy during its source hundred-tick cooldown");
        }).thenIdle(100).thenExecute(() -> {
            input.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), false);
            require(saved(helper, pos).getLong("energy") == 32,
                "igniter did not accept a packet after ten source cooldown steps");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void oversizedActualPacketTriggersTheSourceOverchargeWorldEffect(GameTestHelper helper) {
        BlockPos pos = place(helper, 15011);
        var reception = handler(helper, pos).receive(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 65, 1), false);
        require(reception.overcharged(), "oversized packet did not report source overcharge");
        helper.startSequence().thenIdle(1).thenExecute(() -> require(
            !helper.getLevel().getBlockState(pos).is(block(15011)),
            "source overcharge left the automatic igniter intact in world"))
            .thenSucceed();
    }

    private static BlockPos place(GameTestHelper helper, int id) {
        helper.setBlock(RELATIVE, block(id));
        return helper.absolutePos(RELATIVE);
    }

    private static net.minecraft.world.level.block.Block block(int id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/autotool/" + id));
    }

    private static org.gt6modern.neoforge.energy.Gt6EnergyHandler handler(GameTestHelper helper, BlockPos pos) {
        var handler = helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, Direction.SOUTH);
        if (handler == null) throw new GameTestAssertException("automatic tool missing native packet capability");
        return handler;
    }

    private static net.minecraft.nbt.CompoundTag saved(GameTestHelper helper, BlockPos pos) {
        var entity = helper.getLevel().getBlockEntity(pos);
        if (entity == null) {
            // Issue #325: a bare NPE here (sequence callback racing a torn-down
            // structure) used to escape the harness and kill the whole server
            // run before the summary line was printed. Fail this step loudly
            // as a game-test assertion instead so the run stays reportable.
            throw new GameTestAssertException(
                "automatic tool block entity missing at " + pos.toShortString()
                    + "; cannot verify persistence state");
        }
        return entity.saveWithoutMetadata(helper.getLevel().registryAccess())
            .getCompound("gt6modern_auto_tool");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
