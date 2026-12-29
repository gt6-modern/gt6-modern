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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.machine.BatteryBoxBlockEntity;
import org.gt6modern.neoforge.machine.BatteryItemEnergy;
import org.gt6modern.neoforge.machine.EnergyConverterBlockEntity;
import org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/**
 * P12-E06 S4: real-world endpoint regression for the packet-to-packet energy
 * converters — lossless EU→EU transformation into a real neighbour, the
 * waste-energy drain, the 100-strike overvoltage tolerance and the side/family
 * reception gates. The dedicated battery box is the only self-contained EU
 * receiver (the generic catalog shell manufactures its own production), so the
 * transformer chain sinks into one.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class EnergyConverterGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final ResourceLocation TRANSFORMER = ResourceLocation.parse("gt6modern:machine/energy_converter/10040");
    private static final ResourceLocation HEATER = ResourceLocation.parse("gt6modern:machine/energy_converter/10001");
    private static final ResourceLocation BOX = ResourceLocation.parse("gt6modern:machine/battery_box/10080939");
    private static final ResourceLocation LASER = ResourceLocation.parse("gt6modern:machine/laser_chain/10101");
    private static final ResourceLocation ABSORBER = ResourceLocation.parse("gt6modern:machine/laser_chain/10151");
    private static final ResourceLocation LIGHT_CELL = ResourceLocation.parse("gt6modern:machine/battery_box/14500");

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void transformerConvertsVoltageLosslesslyIntoNeighbour(GameTestHelper helper) {
        BlockPos converterPos = new BlockPos(3, 1, 3);
        BlockPos output = converterPos.south();
        helper.setBlock(converterPos, Gt6Blocks.machineBlocks().get(TRANSFORMER).get().defaultBlockState());
        var receiverState = Gt6Blocks.machineBlocks().get(BOX).get().defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.SOUTH);
        helper.setBlock(output, receiverState);
        EnergyConverterBlockEntity transformer = (EnergyConverterBlockEntity) helper.getBlockEntity(converterPos);
        BatteryBoxBlockEntity sink = (BatteryBoxBlockEntity) helper.getBlockEntity(output);
        sink.itemHandler(null).insertItem(0, battery(0, 32_000), false);
        sink.itemHandler(null).insertItem(1, battery(0, 32_000), false);
        // A separate real, identically oriented BatteryBox independently admits four 8-EU packets.
        // Its NORTH receiving face is now toward the Transformer, not its SOUTH output face.
        BlockPos controlPos = new BlockPos(1, 1, 6);
        helper.setBlock(controlPos, receiverState);
        BatteryBoxBlockEntity control = (BatteryBoxBlockEntity) helper.getBlockEntity(controlPos);
        control.itemHandler(null).insertItem(0, battery(0, 32_000), false);
        control.itemHandler(null).insertItem(1, battery(0, 32_000), false);
        // The real BatteryBoxes establish receivableBudget on their server ticks.
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            var lowPackets = new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 4);
            var controlInput = sideHandler(helper, controlPos, Direction.NORTH);
            if (controlInput.receive(lowPackets, true).acceptedPackets() != 4 || control.energyStored() != 0
                || controlInput.receive(lowPackets, false).acceptedPackets() != 4 || control.energyStored() != 32
                || sideHandler(helper, output, Direction.NORTH).receive(lowPackets, true).acceptedPackets() != 4
                || sink.energyStored() != 0) {
                throw new GameTestAssertException("independent north receiving BatteryBox fixture could not accept four 8-EU packets");
            }
            System.out.println("B03_TRANSFORMER_OLD_CONTROL independentReceiverPaid=32 targetSimulation=4 targetStored=0");
            // One 32-EU packet into the front face: within the [16, 64] window, below the 64 cap.
            Gt6EnergyHandler front = sideHandler(helper, converterPos, Direction.NORTH);
            if (front.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), false).acceptedPackets() != 1) {
                throw new GameTestAssertException("transformer rejected a legal input packet");
            }
            if (transformer.storageEnergy() != 32) {
                throw new GameTestAssertException("storage holds " + transformer.storageEnergy() + " instead of 32");
            }
        }).thenIdle(2).thenExecute(() -> {
            // V[1]→V[0] at multiplier 4: 32 EU becomes one pass of 4×8-EU packets, all
            // deducted (unitsCeil(4*8, 32, 32) = 32) — lossless by construction.
            if (sink.energyStored() != 32) {
                throw new GameTestAssertException("sink got " + sink.energyStored() + " instead of 32");
            }
            if (transformer.storageEnergy() != 0) {
                throw new GameTestAssertException("transformer kept " + transformer.storageEnergy());
            }
            if (transformer.totalEmittedUnits() != 32) {
                throw new GameTestAssertException("emitted " + transformer.totalEmittedUnits() + " instead of 32");
            }
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void heaterPassDrainsStorageThroughWasteEnergy(GameTestHelper helper) {
        BlockPos converterPos = new BlockPos(3, 1, 3);
        helper.setBlock(converterPos, Gt6Blocks.machineBlocks().get(HEATER).get().defaultBlockState());
        EnergyConverterBlockEntity heater = (EnergyConverterBlockEntity) helper.getBlockEntity(converterPos);
        Gt6EnergyHandler rear = sideHandler(helper, converterPos, Direction.SOUTH);
        if (rear.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 2), false).acceptedPackets() != 2) {
            throw new GameTestAssertException("heater rejected legal input packets");
        }
        if (heater.storageEnergy() != 64) {
            throw new GameTestAssertException("storage holds " + heater.storageEnergy() + " instead of 64");
        }
        helper.startSequence().thenIdle(3).thenExecute(() -> {
            // EU→HU at half rate emits through a neighbourless front (nothing accepted),
            // and waste-energy mode drains the full 64-EU input maximum per pass.
            if (heater.storageEnergy() != 0) {
                throw new GameTestAssertException("waste drain left " + heater.storageEnergy());
            }
            if (heater.totalEmittedUnits() != 0) {
                throw new GameTestAssertException("neighbourless emission was counted: " + heater.totalEmittedUnits());
            }
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE)
    public void overvoltagePacketDumpsStorageWithoutBreakingTheMachine(GameTestHelper helper) {
        BlockPos converterPos = new BlockPos(3, 1, 3);
        helper.setBlock(converterPos, Gt6Blocks.machineBlocks().get(TRANSFORMER).get().defaultBlockState());
        EnergyConverterBlockEntity transformer = (EnergyConverterBlockEntity) helper.getBlockEntity(converterPos);
        Gt6EnergyHandler front = sideHandler(helper, converterPos, Direction.NORTH);
        // 128 > inMax 64: the probe reports the offer consumed with the overload flag...
        EnergyReception probe = front.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 128, 1), true);
        if (!probe.overcharged() || probe.acceptedPackets() != 1) {
            throw new GameTestAssertException("over-voltage probe did not report the legacy overload");
        }
        // ...and the real strike dumps the capacitor but spares the machine (strike 1 of 100).
        EnergyReception strike = front.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 128, 1), false);
        if (!strike.overcharged() || transformer.storageEnergy() != 0) {
            throw new GameTestAssertException("over-voltage strike did not dump the storage");
        }
        if (helper.getBlockEntity(converterPos) == null) {
            throw new GameTestAssertException("machine broke before the 100-strike limit");
        }
        if (front.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), false).acceptedPackets() != 1) {
            throw new GameTestAssertException("machine stopped accepting legal packets after the strike");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void frontFaceAndWrongFamilyRejectIncoming(GameTestHelper helper) {
        BlockPos converterPos = new BlockPos(3, 1, 3);
        helper.setBlock(converterPos, Gt6Blocks.machineBlocks().get(TRANSFORMER).get().defaultBlockState());
        Gt6EnergyHandler front = sideHandler(helper, converterPos, Direction.NORTH);
        Gt6EnergyHandler rear = sideHandler(helper, converterPos, Direction.SOUTH);
        if (front.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), true).acceptedPackets() != 0) {
            throw new GameTestAssertException("front face accepted an incoming packet");
        }
        if (rear.receive(new EnergyPacket(StarterEnergyTypes.HEAT, 32, 1), true).acceptedPackets() != 0) {
            throw new GameTestAssertException("wrong-family packet was accepted");
        }
        helper.succeed();
    }

    /**
     * P12-E06 S6: the electric CO2 laser (legacy 10101, EU in 32 / LU out 16,
     * waste energy) feeds a passive light cell placed at its front; the cell's
     * admission window [1, 16] takes the whole converted packet.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void laserConvertsElectricityIntoLightForAPassiveCell(GameTestHelper helper) {
        BlockPos converterPos = new BlockPos(3, 1, 3);
        BlockPos front = converterPos.north();
        helper.setBlock(converterPos, Gt6Blocks.machineBlocks().get(LASER).get().defaultBlockState());
        helper.setBlock(front, Gt6Blocks.machineBlocks().get(LIGHT_CELL).get().defaultBlockState());
        EnergyConverterBlockEntity laser = (EnergyConverterBlockEntity) helper.getBlockEntity(converterPos);
        PassiveBatteryBlockEntity cell = (PassiveBatteryBlockEntity) helper.getBlockEntity(front);
        Gt6EnergyHandler rear = sideHandler(helper, converterPos, Direction.SOUTH);
        if (rear.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), false).acceptedPackets() != 1) {
            throw new GameTestAssertException("laser rejected a legal input packet");
        }
        if (laser.storageEnergy() != 32) {
            throw new GameTestAssertException("storage holds " + laser.storageEnergy() + " instead of 32");
        }
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            // units(32, 32, 16) = 16: one 16-LU packet pushed into the cell.
            if (cell.energyStored() != 16) {
                throw new GameTestAssertException("cell got " + cell.energyStored() + " instead of 16");
            }
            if (laser.totalEmittedUnits() != 16) {
                throw new GameTestAssertException("emitted " + laser.totalEmittedUnits() + " instead of 16");
            }
        }).thenSucceed();
    }

    /** The laser absorber runs the same conversion in reverse: 32 LU in, 16 EU out. */
    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public void laserAbsorberConvertsLightIntoElectricityForABatteryBox(GameTestHelper helper) {
        BlockPos converterPos = new BlockPos(3, 1, 3);
        BlockPos front = converterPos.north();
        // The sink runs its per-tick budget reset in placement order: place it first so
        // the budget is live when the waste-energy converter makes its single push —
        // a rejected opening packet would be drained as waste and lost for good.
        helper.setBlock(front, Gt6Blocks.machineBlocks().get(BOX).get().defaultBlockState());
        helper.setBlock(converterPos, Gt6Blocks.machineBlocks().get(ABSORBER).get().defaultBlockState());
        EnergyConverterBlockEntity absorber = (EnergyConverterBlockEntity) helper.getBlockEntity(converterPos);
        BatteryBoxBlockEntity sink = (BatteryBoxBlockEntity) helper.getBlockEntity(front);
        sink.itemHandler(null).insertItem(0, battery(0, 32_000), false);
        sink.itemHandler(null).insertItem(1, battery(0, 32_000), false);
        Gt6EnergyHandler rear = sideHandler(helper, converterPos, Direction.SOUTH);
        if (rear.receive(new EnergyPacket(StarterEnergyTypes.LIGHT, 32, 1), false).acceptedPackets() != 1) {
            throw new GameTestAssertException("absorber rejected a legal light packet");
        }
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            if (sink.energyStored() != 16) {
                throw new GameTestAssertException("sink got " + sink.energyStored() + " instead of 16");
            }
            if (absorber.totalEmittedUnits() != 16) {
                throw new GameTestAssertException("emitted " + absorber.totalEmittedUnits() + " instead of 16");
            }
        }).thenSucceed();
    }

    private static Gt6EnergyHandler sideHandler(GameTestHelper helper, BlockPos pos, Direction side) {
        Gt6EnergyHandler handler = helper.getLevel().getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, helper.absolutePos(pos), side
        );
        if (handler == null) {
            throw new GameTestAssertException("converter exposed no handler on " + side);
        }
        return handler;
    }

    private static ItemStack battery(long stored, long capacity) {
        ItemStack stack = new ItemStack(Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse("gt6modern:machine/battery_box/14010"))
            .get());
        stack.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(stored, capacity));
        return stack;
    }
}
