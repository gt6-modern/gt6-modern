// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import org.gt6modern.core.attachment.AttachmentFields;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.attachment.SideAttachment;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/**
 * Native GameTests covering the cover-driven behaviour shared by the two dedicated
 * energy endpoints: the battery box (gt6modern:machine/battery_box/10080939) and the
 * transformer energy converter (gt6modern:machine/energy_converter/10040).
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class EnergyEndpointCoverWorldGameTests {

    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    private static final ResourceLocation BATTERY_BOX_ID =
        ResourceLocation.parse("gt6modern:machine/battery_box/10080939");
    private static final ResourceLocation ENERGY_CONVERTER_ID =
        ResourceLocation.parse("gt6modern:machine/energy_converter/10040");

    // -------------------------------------------------------------------------
    // Test 1
    // -------------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void shutterAndControllerGateBothEndpoints(GameTestHelper helper) {
        Block boxBlock = Gt6Blocks.machineBlocks().get(BATTERY_BOX_ID).get();
        Block converterBlock = Gt6Blocks.machineBlocks().get(ENERGY_CONVERTER_ID).get();

        BlockPos boxRel = new BlockPos(2, 1, 3);
        BlockPos converterRel = new BlockPos(4, 1, 3);

        helper.setBlock(boxRel, boxBlock.defaultBlockState());
        helper.setBlock(converterRel, converterBlock.defaultBlockState());

        BatteryBoxBlockEntity box = (BatteryBoxBlockEntity) helper.getBlockEntity(boxRel);
        EnergyConverterBlockEntity converter =
            (EnergyConverterBlockEntity) helper.getBlockEntity(converterRel);
        helper.assertTrue(box != null, "the battery box block entity must exist");
        helper.assertTrue(converter != null, "the converter block entity must exist");

        // Seed an empty raw battery and initialise the receivable budget without a full tick.
        box.itemHandler(null).insertItem(0, battery(0), false);
        BatteryBoxBlockEntity.serverTick(box.getLevel(), box.getBlockPos(),
            box.getBlockState(), box);

        // Cache the SOUTH receiver before the shutter is installed.
        var southHandlerBefore = box.nativeEnergyHandler(Direction.SOUTH);
        helper.assertTrue(southHandlerBefore != null,
            "the box must expose a SOUTH receiver before the shutter");
        var converterSouthBefore = converter.nativeEnergyHandler(Direction.SOUTH);
        helper.assertTrue(converterSouthBefore != null,
            "the converter must expose a SOUTH receiver before the shutter");

        SideAttachment invertedShutter = Gt6Attachments.SHUTTER.defaultAttachment()
            .withState(AttachmentFields.of("mode", "inverted"));
        box.attachments().install(AttachmentSide.SOUTH, invertedShutter);
        converter.attachments().install(AttachmentSide.SOUTH, invertedShutter);

        var southBoxCapability = helper.getLevel().getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, box.getBlockPos(), Direction.SOUTH);
        helper.assertTrue(southBoxCapability == null,
            "an inverted shutter on SOUTH must withdraw the box SOUTH capability");
        var eastBoxCapability = helper.getLevel().getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, box.getBlockPos(), Direction.EAST);
        helper.assertTrue(eastBoxCapability != null,
            "a shutter on SOUTH must not affect the box EAST capability");
        var southConverterCapability = helper.getLevel().getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, converter.getBlockPos(), Direction.SOUTH);
        helper.assertTrue(southConverterCapability == null,
            "an inverted shutter on SOUTH must withdraw the converter SOUTH capability");
        var eastConverterCapability = helper.getLevel().getCapability(
            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, converter.getBlockPos(), Direction.EAST);
        helper.assertTrue(eastConverterCapability != null,
            "a shutter on SOUTH must not affect the converter EAST capability");

        // The cached (stale) handler must refuse without mutating energy.
        long energyBefore = box.energyStored();
        var probeSimulate = southHandlerBefore.receive(simulatePacket(box), true);
        helper.assertTrue(probeSimulate.acceptedPackets() == 0,
            "a stale SOUTH receiver must reject a simulated packet");
        var probeExecute = southHandlerBefore.receive(simulatePacket(box), false);
        helper.assertTrue(probeExecute.acceptedPackets() == 0,
            "a stale SOUTH receiver must reject a live packet");
        helper.assertTrue(box.energyStored() == energyBefore,
            "a refused reception must not mutate the buffer");

        long converterStorageBefore = converter.storageEnergy();
        var converterProbeSimulate = converterSouthBefore.receive(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), true);
        helper.assertTrue(converterProbeSimulate.acceptedPackets() == 0,
            "a stale converter SOUTH receiver must reject a simulated packet");
        var converterProbeExecute = converterSouthBefore.receive(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), false);
        helper.assertTrue(converterProbeExecute.acceptedPackets() == 0,
            "a stale converter SOUTH receiver must reject a live packet");
        helper.assertTrue(converter.storageEnergy() == converterStorageBefore,
            "a refused converter reception must not mutate the buffer");

        helper.assertTrue(box.itemHandler(Direction.SOUTH) == null,
            "a closed SOUTH cover policy must withdraw the inventory face");
        helper.assertTrue(box.itemHandler(null) != null,
            "a context-free inventory probe must remain available");

        // Removing the shutter re-opens the endpoint.
        box.attachments().remove(AttachmentSide.SOUTH);
        converter.attachments().remove(AttachmentSide.SOUTH);
        helper.assertTrue(box.nativeEnergyHandler(Direction.SOUTH) != null,
            "removing the shutter must restore the box SOUTH capability");
        helper.assertTrue(converter.nativeEnergyHandler(Direction.SOUTH) != null,
            "removing the shutter must restore the converter SOUTH capability");

        // Controller UP + normal shutter SOUTH: verify host state on both endpoints.
        SideAttachment controller = Gt6Attachments.COVER_CONTROLLER.defaultAttachment();
        SideAttachment normalShutter = Gt6Attachments.SHUTTER.defaultAttachment();

        box.attachments().install(AttachmentSide.UP, controller);
        box.attachments().install(AttachmentSide.SOUTH, normalShutter);
        converter.attachments().install(AttachmentSide.UP, controller);
        converter.attachments().install(AttachmentSide.SOUTH, normalShutter);

        BatteryBoxBlockEntity.serverTick(box.getLevel(), box.getBlockPos(),
            box.getBlockState(), box);
        EnergyConverterBlockEntity.serverTick(converter.getLevel(), converter.getBlockPos(),
            converter.getBlockState(), converter);

        helper.assertTrue(box.attachments().hostState().stopped(),
            "with no UP signal the controller must stop the box host");
        helper.assertTrue(converter.attachments().hostState().stopped(),
            "with no UP signal the controller must stop the converter host");
        helper.assertTrue(!box.connectionAllowed(Direction.SOUTH),
            "a stopped box must refuse SOUTH connections");
        helper.assertTrue(!converter.connectionAllowed(Direction.SOUTH),
            "a stopped converter must refuse SOUTH connections");

        // Adjacent redstone block on UP powers the controller host state.
        BlockPos boxUpRel = boxRel.above();
        BlockPos converterUpRel = converterRel.above();
        helper.setBlock(boxUpRel, Blocks.REDSTONE_BLOCK);
        helper.setBlock(converterUpRel, Blocks.REDSTONE_BLOCK);
        helper.assertTrue(boxUpRel.getX() != converterUpRel.getX(),
            "the two hosts must live at distinct x coordinates");

        BatteryBoxBlockEntity.serverTick(box.getLevel(), box.getBlockPos(),
            box.getBlockState(), box);
        EnergyConverterBlockEntity.serverTick(converter.getLevel(), converter.getBlockPos(),
            converter.getBlockState(), converter);

        helper.assertTrue(!box.attachments().hostState().stopped(),
            "a powered controller must run the box host");
        helper.assertTrue(!converter.attachments().hostState().stopped(),
            "a powered controller must run the converter host");
        helper.assertTrue(box.connectionAllowed(Direction.SOUTH),
            "a running box must allow SOUTH connections");
        helper.assertTrue(converter.connectionAllowed(Direction.SOUTH),
            "a running converter must allow SOUTH connections");

        helper.succeed();
    }

    // -------------------------------------------------------------------------
    // Test 2
    // -------------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public void frontEmissionGatedForBothSourceClasses(GameTestHelper helper) {
        Block boxBlock = Gt6Blocks.machineBlocks().get(BATTERY_BOX_ID).get();
        Block converterBlock = Gt6Blocks.machineBlocks().get(ENERGY_CONVERTER_ID).get();

        BlockPos boxSourceRel = new BlockPos(2, 1, 3);
        BlockPos boxSinkRel = new BlockPos(2, 1, 2);
        BlockPos converterRel = new BlockPos(4, 1, 3);
        BlockPos converterSinkRel = new BlockPos(4, 1, 2);

        helper.setBlock(boxSourceRel, boxBlock.defaultBlockState());
        helper.setBlock(boxSinkRel, boxBlock.defaultBlockState());
        helper.setBlock(converterRel, converterBlock.defaultBlockState());
        helper.setBlock(converterSinkRel, boxBlock.defaultBlockState());

        BatteryBoxBlockEntity boxSource =
            (BatteryBoxBlockEntity) helper.getBlockEntity(boxSourceRel);
        BatteryBoxBlockEntity boxSink =
            (BatteryBoxBlockEntity) helper.getBlockEntity(boxSinkRel);
        EnergyConverterBlockEntity converter =
            (EnergyConverterBlockEntity) helper.getBlockEntity(converterRel);
        BatteryBoxBlockEntity converterSink =
            (BatteryBoxBlockEntity) helper.getBlockEntity(converterSinkRel);
        helper.assertTrue(boxSource != null, "the box source must exist");
        helper.assertTrue(boxSink != null, "the box sink must exist");
        helper.assertTrue(converter != null, "the converter must exist");
        helper.assertTrue(converterSink != null, "the converter sink must exist");

        // Region 1: box source charging a box sink.

        // Seed the sink as an empty raw battery, then give it a receivable budget.
        boxSink.itemHandler(null).insertItem(0, battery(0), false);
        BatteryBoxBlockEntity.serverTick(boxSink.getLevel(), boxSink.getBlockPos(),
            boxSink.getBlockState(), boxSink);

        // Seed the source with a charged raw battery, then load 32 EU of buffered energy
        // through the host's own persistence path, retaining the full typed schema.
        boxSource.itemHandler(null).insertItem(0, battery(32000), false);

        CompoundTag saved = boxSource.saveWithoutMetadata(boxSource.getLevel().registryAccess());
        saved.getCompound("gt6modern_battery_box").putLong("energy", 32);
        boxSource.loadWithComponents(saved, boxSource.getLevel().registryAccess());

        // The converter sink is a legacy box; give it two empty cells so the transformer's
        // 4x8 emission reaches 32 EU within its per-slot budget.
        converterSink.itemHandler(null).insertItem(0, battery(0), false);
        converterSink.itemHandler(null).insertItem(1, battery(0), false);
        BatteryBoxBlockEntity.serverTick(converterSink.getLevel(),
            converterSink.getBlockPos(), converterSink.getBlockState(), converterSink);

        // The converter receives 32 EU from SOUTH before any manual tick.
        var southReceiver = converter.nativeEnergyHandler(Direction.SOUTH);
        helper.assertTrue(southReceiver != null,
            "the converter must expose a SOUTH receiver");
        var seeded = southReceiver.receive(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), false);
        helper.assertTrue(seeded.acceptedPackets() > 0,
            "the converter must accept the seeded 32 EU from SOUTH");
        helper.assertTrue(converter.storageEnergy() == 32,
            "the converter must hold the seeded 32 EU");

        // Install an inverted shutter on the NORTH (front) face of the box source.
        SideAttachment invertedShutter = Gt6Attachments.SHUTTER.defaultAttachment()
            .withState(AttachmentFields.of("mode", "inverted"));
        boxSource.attachments().install(AttachmentSide.NORTH, invertedShutter);

        // Manual tick of the box source: with the front shutter closed, no emission.
        long boxEmittedBefore = boxSource.totalEmittedUnits();
        BatteryBoxBlockEntity.serverTick(boxSource.getLevel(), boxSource.getBlockPos(),
            boxSource.getBlockState(), boxSource);
        helper.assertTrue(boxSource.totalEmittedUnits() == boxEmittedBefore,
            "a closed front shutter must suppress box source emission");
        helper.assertTrue(boxSink.energyStored() == 0,
            "the box sink must stay empty while the source front is shuttered");
        helper.assertTrue(boxSource.energyStored() > 0,
            "the box source buffer may still carry energy after a scan");

        // The converter front shutter is on the converter NORTH face.
        converter.attachments().install(AttachmentSide.NORTH, invertedShutter);

        long converterStorageBefore = converter.storageEnergy();
        EnergyConverterBlockEntity.serverTick(converter.getLevel(),
            converter.getBlockPos(), converter.getBlockState(), converter);
        helper.assertTrue(converterSink.energyStored() == 0,
            "the converter sink must stay empty while the converter front is shuttered");
        helper.assertTrue(converter.storageEnergy() == converterStorageBefore,
            "a closed converter front must conserve the seeded 32 EU");

        // Re-open both fronts and tick sinks for a budget before ticking sources.
        boxSource.attachments().remove(AttachmentSide.NORTH);
        converter.attachments().remove(AttachmentSide.NORTH);

        BatteryBoxBlockEntity.serverTick(boxSink.getLevel(), boxSink.getBlockPos(),
            boxSink.getBlockState(), boxSink);
        BatteryBoxBlockEntity.serverTick(converterSink.getLevel(),
            converterSink.getBlockPos(), converterSink.getBlockState(), converterSink);

        long boxEmittedBefore2 = boxSource.totalEmittedUnits();
        BatteryBoxBlockEntity.serverTick(boxSource.getLevel(), boxSource.getBlockPos(),
            boxSource.getBlockState(), boxSource);
        helper.assertTrue(boxSource.totalEmittedUnits() > boxEmittedBefore2,
            "an open front must let the box source emit");
        helper.assertTrue(boxSink.energyStored() > 0,
            "the box sink must receive energy once the source front re-opens");

        EnergyConverterBlockEntity.serverTick(converter.getLevel(),
            converter.getBlockPos(), converter.getBlockState(), converter);
        helper.assertTrue(converterSink.energyStored() == 32,
            "the converter sink must receive the full 32 EU once the front re-opens");
        helper.assertTrue(converter.storageEnergy() == 0,
            "the converter must have emptied its seeded buffer");
        helper.assertTrue(converter.totalEmittedUnits() == 32,
            "the converter must have emitted exactly the seeded 32 EU");

        helper.succeed();
    }

    // -------------------------------------------------------------------------
    // Test 3a / 3b
    // -------------------------------------------------------------------------

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void batteryBoxEmitterDrivesWire(GameTestHelper helper) {
        emitterDrivesWire(helper, BATTERY_BOX_ID);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80)
    public void converterEmitterDrivesWire(GameTestHelper helper) {
        emitterDrivesWire(helper, ENERGY_CONVERTER_ID);
    }

    private void emitterDrivesWire(GameTestHelper helper, ResourceLocation machineId) {
        Block machineBlock = Gt6Blocks.machineBlocks().get(machineId).get();

        BlockPos machinePos = new BlockPos(3, 2, 3);
        BlockPos northSupport = new BlockPos(4, 1, 2);
        BlockPos centerSupport = new BlockPos(4, 1, 3);
        BlockPos southSupport = new BlockPos(4, 1, 4);
        BlockPos northWire = new BlockPos(4, 2, 2);
        BlockPos centerWire = new BlockPos(4, 2, 3);
        BlockPos southWire = new BlockPos(4, 2, 4);

        helper.setBlock(machinePos, machineBlock.defaultBlockState());
        helper.setBlock(northSupport, Blocks.STONE);
        helper.setBlock(centerSupport, Blocks.STONE);
        helper.setBlock(southSupport, Blocks.STONE);
        helper.setBlock(northWire, Blocks.REDSTONE_WIRE);
        helper.setBlock(centerWire, Blocks.REDSTONE_WIRE);
        helper.setBlock(southWire, Blocks.REDSTONE_WIRE);

        BlockEntity host = helper.getBlockEntity(machinePos);
        helper.assertTrue(host instanceof CoveredEnergyBlockEntity,
            "the energy endpoint must host covers");
        CoveredEnergyBlockEntity energyHost = (CoveredEnergyBlockEntity) host;

        SideAttachment emitter = Gt6Attachments.REDSTONE_EMITTER.defaultAttachment()
            .withState(AttachmentFields.of("signal", "15"))
            .withConfiguration(AttachmentFields.of("strong", "1"));

        helper.startSequence()
            .thenIdle(2)
            .thenExecute(() -> {
                BlockState center = helper.getBlockState(centerWire);
                helper.assertTrue(center.getValue(RedStoneWireBlock.WEST) == RedstoneSide.SIDE,
                    "the centre wire must connect west toward the machine");
                helper.assertTrue(center.getValue(RedStoneWireBlock.POWER) == 0,
                    "the centre wire must start unpowered");
                for (Direction side : Direction.values()) {
                    energyHost.attachments().install(AttachmentSide.parse(side.getName()),
                        emitter);
                }
            })
            .thenIdle(2)
            .thenExecute(() -> {
                BlockState center = helper.getBlockState(centerWire);
                helper.assertTrue(center.getValue(RedStoneWireBlock.POWER) == 15,
                    "the centre wire must power up once the emitter covers are installed");
                BlockState hostState = helper.getBlockState(machinePos);
                BlockPos absHost = helper.absolutePos(machinePos);
                helper.assertTrue(hostState.isSignalSource(),
                    "a strong emitter must make the host a signal source");
                helper.assertTrue(
                    hostState.getDirectSignal(helper.getLevel(), absHost, Direction.EAST) == 15,
                    "a strong emitter must drive the host EAST direct signal");
                helper.assertTrue(center.isSignalSource(),
                    "an emitter-driven wire must report itself as a signal source");
            })
            .thenExecute(() -> {
                for (Direction side : Direction.values()) {
                    energyHost.attachments().remove(AttachmentSide.parse(side.getName()));
                }
            })
            .thenIdle(2)
            .thenExecute(() -> helper.assertTrue(
                helper.getBlockState(centerWire).getValue(RedStoneWireBlock.POWER) == 0,
                "the centre wire must drop to unpowered once the covers are removed"))
            .thenSucceed();
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static ItemStack battery(long energy) {
        ItemStack stack = new ItemStack(Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse("gt6modern:machine/battery_box/14010"))
            .get());
        stack.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(energy, 32000));
        return stack;
    }

    private static EnergyPacket simulatePacket(BatteryBoxBlockEntity box) {
        return new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 1);
    }
}
