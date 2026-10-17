// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = "gt6modern")
public final class B04ElectricProgressSensorGameTests {

    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_electric_progress";

    // tin wire_gt08: max32, bandwidth8, loss2
    private static final ResourceLocation WIRE_28057 = ResourceLocation.parse("gt6modern:transport/electric_wire/28057");
    // tin cable_gt08: max32, bandwidth8, loss1
    private static final ResourceLocation CABLE_28073 = ResourceLocation.parse("gt6modern:transport/electric_cable/28073");
    // cable 28066: bandwidth1, loss1
    private static final ResourceLocation CABLE_28066 = ResourceLocation.parse("gt6modern:transport/electric_cable/28066");
    private static final ResourceLocation SENSOR_31018 = ResourceLocation.parse("gt6modern:machine/sensor/31018");
    private static final ResourceLocation SINK_14000 = ResourceLocation.parse("gt6modern:machine/battery_box/14000");

    private static final List<Probe> PROBES = new ArrayList<>();

    // ------------------------------------------------------------------
    // 1 asynchronous: wire 28057 loss2 bandwidth8, ticker before receive
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void electricProgressWirePostAndIdle(GameTestHelper helper) {
        BlockPos wire = new BlockPos(3, 3, 3);
        BlockPos sensor = wire.south();
        BlockPos sink = wire.east();
        BlockPos lamp = sensor.south();
        Probe probe = setupAsync(helper, wire, sensor, sink, lamp, WIRE_28057, 18L, true);
        startAsync(helper, probe);
    }

    // ------------------------------------------------------------------
    // 2 asynchronous: cable 28073 loss1 bandwidth8, receive before ticker
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void electricProgressCablePostAndIdle(GameTestHelper helper) {
        BlockPos wire = new BlockPos(3, 3, 3);
        BlockPos sensor = wire.south();
        BlockPos sink = wire.east();
        BlockPos lamp = sensor.south();
        Probe probe = setupAsync(helper, wire, sensor, sink, lamp, CABLE_28073, 21L, false);
        startAsync(helper, probe);
    }

    private static Probe setupAsync(GameTestHelper helper, BlockPos wire, BlockPos sensor, BlockPos sink, BlockPos lamp,
                                    ResourceLocation wireId, long expectedStored, boolean tickerBeforeReceive) {
        helper.setBlock(wire, requireBlock(wireId).defaultBlockState());
        helper.setBlock(sink, requireBlock(SINK_14000).defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(sensor, requireBlock(SENSOR_31018).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        helper.setBlock(lamp, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, false));

        MachineBlockEntity sensorBe = requireMachine(helper, sensor);
        sensorBe.setSensorFacings(Direction.SOUTH, Direction.NORTH);
        setMode(sensorBe, SensorMode.GREATER);
        sensorBe.sensorState().setSetPoint(0);

        requireWire(helper, wire);
        PassiveBatteryBlockEntity sinkBe = requireSink(helper, sink);
        sinkBe.applyPlacedCharge(0);

        Probe probe = new Probe(helper.getLevel(), helper.absolutePos(wire), helper.absolutePos(sensor),
            helper.absolutePos(sink), helper.absolutePos(lamp), expectedStored, tickerBeforeReceive);
        PROBES.add(probe);
        registerCleanup(helper, probe);
        helper.runAfterDelay(99L, () -> PROBES.remove(probe));
        return probe;
    }

    private static void startAsync(GameTestHelper helper, Probe probe) {
        helper.startSequence().thenWaitUntil(() -> {
            if (!probe.done) {
                throw new GameTestAssertException("waiting for electric progress post");
            }
        }).thenExecute(() -> {
            if (probe.failure != null) {
                throw new GameTestAssertException("Electric progress probe failed: " + probe.failure);
            }
        }).thenSucceed();
    }

    private static void registerCleanup(GameTestHelper helper, Probe probe) {
        helper.testInfo.addListener(new GameTestListener() {
            @Override
            public void testStructureLoaded(GameTestInfo info) {
            }

            @Override
            public void testPassed(GameTestInfo info, GameTestRunner runner) {
                probe.done = true;
                PROBES.remove(probe);
            }

            @Override
            public void testFailed(GameTestInfo info, GameTestRunner runner) {
                probe.done = true;
                PROBES.remove(probe);
            }

            @Override
            public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) {
                probe.done = true;
                PROBES.remove(probe);
            }
        });
    }

