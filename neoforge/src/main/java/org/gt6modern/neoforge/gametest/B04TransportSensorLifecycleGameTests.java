// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.sensor.SensorReading;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04TransportSensorLifecycleGameTests {

    private static BlockState sensorState(int id) {
        return BuiltInRegistries.BLOCK
                .get(ResourceLocation.parse("gt6modern:machine/sensor/" + id))
                .defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH);
    }

    private static BlockState transportState(String path) {
        return BuiltInRegistries.BLOCK
                .get(ResourceLocation.parse("gt6modern:transport/" + path))
                .defaultBlockState();
    }

    private static void placeSensor(GameTestHelper helper, BlockPos pos, int id) {
        helper.setBlock(pos, sensorState(id));
        MachineBlockEntity be = (MachineBlockEntity) helper.getBlockEntity(pos);
        if (be == null) {
            throw new GameTestAssertException("Expected MachineBlockEntity at " + pos);
        }
        be.setSensorFacings(Direction.SOUTH, Direction.NORTH);
    }

    private static SensorReading read(GameTestHelper helper, BlockPos pos) {
        MachineBlockEntity be = (MachineBlockEntity) helper.getBlockEntity(pos);
        if (be == null) {
            throw new GameTestAssertException("Expected MachineBlockEntity at " + pos);
        }
        return be.sensorReading().orElseThrow(() -> new GameTestAssertException("Sensor reading missing at " + pos));
    }

    private static void assertZero(GameTestHelper helper, BlockPos pos) {
        SensorReading r = read(helper, pos);
        if (!r.equals(SensorReading.ZERO)) {
            throw new GameTestAssertException("Expected ZERO at " + pos + " but got " + r);
        }
    }

    private static void assertValueAndMax(GameTestHelper helper, BlockPos pos, long value, long max) {
        SensorReading r = read(helper, pos);
        if (r.value() != value || r.max() != max) {
            throw new GameTestAssertException("Expected (" + value + "," + max + ") at " + pos + " but got " + r);
        }
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_transport_sensor_lifecycle", timeoutTicks = 80)
    public void wrongKindsReadZero(GameTestHelper helper) {
        BlockPos euSensorPos = new BlockPos(2, 2, 3);
        BlockPos luWirePos = euSensorPos.north();
        BlockPos luSensorPos = new BlockPos(5, 2, 3);
        BlockPos euCablePos = luSensorPos.north();

        placeSensor(helper, euSensorPos, 31015);
        helper.setBlock(luWirePos, transportState("laser_wire/24900"));

        placeSensor(helper, luSensorPos, 31021);
        helper.setBlock(euCablePos, transportState("electric_cable/28066"));

        helper.runAfterDelay(3, () -> {
            MachineBlockEntity euSensor = (MachineBlockEntity) helper.getBlockEntity(euSensorPos);
            if (euSensor == null || !euSensor.sensorMeasurementSupported()) {
                throw new GameTestAssertException("EU sensor should be supported");
            }
            assertZero(helper, euSensorPos);

            MachineBlockEntity luSensor = (MachineBlockEntity) helper.getBlockEntity(luSensorPos);
            if (luSensor == null || !luSensor.sensorMeasurementSupported()) {
                throw new GameTestAssertException("LU sensor should be supported");
            }
            assertZero(helper, luSensorPos);

            helper.succeed();
        });
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_transport_sensor_lifecycle", timeoutTicks = 80)
    public void simulatedEuTransferKeepsZeroValueAndRealMaximum(GameTestHelper helper) {
        BlockPos wirePos = new BlockPos(3, 2, 3);
        BlockPos sensorPos = new BlockPos(3, 2, 4);
        BlockPos batteryPos = wirePos.east();

        helper.setBlock(wirePos, transportState("electric_cable/28066"));
        placeSensor(helper, sensorPos, 31015);

        BlockState batteryState = BuiltInRegistries.BLOCK
                .get(ResourceLocation.parse("gt6modern:machine/battery_box/14000"))
                .defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST);
        helper.setBlock(batteryPos, batteryState);

        CatalogTransportBlockEntity wire = (CatalogTransportBlockEntity) helper.getBlockEntity(wirePos);
        if (wire == null) {
            throw new GameTestAssertException("Expected wire block entity");
        }

        var cap = helper.getLevel().getCapability(
                Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,
                helper.absolutePos(wirePos),
                Direction.WEST);
        if (cap == null) {
            throw new GameTestAssertException("Expected energy capability west of wire");
        }

        var accepted = cap.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8L, 1L), true);
        if (accepted.acceptedPackets() != 1) {
            throw new GameTestAssertException("Expected acceptedPackets==1 but was " + accepted.acceptedPackets());
        }

        PassiveBatteryBlockEntity battery = (PassiveBatteryBlockEntity) helper.getBlockEntity(batteryPos);
        if (battery == null) {
            throw new GameTestAssertException("Expected battery block entity");
        }
        if (battery.energyStored() != 0) {
            throw new GameTestAssertException("Simulated packet must not change stored energy, was " + battery.energyStored());
        }

        helper.runAfterDelay(3, () -> {
            SensorReading r = read(helper, sensorPos);
            long expectedMax = wire.energyRuntime().state().maximumPacketSize() * wire.energyRuntime().state().packetBandwidth();
            if (r.value() != 0) {
                throw new GameTestAssertException("Expected value 0 but got " + r.value());
            }
            if (r.max() != expectedMax) {
                throw new GameTestAssertException("Expected max " + expectedMax + " but got " + r.max());
            }
            if (r.max() <= 0) {
                throw new GameTestAssertException("Expected max > 0 but got " + r.max());
            }
            if (battery.energyStored() != 0) {
                throw new GameTestAssertException("Battery must remain 0, was " + battery.energyStored());
            }
            helper.succeed();
        });
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_transport_sensor_lifecycle", timeoutTicks = 80)
    public void nativeServerTickThenPostRegistersEuLuSensors(GameTestHelper helper) {
        BlockPos euSensorPos = new BlockPos(2, 2, 3);
        BlockPos luSensorPos = new BlockPos(5, 2, 3);

        helper.setBlock(euSensorPos.north(), Blocks.AIR.defaultBlockState());
        helper.setBlock(luSensorPos.north(), Blocks.AIR.defaultBlockState());

        placeSensor(helper, euSensorPos, 31015);
        placeSensor(helper, luSensorPos, 31021);

        MachineBlockEntity euSensor = (MachineBlockEntity) helper.getBlockEntity(euSensorPos);
        MachineBlockEntity luSensor = (MachineBlockEntity) helper.getBlockEntity(luSensorPos);
        if (euSensor == null || luSensor == null) {
            throw new GameTestAssertException("Expected live EU/LU sensor block entities");
        }
        if (euSensor.sensorReading().isPresent() || luSensor.sensorReading().isPresent()) {
            throw new GameTestAssertException("Sensor readings must start empty");
        }
        if (!euSensor.sensorMeasurementSupported() || !luSensor.sensorMeasurementSupported()) {
            throw new GameTestAssertException("EU/LU sensors should be supported");
        }

        var level = helper.getLevel();
        BlockPos euAbs = helper.absolutePos(euSensorPos);
        BlockPos luAbs = helper.absolutePos(luSensorPos);

        long euBefore = euSensor.observedServerTicks();
        MachineBlockEntity.serverTick(level, euAbs, helper.getBlockState(euSensorPos), euSensor);
        if (euSensor.observedServerTicks() != euBefore + 1) {
            throw new GameTestAssertException("EU sensor observedServerTicks must +1");
        }

        long luBefore = luSensor.observedServerTicks();
        MachineBlockEntity.serverTick(level, luAbs, helper.getBlockState(luSensorPos), luSensor);
        if (luSensor.observedServerTicks() != luBefore + 1) {
            throw new GameTestAssertException("LU sensor observedServerTicks must +1");
        }

        if (euSensor.sensorReading().isPresent() || luSensor.sensorReading().isPresent()) {
            throw new GameTestAssertException("Normal tick must not commit a reading");
        }

        // Wait for the real server Post. Manually invoking the global dispatcher
        // here also resamples other tests' sensors between their previous Post
        // and GameTest assertions, which can erase a one-tick transfer reading.
        helper.runAfterDelay(1, () -> {
            if (!euSensor.sensorMeasurementSupported() || !luSensor.sensorMeasurementSupported()) {
                throw new GameTestAssertException("EU/LU sensors should remain supported");
            }
            assertZero(helper, euSensorPos);
            assertZero(helper, luSensorPos);
            helper.succeed();
        });
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_transport_sensor_lifecycle", timeoutTicks = 80)
    public void laserRemovalAndReplacementChangesMax(GameTestHelper helper) {
        BlockPos sensorPos = new BlockPos(3, 2, 4);
        BlockPos wirePos = new BlockPos(3, 2, 3);

        placeSensor(helper, sensorPos, 31021);
        helper.setBlock(wirePos, transportState("laser_wire/24900"));

        helper.runAfterDelay(3, () -> {
            assertValueAndMax(helper, sensorPos, 0, 65535);

            helper.setBlock(wirePos, Blocks.AIR.defaultBlockState());

            helper.runAfterDelay(2, () -> {
                assertZero(helper, sensorPos);

                helper.setBlock(wirePos, transportState("electric_cable/28066"));

                helper.runAfterDelay(2, () -> {
                    assertZero(helper, sensorPos);

                    helper.setBlock(wirePos, transportState("laser_wire/24900"));

                    helper.runAfterDelay(2, () -> {
                        assertValueAndMax(helper, sensorPos, 0, 65535);
                        MachineBlockEntity sensor = (MachineBlockEntity) helper.getBlockEntity(sensorPos);
                        if (sensor == null || !sensor.sensorMeasurementSupported()) {
                            throw new GameTestAssertException("Sensor should remain supported");
                        }
                        helper.succeed();
                    });
                });
            });
        });
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_transport_sensor_lifecycle", timeoutTicks = 80)
    public void euSensorSaveAndCompactRoundTrip(GameTestHelper helper) {
        runSensorSaveAndCompact(helper, false);
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_transport_sensor_lifecycle", timeoutTicks = 80)
    public void luSensorSaveAndCompactRoundTrip(GameTestHelper helper) {
        runSensorSaveAndCompact(helper, true);
    }

    private static void runSensorSaveAndCompact(GameTestHelper helper, boolean lu) {
        int sensorId = lu ? 31021 : 31015;
        String wirePath = lu ? "laser_wire/24900" : "electric_cable/28066";
        int batteryId = lu ? 14500 : 14000;
        org.gt6modern.core.energy.EnergyTypeId transferType =
                lu ? StarterEnergyTypes.LIGHT : StarterEnergyTypes.ELECTRICITY;
        long expectedBattery = lu ? 16L : 15L;

        BlockPos sensorPos = new BlockPos(3, 2, 4);
        BlockPos wirePos = new BlockPos(3, 2, 3);
        BlockPos batteryPos = wirePos.east();

        placeSensor(helper, sensorPos, sensorId);
        helper.setBlock(wirePos, transportState(wirePath));
        helper.setBlock(batteryPos, BuiltInRegistries.BLOCK
                .get(ResourceLocation.parse("gt6modern:machine/battery_box/" + batteryId))
                .defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));

        CatalogTransportBlockEntity wire = (CatalogTransportBlockEntity) helper.getBlockEntity(wirePos);
        if (wire == null) {
            throw new GameTestAssertException("Expected wire block entity");
        }
        PassiveBatteryBlockEntity battery = (PassiveBatteryBlockEntity) helper.getBlockEntity(batteryPos);
        if (battery == null) {
            throw new GameTestAssertException("Expected battery block entity");
        }
        long expectedMax = lu ? 65535L
                : wire.energyRuntime().state().maximumPacketSize()
                * wire.energyRuntime().state().packetBandwidth();

        MachineBlockEntity live = (MachineBlockEntity) helper.getBlockEntity(sensorPos);
        if (live == null) {
            throw new GameTestAssertException("Expected live sensor block entity");
        }
        live.sensorState().setAveragingLength(3);
        while (live.sensorState().mode() != org.gt6modern.core.machine.sensor.SensorMode.GREATER) {
            live.sensorState().cycleMode();
        }
        live.sensorState().toggleHexadecimal();
        live.sensorState().setSetPoint(1234);
        live.sensorPanelChanged(false);

        helper.startSequence()
                .thenWaitUntil(() -> {
                    if (!helper.getLevel().getChunkSource().isPositionTicking(new net.minecraft.world.level.ChunkPos(helper.absolutePos(wirePos)).toLong()))
                        throw new GameTestAssertException("chunk not ticking, key="+new net.minecraft.world.level.ChunkPos(helper.absolutePos(wirePos)).toLong()+" gameTime="+helper.getLevel().getGameTime());
                    if (live.observedServerTicks() <= 0)
                        throw new GameTestAssertException("sensor has no observed server ticks yet");
                    if (live.sensorReading().isEmpty())
                        throw new GameTestAssertException("sensor reading not yet present");
                    var raw = live.sensorReading().get();
                    long expectedZero = 0L;
                    if (raw.value() != expectedZero)
                        throw new GameTestAssertException("raw not zero yet: "+raw.value());
                    if (raw.max() != expectedMax)
                        throw new GameTestAssertException("raw max "+raw.max()+" expected "+expectedMax);
                })
                .thenExecute(() -> {
                    var cap = helper.getLevel().getCapability(
                            Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, helper.absolutePos(wirePos), Direction.WEST);
                    if (cap == null) {
                        throw new GameTestAssertException("Expected energy capability west of wire");
                    }
                    var accepted = cap.receive(new EnergyPacket(transferType, 16L, 1L), false);
                    if (accepted.acceptedPackets() != 1) {
                        throw new GameTestAssertException("Expected acceptedPackets==1 but was " + accepted.acceptedPackets());
                    }
                })
                .thenWaitUntil(() -> {
                    MachineBlockEntity be = (MachineBlockEntity) helper.getBlockEntity(sensorPos);
                    if (be == null) {
                        throw new GameTestAssertException("Expected live sensor block entity");
                    }
                    long value = be.sensorReading().orElse(SensorReading.ZERO).value();
                    if (value != expectedBattery) {
                        throw new GameTestAssertException("waiting for sensor value " + expectedBattery + " got " + value
                                + " lu=" + lu + " pos=" + helper.absolutePos(sensorPos)
                                + " gameTime=" + helper.getLevel().getGameTime()
                                + " battery=" + battery.energyStored()
                                + " sensorTicks=" + be.observedServerTicks()
                                + " wireTicks=" + wire.observedServerTicks()
                                + (lu ? " lastLU=" + wire.laserRuntime().state().lastTransferred()
                                        + " currentLU=" + wire.laserRuntime().state().transferredThisTick() : ""));
                    }
                })
                .thenExecute(() -> {
                    boolean nonzeroSample = false;
                    for (int v : live.sensorState().averagingValues()) {
                        if (v != 0) {
                            nonzeroSample = true;
                            break;
                        }
                    }
                    if (!nonzeroSample) {
                        throw new GameTestAssertException("averaging ring must contain a nonzero sample from the real Post");
                    }
                    if (battery.energyStored() != expectedBattery) {
                        throw new GameTestAssertException("Expected battery stored " + expectedBattery
                                + " but was " + battery.energyStored());
                    }
                    SensorReading r = read(helper, sensorPos);
                    if (r.value() != expectedBattery) {
                        throw new GameTestAssertException("Expected sensor value " + expectedBattery + " but got " + r.value());
                    }
                    if (r.max() != expectedMax) {
                        throw new GameTestAssertException("Expected sensor max " + expectedMax + " but got " + r.max());
                    }

                    SensorSnapshot before = snapshot(live);
                    net.minecraft.nbt.CompoundTag full = live.saveWithoutMetadata(helper.getLevel().registryAccess());
                    net.minecraft.nbt.CompoundTag sensorTag = full.getCompound("gt6modern_machine").getCompound("sensor");
                    if (sensorTag.getInt("schema_version") != 2) {
                        throw new GameTestAssertException("Expected sensor schema_version 2");
                    }
                    if (!sensorTag.contains("averaging", net.minecraft.nbt.Tag.TAG_INT_ARRAY)) {
                        throw new GameTestAssertException("full save must contain averaging array");
                    }
                    if (!java.util.Arrays.equals(before.averagingValues(), sensorTag.getIntArray("averaging"))) {
                        throw new GameTestAssertException("saved averaging array mismatch");
                    }
                    if (sensorTag.getInt("averaging_index") != before.averagingIndex()
                            || sensorTag.getInt("displayed") != before.displayed()
                            || sensorTag.getInt("current_value") != before.currentValue()
                            || sensorTag.getInt("current_max") != before.currentMax()
                            || sensorTag.getInt("redstone") != before.redstone()) {
                        throw new GameTestAssertException("saved sensor scalars mismatch");
                    }

                    net.minecraft.nbt.CompoundTag update = live.getUpdateTag(helper.getLevel().registryAccess());
                    if (update.contains("gt6modern_machine")) {
                        throw new GameTestAssertException("update tag must not carry authoritative machine data");
                    }
                    if (!update.contains("gt6modern_sensor_visual", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
                        throw new GameTestAssertException("update tag must carry gt6modern_sensor_visual");
                    }
                    net.minecraft.nbt.CompoundTag visual = update.getCompound("gt6modern_sensor_visual");
                    if (visual.getInt("schema_version") != 1 || visual.getInt("averaging_length") != 3) {
                        throw new GameTestAssertException("visual payload must carry schema 1 and averaging length 3");
                    }
                    if (visual.contains("averaging")) {
                        throw new GameTestAssertException("visual payload must omit averaging array");
                    }
                    if (!org.gt6modern.neoforge.machine.SensorPanelCodec.loadVisual(visual)
                            .equals(live.sensorPanelVisual())) {
                        throw new GameTestAssertException("live visual does not match decoded payload");
                    }

                    MachineBlockEntity fresh = freshSensorShell(helper, sensorPos, sensorId);
                    fresh.loadWithComponents(full, helper.getLevel().registryAccess());
                    if (fresh.sensorReading().isPresent()) {
                        throw new GameTestAssertException("raw sensor reading must not persist");
                    }
                    assertSameSnapshot(helper, before, snapshot(fresh), "full-save round trip");

                    MachineBlockEntity shell = freshSensorShell(helper, sensorPos, sensorId);
                    SensorSnapshot beforeClient = snapshot(shell);
                    shell.handleUpdateTag(update, helper.getLevel().registryAccess());
                    assertSameSnapshot(helper, beforeClient, snapshot(shell), "client authority must stay untouched");
                    if (!org.gt6modern.neoforge.machine.SensorPanelCodec.loadVisual(visual)
                            .equals(shell.sensorPanelVisual())) {
                        throw new GameTestAssertException("applied shell visual mismatch");
                    }

                })
                .thenSucceed();
    }

    private record SensorSnapshot(Direction front, Direction input, int mode, boolean hex, int setPoint,
                                  int averagingLength, int averagingIndex, int[] averagingValues,
                                  int displayed, int currentValue, int currentMax, int redstone) {
    }

    private static SensorSnapshot snapshot(MachineBlockEntity be) {
        return new SensorSnapshot(
                be.sensorFrontFacing(), be.sensorInputFacing(),
                be.sensorState().mode().ordinal(), be.sensorState().hexadecimal(), be.sensorState().setPoint(),
                be.sensorState().averagingLength(), be.sensorState().averagingIndex(),
                be.sensorState().averagingValues(),
                be.sensorState().displayed(), be.sensorState().currentValue(), be.sensorState().currentMax(),
                be.sensorState().redstone());
    }

    private static void assertSameSnapshot(GameTestHelper helper, SensorSnapshot expected, SensorSnapshot actual, String label) {
        if (expected.front() != actual.front() || expected.input() != actual.input()) {
            throw new GameTestAssertException(label + " facings mismatch");
        }
        if (expected.mode() != actual.mode() || expected.hex() != actual.hex()
                || expected.setPoint() != actual.setPoint() || expected.averagingLength() != actual.averagingLength()
                || expected.averagingIndex() != actual.averagingIndex() || expected.displayed() != actual.displayed()
                || expected.currentValue() != actual.currentValue() || expected.currentMax() != actual.currentMax()
                || expected.redstone() != actual.redstone()) {
            throw new GameTestAssertException(label + " scalar mismatch");
        }
        if (!java.util.Arrays.equals(expected.averagingValues(), actual.averagingValues())) {
            throw new GameTestAssertException(label + " averagingValues mismatch");
        }
    }

    private static MachineBlockEntity freshSensorShell(GameTestHelper helper, BlockPos pos, int id) {
        BlockState state = sensorState(id);
        if (!(state.getBlock() instanceof net.minecraft.world.level.block.EntityBlock entityBlock)) {
            throw new GameTestAssertException("Sensor block not an EntityBlock: " + id);
        }
        MachineBlockEntity be = (MachineBlockEntity) entityBlock.newBlockEntity(helper.absolutePos(pos), state);
        if (be == null) {
            throw new GameTestAssertException("newBlockEntity returned null for sensor " + id);
        }
        be.setSensorFacings(Direction.SOUTH, Direction.NORTH);
        return be;
    }
    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_transport_sensor_lifecycle", timeoutTicks = 600)
    public void euSensorPhysicalUnloadReload(GameTestHelper helper) {
        runSensorPhysicalUnloadReload(helper, false);
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_transport_sensor_lifecycle", timeoutTicks = 600)
    public void luSensorPhysicalUnloadReload(GameTestHelper helper) {
        runSensorPhysicalUnloadReload(helper, true);
    }

    private static void runSensorPhysicalUnloadReload(GameTestHelper helper, boolean lu) {
        int sensorId = lu ? 31021 : 31015;
        int batteryId = lu ? 14500 : 14000;
        String wirePath = lu ? "laser_wire/24900" : "electric_cable/28066";
        org.gt6modern.core.energy.EnergyTypeId transferType =
                lu ? org.gt6modern.core.energy.StarterEnergyTypes.LIGHT
                        : org.gt6modern.core.energy.StarterEnergyTypes.ELECTRICITY;
        long expectedBattery = lu ? 16L : 15L;

        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        BlockPos wirePos = new BlockPos(lu ? 60004 : 56004, 200, lu ? 60004 : 56004);
        BlockPos sensorPos = wirePos.south();
        BlockPos batteryPos = wirePos.east();
        int cx = wirePos.getX() >> 4;
        int cz = wirePos.getZ() >> 4;
        long chunkKey = net.minecraft.world.level.ChunkPos.asLong(cx, cz);

        if (level.getForcedChunks().contains(chunkKey)) {
            throw new GameTestAssertException("fixture chunk already force-loaded");
        }
        BlockPos[] fixture = new BlockPos[]{sensorPos, wirePos, batteryPos};
        for (BlockPos pos : fixture) {
            if (!level.getBlockState(pos).isAir()) {
                throw new GameTestAssertException("physical unload fixture would overwrite non-air at " + pos);
            }
        }

        final MachineBlockEntity[] oldSensor = new MachineBlockEntity[1];
        final CatalogTransportBlockEntity[] oldWire = new CatalogTransportBlockEntity[1];
        final PassiveBatteryBlockEntity[] oldBattery = new PassiveBatteryBlockEntity[1];
        final net.minecraft.world.level.chunk.LevelChunk[] oldChunk = new net.minecraft.world.level.chunk.LevelChunk[1];
        final SensorSnapshot[] captured = new SensorSnapshot[1];
        final boolean[] cleaned = {false};

        Runnable cleanup = () -> {
            if (cleaned[0]) {
                return;
            }
            cleaned[0] = true;
            try {
                level.getChunk(cx, cz);
                var be = level.getBlockEntity(batteryPos);
                if (be instanceof PassiveBatteryBlockEntity battery) {
                    battery.applyPlacedCharge(0);
                }
                for (BlockPos pos : fixture) {
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                }
            } finally {
                level.setChunkForced(cx, cz, false);
            }
        };

        helper.testInfo.addListener(new net.minecraft.gametest.framework.GameTestListener() {
            @Override
            public void testStructureLoaded(net.minecraft.gametest.framework.GameTestInfo info) {
            }

            @Override
            public void testPassed(net.minecraft.gametest.framework.GameTestInfo info, net.minecraft.gametest.framework.GameTestRunner runner) {
                cleanup.run();
            }

            @Override
            public void testFailed(net.minecraft.gametest.framework.GameTestInfo info, net.minecraft.gametest.framework.GameTestRunner runner) {
                cleanup.run();
            }

            @Override
            public void testAddedForRerun(net.minecraft.gametest.framework.GameTestInfo oldInfo, net.minecraft.gametest.framework.GameTestInfo newInfo, net.minecraft.gametest.framework.GameTestRunner runner) {
                cleanup.run();
            }
        });

        try {
            level.setChunkForced(cx, cz, true);
            if (!level.getForcedChunks().contains(chunkKey)) {
                throw new GameTestAssertException("force ticket not registered");
            }
            oldChunk[0] = level.getChunk(cx, cz);

            level.setBlock(sensorPos, sensorState(sensorId), 3);
            level.setBlock(wirePos, transportState(wirePath), 3);
            level.setBlock(batteryPos, BuiltInRegistries.BLOCK
                    .get(ResourceLocation.parse("gt6modern:machine/battery_box/" + batteryId))
                    .defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.EAST), 3);

            if (!(level.getBlockEntity(sensorPos) instanceof MachineBlockEntity sensor)) {
                throw new GameTestAssertException("no sensor block entity after placement");
            }
            oldSensor[0] = sensor;
            sensor.setSensorFacings(Direction.SOUTH, Direction.NORTH);
            if (!(level.getBlockEntity(wirePos) instanceof CatalogTransportBlockEntity wire)) {
                throw new GameTestAssertException("no wire block entity after placement");
            }
            oldWire[0] = wire;
            if (!(level.getBlockEntity(batteryPos) instanceof PassiveBatteryBlockEntity battery)) {
                throw new GameTestAssertException("no battery block entity after placement");
            }
            oldBattery[0] = battery;

            sensor.sensorState().setAveragingLength(3);
            sensor.sensorState().toggleHexadecimal();
            sensor.sensorState().setSetPoint(1234);
            sensor.sensorPanelChanged(false);

        } catch (RuntimeException e) {
            cleanup.run();
            throw e;
        }

        helper.startSequence()
                .thenWaitUntil(() -> {
                    if (!level.getChunkSource().isPositionTicking(chunkKey))
                        throw new GameTestAssertException("chunk not ticking, key="+chunkKey+" gameTime="+level.getGameTime());
                    if (oldSensor[0].observedServerTicks() <= 0)
                        throw new GameTestAssertException("sensor has no observed server ticks yet");
                    if (oldSensor[0].sensorReading().isEmpty())
                        throw new GameTestAssertException("sensor reading not yet present");
                    var raw = oldSensor[0].sensorReading().get();
                    long expectedZero = 0L;
                    if (raw.value() != expectedZero)
                        throw new GameTestAssertException("raw not zero yet: "+raw.value());
                    long expectedMax = lu
                        ? 65535L
                        : oldWire[0].energyRuntime().state().maximumPacketSize() * oldWire[0].energyRuntime().state().packetBandwidth();
                    if (raw.max() != expectedMax)
                        throw new GameTestAssertException("raw max "+raw.max()+" expected "+expectedMax);
                })
                .thenExecute(() -> {
                    System.out.println("A sensor ready lu="+lu+" gameTime="+level.getGameTime());
                    var cap = level.getCapability(org.gt6modern.neoforge.energy.Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY,wirePos,Direction.WEST);
                    if(cap==null)throw new GameTestAssertException("no WEST native energy capability on wire");
                    var accepted=cap.receive(new org.gt6modern.core.energy.EnergyPacket(transferType,16L,1L),false);
                    if(accepted.acceptedPackets()!=1)throw new GameTestAssertException("receive not accepted: "+accepted.acceptedPackets());
                    if(oldBattery[0].energyStored()!=expectedBattery)throw new GameTestAssertException("sink stored "+oldBattery[0].energyStored()+" expected "+expectedBattery);
                })
                .thenWaitUntil(() -> {
                    MachineBlockEntity be = (MachineBlockEntity) level.getBlockEntity(sensorPos);
                    if (be == null) {
                        throw new GameTestAssertException("live sensor missing while waiting for reading");
                    }
                    long value = be.sensorReading().orElse(SensorReading.ZERO).value();
                    if (value != expectedBattery) {
                        throw new GameTestAssertException("waiting for sensor value " + expectedBattery
                                + " got " + value);
                    }
                })
                .thenExecute(() -> {
                    level.getChunkSource().save(true);
                    level.setChunkForced(cx, cz, false);
                })
                .thenWaitUntil(() -> {
                    if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                        throw new GameTestAssertException("fixture chunk not unloaded yet");
                    }
                    if (!oldSensor[0].isRemoved() || !oldWire[0].isRemoved()) {
                        throw new GameTestAssertException("old sensor/wire block entities not removed on unload");
                    }
                })
                .thenExecute(() -> {
                    captured[0] = snapshot(oldSensor[0]);
                })
                .thenIdle(5)
                .thenExecute(() -> {
                    SensorSnapshot afterIdle = snapshot(oldSensor[0]);
                    assertSameSnapshot(helper, captured[0], afterIdle, "in-memory snapshot across unload idle");
                    if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                        throw new GameTestAssertException("chunk reloaded unexpectedly before sync reload");
                    }
                    level.setChunkForced(cx, cz, true);
                    net.minecraft.world.level.chunk.LevelChunk reloaded = level.getChunk(cx, cz);
                    if (reloaded == oldChunk[0]) {
                        throw new GameTestAssertException("expected fresh chunk instance after reload");
                    }
                    if (!(level.getBlockEntity(sensorPos) instanceof MachineBlockEntity newSensor)
                            || newSensor == oldSensor[0]) {
                        throw new GameTestAssertException("sensor not restored as fresh block entity");
                    }
                    if (!(level.getBlockEntity(wirePos) instanceof CatalogTransportBlockEntity newWire)
                            || newWire == oldWire[0]) {
                        throw new GameTestAssertException("wire not restored as fresh block entity");
                    }
                    if (!(level.getBlockEntity(batteryPos) instanceof PassiveBatteryBlockEntity newBattery)
                            || newBattery == oldBattery[0]) {
                        throw new GameTestAssertException("battery not restored as fresh block entity");
                    }
                    if (lu) {
                        var st = newWire.laserRuntime().state();
                        if (st.lastTransferred() != 0L || st.transferredThisTick() != 0L) {
                            throw new GameTestAssertException("laser counters must reset to zero on reload");
                        }
                    } else {
                        var st = newWire.energyRuntime().state();
                        if (st.lastWattage() != 0L || st.wattsThisTick() != 0L || st.packetsThisTick() != 0L) {
                            throw new GameTestAssertException("energy counters must reset to zero on reload");
                        }
                    }
                    if (newBattery.energyStored() != expectedBattery) {
                        throw new GameTestAssertException("battery energy not persisted across reload: "
                                + newBattery.energyStored());
                    }
                    var ns = newSensor.sensorState();
                    if (ns.averagingLength() != 3 || !ns.hexadecimal() || ns.setPoint() != 1234) {
                        throw new GameTestAssertException("sensor config not persisted across reload");
                    }
                    if (newSensor.sensorFrontFacing() != Direction.SOUTH
                            || newSensor.sensorInputFacing() != Direction.NORTH) {
                        throw new GameTestAssertException("sensor facings not persisted across reload");
                    }
                })
                .thenWaitUntil(() -> {
                    MachineBlockEntity be = (MachineBlockEntity) level.getBlockEntity(sensorPos);
                    if (be == null) {
                        throw new GameTestAssertException("reloaded sensor missing while waiting for ticks");
                    }
                    if (be.observedServerTicks() <= 0L) {
                        throw new GameTestAssertException("reloaded sensor has not observed server ticks");
                    }
                    var r = be.sensorReading().orElse(SensorReading.ZERO);
                    long max = lu ? 65535L : oldWire[0].energyRuntime().state().maximumPacketSize() * oldWire[0].energyRuntime().state().packetBandwidth();
                    if (r.value() != 0L || r.max() != max) {
                        throw new GameTestAssertException("expected raw idle reading (0, max) got ("
                                + r.value() + ", " + r.max() + ")");
                    }
                    assertSameSnapshot(helper, captured[0], snapshot(oldSensor[0]), "old sensor snapshot unchanged");
                })
                .thenSucceed();
    }


}
