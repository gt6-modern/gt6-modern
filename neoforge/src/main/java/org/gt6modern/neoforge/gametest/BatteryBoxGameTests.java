// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.machine.BatteryBoxBlockEntity;
import org.gt6modern.neoforge.machine.BatteryItemEnergy;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/**
 * P12-E06 S3: real-world endpoint regression for the legacy battery box —
 * battery-driven front emission with side isolation and conservation, the
 * legacy doInject reception gates (front rejection, zero chargeables, budget,
 * over-voltage) and the overcharge destruction path.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class BatteryBoxGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final ResourceLocation BOX = ResourceLocation.parse("gt6modern:machine/battery_box/10080939");
    private static final ResourceLocation RECEIVER = ResourceLocation.parse("gt6modern:machine/energy_converter/10040");

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void batteriesDischargeToFrontReceiverAndNowhereElse(GameTestHelper helper) {
        BlockPos boxPos = new BlockPos(3, 1, 3);
        BlockPos front = boxPos.north();
        BlockPos rear = boxPos.south();
        helper.setBlock(boxPos, Gt6Blocks.machineBlocks().get(BOX).get().defaultBlockState());
        helper.setBlock(front, Gt6Blocks.machineBlocks().get(RECEIVER).get().defaultBlockState());
        helper.setBlock(rear, Gt6Blocks.machineBlocks().get(RECEIVER).get().defaultBlockState());
        BatteryBoxBlockEntity box = (BatteryBoxBlockEntity) helper.getBlockEntity(boxPos);
        box.itemHandler(null).insertItem(0, battery(32_000, 32_000), false);
        box.itemHandler(null).insertItem(1, battery(32_000, 32_000), false);
        long batteriesBefore = batteryEnergyIn(box);
        long frontRoomBefore = remainingRoom(helper, front);
        long rearRoomBefore = remainingRoom(helper, rear);
        helper.startSequence().thenIdle(42).thenExecute(() -> {
            long frontRoomAfter = remainingRoom(helper, front);
            long rearRoomAfter = remainingRoom(helper, rear);
            long received = rearRoomAfter - frontRoomAfter;
            if (received <= 0) {
                throw new GameTestAssertException("front receiver did not outrun the rear one: " + received);
            }
            if (rearRoomBefore - rearRoomAfter != frontRoomBefore - frontRoomAfter - received) {
                throw new GameTestAssertException("rear receiver absorbed battery energy");
            }
            long drained = batteriesBefore - batteryEnergyIn(box);
            if (drained != box.energyStored() + box.totalEmittedUnits()) {
                throw new GameTestAssertException("conservation broken: drained " + drained
                    + " != buffered " + box.energyStored() + " + emitted " + box.totalEmittedUnits());
            }
            if (box.totalEmittedUnits() != received) {
                throw new GameTestAssertException("front receiver got " + received + " but the box emitted "
                    + box.totalEmittedUnits());
            }
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE)
    public void receptionFollowsLegacyDoInjectGates(GameTestHelper helper) {
        BlockPos boxPos = new BlockPos(3, 1, 3);
        helper.setBlock(boxPos, Gt6Blocks.machineBlocks().get(BOX).get().defaultBlockState());
        BatteryBoxBlockEntity box = (BatteryBoxBlockEntity) helper.getBlockEntity(boxPos);
        Gt6EnergyHandler front = sideHandler(helper, boxPos, Direction.NORTH);
        Gt6EnergyHandler rear = sideHandler(helper, boxPos, Direction.SOUTH);
        // No chargeable batteries: legacy mReceivablePower <= 0 rejects from every side.
        if (rear.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 1), true).acceptedPackets() != 0) {
            throw new GameTestAssertException("battery-less box accepted a packet");
        }
        if (front.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 1), true).acceptedPackets() != 0) {
            throw new GameTestAssertException("front face accepted an incoming packet");
        }
        box.itemHandler(null).insertItem(0, battery(0, 32_000), false);
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            // Budget is mChargeableCount * mInput * 2 = 16; whole 8-EU packets fit.
            if (front.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 1), true).acceptedPackets() != 0) {
                throw new GameTestAssertException("front face accepted an incoming packet");
            }
            if (rear.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 2), true).acceptedPackets() != 2) {
                throw new GameTestAssertException("rear reception ignored the chargeable battery budget");
            }
            if (rear.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 16, 1), true).acceptedPackets() != 1) {
                throw new GameTestAssertException("rear reception rejected the maximal non-overvoltage packet");
            }
            EnergyReception overvoltage = rear.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), true);
            if (!overvoltage.overcharged() || overvoltage.acceptedPackets() != 1) {
                throw new GameTestAssertException("over-voltage probe did not report the legacy overcharge");
            }
            if (rear.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 2), false).acceptedPackets() != 2) {
                throw new GameTestAssertException("real rear reception was rejected");
            }
            if (box.energyStored() != 16) {
                throw new GameTestAssertException("buffer gained " + box.energyStored() + " instead of 16");
            }
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE)
    public void overvoltagePacketDestroysTheBox(GameTestHelper helper) {
        BlockPos boxPos = new BlockPos(3, 1, 3);
        helper.setBlock(boxPos, Gt6Blocks.machineBlocks().get(BOX).get().defaultBlockState());
        BatteryBoxBlockEntity box = (BatteryBoxBlockEntity) helper.getBlockEntity(boxPos);
        box.itemHandler(null).insertItem(0, battery(0, 32_000), false);
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            Gt6EnergyHandler rear = sideHandler(helper, boxPos, Direction.SOUTH);
            EnergyReception result = rear.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), false);
            if (!result.overcharged()) {
                throw new GameTestAssertException("over-voltage reception did not report overcharge");
            }
            helper.assertBlockPresent(Blocks.AIR, boxPos);
        }).thenSucceed();
    }

    private static Gt6EnergyHandler sideHandler(GameTestHelper helper, BlockPos pos, Direction side) {
        Gt6EnergyHandler handler = helper.getLevel().getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, helper.absolutePos(pos), side
        );
        if (handler == null) {
            throw new GameTestAssertException("battery box exposed no handler on " + side);
        }
        return handler;
    }

    private static ItemStack battery(long stored, long capacity) {
        ItemStack stack = new ItemStack(Items.REDSTONE);
        stack.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(stored, capacity));
        return stack;
    }

    private static long batteryEnergyIn(BatteryBoxBlockEntity box) {
        long total = 0;
        var handler = box.itemHandler(null);
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            BatteryItemEnergy component = handler.getStackInSlot(slot).get(Gt6DataComponents.BATTERY_ENERGY.get());
            if (component != null) total += component.stored();
        }
        return total;
    }

    private static long remainingRoom(GameTestHelper helper, BlockPos pos) {
        Gt6EnergyHandler receiver = helper.getLevel().getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, helper.absolutePos(pos), Direction.UP
        );
        if (receiver == null) throw new GameTestAssertException("expected registered energy receiver");
        return receiver.receive(new EnergyPacket(receiver.energyType(), 1, Long.MAX_VALUE / 2), true).acceptedPackets();
    }

    private BatteryBoxGameTests() {
    }
}
