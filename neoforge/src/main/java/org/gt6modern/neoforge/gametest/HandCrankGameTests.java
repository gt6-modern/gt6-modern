// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.machine.HandCrankBlock;
import org.gt6modern.neoforge.machine.HandCrankBlockEntity;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Real block/ticker/redstone/runtime path for hand-crank 32111. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class HandCrankGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final ResourceLocation CRANK = ResourceLocation.parse("gt6modern:machine/placeable/32111");
    private static final ResourceLocation RU_RECEIVER = ResourceLocation.parse("gt6modern:machine/energy_converter/9145");

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void emptyAndHeldClicksPulseNativeRuForwardAndOnlyRedstoneBack(GameTestHelper helper) {
        BlockPos crankPos = new BlockPos(3, 1, 3);
        BlockPos receiverPos = crankPos.north();
        helper.setBlock(crankPos, Gt6Blocks.machineBlocks().get(CRANK).get().defaultBlockState()
            .setValue(HandCrankBlock.FACING, Direction.NORTH));
        helper.setBlock(receiverPos, Gt6Blocks.machineBlocks().get(RU_RECEIVER).get().defaultBlockState());
        var level = helper.getLevel();
        BlockPos absolute = helper.absolutePos(crankPos);
        if (level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            helper.absolutePos(receiverPos), Direction.SOUTH) == null) {
            throw new GameTestAssertException("real forward native RU receiver missing");
        }
        helper.useBlock(crankPos, helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL));
        HandCrankBlockEntity crank = (HandCrankBlockEntity) helper.getBlockEntity(crankPos);
        if (!crank.active() || level.getSignal(absolute, Direction.SOUTH) != 15
            || level.getSignal(absolute, Direction.NORTH) != 0 || level.getSignal(absolute, Direction.EAST) != 0) {
            throw new GameTestAssertException("active crank did not expose rear-only physical redstone");
        }
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            MachineBlockEntity receiver = (MachineBlockEntity) helper.getBlockEntity(receiverPos);
            CompoundTag packet = receiver.saveWithoutMetadata(level.registryAccess())
                .getCompound("gt6modern_machine").getCompound("energy");
            if (crank.active() || level.getSignal(absolute, Direction.SOUTH) != 0
                || !"gt6modern:kinetic_rotation".equals(packet.getString("energy_type"))
                || packet.getLong("stored_units") != 16 || packet.getInt("last_sign") != -1) {
                throw new GameTestAssertException("real forward receiver did not capture the exact -16x1 RU pulse");
            }
            var held = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
            held.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
            helper.useBlock(crankPos, held);
            if (!crank.active()) throw new GameTestAssertException("legacy held-item click did not activate crank");
        }).thenIdle(1).thenExecute(() -> {
            MachineBlockEntity receiver = (MachineBlockEntity) helper.getBlockEntity(receiverPos);
            long stored = receiver.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_machine")
                .getCompound("energy").getLong("stored_units");
            if (crank.active() || stored != 32) {
                throw new GameTestAssertException("held click did not expire after its one player pulse");
            }
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void restoredActiveLatchWithoutALivePlayerCannotInventAnRuPacket(GameTestHelper helper) {
        BlockPos crankPos = new BlockPos(3, 1, 3);
        var state = Gt6Blocks.machineBlocks().get(CRANK).get().defaultBlockState()
            .setValue(HandCrankBlock.FACING, Direction.UP);
        helper.setBlock(crankPos, state);
        BlockPos receiverPos = crankPos.above();
        helper.setBlock(receiverPos, Gt6Blocks.machineBlocks().get(RU_RECEIVER).get().defaultBlockState());
        helper.useBlock(crankPos, helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL));
        var level = helper.getLevel();
        HandCrankBlockEntity original = (HandCrankBlockEntity) helper.getBlockEntity(crankPos);
        CompoundTag saved = original.saveWithoutMetadata(level.registryAccess());
        helper.setBlock(crankPos, net.minecraft.world.level.block.Blocks.AIR);
        helper.setBlock(crankPos, state);
        HandCrankBlockEntity restored = (HandCrankBlockEntity) helper.getBlockEntity(crankPos);
        restored.loadWithComponents(saved, level.registryAccess());
        if (!restored.active()) throw new GameTestAssertException("persisted active latch was not restored");
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            MachineBlockEntity receiver = (MachineBlockEntity) helper.getBlockEntity(receiverPos);
            long stored = receiver.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_machine")
                .getCompound("energy").getLong("stored_units");
            if (restored.active() || stored != 0) {
                throw new GameTestAssertException("restored latch fabricated an RU packet without a live player");
            }
        }).thenSucceed();
    }
}
