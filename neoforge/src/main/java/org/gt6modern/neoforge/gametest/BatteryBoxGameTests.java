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
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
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
    private static final ResourceLocation CHARGER = ResourceLocation.parse("gt6modern:machine/crystal_charger/101301015");
    private static final int LU_ID = 14500;
    private static final int EU_ID = 14010;

    /**
     * Discharge chain against real neighbours: the source box (two charged
     * batteries) must drain per second into its buffer and push the front
     * neighbour per tick, while the rear neighbour — an identical box behind
     * the input face — must never receive anything. Dedicated battery box BEs
     * are the only self-contained EU receivers (the generic catalog shell
     * manufactures its own production), so the sinks' buffers double as the
     * received-amount probe.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void batteriesDischargeToFrontReceiverAndNowhereElse(GameTestHelper helper) {
        BlockPos boxPos = new BlockPos(3, 1, 3);
        BlockPos front = boxPos.north();
        BlockPos rear = boxPos.south();
        helper.setBlock(boxPos, Gt6Blocks.machineBlocks().get(BOX).get().defaultBlockState());
        helper.setBlock(front, Gt6Blocks.machineBlocks().get(BOX).get().defaultBlockState());
        helper.setBlock(rear, Gt6Blocks.machineBlocks().get(BOX).get().defaultBlockState());
        BatteryBoxBlockEntity source = (BatteryBoxBlockEntity) helper.getBlockEntity(boxPos);
        BatteryBoxBlockEntity frontSink = (BatteryBoxBlockEntity) helper.getBlockEntity(front);
        BatteryBoxBlockEntity rearSink = (BatteryBoxBlockEntity) helper.getBlockEntity(rear);
        source.itemHandler(null).insertItem(0, battery(32_000, 32_000), false);
        source.itemHandler(null).insertItem(1, battery(32_000, 32_000), false);
        frontSink.itemHandler(null).insertItem(0, battery(0, 32_000), false);
        rearSink.itemHandler(null).insertItem(0, battery(0, 32_000), false);
        long batteriesBefore = batteryEnergyIn(source);
        helper.startSequence().thenIdle(42).thenExecute(() -> {
            long received = frontSink.energyStored();
            if (received <= 0) {
                throw new GameTestAssertException("front sink did not charge: " + received);
            }
            if (rearSink.energyStored() != 0) {
                throw new GameTestAssertException("rear sink absorbed " + rearSink.energyStored());
            }
            long drained = batteriesBefore - batteryEnergyIn(source);
            if (drained != source.energyStored() + source.totalEmittedUnits()) {
                throw new GameTestAssertException("conservation broken: drained " + drained
                    + " != buffered " + source.energyStored() + " + emitted " + source.totalEmittedUnits());
            }
            if (source.totalEmittedUnits() != received) {
                throw new GameTestAssertException("front sink got " + received + " but the source emitted "
                    + source.totalEmittedUnits());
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

    /**
     * Registered item capability regression: the battery box inventory must be
     * reachable through the level's {@code Capabilities.ItemHandler.BLOCK} query,
     * proving the capability wiring and the slot-limit-1 stacked-input semantics
     * of the legacy single stack per slot.
     */
    @GameTest(template = TEMPLATE)
    public void registeredItemCapabilityEnforcesSlotLimitOneStackedInput(GameTestHelper helper) {
        BlockPos boxPos = new BlockPos(3, 1, 3);
        helper.setBlock(boxPos, Gt6Blocks.machineBlocks().get(BOX).get().defaultBlockState());
        BlockPos absolute = helper.absolutePos(boxPos);
        IItemHandler handler = helper.getLevel().getCapability(
            Capabilities.ItemHandler.BLOCK, absolute, Direction.NORTH
        );
        if (handler == null) {
            throw new GameTestAssertException("battery box exposed no registered item capability");
        }
        if (handler.getSlotLimit(0) != 1) {
            throw new GameTestAssertException("slot limit is " + handler.getSlotLimit(0) + " instead of 1");
        }
        ItemStack original = battery(1_000, 32_000);
        original.setCount(2);
        ItemStack probeRemainder = handler.insertItem(0, original, true);
        if (probeRemainder.getCount() != original.getCount() - 1) {
            throw new GameTestAssertException("simulated insertion did not admit exactly one: remainder "
                + probeRemainder.getCount());
        }
        if (original.getCount() != 2) {
            throw new GameTestAssertException("simulation mutated the input stack count: " + original.getCount());
        }
        if (!handler.getStackInSlot(0).isEmpty()) {
            throw new GameTestAssertException("simulation mutated the target slot");
        }
        ItemStack remainder = handler.insertItem(0, original, false);
        if (remainder.getCount() != original.getCount() - 1) {
            throw new GameTestAssertException("actual insertion did not admit exactly one: remainder "
                + remainder.getCount());
        }
        if (remainder.getCount() != probeRemainder.getCount()) {
            throw new GameTestAssertException("simulated and actual insertion remainders disagree: "
                + probeRemainder.getCount() + " vs " + remainder.getCount());
        }
        BatteryItemEnergy remainderComponent = remainder.get(Gt6DataComponents.BATTERY_ENERGY.get());
        if (remainderComponent == null
            || remainderComponent.stored() != 1_000
            || remainderComponent.capacity() != 32_000) {
            throw new GameTestAssertException("remainder lost the battery component");
        }
        if (original.getCount() != 2) {
            throw new GameTestAssertException("actual insertion mutated the input stack count: " + original.getCount());
        }
        ItemStack occupied = handler.getStackInSlot(0);
        BatteryItemEnergy component = occupied.get(Gt6DataComponents.BATTERY_ENERGY.get());
        if (occupied.getCount() != 1 || component == null
            || component.stored() != 1_000 || component.capacity() != 32_000) {
            throw new GameTestAssertException("inserted stack lost count or components");
        }
        ItemStack invalid = new ItemStack(Items.STICK, 3);
        ItemStack invalidRemainder = handler.insertItem(1, invalid, false);
        if (invalidRemainder.getCount() != 3) {
            throw new GameTestAssertException("invalid item was admitted: remainder " + invalidRemainder.getCount());
        }
        if (!handler.getStackInSlot(1).isEmpty()) {
            throw new GameTestAssertException("invalid item was stored");
        }
        ItemStack occupiedOffer = battery(500, 32_000);
        ItemStack occupiedRemainder = handler.insertItem(0, occupiedOffer, false);
        if (occupiedRemainder.getCount() != 1) {
            throw new GameTestAssertException("occupied slot change count: remainder "
                + occupiedRemainder.getCount());
        }
        BatteryItemEnergy occupiedRemainderComponent = occupiedRemainder.get(Gt6DataComponents.BATTERY_ENERGY.get());
        if (occupiedRemainderComponent == null
            || occupiedRemainderComponent.stored() != 500
            || occupiedRemainderComponent.capacity() != 32_000) {
            throw new GameTestAssertException("occupied-slot rejection mutated the offered stack component");
        }
        if (occupiedOffer.getCount() != 1) {
            throw new GameTestAssertException("occupied-slot rejection mutated the offered stack");
        }
        ItemStack extracted = handler.extractItem(0, 1, false);
        if (extracted.getCount() != 1) {
            throw new GameTestAssertException("extraction lost the stack: " + extracted.getCount());
        }
        if (extracted.getCount() + occupiedRemainder.getCount() != original.getCount()) {
            throw new GameTestAssertException("count conservation broken: extracted " + extracted.getCount()
                + " + remainder " + occupiedRemainder.getCount() + " != " + original.getCount());
        }
        BatteryItemEnergy extractedComponent = extracted.get(Gt6DataComponents.BATTERY_ENERGY.get());
        if (extractedComponent == null || extractedComponent.stored() != 1_000 || extractedComponent.capacity() != 32_000) {
            throw new GameTestAssertException("extraction lost the battery component");
        }
        if (!handler.getStackInSlot(0).isEmpty()) {
            throw new GameTestAssertException("extraction left the slot occupied");
        }
        helper.succeed();
    }

    /**
     * P12-E06 S6: the crystal charger shares the battery box block entity with the
     * light packet family (legacy falls mEnergyType back to NBT_ENERGY_EMITTED = LU
     * when no NBT_ENERGY_ACCEPTED is registered, TileEntityBase10EnergyBatBox L67-68).
     * The charger rejects electricity, accepts light on the input faces only, and a
     * band-6 buffer fills battery items at the legacy per-second scan (20x input).
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public void crystalChargerExchangesLightPacketsAndChargesBatteries(GameTestHelper helper) {
        BlockPos boxPos = new BlockPos(3, 1, 3);
        helper.setBlock(boxPos, Gt6Blocks.machineBlocks().get(CHARGER).get().defaultBlockState());
        BatteryBoxBlockEntity charger = (BatteryBoxBlockEntity) helper.getBlockEntity(boxPos);
        Gt6EnergyHandler front = sideHandler(helper, boxPos, Direction.NORTH);
        Gt6EnergyHandler rear = sideHandler(helper, boxPos, Direction.SOUTH);
        charger.itemHandler(null).insertItem(0, battery(LU_ID, 0, 3_200_000), false);
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            if (rear.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 1), true).acceptedPackets() != 0) {
                throw new GameTestAssertException("charger accepted an electricity packet");
            }
            if (front.receive(new EnergyPacket(StarterEnergyTypes.LIGHT, 8, 1), true).acceptedPackets() != 0) {
                throw new GameTestAssertException("front face accepted an incoming packet");
            }
            if (rear.receive(new EnergyPacket(StarterEnergyTypes.LIGHT, 8, 2), false).acceptedPackets() != 2) {
                throw new GameTestAssertException("charger rejected legal light packets");
            }
            if (charger.energyStored() != 16) {
                throw new GameTestAssertException("buffer gained " + charger.energyStored() + " instead of 16");
            }
            // Raise the buffer into legacy band 6 (>= input*40*invsize*6 = 7680) so the
            // per-second scan fills the battery item. The box request is 20x input per
            // slot, but the actual transfer is capped to mSizeRec packets per scan: at
            // size 8 that is 8 packets = 64 units per scan, not the full 160.
            rewriteStoredEnergy(helper, charger, 8_000);
        }).thenIdle(25).thenExecute(() -> {
            BatteryItemEnergy cell = charger.itemHandler(null).getStackInSlot(0)
                .get(Gt6DataComponents.BATTERY_ENERGY.get());
            if (cell == null || cell.stored() < 64) {
                throw new GameTestAssertException("band-6 scan did not fill the battery item from the buffer: "
                    + (cell == null ? "missing" : cell.stored()));
            }
            if (charger.energyStored() >= 8_000) {
                throw new GameTestAssertException("the fill did not come from the buffer");
            }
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
        return battery(EU_ID, stored, capacity);
    }

    private static ItemStack battery(int legacyId, long stored, long capacity) {
        ItemStack stack = new ItemStack(Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse("gt6modern:machine/battery_box/" + legacyId))
            .get());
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

    /** Persists a new buffer level through the block entity's own NBT round trip. */
    private static void rewriteStoredEnergy(GameTestHelper helper, BatteryBoxBlockEntity box, long energy) {
        var saved = box.saveWithoutMetadata(helper.getLevel().registryAccess());
        var data = saved.getCompound("gt6modern_battery_box");
        data.putLong("energy", energy);
        saved.put("gt6modern_battery_box", data);
        box.loadWithComponents(saved, helper.getLevel().registryAccess());
    }
}
