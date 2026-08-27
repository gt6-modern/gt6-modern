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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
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
        for (Direction side : Direction.values()) {
            int expected = side == Direction.SOUTH ? 15 : 0;
            int direct = helper.getBlockState(crankPos).getDirectSignal(level, absolute, side);
            if (direct != expected) {
                throw new GameTestAssertException("direct redstone face " + side + " was " + direct);
            }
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
            assertAllDirectSignalsOff(helper, crankPos, absolute);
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
            assertAllDirectSignalsOff(helper, crankPos, absolute);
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

    @GameTest(template = TEMPLATE, timeoutTicks = 30)
    public void realReceiverRejectsTheWholeNegativeSixteenPacketWhenOnlyEightCapacityRemains(GameTestHelper helper) {
        BlockPos crankPos = new BlockPos(3, 1, 3);
        BlockPos receiverPos = crankPos.north();
        helper.setBlock(crankPos, Gt6Blocks.machineBlocks().get(CRANK).get().defaultBlockState()
            .setValue(HandCrankBlock.FACING, Direction.NORTH));
        helper.setBlock(receiverPos, Gt6Blocks.machineBlocks().get(RU_RECEIVER).get().defaultBlockState());
        var level = helper.getLevel();
        var receiver = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
            helper.absolutePos(receiverPos), Direction.SOUTH);
        if (receiver == null || receiver.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, 8, 511), false)
            .acceptedPackets() != 511) throw new GameTestAssertException("failed to prefill real receiver to 4088 RU");
        helper.useBlock(crankPos, helper.makeMockPlayer(GameType.SURVIVAL));
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            MachineBlockEntity target = (MachineBlockEntity) helper.getBlockEntity(receiverPos);
            long stored = target.saveWithoutMetadata(level.registryAccess()).getCompound("gt6modern_machine")
                .getCompound("energy").getLong("stored_units");
            if (stored != 4_088) throw new GameTestAssertException(
                "whole -16x1 packet was not rejected at an 8-RU remainder: " + stored
            );
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 50)
    public void realItemPlacementUsesClickedHostFaceAndNotifiesRearRedstoneLamp(GameTestHelper helper) {
        BlockPos anchor = new BlockPos(3, 1, 3);
        BlockPos crankPos = anchor.relative(Direction.EAST);
        helper.setBlock(anchor, Blocks.REDSTONE_LAMP);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack item = new ItemStack(Gt6Blocks.machineBlocks().get(CRANK).get());
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        BlockPos absoluteAnchor = helper.absolutePos(anchor);
        var placement = item.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absoluteAnchor), Direction.EAST, absoluteAnchor, false)));
        var placed = helper.getBlockState(crankPos);
        if (!placement.consumesAction() || !placed.is(Gt6Blocks.machineBlocks().get(CRANK).get())
            || placed.getValue(HandCrankBlock.FACING) != Direction.WEST) {
            throw new GameTestAssertException("real crank item placement did not use clicked host face");
        }
        helper.useBlock(crankPos, player);
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            if (!helper.getBlockState(anchor).getValue(BlockStateProperties.LIT)) {
                throw new GameTestAssertException("rear redstone lamp was not notified on activation");
            }
        }).thenIdle(5).thenExecute(() -> {
            if (helper.getBlockState(anchor).getValue(BlockStateProperties.LIT)) {
                throw new GameTestAssertException("rear redstone lamp was not notified after crank expiry");
            }
        }).thenSucceed();
    }

    private static void assertAllDirectSignalsOff(GameTestHelper helper, BlockPos relative, BlockPos absolute) {
        for (Direction side : Direction.values()) {
            int direct = helper.getBlockState(relative).getDirectSignal(helper.getLevel(), absolute, side);
            if (direct != 0) throw new GameTestAssertException("inactive direct redstone face " + side + " was " + direct);
        }
    }
}