    // ------------------------------------------------------------------
    // 3 synchronous: partial simulated refused over bandwidth
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void electricProgressPartialSimulatedRefusedOverBandwidth(GameTestHelper helper) {
        BlockPos wire = new BlockPos(3, 3, 3);
        BlockPos sensor = wire.south();
        BlockPos sink = wire.east();

        helper.setBlock(wire, requireBlock(CABLE_28066).defaultBlockState());
        helper.setBlock(sink, requireBlock(SINK_14000).defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(sensor, requireBlock(SENSOR_31018).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));

        CatalogTransportBlockEntity wireBe = requireWire(helper, wire);
        PassiveBatteryBlockEntity sinkBe = requireSink(helper, sink);
        MachineBlockEntity sensorBe = requireMachine(helper, sensor);
        sensorBe.setSensorFacings(Direction.SOUTH, Direction.NORTH);

        long capacity = sinkBe.capacity();
        sinkBe.applyPlacedCharge(capacity - 14);
        require(sinkBe.energyStored() == capacity - 14, "sink initial " + sinkBe.energyStored());

        Gt6EnergyHandler cap = wireCap(helper, wire, Direction.WEST);
        EnergyPacket offer = new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8L, 8L);

        long sim = cap.receive(offer, true).acceptedPackets();
        require(sim == 8L, "simulate accepted " + sim + " expected 8");
        require(sinkBe.energyStored() == capacity - 14, "sink changed on simulate");
        require(wireBe.energyRuntime().state().packetsThisTick() == 0L, "wire packets changed on simulate");
        require(wireBe.energyRuntime().state().burnCounter() == 0, "wire burn changed on simulate");

        long real = cap.receive(offer, false).acceptedPackets();
        require(real == 8L, "real accepted " + real + " expected 8");
        require(sinkBe.energyStored() == capacity, "sink after commit " + sinkBe.energyStored() + " expected " + capacity);

        var state = wireBe.energyRuntime().state();
        require(state.packetsThisTick() == 2L, "wire packets " + state.packetsThisTick() + " expected 2");
        require(state.wattsThisTick() == 14L, "wire watts " + state.wattsThisTick() + " expected 14");
        require(state.burnCounter() == 1, "wire burn " + state.burnCounter() + " expected 1");

