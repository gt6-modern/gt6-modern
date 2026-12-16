// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import org.gt6modern.neoforge.gametest.GameTestAssertions;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.machine.sensor.SensorState;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = "gt6modern")
public final class B04ForwardedSensorGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_forwarded_sensor_sources";

    private static final BlockPos RELAY = new BlockPos(3, 3, 3);

    private static final int SENSOR_GIBBLOMETER = 31001;
    private static final int SENSOR_KILO_GIBBLOMETER = 31023;

    private static final int RELAY_EXTENDER_INV = 30000;
    private static final int RELAY_EXTENDER_TANK = 30001;
    private static final int RELAY_EXTENDER_BOTH = 30002;
    private static final int RELAY_EXTENDER_UNIVERSAL = 30255;
    private static final int RELAY_BRIDGE_INV = 30500;
    private static final int RELAY_BRIDGE_TANK = 30501;
    private static final int RELAY_BRIDGE_BOTH = 30502;
    private static final int RELAY_BRIDGE_UNIVERSAL = 30755;

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static Block block(String id) {
        Block b = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
        require(b != Blocks.AIR, "missing block " + id);
        return b;
    }

    private static Block catalogBlock(int legacyId) {
        var entry = MachineCatalog.loadDefault().getByLegacyId(legacyId)
        .stream().findFirst().orElseThrow();
        Block b = BuiltInRegistries.BLOCK.get(
            ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()));
        require(b != Blocks.AIR, "missing catalog block " + entry.id());
        return b;
    }

    private static MachineBlockEntity machine(GameTestHelper helper, BlockPos localPos) {
        var be = helper.getBlockEntity(localPos);
        require(be instanceof MachineBlockEntity, "not a MachineBlockEntity at " + localPos);
        return (MachineBlockEntity) be;
    }

    private static CatalogTransportBlockEntity node(GameTestHelper helper, BlockPos localPos) {
        var be = helper.getBlockEntity(localPos);
        require(be instanceof CatalogTransportBlockEntity, "not a CatalogTransportBlockEntity at " + localPos);
        return (CatalogTransportBlockEntity) be;
    }

    private static MachineBlockEntity placeRelay(GameTestHelper helper, int catalogId, Direction front, Direction second) {
        BlockPos relay = RELAY;
        helper.setBlock(relay, Blocks.AIR);
        Block b = catalogBlock(catalogId);
        BlockState state = b.defaultBlockState();
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        }
        helper.setBlock(relay, state);
        MachineBlockEntity be = machine(helper, relay);
        require(be.extender() != null, "relay extender missing");
        be.extender().setFront(front);
        be.extender().setSecond(second);
        return be;
    }

    private static MachineBlockEntity placeSensor(GameTestHelper helper, BlockPos pos, int catalogId, Direction input) {
        helper.setBlock(pos, Blocks.AIR);
        Block b = catalogBlock(catalogId);
        BlockState state = b.defaultBlockState();
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        }
        helper.setBlock(pos, state);
        MachineBlockEntity be = machine(helper, pos);
        Direction main = (input == Direction.SOUTH) ? Direction.NORTH : Direction.SOUTH;
        be.setSensorFacings(main, input);
        return be;
    }

    private static void fillLong(IFluidHandler handler, FluidStack identity, long amount) {
        require(handler != null, "fill handler missing");
        long remaining = amount;
        while (remaining > 0L) {
            int chunk = (int) Math.min(remaining, Integer.MAX_VALUE);
            FluidStack offer = identity.copyWithAmount(chunk);
            int accepted = handler.fill(offer, IFluidHandler.FluidAction.EXECUTE);
            require(accepted == chunk, "fill accepted wrong amount");
            remaining -= accepted;
        }
    }

    private static SensorReading normalSample(GameTestHelper helper, BlockPos pos) {
        var level = helper.getLevel();
        var abs = helper.absolutePos(pos);
        BlockState state = level.getBlockState(abs);
        MachineBlockEntity.serverTick(level, abs, state, machine(helper, pos));
        return machine(helper, pos).sensorReading().orElseThrow();
    }

    private static SensorReading pressure(GameTestHelper helper, BlockPos pos, Direction input, SensorMeasurementKind kind) {
        return SensorPressureMeasurements.measure(kind, helper.getLevel(), helper.absolutePos(pos), input);
    }

    /* Part 1: mixed long pressure profiles. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public void forwardedMixedLongPressureProfiles(GameTestHelper helper) {
        BlockPos source = RELAY.north();
        BlockPos sensor = RELAY.south();

        Block pipe = block("gt6modern:transport/fluid_pipe/26605");
        helper.setBlock(source, Blocks.AIR);
        helper.setBlock(source, pipe);
        CatalogTransportBlockEntity sourceNode = node(helper, source);
        long water = 2_200_600_600L;
        long lava = 600_600L;
        fillLong(sourceNode.fluidHandler(null), new FluidStack(Fluids.WATER, 1), water);
        fillLong(sourceNode.fluidHandler(null), new FluidStack(Fluids.LAVA, 1), lava);

        require(sourceNode.definition().channelCount() == 4, "26605 must have 4 channels");
        require(sourceNode.definition().capacity() == 6_000_000_000L, "26605 capacity must be 6b");
        long raw = sourceNode.pressureReading().orElseThrow().value();
        long max = sourceNode.pressureReading().orElseThrow().max();
        require(raw == 2_201_201_200L, "unexpected raw pressure " + raw);
        require(max == 24_000_000_000L, "unexpected max pressure " + max);

        int[] relays = {
            RELAY_EXTENDER_INV, RELAY_EXTENDER_TANK, RELAY_EXTENDER_BOTH, RELAY_EXTENDER_UNIVERSAL,
            RELAY_BRIDGE_INV, RELAY_BRIDGE_TANK, RELAY_BRIDGE_BOTH, RELAY_BRIDGE_UNIVERSAL
        };
        SensorMeasurementKind[] kinds = {SensorMeasurementKind.GIBBLOMETER, SensorMeasurementKind.KILO_GIBBLOMETER};
        long[] divisors = {1000L, 1_000_000L};

        for (int relayId : relays) {
            MachineBlockEntity relay = placeRelay(helper, relayId, Direction.NORTH, Direction.EAST);
            boolean universal = relayId == RELAY_EXTENDER_UNIVERSAL || relayId == RELAY_BRIDGE_UNIVERSAL;
            for (int k = 0; k < kinds.length; k++) {
                long divisor = divisors[k];
                long expectedValue = universal ? raw / divisor : 0L;
                long expectedMax = universal ? max / divisor : 0L;
                for (int i = 0; i < 3; i++) {
                    CompoundTag before = sourceNode.saveWithoutMetadata(helper.getLevel().registryAccess());
                    SensorReading reading = pressure(helper, sensor, Direction.NORTH, kinds[k]);
                    require(reading.value() == expectedValue,
                        "value mismatch relay=" + relayId + " kind=" + kinds[k] + " got=" + reading.value() + " want=" + expectedValue);
                    require(reading.max() == expectedMax,
                        "max mismatch relay=" + relayId + " kind=" + kinds[k] + " got=" + reading.max() + " want=" + expectedMax);
                    CompoundTag after = sourceNode.saveWithoutMetadata(helper.getLevel().registryAccess());
                    require(before.equals(after), "source NBT changed for relay=" + relayId + " kind=" + kinds[k]);
                }
                require(sourceNode.pressureReading().orElseThrow().value() == raw, "raw pressure changed");
            }

            if (relayId == RELAY_EXTENDER_TANK || relayId == RELAY_EXTENDER_BOTH
                || relayId == RELAY_BRIDGE_TANK || relayId == RELAY_BRIDGE_BOTH) {
                IFluidHandler facade = relay.fluidHandler(Direction.SOUTH);
                require(facade != null, "fluid facade null for relay=" + relayId);
                require(facade.getTanks() == 4, "facade tank count mismatch for relay=" + relayId);
                for (int t = 0; t < 2; t++) {
                    require(facade.getFluidInTank(t).getAmount() > 0,
                        "facade tank " + t + " empty for relay=" + relayId);
                }
            }
        }

        assertDrumNotPressure(helper);

        helper.succeed();
    }

    /* Part 2: six inputs and live facings. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public void forwardedPressureSixInputsAndLiveFacings(GameTestHelper helper) {
        Block pipe = block("gt6modern:transport/fluid_pipe/26604");
        SensorMeasurementKind kind = SensorMeasurementKind.GIBBLOMETER;

        for (Direction input : Direction.values()) {
            helper.setBlock(RELAY, Blocks.AIR);
            for (Direction d : Direction.values()) {
                helper.setBlock(RELAY.relative(d), Blocks.AIR);
            }

            Direction access = input.getOpposite();
            BlockPos sensorPos = RELAY.relative(access);

            Map<Direction, Long> expected = new EnumMap<>(Direction.class);
            for (Direction d : Direction.values()) {
                if (d == access) {
                    continue;
                }
                BlockPos p = RELAY.relative(d);
                helper.setBlock(p, pipe);
                CatalogTransportBlockEntity n = node(helper, p);
                long amount = 1000L * (11L + d.ordinal() * 3L);
                fillLong(n.fluidHandler(Direction.UP), new FluidStack(Fluids.WATER, 1), amount);
                expected.put(d, amount);
            }
            long accessAmount = expected.get(access) == null ? 0L : expected.get(access);
            require(accessAmount == 0L, "access neighbor must not be filled");

            Direction a = firstNonAccess(access);
            Direction b = secondNonAccess(access, a);
            long aAmount = expected.get(a);
            long bAmount = expected.get(b);
            long inputAmount = expected.get(input);

            MachineBlockEntity relay = placeRelay(helper, RELAY_EXTENDER_UNIVERSAL, access, a);
            requirePressureSelected(helper, sensorPos, input, kind, aAmount, relay);

            relay.extender().setFront(access);
            relay.extender().setSecond(b);
            requirePressureSelected(helper, sensorPos, input, kind, bAmount, relay);

            relay.extender().setFront(a);
            relay.extender().setSecond(access);
            requirePressureSelected(helper, sensorPos, input, kind, aAmount, relay);

            relay.extender().setFront(b);
            relay.extender().setSecond(access);
            requirePressureSelected(helper, sensorPos, input, kind, bAmount, relay);

            relay.extender().setFront(b);
            relay.extender().setSecond(b);
            requirePressureSelected(helper,sensorPos,input,kind,bAmount,relay);

            MachineBlockEntity bridge = placeRelay(helper, RELAY_BRIDGE_UNIVERSAL, a, b);
            requirePressureSelected(helper, sensorPos, input, kind, inputAmount, bridge);

            bridge.extender().setFront(a);
            requirePressureSelected(helper, sensorPos, input, kind, inputAmount, bridge);

            bridge.extender().setFront(b);
            bridge.extender().setSecond(b);
            requirePressureSelected(helper, sensorPos, input, kind, inputAmount, bridge);
        }

        helper.succeed();
    }

    private static void requirePressureSelected(GameTestHelper helper, BlockPos sensorPos, Direction input,
        SensorMeasurementKind kind, long expectedRaw, MachineBlockEntity relay) {
        long wantValue = expectedRaw / 1000L;
        long wantMax = 24_000_000L;
        CatalogTransportBlockEntity selected = nodeAt(helper, relay, input.getOpposite());
        var target=ExtenderTargetResolver.sensorTarget(relay,input.getOpposite());
        require(target!=null,"target null");
        require(target.level()==helper.getLevel(),"level mismatch");
        require(target.pos().equals(selected.getBlockPos()),"pos mismatch");
        require(target.blockEntity()==selected,"blockEntity mismatch");
        require(target.state().equals(selected.getBlockState()),"state mismatch");
        require(target.pos().relative(target.face()).equals(helper.absolutePos(RELAY)),"face mismatch");
        CompoundTag before = selected.saveWithoutMetadata(helper.getLevel().registryAccess());
        SensorReading reading = pressure(helper, sensorPos, input, kind);
        require(reading.value() == wantValue, "value mismatch want=" + wantValue + " got=" + reading.value());
        require(reading.max() == wantMax, "max mismatch want=" + wantMax + " got=" + reading.max());
        SensorReading again = pressure(helper, sensorPos, input, kind);
        require(again.value() == wantValue, "repeat value mismatch");
        CompoundTag after = selected.saveWithoutMetadata(helper.getLevel().registryAccess());
        require(before.equals(after), "selected pipe NBT changed");
    }

    private static CatalogTransportBlockEntity nodeAt(GameTestHelper helper, MachineBlockEntity relay, Direction access) {
        var runtime = relay.extender();
        require(runtime != null, "relay not an extender");
        Direction outbound = runtime.isBridge() ? access.getOpposite() : (access == runtime.front() ? runtime.second() : runtime.front());
        return node(helper, RELAY.relative(outbound));
    }

    private static Direction firstNonAccess(Direction access) {
        for (Direction d : Direction.values()) {
            if (d != access) {
                return d;
            }
        }
        throw new AssertionError("no non-access direction");
    }

    private static Direction secondNonAccess(Direction access, Direction first) {
        for (Direction d : Direction.values()) {
            if (d != access && d != first) {
                return d;
            }
        }
        throw new AssertionError("no second non-access direction");
    }

    private static void assertDrumNotPressure(GameTestHelper helper) {
        BlockPos source = RELAY.north();
        helper.setBlock(source, Blocks.AIR);
        Block realBronzeDrum = catalogBlock(32102);
        helper.setBlock(source, realBronzeDrum);

        var fluidHandler = helper.getLevel().getCapability(
            Capabilities.FluidHandler.BLOCK,
            helper.absolutePos(source),
            Direction.UP);
        require(fluidHandler != null, "fluid handler missing");
        fillLong(fluidHandler, new FluidStack(Fluids.WATER, 1), 1000L);

        int[] relayIDs = new int[]{
            30000, 30001, 30002, 30255, 30500, 30501, 30502, 30755
        };
        for (int relayID : relayIDs) {
            MachineBlockEntity relay = placeRelay(helper, relayID, Direction.NORTH, Direction.EAST);
            for (SensorMeasurementKind kind : new SensorMeasurementKind[]{
                    SensorMeasurementKind.GIBBLOMETER,
                    SensorMeasurementKind.KILO_GIBBLOMETER
            }) {
                require(
                    pressure(helper, RELAY.south(), Direction.NORTH, kind)
                    .equals(SensorReading.ZERO),
                    kind + " should read ZERO for relay " + relayID
                );
            }

            if (relayID == 30001 || relayID == 30002 || relayID == 30501 || relayID == 30502) {
                var relayHandler = relay.fluidHandler(Direction.SOUTH);
                require(relayHandler != null, "relay fluid handler missing for " + relayID);
                require(
                    relayHandler.getFluidInTank(0).getAmount() == 1000,
                    "relay tank should contain 1000 for " + relayID
                );
            }
        }
    }

    private static void naturalFlow(GameTestHelper helper, int relayId, boolean lu) {
        BlockPos wire = new BlockPos(3, 2, 2);
        BlockPos relay = wire.south();
        BlockPos sensor = relay.south();
        BlockPos battery = wire.east();
        BlockPos lamp = sensor.south();

        Block sensorBlock = block(lu ? "gt6modern:machine/sensor/31021" : "gt6modern:machine/sensor/31015");
        Block wireBlock = block(lu ? "gt6modern:transport/laser_wire/24900" : "gt6modern:transport/electric_cable/28066");
        Block batteryBlock = block(lu ? "gt6modern:machine/battery_box/14500" : "gt6modern:machine/battery_box/14000");

        helper.setBlock(wire, wireBlock.defaultBlockState());
        helper.setBlock(battery, batteryBlock.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(relay, catalogBlock(relayId).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        helper.setBlock(sensor, sensorBlock.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        helper.setBlock(lamp, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, false));

        MachineBlockEntity relayBe = (MachineBlockEntity) helper.getBlockEntity(relay);
        relayBe.extender().setFront(Direction.NORTH);
        relayBe.extender().setSecond(Direction.EAST);

        MachineBlockEntity sensorBe = (MachineBlockEntity) helper.getBlockEntity(sensor);
        sensorBe.setSensorFacings(Direction.SOUTH, Direction.NORTH);
        while (sensorBe.sensorState().mode() != SensorMode.GREATER) {
            sensorBe.sensorState().cycleMode();
        }
        sensorBe.sensorState().setSetPoint(0);
        sensorBe.sensorState().setAveragingLength(1);

        Probe probe = new Probe(helper.getLevel(), helper.absolutePos(wire), helper.absolutePos(battery), helper.absolutePos(sensor), helper.absolutePos(lamp), lu);
        PROBES.add(probe);
        registerProbeCleanup(helper, probe);
        helper.runAfterDelay(99L, () -> PROBES.remove(probe));

        helper.startSequence()
        .thenWaitUntil(() -> {
                if (!probe.done) {
                    throw new GameTestAssertException("waiting for forwarded sensor post");
            }
        })
        .thenExecute(() -> {
                if (probe.failure != null) {
                    throw new GameTestAssertException("Forwarded transport probe failed: " + probe.failure);
            }
        })
        .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void forwardedEuExtenderPost(GameTestHelper helper) {
        naturalFlow(helper, 30255, false);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void forwardedEuBridgePost(GameTestHelper helper) {
        naturalFlow(helper, 30755, false);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void forwardedLuExtenderPost(GameTestHelper helper) {
        naturalFlow(helper, 30255, true);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void forwardedLuBridgePost(GameTestHelper helper) {
        naturalFlow(helper, 30755, true);
    }

    private static final List<Probe> PROBES = new ArrayList<>();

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

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onPost(ServerTickEvent.Post event) {
        List<Probe> copy = new ArrayList<>(PROBES);
        for (Probe probe : copy) {
            if (probe.level.getServer() != event.getServer() || probe.done) {
                continue;
            }
            try {
                if (probe.phase == 0) {
                    if ((event.getServer().getTickCount() + 1) % 20 == 0) {
                        continue;
                    }
                    Gt6EnergyHandler cap = probe.level.getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, probe.wire, Direction.WEST);
                    require(cap != null, "missing energy cap");
                    long amount = probe.lu ? 16L : 8L;
                    var result = cap.receive(new EnergyPacket(probe.lu ? StarterEnergyTypes.LIGHT : StarterEnergyTypes.ELECTRICITY, amount, 1L), false);
                    require(result.acceptedPackets() == 1, "packet not accepted");
                    PassiveBatteryBlockEntity sink = (PassiveBatteryBlockEntity) probe.level.getBlockEntity(probe.battery);
                    require(sink.energyStored() == (probe.lu ? 16L : 7L), "sink energy mismatch");
                    probe.phase = 1;
                } else if (probe.phase == 1) {
                    require(event.getServer().getTickCount() % 20 != 0,
                        "forwarded flow must commit off the TPS boundary");
                    CatalogTransportBlockEntity wireBe = (CatalogTransportBlockEntity) probe.level.getBlockEntity(probe.wire);
                    assertFlowPureReads(probe, wireBe);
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
        PRESSURE_PROBES.clear();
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

    private static void assertFlowPureReads(Probe probe, CatalogTransportBlockEntity wireBe) {
        PassiveBatteryBlockEntity battery = (PassiveBatteryBlockEntity) probe.level.getBlockEntity(probe.battery);
        long beforeBatteryEnergy = battery.energyStored();
        CompoundTag beforeWireNbt = wireBe.saveWithoutMetadata(probe.level.registryAccess());

        if (probe.lu) {
            var laserState = wireBe.laserRuntime().state();
            long beforeLastTransferred = laserState.lastTransferred();
            long beforeTransferredThisTick = laserState.transferredThisTick();
            for (int i = 0; i < 3; i++) {
                SensorReading reading = SensorTransportMeasurements.measure(
                    SensorMeasurementKind.LASEROMETER, probe.level, probe.sensor, Direction.NORTH);
                require(reading.equals(new SensorReading(16, 65535)),
                    "laserometer reading must be (16,65535)");
            }
            require(laserState.lastTransferred() == beforeLastTransferred,
                "laser lastTransferred must be unchanged");
            require(laserState.transferredThisTick() == beforeTransferredThisTick,
                "laser transferredThisTick must be unchanged");
        } else {
            var energyState = wireBe.energyRuntime().state();
            long beforeLastWattage = energyState.lastWattage();
            long beforeWattsThisTick = energyState.wattsThisTick();
            long beforePacketsThisTick = energyState.packetsThisTick();
            int beforeBurnCounter = energyState.burnCounter();
            long maximumPacketSize = energyState.maximumPacketSize();
            long packetBandwidth = energyState.packetBandwidth();
            for (int i = 0; i < 3; i++) {
                SensorReading reading = SensorTransportMeasurements.measure(
                    SensorMeasurementKind.ELECTROMETER, probe.level, probe.sensor, Direction.NORTH);
                require(reading.value() == 7,
                    "electrometer value must be 7");
                require(reading.max() == maximumPacketSize * packetBandwidth,
                    "electrometer max must equal maximumPacketSize*packetBandwidth");
            }
            require(energyState.lastWattage() == beforeLastWattage,
                "energy lastWattage must be unchanged");
            require(energyState.wattsThisTick() == beforeWattsThisTick,
                "energy wattsThisTick must be unchanged");
            require(energyState.packetsThisTick() == beforePacketsThisTick,
                "energy packetsThisTick must be unchanged");
            require(energyState.burnCounter() == beforeBurnCounter,
                "energy burnCounter must be unchanged");
        }

        require(wireBe.saveWithoutMetadata(probe.level.registryAccess()).equals(beforeWireNbt),
            "wire NBT must be unchanged");
        require(battery.energyStored() == beforeBatteryEnergy,
            "battery energyStored must be unchanged");
    }

    private static void thermalProvider(GameTestHelper helper, int providerId) {
        BlockPos source = RELAY.north();
        BlockPos sensor = RELAY.south();
        Block sourceBlock = catalogBlock(providerId);
        helper.setBlock(source, sourceBlock);
        helper.setBlock(source.north(), Blocks.LAVA);
        placeRelay(helper, 30255, Direction.NORTH, Direction.EAST);
        MachineBlockEntity thermometer = placeSensor(helper, sensor, 31000, Direction.NORTH);
        helper.startSequence()
        .thenIdle(3)
        .thenExecute(() -> {
                BlockEntity sourceBe = helper.getBlockEntity(source);
                long sourceTemp;
                if (providerId == 1000) {
                    ToolSmelteryBlockEntity smeltery = (ToolSmelteryBlockEntity) sourceBe;
                    sourceTemp = smeltery.temperatureKelvin();
            } else {
                    ToolMoldBlockEntity mold = (ToolMoldBlockEntity) sourceBe;
                    sourceTemp = mold.temperatureKelvin();
            }

                SensorReading reading = GameTestAssertions.present(thermometer.sensorReading(), "B04ForwardedSensorGameTests.java:647: thermometer.sensorReading()");
                require(reading.value() == sourceTemp, "sensor reading should equal source temperature");

                org.gt6modern.core.registry.NamespacedId id = org.gt6modern.core.registry.NamespacedId.parse(
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(helper.getBlockState(source).getBlock()).toString()
            );
                long max = org.gt6modern.core.machine.tool.ToolThermalCatalog.all().get(id).maximumTemperatureKelvin();
                require(reading.max() == max, "sensor max should match catalog maximum");
                require(max > sourceTemp, "source temperature should be below catalog maximum");
                require(sourceTemp < 773L, "source temperature should be below lava fallback temperature");

                CompoundTag before = sourceBe.saveWithoutMetadata(helper.getLevel().registryAccess());

                for (int relayId : new int[]{30255, 30755}) {
                    placeRelay(helper, relayId, Direction.NORTH, Direction.EAST);
                    for (int i = 0; i < 3; i++) {
                        normalSample(helper, sensor);
                        require(sourceTemp == (providerId == 1000
                        ? ((ToolSmelteryBlockEntity) helper.getBlockEntity(source)).temperatureKelvin()
                        : ((ToolMoldBlockEntity) helper.getBlockEntity(source)).temperatureKelvin()),
                        "source temperature should remain unchanged");
                        SensorReading r = GameTestAssertions.present(thermometer.sensorReading(), "B04ForwardedSensorGameTests.java:668: thermometer.sensorReading()");
                        require(r.value() == sourceTemp, "sensor reading should remain source temperature");
                        require(r.max() == max, "sensor max should match catalog maximum");
                        CompoundTag after = helper.getBlockEntity(source).saveWithoutMetadata(helper.getLevel().registryAccess());
                        require(after.equals(before), "source NBT should remain unchanged");
                }
            }

                require(thermometer.observedServerTicks() > 0, "sensor should have observed server ticks");
                require(!thermometer.sensorIsPostTickMeasurement(), "sensor should use natural environment schedule");
        })
        .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void forwardedSmelteryTemperature(GameTestHelper helper) {
        thermalProvider(helper, 1000);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void forwardedMoldTemperature(GameTestHelper helper) {
        thermalProvider(helper, 1050);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void forwardedBasinTemperature(GameTestHelper helper) {
        thermalProvider(helper, 1755);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void forwardedTemperatureProfileContexts(GameTestHelper helper) {
        BlockPos relay = new BlockPos(3, 3, 3);
        placeSensor(helper, relay.south(), 31000, Direction.NORTH);
        BlockPos source = relay.north();
        BlockPos far = source.north();

        helper.setBlock(far.below(), Blocks.NETHERRACK);
        helper.setBlock(far, Blocks.FIRE);

        long relayAmbient = ToolThermalEnvironment.ambientKelvin(helper.getLevel(), helper.absolutePos(relay));
        require(relayAmbient < 473L, "relay ambient must be cool, was " + relayAmbient);

        int[] ids = {30000, 30001, 30002, 30255, 30500, 30501, 30502, 30755};
        for (int id : ids) {
            placeRelay(helper, id, Direction.NORTH, Direction.EAST);
            for (int c = 0; c < 4; c++) {
                helper.setBlock(source, Blocks.AIR);
                switch (c) {
                    case 0 -> {
                    }
                    case 1 -> helper.setBlock(source, block("gt6modern:transport/item_pipe/25003"));
                    case 2 -> helper.setBlock(source, Blocks.CHEST);
                    case 3 -> helper.setBlock(source, catalogBlock(32102));
                }
                boolean universal = (id == 30255 || id == 30755);
                boolean inventory = (id == 30000 || id == 30002 || id == 30500 || id == 30502);
                boolean targetSource = universal || (inventory && c == 1);
                long expected = targetSource ? 473L : relayAmbient;
                long expectedMax = targetSource ? 0L : 0L;

                for (int s = 0; s < 3; s++) {
                    SensorReading r = normalSample(helper, relay.south());
                    require(r.value() == expected,
                        "value id=" + id + " case=" + c + " sample=" + s + " expected=" + expected + " got=" + r.value());
                    require(r.max() == expectedMax,
                        "max id=" + id + " case=" + c + " sample=" + s + " expected=" + expectedMax + " got=" + r.max());
                }
            }
        }

        helper.setBlock(far, Blocks.AIR);

        int[] universals = {30255, 30755};
        for (int id : universals) {
            placeRelay(helper, id, Direction.NORTH, Direction.EAST);

            helper.setBlock(source, Blocks.AIR);
            long srcAmbient = ToolThermalEnvironment.ambientKelvin(helper.getLevel(), helper.absolutePos(source));
            {
                SensorReading r = normalSample(helper, relay.south());
                require(r.value() == srcAmbient,
                    "srcAir value id=" + id + " expected=" + srcAmbient + " got=" + r.value());
                require(r.max() == 0L,
                    "srcAir max id=" + id + " got=" + r.max());
            }

            helper.setBlock(source, Blocks.AIR);
            helper.setBlock(source.below(), Blocks.NETHERRACK);
            helper.setBlock(source, Blocks.FIRE);
            {
                SensorReading r = normalSample(helper, relay.south());
                require(r.value() == 473L, "srcFire value id=" + id + " got=" + r.value());
                require(r.max() == 0L, "srcFire max id=" + id + " got=" + r.max());
            }

            helper.setBlock(source, Blocks.AIR);
            helper.setBlock(source.below(), Blocks.AIR);
            helper.setBlock(source, Blocks.LAVA);
            {
                SensorReading r = normalSample(helper, relay.south());
                require(r.value() == 773L, "srcLava value id=" + id + " got=" + r.value());
                require(r.max() == 0L, "srcLava max id=" + id + " got=" + r.max());
            }

            helper.setBlock(source, Blocks.AIR);
            helper.setBlock(source, Blocks.AIR);
            helper.setBlock(far.below(), Blocks.NETHERRACK);
            helper.setBlock(far, Blocks.LAVA);
            {
                SensorReading r = normalSample(helper, relay.south());
                require(r.value() == 773L, "farLava value id=" + id + " got=" + r.value());
                require(r.max() == 0L, "farLava max id=" + id + " got=" + r.max());
            }
            helper.setBlock(far, Blocks.AIR);
            helper.setBlock(far.below(), Blocks.AIR);
            helper.setBlock(source, Blocks.AIR);
            helper.setBlock(source.below(), Blocks.AIR);
        }

        helper.succeed();
    }

    private static void forwardedLight(GameTestHelper helper, int relayId) {
        BlockPos source = RELAY.north();
        BlockPos sensorPos = RELAY.south();
        BlockPos far = source.north();

        for (int x = 0; x <= 6; x++) {
            for (int y = 1; y <= 5; y++) {
                for (int z = 0; z <= 6; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    boolean boundary = x == 0 || x == 6 || y == 1 || y == 5 || z == 0 || z == 6;
                    helper.setBlock(pos, boundary ? Blocks.STONE : Blocks.AIR);
                }
            }
        }

        placeRelay(helper, relayId, Direction.NORTH, Direction.EAST);
        MachineBlockEntity be = placeSensor(helper, sensorPos, 31002, Direction.NORTH);

        SensorState state = be.sensorState();
        while (state.mode() != SensorMode.GREATER) {
            state.cycleMode();
        }
        state.setSetPoint(7);
        state.setAveragingLength(1);

        helper.startSequence()
        .thenIdle(10)
        .thenExecute(() -> {
                require(be.observedServerTicks() > 0, "sensor should have observed server ticks");
                require(!be.sensorIsPostTickMeasurement(), "sensor should not be post-tick measurement");
                require(GameTestAssertions.present(be.sensorReading(), "B04ForwardedSensorGameTests.java:820: be.sensorReading()").equals(new SensorReading(0, 15)),
                "natural reading should be 0/15");
                require(be.sensorState().redstone() == 0, "natural redstone should be 0");
        })
        .thenExecute(() -> {
                helper.setBlock(source, Blocks.GLOWSTONE);
        })
        .thenIdle(10)
        .thenExecute(() -> {
                require(GameTestAssertions.present(be.sensorReading(), "B04ForwardedSensorGameTests.java:829: be.sensorReading()").equals(new SensorReading(15, 15)),
                "GLOWSTONE source reading should be 15/15");
                require(be.sensorState().redstone() == 15, "GLOWSTONE source redstone should be 15");
                require(helper.getLevel().getMaxLocalRawBrightness(helper.absolutePos(RELAY)) < 15,
                "relay raw brightness should stay below 15 with GLOWSTONE at source");
        })
        .thenExecute(() -> {
                helper.setBlock(source, Blocks.AIR);
                helper.setBlock(far, Blocks.GLOWSTONE);
        })
        .thenIdle(10)
        .thenExecute(() -> {
                require(helper.getLevel().getMaxLocalRawBrightness(helper.absolutePos(source)) == 14,
                "source raw brightness should be 14 from far GLOWSTONE");
                require(GameTestAssertions.present(be.sensorReading(), "B04ForwardedSensorGameTests.java:843: be.sensorReading()").equals(new SensorReading(14, 15)),
                "forwarded reading should be 14/15");
                require(helper.getLevel().getMaxLocalRawBrightness(helper.absolutePos(RELAY)) < 14,
                "relay raw brightness should stay below 14");
        })
        .thenExecute(() -> {
                helper.setBlock(far, Blocks.AIR);
        })
        .thenIdle(10)
        .thenExecute(() -> {
                require(GameTestAssertions.present(be.sensorReading(), "B04ForwardedSensorGameTests.java:853: be.sensorReading()").equals(new SensorReading(0, 15)),
                "cleared reading should be 0/15");
                require(be.sensorState().redstone() == 0, "cleared redstone should be 0");
        })
        .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void forwardedExtenderLightCoordinates(GameTestHelper helper) {
        forwardedLight(helper, 30255);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void forwardedBridgeLightCoordinates(GameTestHelper helper) {
        forwardedLight(helper, 30755);
    }

    private static final class PressureProbe {
        final ServerLevel level;
        final BlockPos pipe;
        final BlockPos sensor;
        final BlockPos lamp;
        final SensorMeasurementKind kind;
        final SensorReading expected;
        int phase;
        Optional<SensorReading> before;
        RuntimeException failure;
        boolean done;

        PressureProbe(ServerLevel level, BlockPos pipe, BlockPos sensor, BlockPos lamp,
            SensorMeasurementKind kind, SensorReading expected) {
            this.level = level;
            this.pipe = pipe;
            this.sensor = sensor;
            this.lamp = lamp;
            this.kind = kind;
            this.expected = expected;
        }
    }

    private static final List<PressureProbe> PRESSURE_PROBES = new ArrayList<>();

    private static void registerPressureCleanup(net.minecraft.gametest.framework.GameTestHelper helper, PressureProbe probe) {
        helper.testInfo.addListener(new net.minecraft.gametest.framework.GameTestListener() {
                @Override
                public void testStructureLoaded(net.minecraft.gametest.framework.GameTestInfo info) {
            }

                @Override
                public void testPassed(net.minecraft.gametest.framework.GameTestInfo info, net.minecraft.gametest.framework.GameTestRunner runner) {
                    probe.done = true;
                    PRESSURE_PROBES.remove(probe);
            }

                @Override
                public void testFailed(net.minecraft.gametest.framework.GameTestInfo info, net.minecraft.gametest.framework.GameTestRunner runner) {
                    probe.done = true;
                    PRESSURE_PROBES.remove(probe);
            }

                @Override
                public void testAddedForRerun(net.minecraft.gametest.framework.GameTestInfo oldInfo, net.minecraft.gametest.framework.GameTestInfo newInfo, net.minecraft.gametest.framework.GameTestRunner runner) {
                    probe.done = true;
                    PRESSURE_PROBES.remove(probe);
            }
        });
    }

    private static void naturalPressure(GameTestHelper helper, int relayId, int sensorId) {
        BlockPos relay = new BlockPos(3, 3, 3);
        placeRelay(helper, relayId, Direction.NORTH, Direction.EAST);
        BlockPos source = RELAY.north();
        BlockPos sensor = RELAY.south();
        BlockPos lamp = sensor.south();

        helper.setBlock(source, block("gt6modern:transport/fluid_pipe/26605"));

        MachineBlockEntity sensorBe = placeSensor(helper, sensor, sensorId, Direction.NORTH);
        SensorState state = sensorBe.sensorState();
        while (state.mode() != SensorMode.GREATER) {
            state.cycleMode();
        }
        state.setSetPoint(0);
        state.setAveragingLength(1);

        helper.setBlock(lamp, Blocks.REDSTONE_LAMP);

        boolean kilo = sensorId == 31023;
        SensorMeasurementKind kind = kilo ? SensorMeasurementKind.KILO_GIBBLOMETER : SensorMeasurementKind.GIBBLOMETER;
        SensorReading expected = kilo ? new SensorReading(1, 24_000) : new SensorReading(1201, 24_000_000);

        ServerLevel level = helper.getLevel();
        PressureProbe probe = new PressureProbe(
            level,
            helper.absolutePos(source),
            helper.absolutePos(sensor),
            helper.absolutePos(lamp),
            kind,
            expected
        );

        PRESSURE_PROBES.add(probe);
        registerPressureCleanup(helper, probe);
        helper.runAfterDelay(99, () -> PRESSURE_PROBES.remove(probe));

        helper.startSequence()
        .thenWaitUntil(() -> {
                if (!probe.done) {
                    throw new GameTestAssertException("pressure probe not done");
            }
        })
        .thenExecute(() -> {
                if (probe.failure != null) {
                    throw new GameTestAssertException("pressure probe failed: " + probe.failure);
            }
        })
        .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void forwardedGibblExtenderPost(GameTestHelper helper) {
        naturalPressure(helper, 30255, 31001);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void forwardedKiloBridgePost(GameTestHelper helper) {
        naturalPressure(helper, 30755, 31023);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void pressurePre(ServerTickEvent.Pre event) {
        MinecraftServer server = event.getServer();
        for (PressureProbe p : new ArrayList<>(PRESSURE_PROBES)) {
            if (p.done || p.level.getServer() != server) continue;
            try {
                CatalogTransportBlockEntity pipe = (CatalogTransportBlockEntity) p.level.getBlockEntity(p.pipe);
                MachineBlockEntity sensor = (MachineBlockEntity) p.level.getBlockEntity(p.sensor);

                if (p.phase == 0) {
                    if (!sensor.sensorReading().isPresent()) continue;
                    if (server.getTickCount() % 20 == 0) continue;
                    p.before = sensor.sensorReading();
                    IFluidHandler handler = pipe.fluidHandler(Direction.UP);
                    fillLong(handler, new FluidStack(Fluids.WATER, 600), 600_600L);
                    fillLong(handler, new FluidStack(Fluids.LAVA, 600), 600_600L);
                    p.phase = 1;
                } else if (p.phase == 2) {
                    SensorReading reading = sensor.sensorReading().orElseThrow(() -> new GameTestAssertException("expected sensor reading present"));
                    if (!reading.equals(p.expected)) {
                        throw new GameTestAssertException("expected " + p.expected + " but was " + reading);
                    }
                    if (sensor.sensorRedstoneOn(Direction.SOUTH) != 15) {
                        throw new GameTestAssertException("expected SOUTH redstone 15");
                    }
                    if (sensor.sensorRedstoneOn(Direction.NORTH) != 0) {
                        throw new GameTestAssertException("expected NORTH redstone 0");
                    }
                    if (!p.level.getBlockState(p.lamp).getValue(BlockStateProperties.LIT)) {
                        throw new GameTestAssertException("expected lamp lit");
                    }
                    p.done = true;
                    PRESSURE_PROBES.remove(p);
                }
            } catch (RuntimeException e) {
                p.failure = e;
                p.done = true;
                PRESSURE_PROBES.remove(p);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void pressurePost(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        for (PressureProbe p : new ArrayList<>(PRESSURE_PROBES)) {
            if (p.done || p.level.getServer() != server) continue;
            try {
                CatalogTransportBlockEntity pipe = (CatalogTransportBlockEntity) p.level.getBlockEntity(p.pipe);
                MachineBlockEntity sensor = (MachineBlockEntity) p.level.getBlockEntity(p.sensor);

                if (p.phase == 1) {
                    require(server.getTickCount() % 20 != 0, "post tick must be non20");
                    if (!sensor.sensorReading().equals(p.before)) {
                        throw new GameTestAssertException("ordinary tick committed reading prematurely");
                    }
                    SensorReading raw = pipe.pressureReading().orElseThrow(() -> new GameTestAssertException("missing pressure reading"));
                    if (!raw.equals(new SensorReading(1_201_200L, 24_000_000_000L))) {
                        throw new GameTestAssertException("unexpected raw pressure " + raw);
                    }
                    CompoundTag pipeNBT = pipe.saveWithoutMetadata(p.level.registryAccess());
                    for (int i = 0; i < 3; i++) {
                        SensorReading m = SensorPressureMeasurements.measure(
                            p.kind, p.level, p.sensor, Direction.NORTH);
                        if (!m.equals(p.expected)) {
                            throw new GameTestAssertException("expected " + p.expected + " but was " + m);
                        }
                    }
                    CompoundTag pipeNBT2 = pipe.saveWithoutMetadata(p.level.registryAccess());
                    if (!pipeNBT.equals(pipeNBT2)) {
                        throw new GameTestAssertException("pipe NBT changed during measure");
                    }
                    SensorReading raw2 = pipe.pressureReading().orElseThrow(() -> new GameTestAssertException("missing raw after measure"));
                    if (!raw2.equals(raw)) {
                        throw new GameTestAssertException("raw pressure changed during measure");
                    }
                    p.phase = 2;
                }
            } catch (RuntimeException e) {
                p.failure = e;
                p.done = true;
                PRESSURE_PROBES.remove(p);
            }
        }
    }

}
