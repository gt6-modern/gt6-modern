// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.machine.MachineBlockEntity;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestAssertException;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
import org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = "gt6modern")
public final class B04TransportSensorGameTests {
    private static final List<Probe> PROBES = new ArrayList<>();

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_transport_sensor", timeoutTicks = 100)
    public static void euRealTransportSensor(GameTestHelper helper) {
        Block sensorBlock = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/sensor/31015"));
        Block wireBlock = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:transport/electric_cable/28066"));
        Block batteryBlock = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/battery_box/14000"));
        Block lampBlock = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("minecraft:redstone_lamp"));
        BlockPos wire = new BlockPos(3, 2, 3);
        BlockPos sensor = wire.south();
        BlockPos battery = wire.east();
        BlockPos lamp = sensor.south();
        helper.setBlock(sensor, sensorBlock.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        helper.setBlock(wire, wireBlock.defaultBlockState());
        helper.setBlock(battery, batteryBlock.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(lamp, lampBlock.defaultBlockState().setValue(BlockStateProperties.LIT, false));
        MachineBlockEntity sensorBe = (MachineBlockEntity) helper.getBlockEntity(sensor);
        sensorBe.setSensorFacings(Direction.SOUTH, Direction.NORTH);
        while (sensorBe.sensorState().mode() != SensorMode.GREATER) {
            sensorBe.sensorState().cycleMode();
        }
        Probe probe = new Probe(helper.getLevel(), helper.absolutePos(wire), helper.absolutePos(battery), helper.absolutePos(sensor), helper.absolutePos(lamp), false);
        PROBES.add(probe);
        registerProbeCleanup(helper, probe);
        helper.runAfterDelay(99L, () -> PROBES.remove(probe));
        helper.startSequence().thenWaitUntil(() -> {
            if (!probe.done) {
                throw new GameTestAssertException("waiting for real sensor post");
            }
        }).thenExecute(() -> {
            if (probe.failure != null) {
                throw new GameTestAssertException("Transport sensor probe failed: " + probe.failure);
            }
        }).thenSucceed();
    }

    @GameTest(template = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace", batch = "b04_transport_sensor", timeoutTicks = 100)
    public static void luRealTransportSensor(GameTestHelper helper) {
        Block sensorBlock = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/sensor/31021"));
        Block wireBlock = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:transport/laser_wire/24900"));
        Block batteryBlock = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:machine/battery_box/14500"));
        Block lampBlock = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("minecraft:redstone_lamp"));
        BlockPos wire = new BlockPos(3, 2, 3);
        BlockPos sensor = wire.south();
        BlockPos battery = wire.east();
        BlockPos lamp = sensor.south();
        helper.setBlock(wire, wireBlock.defaultBlockState());
        helper.setBlock(sensor, sensorBlock.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        helper.setBlock(battery, batteryBlock.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(lamp, lampBlock.defaultBlockState().setValue(BlockStateProperties.LIT, false));
        MachineBlockEntity sensorBe = (MachineBlockEntity) helper.getBlockEntity(sensor);
        sensorBe.setSensorFacings(Direction.SOUTH, Direction.NORTH);
        while (sensorBe.sensorState().mode() != SensorMode.GREATER) {
            sensorBe.sensorState().cycleMode();
        }
        Probe probe = new Probe(helper.getLevel(), helper.absolutePos(wire), helper.absolutePos(battery), helper.absolutePos(sensor), helper.absolutePos(lamp), true);
        PROBES.add(probe);
        registerProbeCleanup(helper, probe);
        helper.runAfterDelay(99L, () -> PROBES.remove(probe));
        helper.startSequence().thenWaitUntil(() -> {
            if (!probe.done) {
                throw new GameTestAssertException("waiting for real sensor post");
            }
        }).thenExecute(() -> {
            if (probe.failure != null) {
                throw new GameTestAssertException("Transport sensor probe failed: " + probe.failure);
            }
        }).thenSucceed();
    }

    private static void registerProbeCleanup(net.minecraft.gametest.framework.GameTestHelper helper, Probe probe) {
        helper.testInfo.addListener(new net.minecraft.gametest.framework.GameTestListener() {
            @Override
            public void testStructureLoaded(net.minecraft.gametest.framework.GameTestInfo info) {
            }

            @Override
            public void testPassed(net.minecraft.gametest.framework.GameTestInfo info, net.minecraft.gametest.framework.GameTestRunner runner) {
                probe.done = true;
                PROBES.remove(probe);
            }

            @Override
            public void testFailed(net.minecraft.gametest.framework.GameTestInfo info, net.minecraft.gametest.framework.GameTestRunner runner) {
                probe.done = true;
                PROBES.remove(probe);
            }

            @Override
            public void testAddedForRerun(net.minecraft.gametest.framework.GameTestInfo oldInfo, net.minecraft.gametest.framework.GameTestInfo newInfo, net.minecraft.gametest.framework.GameTestRunner runner) {
                probe.done = true;
                PROBES.remove(probe);
            }
        });
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onPost(ServerTickEvent.Post event) {
        List<Probe> copy = new ArrayList<>(PROBES);
        for (Probe probe : copy) {
            if (probe.level.getServer() != event.getServer() || probe.done) {
                continue;
            }
            try {
                if (probe.phase == 0) {
                    Gt6EnergyHandler cap = probe.level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, probe.wire, Direction.WEST);
                    require(cap != null, "missing energy cap");
                    long amount = probe.lu ? 16L : 8L;
                    var result = cap.receive(new EnergyPacket(probe.lu ? StarterEnergyTypes.LIGHT : StarterEnergyTypes.ELECTRICITY, amount, 1L), false);
                    require(result.acceptedPackets() == 1, "packet not accepted");
                    PassiveBatteryBlockEntity sink = (PassiveBatteryBlockEntity) probe.level.getBlockEntity(probe.battery);
                    require(sink.energyStored() == (probe.lu ? 16L : 7L), "sink energy mismatch");
                    probe.phase = 1;
                } else if (probe.phase == 1) {
                    CatalogTransportBlockEntity wireBe = (CatalogTransportBlockEntity) probe.level.getBlockEntity(probe.wire);
                    if (probe.lu) {
                        require(wireBe.laserRuntime().state().lastTransferred() == 16L, "laser lastTransferred");
                                            } else {
                        var st = wireBe.energyRuntime().state();
                        require(st.lastWattage() == 7L, "electric lastWattage");
                        require(st.maximumPacketSize() >= 7L, "electric maximumPacketSize");
                        require(st.packetBandwidth() >= 1L, "electric packetBandwidth");
                    }
                    MachineBlockEntity sensorBe = (MachineBlockEntity) probe.level.getBlockEntity(probe.sensor);
                    require(probe.beforeNormalTick != null && sensorBe.sensorReading().equals(probe.beforeNormalTick), "reading changed before server-post commit");
                    probe.expectedReading = new SensorReading(probe.lu ? 16L : 7L, probe.lu ? 65535L : wireBe.energyRuntime().state().maximumPacketSize() * wireBe.energyRuntime().state().packetBandwidth());
                    probe.phase = 2;
                }
            } catch (RuntimeException ex) {
                probe.failure = ex;
                probe.done = true;
                PROBES.remove(probe);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPre(ServerTickEvent.Pre event) {
        List<Probe> copy = new ArrayList<>(PROBES);
        for (Probe probe : copy) {
            if (probe.level.getServer() != event.getServer() || probe.done || (probe.phase != 1 && probe.phase != 2)) {
                continue;
            }
            try {
                MachineBlockEntity sensorBe = (MachineBlockEntity) probe.level.getBlockEntity(probe.sensor);
                if (probe.phase == 1) {
                    probe.beforeNormalTick = sensorBe.sensorReading();
                    continue;
                }
                require(sensorBe.sensorReading().orElseThrow().equals(probe.expectedReading), "sensor reading changed");
                require(sensorBe.sensorRedstoneOn(Direction.SOUTH) == 15, "sensor redstone power");
                BlockState lampState = probe.level.getBlockState(probe.lamp);
                require(lampState.getValue(BlockStateProperties.LIT), "lamp not lit");
                probe.done = true;
                PROBES.remove(probe);
            } catch (RuntimeException ex) {
                probe.failure = ex;
                probe.done = true;
                PROBES.remove(probe);
            }
        }
    }

    @SubscribeEvent
    public static void serverStopped(ServerStoppedEvent event) {
        PROBES.clear();
    }

    private static final class Probe {
        final ServerLevel level;
        final BlockPos wire;
        final BlockPos battery;
        final BlockPos sensor;
        final BlockPos lamp;
        final boolean lu;
        int phase;
        java.util.Optional<SensorReading> beforeNormalTick;
        SensorReading expectedReading;
        RuntimeException failure;
        boolean done;

        Probe(ServerLevel level, BlockPos wire, BlockPos battery, BlockPos sensor, BlockPos lamp, boolean lu) {
            this.level = level;
            this.wire = wire;
            this.battery = battery;
            this.sensor = sensor;
            this.lamp = lamp;
            this.lu = lu;
        }
    }
}