        SensorReading raw = presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, wireBe));
        require(raw.value() == 2L, "raw value " + raw.value() + " expected 2");
        require(raw.max() == 1L, "raw max " + raw.max() + " expected 1");
        require(raw.value() > raw.max(), "raw " + raw.value() + " should exceed max " + raw.max() + " before burn removal");

        long packetsSnapshot = state.packetsThisTick();
        long wattsSnapshot = state.wattsThisTick();
        int burnSnapshot = state.burnCounter();
        SensorReading rawAgain = presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, wireBe));
        require(rawAgain.equals(raw), "adapter read not pure: " + rawAgain + " vs " + raw);
        require(state.packetsThisTick() == packetsSnapshot, "packets changed by pure read");
        require(state.wattsThisTick() == wattsSnapshot, "watts changed by pure read");
        require(state.burnCounter() == burnSnapshot, "burn changed by pure read");

        sensorBe.commitSensorProgressPost();
        SensorReading committed = sensorBe.sensorReading().orElseThrow();
        require(committed.value() == 2L, "committed value " + committed.value() + " expected 2");
        require(committed.max() == 1L, "committed max " + committed.max() + " expected 1");

        long packetsBefore = state.packetsThisTick();
        long wattsBefore = state.wattsThisTick();
        int burnBefore = state.burnCounter();
        long full = cap.receive(offer, false).acceptedPackets();
        require(full == 0L, "full sink accepted " + full + " expected 0");
        require(state.packetsThisTick() == packetsBefore, "packets changed when full");
        require(state.wattsThisTick() == wattsBefore, "watts changed when full");
        require(state.burnCounter() == burnBefore, "burn changed when full");

        setMode(sensorBe, SensorMode.PERCENT);
        sensorBe.commitSensorProgressPost();
        require(sensorBe.sensorState().displayed() == 200, "PERCENT displayed " + sensorBe.sensorState().displayed());
        require(sensorBe.sensorState().redstone() == 15, "PERCENT redstone " + sensorBe.sensorState().redstone());

        setMode(sensorBe, SensorMode.FULL);
        sensorBe.commitSensorProgressPost();
        require(sensorBe.sensorState().redstone() == 15, "FULL redstone " + sensorBe.sensorState().redstone());

        setMode(sensorBe, SensorMode.NOT_FULL);
        sensorBe.commitSensorProgressPost();
        require(sensorBe.sensorState().redstone() == 0, "NOT_FULL redstone " + sensorBe.sensorState().redstone());

        helper.succeed();
    }

    // ------------------------------------------------------------------
    // 4 synchronous: modes, average, latest rating
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void electricProgressModesAverageLatestRating(GameTestHelper helper) {
        BlockPos wire = new BlockPos(3, 3, 3);
        BlockPos sensor = wire.south();
        BlockPos sink = wire.east();

        helper.setBlock(wire, requireBlock(CABLE_28073).defaultBlockState());
        helper.setBlock(sink, requireBlock(SINK_14000).defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(sensor, requireBlock(SENSOR_31018).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));

        CatalogTransportBlockEntity wireBe = requireWire(helper, wire);
        PassiveBatteryBlockEntity sinkBe = requireSink(helper, sink);
        MachineBlockEntity sensorBe = requireMachine(helper, sensor);
        sensorBe.setSensorFacings(Direction.SOUTH, Direction.NORTH);
        sinkBe.applyPlacedCharge(0);

        Gt6EnergyHandler cap = wireCap(helper, wire, Direction.WEST);
        EnergyPacket offer = new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8L, 4L);
        require(cap.receive(offer, false).acceptedPackets() == 4L, "real accepted 4");

        SensorReading raw = presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, wireBe));
        require(raw.value() == 4L, "raw value " + raw.value() + " expected 4");
        require(raw.max() == 8L, "raw max " + raw.max() + " expected 8");

        setMode(sensorBe, SensorMode.PERCENT);
        sensorBe.commitSensorProgressPost();
        require(sensorBe.sensorState().displayed() == 50, "percent displayed " + sensorBe.sensorState().displayed());
        require(sensorBe.sensorState().redstone() == 8, "percent redstone " + sensorBe.sensorState().redstone());

        setMode(sensorBe, SensorMode.FULL);
        sensorBe.commitSensorProgressPost();
        require(sensorBe.sensorState().redstone() == 0, "FULL redstone " + sensorBe.sensorState().redstone());

        setMode(sensorBe, SensorMode.NOT_FULL);
        sensorBe.commitSensorProgressPost();
        require(sensorBe.sensorState().redstone() == 15, "NOT_FULL redstone " + sensorBe.sensorState().redstone());

        setMode(sensorBe, SensorMode.GREATER);
        sensorBe.sensorState().setSetPoint(3);
        sensorBe.commitSensorProgressPost();
        require(sensorBe.sensorState().redstone() == 15, "GREATER redstone " + sensorBe.sensorState().redstone());

        setMode(sensorBe, SensorMode.EQUAL);
        sensorBe.sensorState().setSetPoint(4);
        sensorBe.commitSensorProgressPost();
        require(sensorBe.sensorState().redstone() == 15, "EQUAL redstone " + sensorBe.sensorState().redstone());

        setMode(sensorBe, SensorMode.DISPLAY);
        sensorBe.sensorState().setAveragingLength(2);
        commitAndRequireReading(sensorBe, 4L, 8L);
        require(sensorBe.sensorState().currentValue() == 2, "first averaged currentValue " + sensorBe.sensorState().currentValue() + " expected 2");
        require(sensorBe.sensorState().currentMax() == 8, "first averaged currentMax " + sensorBe.sensorState().currentMax() + " expected 8");

        commitAndRequireReading(sensorBe, 4L, 8L);
        require(sensorBe.sensorState().currentValue() == 4, "second averaged currentValue " + sensorBe.sensorState().currentValue() + " expected 4");
        require(sensorBe.sensorState().currentMax() == 8, "second averaged currentMax " + sensorBe.sensorState().currentMax() + " expected 8");

        helper.setBlock(wire, requireBlock(CABLE_28066).defaultBlockState());
        CatalogTransportBlockEntity wire2 = requireWire(helper, wire);
        Gt6EnergyHandler cap2 = wireCap(helper, wire, Direction.WEST);
        require(cap2.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8L, 1L), false).acceptedPackets() == 1L, "replacement accepted 1");

        SensorReading raw2 = presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, wire2));
        require(raw2.value() == 1L, "replacement raw value " + raw2.value() + " expected 1");
        require(raw2.max() == 1L, "replacement raw max " + raw2.max() + " expected 1");

        commitAndRequireReading(sensorBe, 1L, 1L);
        require(sensorBe.sensorState().currentValue() == 2, "latest averaged currentValue " + sensorBe.sensorState().currentValue() + " expected 2");
        require(sensorBe.sensorState().currentMax() == 1, "latest currentMax " + sensorBe.sensorState().currentMax() + " expected 1");

        helper.succeed();
    }

    private static void commitAndRequireReading(MachineBlockEntity sensorBe, long expectedValue, long expectedMax) {
        sensorBe.commitSensorProgressPost();
        SensorReading reading = sensorBe.sensorReading().orElseThrow();
        require(reading.value() == expectedValue, "reading value " + reading.value() + " expected " + expectedValue);
        require(reading.max() == expectedMax, "reading max " + reading.max() + " expected " + expectedMax);
    }

    // ------------------------------------------------------------------
    // 5 synchronous: all six input faces
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void electricProgressAllInputFaces(GameTestHelper helper) {
        BlockPos sensor = new BlockPos(3, 3, 3);
        helper.setBlock(sensor, requireBlock(SENSOR_31018).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        MachineBlockEntity sensorBe = requireMachine(helper, sensor);
        setMode(sensorBe, SensorMode.GREATER);
        sensorBe.sensorState().setSetPoint(0);

        for (Direction input : Direction.values()) {
            Direction front = input.getOpposite();
            BlockPos localWire = sensor.relative(input);
            Direction sinkDir = (input == Direction.WEST || input == Direction.EAST) ? Direction.SOUTH : Direction.EAST;
            BlockPos localSink = localWire.relative(sinkDir);

            helper.setBlock(localWire, requireBlock(WIRE_28057).defaultBlockState());
            helper.setBlock(localSink, requireBlock(SINK_14000).defaultBlockState().setValue(BlockStateProperties.FACING, sinkDir));

            sensorBe.setSensorFacings(front, input);
            require(sensorBe.sensorInputFacing() == input, "input facing " + input);

            PassiveBatteryBlockEntity sinkBe = requireSink(helper, localSink);
            sinkBe.applyPlacedCharge(0);

            Gt6EnergyHandler cap = wireCap(helper, localWire, sinkDir.getOpposite());
            require(cap.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8L, 1L), false).acceptedPackets() == 1L, "receive for input " + input);
            sensorBe.commitSensorProgressPost();
            SensorReading reading = sensorBe.sensorReading().orElseThrow();
            require(reading.value() == 1L, "reading value for input " + input + " was " + reading.value());
            require(reading.max() == 8L, "reading max for input " + input + " was " + reading.max());

            for (Direction dir : Direction.values()) {
                int expectedPower = dir == input ? 0 : 15;
                require(sensorBe.sensorRedstoneOn(dir) == expectedPower, "sensorRedstoneOn " + dir + " for input " + input + " was " + sensorBe.sensorRedstoneOn(dir));
                int signal = helper.getBlockState(sensor).getSignal(helper.getLevel(), helper.absolutePos(sensor), dir.getOpposite());
                require(signal == expectedPower, "getSignal " + dir + " for input " + input + " was " + signal);
                int direct = helper.getBlockState(sensor).getDirectSignal(helper.getLevel(), helper.absolutePos(sensor), dir.getOpposite());
                require(direct == 0, "getDirectSignal " + dir + " for input " + input + " was " + direct);
            }

            helper.setBlock(localWire, Blocks.AIR);
            helper.setBlock(localSink, Blocks.AIR);
        }

        helper.succeed();
    }

    // ------------------------------------------------------------------
    // async event phases: only NORMAL injects; LOWEST built-in commits
    // ------------------------------------------------------------------
    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onPostNormal(ServerTickEvent.Post event) {
        List<Probe> copy = new ArrayList<>(PROBES);
        for (Probe probe : copy) {
            if (probe.level.getServer() != event.getServer() || probe.done) continue;
            try {
                if (probe.phase == 0) {
                    int tick = event.getServer().getTickCount();
                    if (tick % 20 == 0 || tick % 20 == 19) continue;
                    MachineBlockEntity sensorBe = requireMachine(probe.level, probe.sensor);
                    probe.beforeReading = sensorBe.sensorReading();
                    probe.beforeCurrentValue = sensorBe.sensorState().currentValue();

                    if (probe.tickerBeforeReceive) {
                        runWireTicker(probe);
                        require(probe.level.getBlockEntity(probe.wire) instanceof CatalogTransportBlockEntity, "wire removed");
                        require(requireWire(probe.level, probe.wire).energyRuntime().state().packetsThisTick() == 0L,
                            "ticker before receive advanced count: " + requireWire(probe.level, probe.wire).energyRuntime().state().packetsThisTick());
                    }

                    Gt6EnergyHandler cap = wireCap(probe.level, probe.wire, Direction.WEST);
                    long accepted = cap.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8L, 3L), false).acceptedPackets();
                    require(accepted == 3L, "accepted " + accepted + " expected 3");

                    if (!probe.tickerBeforeReceive) {
                        runWireTicker(probe);
                    }

                    CatalogTransportBlockEntity wireBe = requireWire(probe.level, probe.wire);
                    require(wireBe.energyRuntime().state().packetsThisTick() == 3L, "wire packets " + wireBe.energyRuntime().state().packetsThisTick());
                    require(wireBe.energyRuntime().state().packetBandwidth() == 8L, "wire bandwidth " + wireBe.energyRuntime().state().packetBandwidth());

                    PassiveBatteryBlockEntity sinkBe = requireSink(probe.level, probe.sink);
                    require(sinkBe.energyStored() == probe.expectedStored, "sink stored " + sinkBe.energyStored() + " expected " + probe.expectedStored);

                    MachineBlockEntity.serverTick(probe.level, probe.sensor, probe.level.getBlockState(probe.sensor), sensorBe);
                    SensorReading afterTick = sensorBe.sensorReading().orElse(null);
                    require(Objects.equals(afterTick, probe.beforeReading.orElse(null)),
                        "normal tick committed reading early: " + afterTick);
                    require(sensorBe.sensorState().currentValue() == probe.beforeCurrentValue,
                        "normal tick advanced currentValue: " + sensorBe.sensorState().currentValue() + " expected " + probe.beforeCurrentValue);

                    probe.phase = 1;
                } else if (probe.phase == 2) {
                    int tick = event.getServer().getTickCount();
                    require(tick % 20 != 0, "phase2 observed at boundary tick " + tick);
                    CatalogTransportBlockEntity wireBe = requireWire(probe.level, probe.wire);
                    require(wireBe.energyRuntime().state().packetsThisTick() == 0L,
                        "natural ticker did not clear packets: " + wireBe.energyRuntime().state().packetsThisTick());
                    MachineBlockEntity sensorBe = requireMachine(probe.level, probe.sensor);
                    SensorReading reading = sensorBe.sensorReading().orElseThrow();
                    require(reading.value() == 3L, "idle reading value " + reading.value() + " expected 3");
                    require(reading.max() == 8L, "idle reading max " + reading.max() + " expected 8");
                    probe.phase = 3;
                }
            } catch (RuntimeException ex) {
                failProbe(probe, ex);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPreHighest(ServerTickEvent.Pre event) {
        List<Probe> copy = new ArrayList<>(PROBES);
        for (Probe probe : copy) {
            if (probe.level.getServer() != event.getServer() || probe.done) continue;
            try {
                if (probe.phase == 1) {
                    MachineBlockEntity sensorBe = requireMachine(probe.level, probe.sensor);
                    SensorReading reading = sensorBe.sensorReading().orElseThrow();
                    require(reading.value() == 3L, "committed value " + reading.value() + " expected 3");
                    require(reading.max() == 8L, "committed max " + reading.max() + " expected 8");
                    require(sensorBe.sensorState().currentValue() == 3, "currentValue " + sensorBe.sensorState().currentValue() + " expected 3");
                    require(sensorBe.sensorState().currentMax() == 8, "currentMax " + sensorBe.sensorState().currentMax() + " expected 8");
                    require(sensorBe.sensorState().redstone() == 15, "redstone " + sensorBe.sensorState().redstone() + " expected 15");
                    require(sensorBe.sensorRedstoneOn(Direction.SOUTH) == 15, "sensor redstone power " + sensorBe.sensorRedstoneOn(Direction.SOUTH));
                    BlockState lampState = probe.level.getBlockState(probe.lamp);
                    require(lampState.getValue(BlockStateProperties.LIT), "lamp not lit");
                    probe.phase = 2;
                } else if (probe.phase == 3) {
                    MachineBlockEntity sensorBe = requireMachine(probe.level, probe.sensor);
                    SensorReading reading = sensorBe.sensorReading().orElseThrow();
                    require(reading.value() == 0L, "idle value " + reading.value() + " expected 0");
                    require(reading.max() == 8L, "idle max " + reading.max() + " expected 8");
                    require(sensorBe.sensorState().redstone() == 0, "idle redstone " + sensorBe.sensorState().redstone() + " expected 0");
                    require(sensorBe.sensorRedstoneOn(Direction.SOUTH) == 0, "idle sensor redstone " + sensorBe.sensorRedstoneOn(Direction.SOUTH));
                    probe.phase = 4;
                } else if (probe.phase == 4) {
                    BlockState lampState = probe.level.getBlockState(probe.lamp);
                    if (!lampState.getValue(BlockStateProperties.LIT)) {
                        probe.done = true;
                        PROBES.remove(probe);
                    }
                }
            } catch (RuntimeException ex) {
                failProbe(probe, ex);
            }
        }
    }

    private static void runWireTicker(Probe probe) {
        CatalogTransportBlockEntity wireBe = requireWire(probe.level, probe.wire);
        CatalogTransportBlockEntity.serverTick(probe.level, probe.wire, probe.level.getBlockState(probe.wire), wireBe);
    }

    @SubscribeEvent
    public static void serverStopped(ServerStoppedEvent event) {
        PROBES.clear();
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------
    private static Block requireBlock(ResourceLocation id) {
        Block block = BuiltInRegistries.BLOCK.get(id);
        if (block == Blocks.AIR) {
            throw new GameTestAssertException("missing block " + id);
        }
        return block;
    }

    private static CatalogTransportBlockEntity requireWire(GameTestHelper helper, BlockPos pos) {
        return requireWire(helper.getLevel(), helper.absolutePos(pos));
    }

    private static CatalogTransportBlockEntity requireWire(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof CatalogTransportBlockEntity wire)) {
            throw new GameTestAssertException("expected CatalogTransportBlockEntity at " + pos + " got " + be);
        }
        return wire;
    }

    private static PassiveBatteryBlockEntity requireSink(GameTestHelper helper, BlockPos pos) {
        return requireSink(helper.getLevel(), helper.absolutePos(pos));
    }

    private static PassiveBatteryBlockEntity requireSink(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof PassiveBatteryBlockEntity sink)) {
            throw new GameTestAssertException("expected PassiveBatteryBlockEntity at " + pos + " got " + be);
        }
        return sink;
    }

    private static MachineBlockEntity requireMachine(GameTestHelper helper, BlockPos pos) {
        return requireMachine(helper.getLevel(), helper.absolutePos(pos));
    }

    private static MachineBlockEntity requireMachine(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof MachineBlockEntity machine)) {
            throw new GameTestAssertException("expected MachineBlockEntity at " + pos + " got " + be);
        }
        return machine;
    }

    private static Gt6EnergyHandler wireCap(GameTestHelper helper, BlockPos pos, Direction side) {
        return wireCap(helper.getLevel(), helper.absolutePos(pos), side);
    }

    private static Gt6EnergyHandler wireCap(Level level, BlockPos pos, Direction side) {
        Gt6EnergyHandler handler = level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, pos, side);
        if (handler == null) {
            throw new GameTestAssertException("expected nonnull energy capability at " + pos + " " + side);
        }
        return handler;
    }

    private static void setMode(MachineBlockEntity sensorBe, SensorMode mode) {
        while (sensorBe.sensorState().mode() != mode) {
            sensorBe.sensorState().cycleMode();
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static void failProbe(Probe probe, RuntimeException ex) {
        probe.failure = ex;
        probe.done = true;
        PROBES.remove(probe);
    }

    private static final class Probe {
        final ServerLevel level;
        final BlockPos wire;
        final BlockPos sensor;
        final BlockPos sink;
        final BlockPos lamp;
        final long expectedStored;
        final boolean tickerBeforeReceive;
        int phase;
        Optional<SensorReading> beforeReading;
        int beforeCurrentValue;
        RuntimeException failure;
        boolean done;

        Probe(ServerLevel level, BlockPos wire, BlockPos sensor, BlockPos sink, BlockPos lamp,
              long expectedStored, boolean tickerBeforeReceive) {
            this.level = level;
            this.wire = wire;
            this.sensor = sensor;
            this.sink = sink;
            this.lamp = lamp;
            this.expectedStored = expectedStored;
            this.tickerBeforeReceive = tickerBeforeReceive;
        }
    }

    private static org.gt6modern.core.machine.sensor.SensorReading presentProgressReading(
            java.util.Optional<org.gt6modern.core.machine.sensor.SensorReading> reading) {
        if (reading.isEmpty()) {
            throw new net.minecraft.gametest.framework.GameTestAssertException(
                "existing progress source must remain representable");
        }
        return reading.orElseThrow();
    }
}
