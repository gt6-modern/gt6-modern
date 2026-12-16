// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import org.gt6modern.neoforge.gametest.GameTestAssertions;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.Ticket;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.SortedArraySet;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.gametest.framework.GameTestInfo;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.machine.sensor.SensorState;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04PressureSensorGameTests {

    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_pressure_sensor";
    private static final int TIMEOUT = 200;

    private static final BlockPos SENSOR = new BlockPos(3, 2, 3);
    private static final BlockPos PIPE = SENSOR.north();
    private static final BlockPos LAMP = SENSOR.east();

    private static final int SENSOR_ID = 31001;
    private static final int FLUID_PIPE_ID = 26604;
    private static final long PIPE_CHANNEL_CAPACITY = 24_000_000_000L;
    private static final long SENSOR_DIVISOR = 1000L;

    private static final long FILL_AMOUNT = 2_147_484_648L;
    private static final long EXPECTED_RAW = 2_147_484_648L;
    private static final long EXPECTED_SCALED = EXPECTED_RAW / SENSOR_DIVISOR;
    private static final long EXPECTED_MAX_SCALED = PIPE_CHANNEL_CAPACITY / SENSOR_DIVISOR;

    private static BlockState sensorState(int id) {
        return BuiltInRegistries.BLOCK
                .get(ResourceLocation.parse("gt6modern:machine/sensor/" + id))
                .defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH);
    }

    private static BlockState pipeState(int id) {
        return BuiltInRegistries.BLOCK
                .get(ResourceLocation.parse("gt6modern:transport/fluid_pipe/" + id))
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

    private static MachineBlockEntity machine(GameTestHelper helper, BlockPos pos) {
        MachineBlockEntity be = (MachineBlockEntity) helper.getBlockEntity(pos);
        if (be == null) {
            throw new GameTestAssertException("Expected MachineBlockEntity at " + pos);
        }
        return be;
    }

    private static CatalogTransportBlockEntity transport(GameTestHelper helper, BlockPos pos) {
        CatalogTransportBlockEntity be = (CatalogTransportBlockEntity) helper.getBlockEntity(pos);
        if (be == null) {
            throw new GameTestAssertException("Expected CatalogTransportBlockEntity at " + pos);
        }
        return be;
    }

    private static IFluidHandler pipeHandler(GameTestHelper helper, BlockPos pipePos) {
        IFluidHandler handler = helper.getLevel().getCapability(
                Capabilities.FluidHandler.BLOCK, helper.absolutePos(pipePos), Direction.UP);
        if (handler == null) {
            throw new GameTestAssertException("Expected IFluidHandler at " + pipePos);
        }
        return handler;
    }

    private static void assertPipeDefinition(CatalogTransportBlockEntity pipe) {
        int channels = pipe.definition().channelCount();
        long capacity = pipe.definition().capacity();
        if (channels != 1) {
            throw new GameTestAssertException("Expected 1 channel but got " + channels);
        }
        if (capacity != PIPE_CHANNEL_CAPACITY) {
            throw new GameTestAssertException(
                    "Expected capacity " + PIPE_CHANNEL_CAPACITY + " but got " + capacity);
        }
    }

    private static void assertRaw(CatalogTransportBlockEntity pipe, long value, long max) {
        SensorReading r = pipe.pressureReading()
                .orElseThrow(() -> new GameTestAssertException("Pressure reading missing on fluid pipe"));
        if (r.value() != value || r.max() != max) {
            throw new GameTestAssertException("Expected raw (" + value + "," + max + ") but got " + r);
        }
    }

    private static boolean lampLit(GameTestHelper helper, BlockPos pos) {
        BlockState state = helper.getBlockState(pos);
        if (!state.hasProperty(BlockStateProperties.LIT)) {
            throw new GameTestAssertException("Expected LIT property at " + pos);
        }
        return state.getValue(BlockStateProperties.LIT);
    }

    // Provenance: B04WeightSensorGameTests.assertSixFaces (sensor lifecycle).
    private static void assertSixFaces(GameTestHelper helper, MachineBlockEntity be, long value) {
        BlockPos absolute = helper.absolutePos(SENSOR);
        SensorState state = be.sensorState();
        int on = value > state.setPoint() ? 15 : 0;
        BlockState sensorBlock = be.getBlockState();
        for (Direction physicalFace : Direction.values()) {
            int faceSignal = physicalFace == be.sensorInputFacing() ? 0 : on;
            if (be.sensorRedstoneOn(physicalFace) != faceSignal) {
                throw new GameTestAssertException(
                        "sensorRedstoneOn(" + physicalFace + ") must be " + faceSignal);
            }
            if (sensorBlock.getSignal(helper.getLevel(), absolute, physicalFace.getOpposite()) != faceSignal) {
                throw new GameTestAssertException(
                        "getSignal(" + physicalFace.getOpposite() + ") must be " + faceSignal);
            }
        }
    }

    // Provenance: B04CatalogFluidPipeGameTests.fillLong.
    private static void fillLong(IFluidHandler handler, FluidStack identity, long amount) {
        long remaining = amount;
        while (remaining > 0) {
            int n = (int) Math.min((long) Integer.MAX_VALUE, remaining);
            int filled = handler.fill(identity.copyWithAmount(n), IFluidHandler.FluidAction.EXECUTE);
            if (filled != n) {
                throw new IllegalStateException("fill expected " + n + " but got " + filled);
            }
            remaining -= n;
        }
    }

    private static FluidStack water() {
        return new FluidStack(Fluids.WATER, 1);
    }

    private static void assertDrained(FluidStack drained, long expectedAmount) {
        if (drained.getAmount() != (int) expectedAmount) {
            throw new GameTestAssertException(
                    "Drain expected " + expectedAmount + " but got " + drained.getAmount());
        }
        if (!FluidStack.isSameFluidSameComponents(drained, water())) {
            throw new GameTestAssertException("Drained fluid mismatch: " + drained);
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void gibblSingle(GameTestHelper helper) {
        placeSensor(helper, SENSOR, SENSOR_ID);
        MachineBlockEntity sensor = machine(helper, SENSOR);

        SensorState sensorState = sensor.sensorState();
        while (sensorState.mode() != SensorMode.GREATER) {
            sensorState.cycleMode();
        }
        sensorState.setSetPoint(0);
        sensorState.setAveragingLength(1);

        helper.setBlock(PIPE, pipeState(FLUID_PIPE_ID));
        helper.setBlock(LAMP, Blocks.REDSTONE_LAMP.defaultBlockState());
        CatalogTransportBlockEntity pipe = transport(helper, PIPE);

        assertPipeDefinition(pipe);

        if (!sensor.sensorMeasurementSupported()) {
            throw new GameTestAssertException("Expected sensorMeasurementSupported() true");
        }
        if (sensor.sensorReading().isPresent()) {
            throw new GameTestAssertException("Expected sensor reading empty initially");
        }
        assertRaw(pipe, 0L, PIPE_CHANNEL_CAPACITY);

        IFluidHandler handler = pipeHandler(helper, PIPE);
        fillLong(handler, water(), FILL_AMOUNT);

        if (lampLit(helper, LAMP)) {
            throw new GameTestAssertException("Expected lamp off initially");
        }

        helper.startSequence()
                .thenWaitUntil(() -> {
                    if (sensor.observedServerTicks() <= 0) {
                        throw new GameTestAssertException("Awaiting observed server ticks");
                    }
                    Optional<SensorReading> reading = sensor.sensorReading();
                    if (reading.isEmpty()) {
                        throw new GameTestAssertException("Awaiting sensor reading");
                    }
                    SensorReading r = reading.get();
                    if (r.value() != EXPECTED_SCALED || r.max() != EXPECTED_MAX_SCALED) {
                        throw new GameTestAssertException("Awaiting (" + EXPECTED_SCALED + "," + EXPECTED_MAX_SCALED + ") but got " + r);
                    }
                    if (!lampLit(helper, LAMP)) {
                        throw new GameTestAssertException("Awaiting lamp LIT after pressure");
                    }
                })
                .thenExecute(() -> {
                    SensorState state = sensor.sensorState();
                    if (state.currentValue() != EXPECTED_SCALED) {
                        throw new GameTestAssertException("currentValue expected " + EXPECTED_SCALED + " got " + state.currentValue());
                    }
                    if (state.currentMax() != EXPECTED_MAX_SCALED) {
                        throw new GameTestAssertException("currentMax expected " + EXPECTED_MAX_SCALED + " got " + state.currentMax());
                    }
                    if (state.displayed() != 0) {
                        throw new GameTestAssertException("displayed expected 0 got " + state.displayed());
                    }
                    if (!lampLit(helper, LAMP)) {
                        throw new GameTestAssertException("Expected lamp LIT after pressure");
                    }
                    assertRaw(pipe, EXPECTED_RAW, PIPE_CHANNEL_CAPACITY);
                    assertSixFaces(helper, sensor, EXPECTED_SCALED);
                })
                .thenExecute(() -> {
                    FluidStack first = handler.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
                    assertDrained(first, Integer.MAX_VALUE);
                    FluidStack second = handler.drain(1001, IFluidHandler.FluidAction.EXECUTE);
                    assertDrained(second, 1001);
                    assertRaw(pipe, 0L, PIPE_CHANNEL_CAPACITY);
                })
                .thenWaitUntil(() -> {
                    Optional<SensorReading> reading = sensor.sensorReading();
                    if (reading.isEmpty()) {
                        throw new GameTestAssertException("Awaiting post-drain reading");
                    }
                    SensorReading r = reading.get();
                    if (r.value() != 0L || r.max() != EXPECTED_MAX_SCALED) {
                        throw new GameTestAssertException(
                                "Awaiting post-drain reading (0," + EXPECTED_MAX_SCALED + ") but got " + r);
                    }
                    if (lampLit(helper, LAMP)) {
                        throw new GameTestAssertException("Awaiting lamp off after drain");
                    }
                })
                .thenExecute(() -> {
                    SensorState state = sensor.sensorState();
                    if (state.currentValue() != 0L) {
                        throw new GameTestAssertException("currentValue expected 0 got " + state.currentValue());
                    }
                    if (state.currentMax() != EXPECTED_MAX_SCALED) {
                        throw new GameTestAssertException("currentMax expected " + EXPECTED_MAX_SCALED + " got " + state.currentMax());
                    }
                    if (state.displayed() != 0) {
                        throw new GameTestAssertException("displayed expected 0 got " + state.displayed());
                    }
                    assertSixFaces(helper, sensor, 0L);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void gibblQuadruple(GameTestHelper helper) {
        runPressureVariant(helper, 31001, 26605, 4, 6_000_000_000L, 1000L, 600L, true, Direction.NORTH);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void gibblNonuple(GameTestHelper helper) {
        runPressureVariant(helper, 31001, 26606, 9, 2_000_000_000L, 1000L, 600L, true, Direction.UP);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void kiloGibblSingle(GameTestHelper helper) {
        runPressureVariant(
                helper, 31023, 26604, 1, 24_000_000_000L, 1_000_000L, 2_147_484_648L, false, Direction.NORTH);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void kiloGibblQuadruple(GameTestHelper helper) {
        runPressureVariant(helper, 31023, 26605, 4, 6_000_000_000L, 1_000_000L, 600_000L, true, Direction.NORTH);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void kiloGibblNonuple(GameTestHelper helper) {
        runPressureVariant(helper, 31023, 26606, 9, 2_000_000_000L, 1_000_000L, 600_000L, true, Direction.UP);
    }
    private static void runPressureVariant(
            GameTestHelper helper,
            int sensorId,
            int pipeId,
            int channels,
            long perChannelCapacity,
            long divisor,
            long amountPerFluid,
            boolean mixed,
            Direction inputFacing) {
        long rawTotal = mixed ? 2L * amountPerFluid : amountPerFluid;
        long rawMax = (long) channels * perChannelCapacity;
        long expectedScaled = rawTotal / divisor;
        long expectedMax = rawMax / divisor;

        placeSensor(helper, SENSOR, sensorId);
        MachineBlockEntity sensor = machine(helper, SENSOR);

        SensorState sensorState = sensor.sensorState();
        while (sensorState.mode() != SensorMode.GREATER) {
            sensorState.cycleMode();
        }
        sensorState.setSetPoint(0);
        sensorState.setAveragingLength(1);
        sensor.setSensorFacings(Direction.SOUTH, inputFacing);

        BlockPos pipePos = SENSOR.relative(inputFacing);
        helper.setBlock(pipePos, pipeState(pipeId));
        helper.setBlock(LAMP, Blocks.REDSTONE_LAMP.defaultBlockState());
        CatalogTransportBlockEntity pipe = transport(helper, pipePos);

        if (pipe.definition().channelCount() != channels) {
            throw new GameTestAssertException(
                    "Expected " + channels + " channels but got " + pipe.definition().channelCount());
        }
        if (pipe.definition().capacity() != perChannelCapacity) {
            throw new GameTestAssertException(
                    "Expected per-channel capacity " + perChannelCapacity + " but got " + pipe.definition().capacity());
        }

        IFluidHandler handler = pipeHandler(helper, pipePos);
        if (handler.getTanks() != channels) {
            throw new GameTestAssertException(
                    "Expected " + channels + " tanks but got " + handler.getTanks());
        }

        if (!sensor.sensorMeasurementSupported()) {
            throw new GameTestAssertException("Expected sensorMeasurementSupported() true");
        }
        if (sensor.sensorReading().isPresent()) {
            throw new GameTestAssertException("Expected sensor reading empty initially");
        }
        assertRaw(pipe, 0L, rawMax);
        if (lampLit(helper, LAMP)) {
            throw new GameTestAssertException("Expected lamp unlit initially");
        }
        for (int tank = 0; tank < channels; tank++) {
            if (!handler.getFluidInTank(tank).isEmpty()) {
                throw new GameTestAssertException("Expected empty tank " + tank);
            }
        }

        if (mixed) {
            fillLong(handler, water(), amountPerFluid);
            fillLong(handler, new FluidStack(Fluids.LAVA, 1), amountPerFluid);
            for (int tank = 0; tank < channels; tank++) {
                FluidStack inTank = handler.getFluidInTank(tank);
                if (tank == 0) {
                    if (inTank.getAmount() != (int) amountPerFluid
                            || !FluidStack.isSameFluidSameComponents(inTank, water())) {
                        throw new GameTestAssertException(
                                "Tank 0 expected water " + amountPerFluid + " but got " + inTank);
                    }
                } else if (tank == 1) {
                    if (inTank.getAmount() != (int) amountPerFluid
                            || !FluidStack.isSameFluidSameComponents(
                                    inTank, new FluidStack(Fluids.LAVA, 1))) {
                        throw new GameTestAssertException(
                                "Tank 1 expected lava " + amountPerFluid + " but got " + inTank);
                    }
                } else if (!inTank.isEmpty()) {
                    throw new GameTestAssertException("Expected empty tank " + tank);
                }
            }
        } else {
            fillLong(handler, water(), amountPerFluid);
            FluidStack inTank0 = handler.getFluidInTank(0);
            if (inTank0.getAmount() != Integer.MAX_VALUE
                    || !FluidStack.isSameFluidSameComponents(inTank0, water())) {
                throw new GameTestAssertException("Expected water in tank 0 clamped to Integer.MAX_VALUE");
            }
        }

        helper.startSequence()
                .thenWaitUntil(() -> {
                    if (sensor.observedServerTicks() <= 0) {
                        throw new GameTestAssertException("Awaiting observed server ticks");
                    }
                    Optional<SensorReading> reading = sensor.sensorReading();
                    if (reading.isEmpty()) {
                        throw new GameTestAssertException("Awaiting sensor reading");
                    }
                    SensorReading r = reading.get();
                    if (r.value() != expectedScaled || r.max() != expectedMax) {
                        throw new GameTestAssertException(
                                "Awaiting (" + expectedScaled + "," + expectedMax + ") but got " + r);
                    }
                    if (!lampLit(helper, LAMP)) {
                        throw new GameTestAssertException("Awaiting lamp LIT after pressure");
                    }
                })
                .thenExecute(() -> {
                    SensorState state = sensor.sensorState();
                    if (state.currentValue() != expectedScaled) {
                        throw new GameTestAssertException(
                                "currentValue expected " + expectedScaled + " got " + state.currentValue());
                    }
                    if (state.currentMax() != expectedMax) {
                        throw new GameTestAssertException(
                                "currentMax expected " + expectedMax + " got " + state.currentMax());
                    }
                    if (state.displayed() != 0) {
                        throw new GameTestAssertException("displayed expected 0 got " + state.displayed());
                    }
                    assertRaw(pipe, rawTotal, rawMax);
                    assertSixFaces(helper, sensor, expectedScaled);
                })
                .thenExecute(() -> {
                    if (mixed) {
                        FluidStack waterDrain = handler.drain(
                                new FluidStack(Fluids.WATER, (int) amountPerFluid),
                                IFluidHandler.FluidAction.EXECUTE);
                        if (waterDrain.getAmount() != (int) amountPerFluid
                                || !FluidStack.isSameFluidSameComponents(waterDrain, water())) {
                            throw new GameTestAssertException("Water drain mismatch: " + waterDrain);
                        }
                        FluidStack lavaDrain = handler.drain(
                                new FluidStack(Fluids.LAVA, (int) amountPerFluid),
                                IFluidHandler.FluidAction.EXECUTE);
                        if (lavaDrain.getAmount() != (int) amountPerFluid
                                || !FluidStack.isSameFluidSameComponents(
                                        lavaDrain, new FluidStack(Fluids.LAVA, 1))) {
                            throw new GameTestAssertException("Lava drain mismatch: " + lavaDrain);
                        }
                    } else {
                        FluidStack first = handler.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
                        assertDrained(first, Integer.MAX_VALUE);
                        FluidStack second = handler.drain(1001, IFluidHandler.FluidAction.EXECUTE);
                        assertDrained(second, 1001);
                    }
                    assertRaw(pipe, 0L, rawMax);
                    for (int tank = 0; tank < channels; tank++) {
                        if (!handler.getFluidInTank(tank).isEmpty()) {
                            throw new GameTestAssertException("Expected empty tank " + tank + " after drain");
                        }
                    }
                })
                .thenWaitUntil(() -> {
                    Optional<SensorReading> reading = sensor.sensorReading();
                    if (reading.isEmpty()) {
                        throw new GameTestAssertException("Awaiting post-drain reading");
                    }
                    SensorReading r = reading.get();
                    if (r.value() != 0L || r.max() != expectedMax) {
                        throw new GameTestAssertException(
                                "Awaiting post-drain reading (0," + expectedMax + ") but got " + r);
                    }
                    if (lampLit(helper, LAMP)) {
                        throw new GameTestAssertException("Awaiting lamp off after drain");
                    }
                })
                .thenExecute(() -> {
                    SensorState state = sensor.sensorState();
                    if (state.currentValue() != 0L) {
                        throw new GameTestAssertException("currentValue expected 0 got " + state.currentValue());
                    }
                    if (state.currentMax() != expectedMax) {
                        throw new GameTestAssertException(
                                "currentMax expected " + expectedMax + " got " + state.currentMax());
                    }
                    if (state.displayed() != 0) {
                        throw new GameTestAssertException("displayed expected 0 got " + state.displayed());
                    }
                    assertSixFaces(helper, sensor, 0L);
                })
                .thenSucceed();
    }
    // Provenance: B04PressureSensorGameTests.gibblSingle + lifecycle fixture cleanup pattern.
    private static net.minecraft.nbt.CompoundTag pressureFlowSourceTag(
            org.gt6modern.neoforge.transport.CatalogTransportBlockEntity pipe,
            net.minecraft.server.level.ServerLevel level) {
        return pipe.saveWithoutMetadata(level.registryAccess());
    }

    private static void pressureFlowAssertPipeTag(
            net.minecraft.nbt.CompoundTag tag, long expectedAmount, boolean requireReceivedMask) {
        if (!tag.contains("gt6modern_catalog_fluid_pipe", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            throw new GameTestAssertException("fluid pipe compound missing");
        }
        net.minecraft.nbt.CompoundTag payload = tag.getCompound("gt6modern_catalog_fluid_pipe");
        if (!payload.contains("last_flow_game_time", net.minecraft.nbt.Tag.TAG_LONG)) {
            throw new GameTestAssertException("last_flow_game_time missing");
        }
        if (!payload.contains("channels", net.minecraft.nbt.Tag.TAG_LIST)) {
            throw new GameTestAssertException("channels missing");
        }
        net.minecraft.nbt.ListTag channels =
                payload.getList("channels", net.minecraft.nbt.Tag.TAG_COMPOUND);
        if (channels.isEmpty()) {
            throw new GameTestAssertException("channels empty");
        }
        long total = 0L;
        int mask = 0;
        for (int i = 0; i < channels.size(); i++) {
            net.minecraft.nbt.CompoundTag entry = channels.getCompound(i);
            if (!entry.contains("received_from", net.minecraft.nbt.Tag.TAG_INT)) {
                throw new GameTestAssertException("received_from missing");
            }
            if (!entry.contains("tank", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
                throw new GameTestAssertException("tank missing");
            }
            net.minecraft.nbt.CompoundTag tankTag = entry.getCompound("tank");
            if (!tankTag.contains("amount_mb", net.minecraft.nbt.Tag.TAG_LONG)) {
                throw new GameTestAssertException("amount_mb missing");
            }
            total = Math.addExact(total, tankTag.getLong("amount_mb"));
            mask |= entry.getInt("received_from");
        }
        if (total != expectedAmount) {
            throw new GameTestAssertException(
                    "source amount_mb expected " + expectedAmount + " got " + total);
        }
        if (requireReceivedMask && (mask & (1 << net.minecraft.core.Direction.UP.get3DDataValue())) == 0) {
            throw new GameTestAssertException("source received_from missing UP bit after fill");
        }
    }

    /**
     * Repeated pure reads of the same source at the same phase. Asserts that
     * the raw pressureReading, SensorPressureMeasurements.measure and
     * measureSource all agree on the raw amount, and that the whole
     * saveWithoutMetadata tag equals the baseline across iterations.
     */
    private static void pressureFlowPureRead(
            net.minecraft.server.level.ServerLevel level,
            org.gt6modern.neoforge.transport.CatalogTransportBlockEntity source,
            net.minecraft.core.BlockPos sensorPos,
            org.gt6modern.neoforge.machine.MachineBlockEntity sensor,
            long expectedRaw,
            boolean requireReceivedMask) {
        long expectedScaled = expectedRaw / SENSOR_DIVISOR;
        long expectedMaxScaled = PIPE_CHANNEL_CAPACITY / SENSOR_DIVISOR;
        net.minecraft.nbt.CompoundTag firstTag = pressureFlowSourceTag(source, level);
        pressureFlowAssertPipeTag(firstTag, expectedRaw, requireReceivedMask);
        for (int i = 0; i < 4; i++) {
            org.gt6modern.core.machine.sensor.SensorReading raw = source.pressureReading()
                    .orElseThrow(() -> new GameTestAssertException(
                            "source raw pressure missing during pure read"));
            if (raw.value() != expectedRaw || raw.max() != PIPE_CHANNEL_CAPACITY) {
                throw new GameTestAssertException(
                        "source raw expected (" + expectedRaw + "," + PIPE_CHANNEL_CAPACITY + ") got " + raw);
            }
            org.gt6modern.core.machine.sensor.SensorReading byPos =
                    org.gt6modern.neoforge.machine.SensorPressureMeasurements.measure(
                            org.gt6modern.core.machine.sensor.SensorMeasurementKind.GIBBLOMETER,
                            level, sensorPos, net.minecraft.core.Direction.NORTH);
            if (byPos.value() != expectedScaled || byPos.max() != expectedMaxScaled) {
                throw new GameTestAssertException(
                        "measure expected (" + expectedScaled + "," + expectedMaxScaled + ") got " + byPos);
            }
            org.gt6modern.core.machine.sensor.SensorReading bySource =
                    org.gt6modern.neoforge.machine.SensorPressureMeasurements.measureSource(
                            org.gt6modern.core.machine.sensor.SensorMeasurementKind.GIBBLOMETER, source);
            if (bySource.value() != expectedScaled || bySource.max() != expectedMaxScaled) {
                throw new GameTestAssertException(
                        "measureSource expected (" + expectedScaled + "," + expectedMaxScaled + ") got " + bySource);
            }
            net.minecraft.nbt.CompoundTag tag = pressureFlowSourceTag(source, level);
            pressureFlowAssertPipeTag(tag, expectedRaw, requireReceivedMask);
            if (!firstTag.equals(tag)) {
                throw new GameTestAssertException("source NBT drifted across repeated reads");
            }
            if (sensor.observedServerTicks() <= 0L) {
                throw new GameTestAssertException("sensor observedServerTicks regressed");
            }
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void pressureTransferPostAndReadPurity(GameTestHelper helper) {
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        net.minecraft.core.BlockPos sourcePos = new net.minecraft.core.BlockPos(104004, 200, 104004);
        net.minecraft.core.BlockPos sinkPos = sourcePos.east();
        net.minecraft.core.BlockPos sensorPos = sourcePos.south();
        int cx = sourcePos.getX() >> 4;
        int cz = sourcePos.getZ() >> 4;
        long chunkKey = net.minecraft.world.level.ChunkPos.asLong(cx, cz);

        if (level.getForcedChunks().contains(chunkKey)) {
            throw new GameTestAssertException("pressure fixture chunk already force-loaded");
        }
        net.minecraft.core.BlockPos[] fixture = {sourcePos, sinkPos, sensorPos};
        for (net.minecraft.core.BlockPos pos : fixture) {
            if (!level.getBlockState(pos).isAir()) {
                throw new GameTestAssertException("pressure fixture would overwrite non-air at " + pos);
            }
        }

        final PressureFlowProbe[] probeRef = new PressureFlowProbe[1];
        final boolean[] cleaned = {false};
        Runnable cleanup = () -> {
            if (cleaned[0]) {
                return;
            }
            cleaned[0] = true;
            PressureFlowProbe probe = probeRef[0];
            try {
                if (probe != null) {
                    net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(probe);
                }
                for (net.minecraft.core.BlockPos pos : fixture) {
                    level.setBlockAndUpdate(pos,
                            net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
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
                throw new GameTestAssertException("pressure force ticket not registered");
            }
            level.setBlock(sourcePos, pipeState(FLUID_PIPE_ID), 3);
            level.setBlock(sinkPos, pipeState(FLUID_PIPE_ID), 3);
            level.setBlock(sensorPos, sensorState(SENSOR_ID), 3);
            if (!(level.getBlockEntity(sourcePos) instanceof org.gt6modern.neoforge.transport.CatalogTransportBlockEntity sourceBe)) {
                throw new GameTestAssertException("no source pipe block entity after placement");
            }
            if (!(level.getBlockEntity(sinkPos) instanceof org.gt6modern.neoforge.transport.CatalogTransportBlockEntity sinkBe)) {
                throw new GameTestAssertException("no sink pipe block entity after placement");
            }
            if (sourceBe.definition().channelCount() != 1
                    || sourceBe.definition().channelCount() != sinkBe.definition().channelCount()) {
                throw new GameTestAssertException("fluid pipe channel count unexpected");
            }
            if (!(level.getBlockEntity(sensorPos) instanceof org.gt6modern.neoforge.machine.MachineBlockEntity sensorBe)) {
                throw new GameTestAssertException("no sensor block entity after placement");
            }
            sensorBe.setSensorFacings(net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.NORTH);
            org.gt6modern.core.machine.sensor.SensorState sensorState = sensorBe.sensorState();
            while (sensorState.mode() != org.gt6modern.core.machine.sensor.SensorMode.GREATER) {
                sensorState.cycleMode();
            }
            sensorState.setSetPoint(0);
            sensorState.setAveragingLength(1);

            PressureFlowProbe probe = new PressureFlowProbe(level, sourcePos, sinkPos, sensorPos);
            probeRef[0] = probe;
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(probe);
        } catch (RuntimeException e) {
            cleanup.run();
            throw e;
        }

        helper.startSequence()
                .thenWaitUntil(() -> {
                    if (!probeRef[0].done) {
                        throw new GameTestAssertException("waiting for pressure probe completion");
                    }
                })
                .thenExecute(() -> {
                    if (probeRef[0].failure != null) {
                        throw new GameTestAssertException("pressure probe failed: " + probeRef[0].failure);
                    }
                })
                .thenSucceed();
    }

    public static final class PressureFlowProbe {
        private final net.minecraft.server.level.ServerLevel level;
        private final net.minecraft.core.BlockPos sourcePos;
        private final net.minecraft.core.BlockPos sinkPos;
        private final net.minecraft.core.BlockPos sensorPos;

        private int phase;
        private boolean startupPreSeen;
        boolean done;
        RuntimeException failure;

        private org.gt6modern.core.machine.sensor.SensorReading preTickReading;
        private long preTickObservedTicks = -1L;
        private long preTickFlowGameTime = Long.MIN_VALUE;

        PressureFlowProbe(net.minecraft.server.level.ServerLevel level,
                          net.minecraft.core.BlockPos sourcePos,
                          net.minecraft.core.BlockPos sinkPos,
                          net.minecraft.core.BlockPos sensorPos) {
            this.level = level;
            this.sourcePos = sourcePos;
            this.sinkPos = sinkPos;
            this.sensorPos = sensorPos;
        }

        private void fail(RuntimeException ex) {
            if (failure == null) {
                failure = ex;
            }
            done = true;
        }

        private org.gt6modern.neoforge.transport.CatalogTransportBlockEntity pressureFlowPipe(
                net.minecraft.core.BlockPos pos, String label) {
            net.minecraft.world.level.block.entity.BlockEntity be = level.getBlockEntity(pos);
            if (!(be instanceof org.gt6modern.neoforge.transport.CatalogTransportBlockEntity pipe)) {
                throw new GameTestAssertException("pressure probe " + label + " pipe missing");
            }
            return pipe;
        }

        private org.gt6modern.neoforge.machine.MachineBlockEntity pressureFlowSensor() {
            net.minecraft.world.level.block.entity.BlockEntity be = level.getBlockEntity(sensorPos);
            if (!(be instanceof org.gt6modern.neoforge.machine.MachineBlockEntity sensor)) {
                throw new GameTestAssertException("pressure probe sensor missing");
            }
            return sensor;
        }

        private long pressureFlowRaw(
                org.gt6modern.neoforge.transport.CatalogTransportBlockEntity pipe) {
            return pipe.pressureReading()
                    .orElseThrow(() -> new GameTestAssertException("pressure probe raw reading missing"))
                    .value();
        }

        @net.neoforged.bus.api.SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
        public void onPre(net.neoforged.neoforge.event.tick.ServerTickEvent.Pre event) {
            if (done || event.getServer() != level.getServer()) {
                return;
            }
            try {
                switch (phase) {
                    case 0 -> pressureFlowPhase0Arm();
                    case 1 -> {
                    }
                    case 2 -> pressureFlowPhase2Pre();
                    case 3 -> {
                    }
                    case 4 -> pressureFlowPhase4Pre();
                    default -> fail(new GameTestAssertException(
                            "unexpected pressure probe phase " + phase));
                }
            } catch (RuntimeException ex) {
                fail(ex);
            }
        }

        private void pressureFlowPhase0Arm() {
            int cx = sourcePos.getX() >> 4;
            int cz = sourcePos.getZ() >> 4;
            long chunkKey = net.minecraft.world.level.ChunkPos.asLong(cx, cz);
            if (!startupPreSeen) {
                startupPreSeen = true;
                return;
            }
            if (!level.getChunkSource().isPositionTicking(chunkKey)) {
                return;
            }
            org.gt6modern.neoforge.machine.MachineBlockEntity sensor = pressureFlowSensor();
            if (sensor.observedServerTicks() <= 0L) {
                return;
            }
            org.gt6modern.core.machine.sensor.SensorReading reading = sensor.sensorReading().orElse(null);
            if (reading == null || reading.value() != 0L) {
                return;
            }
            long expectedMax = PIPE_CHANNEL_CAPACITY / SENSOR_DIVISOR;
            if (reading.max() != expectedMax) {
                throw new GameTestAssertException(
                        "sensor max expected " + expectedMax + " got " + reading.max());
            }
            org.gt6modern.neoforge.transport.CatalogTransportBlockEntity source =
                    pressureFlowPipe(sourcePos, "source");
            org.gt6modern.neoforge.transport.CatalogTransportBlockEntity sink =
                    pressureFlowPipe(sinkPos, "sink");
            net.neoforged.neoforge.fluids.capability.IFluidHandler upHandler =
                    level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                            sourcePos, net.minecraft.core.Direction.UP);
            if (upHandler == null) {
                throw new GameTestAssertException("missing UP fluid capability on source");
            }
            int filled = upHandler.fill(new net.neoforged.neoforge.fluids.FluidStack(
                            net.minecraft.world.level.material.Fluids.WATER, 8000),
                    net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            if (filled != 8000) {
                throw new GameTestAssertException("source UP fill expected 8000 got " + filled);
            }
            pressureFlowPureRead(level, source, sensorPos, sensor, 8000L, true);
            if (pressureFlowRaw(sink) != 0L) {
                throw new GameTestAssertException("sink raw not zero before native ticks");
            }
            preTickReading = sensor.sensorReading().orElse(null);
            preTickObservedTicks = sensor.observedServerTicks();
            preTickFlowGameTime = pressureFlowSourceTag(source, level)
                    .getCompound("gt6modern_catalog_fluid_pipe")
                    .getLong("last_flow_game_time");
            phase = 1;
        }

        private void pressureFlowPhase2Pre() {
            org.gt6modern.neoforge.machine.MachineBlockEntity sensor = pressureFlowSensor();
            org.gt6modern.core.machine.sensor.SensorReading commitReading =
                    sensor.sensorReading().orElse(null);
            long expectedMax = PIPE_CHANNEL_CAPACITY / SENSOR_DIVISOR;
            if (commitReading == null || commitReading.value() != 4L
                    || commitReading.max() != expectedMax) {
                throw new GameTestAssertException(
                        "post-transfer sensor reading expected (4," + expectedMax + ") got "
                                + commitReading);
            }
            if (sensor.sensorState().currentValue() != 4L
                    || sensor.sensorState().currentMax() != 24000000L) {
                throw new GameTestAssertException(
                        "post-transfer currentValue expected 4/24000000 got "
                                + sensor.sensorState().currentValue() + "/"
                                + sensor.sensorState().currentMax());
            }
            if (sensor.observedServerTicks() <= preTickObservedTicks) {
                throw new GameTestAssertException(
                        "observedServerTicks did not progress after native flow commit");
            }
            if (sensor.sensorState().averagingLength() != 1) {
                throw new GameTestAssertException(
                        "averaging length expected 1 got " + sensor.sensorState().averagingLength());
            }
            org.gt6modern.neoforge.transport.CatalogTransportBlockEntity source =
                    pressureFlowPipe(sourcePos, "source");
            if (pressureFlowRaw(source) != 4000L) {
                throw new GameTestAssertException(
                        "source raw expected 4000 got " + pressureFlowRaw(source));
            }
            pressureFlowPureRead(level, source, sensorPos, sensor, 4000L, false);
            org.gt6modern.neoforge.transport.CatalogTransportBlockEntity sink =
                    pressureFlowPipe(sinkPos, "sink");
            net.neoforged.neoforge.fluids.capability.IFluidHandler sinkUp =
                    level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                            sinkPos, net.minecraft.core.Direction.UP);
            if (sinkUp == null) {
                throw new GameTestAssertException("missing UP fluid capability on sink");
            }
            net.neoforged.neoforge.fluids.FluidStack drained = sinkUp.drain(
                    new net.neoforged.neoforge.fluids.FluidStack(
                            net.minecraft.world.level.material.Fluids.WATER, 4000),
                    net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            if (drained.getAmount() != 4000) {
                throw new GameTestAssertException("sink drain expected 4000 got " + drained.getAmount());
            }
            if (!net.neoforged.neoforge.fluids.FluidStack.isSameFluidSameComponents(drained,
                    new net.neoforged.neoforge.fluids.FluidStack(
                            net.minecraft.world.level.material.Fluids.WATER, 1))) {
                throw new GameTestAssertException("sink drain fluid mismatch: " + drained);
            }
            if (pressureFlowRaw(sink) != 0L) {
                throw new GameTestAssertException(
                        "sink raw expected 0 after drain got " + pressureFlowRaw(sink));
            }
            pressureFlowPureRead(level, source, sensorPos, sensor, 4000L, false);
            preTickReading = sensor.sensorReading().orElse(null);
            preTickObservedTicks = sensor.observedServerTicks();
            preTickFlowGameTime = pressureFlowSourceTag(source, level)
                    .getCompound("gt6modern_catalog_fluid_pipe")
                    .getLong("last_flow_game_time");
            phase = 3;
        }

        private void pressureFlowPhase4Pre() {
            org.gt6modern.neoforge.machine.MachineBlockEntity sensor = pressureFlowSensor();
            org.gt6modern.core.machine.sensor.SensorReading reading = sensor.sensorReading().orElse(null);
            long expectedMax = PIPE_CHANNEL_CAPACITY / SENSOR_DIVISOR;
            if (reading == null || reading.value() != 2L || reading.max() != expectedMax) {
                throw new GameTestAssertException(
                        "final sensor reading expected (2," + expectedMax + ") got " + reading);
            }
            if (sensor.sensorState().currentValue() != 2L
                    || sensor.sensorState().currentMax() != 24000000L) {
                throw new GameTestAssertException(
                        "final currentValue expected 2/24000000 got "
                                + sensor.sensorState().currentValue() + "/"
                                + sensor.sensorState().currentMax());
            }
            org.gt6modern.neoforge.transport.CatalogTransportBlockEntity source =
                    pressureFlowPipe(sourcePos, "source");
            org.gt6modern.neoforge.transport.CatalogTransportBlockEntity sink =
                    pressureFlowPipe(sinkPos, "sink");
            if (pressureFlowRaw(source) != 2000L || pressureFlowRaw(sink) != 2000L) {
                throw new GameTestAssertException("final expected source2000 sink2000 got source"
                        + pressureFlowRaw(source) + " sink" + pressureFlowRaw(sink));
            }
            done = true;
        }

        @net.neoforged.bus.api.SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.NORMAL)
        public void onPost(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
            if (done || event.getServer() != level.getServer()) {
                return;
            }
            try {
                if (!startupPreSeen || phase == 0) {
                    return;
                }
                switch (phase) {
                    case 1 -> pressureFlowPhase1Post();
                    case 3 -> pressureFlowPhase3Post();
                    default -> {
                    }
                }
            } catch (RuntimeException ex) {
                fail(ex);
            }
        }

        private void pressureFlowPhase1Post() {
            org.gt6modern.neoforge.transport.CatalogTransportBlockEntity source =
                    pressureFlowPipe(sourcePos, "source");
            org.gt6modern.neoforge.transport.CatalogTransportBlockEntity sink =
                    pressureFlowPipe(sinkPos, "sink");
            org.gt6modern.neoforge.machine.MachineBlockEntity sensor = pressureFlowSensor();
            long sourceRaw = pressureFlowRaw(source);
            long sinkRaw = pressureFlowRaw(sink);
            if (sourceRaw != 4000L || sinkRaw != 4000L) {
                throw new GameTestAssertException("expected source4000 sink4000 got source"
                        + sourceRaw + " sink" + sinkRaw);
            }
            org.gt6modern.core.machine.sensor.SensorReading now = sensor.sensorReading().orElse(null);
            if (now == null || !now.equals(preTickReading)) {
                throw new GameTestAssertException(
                        "sensor reading changed at Post NORMAL before commit: " + now);
            }
            if (sensor.observedServerTicks() <= preTickObservedTicks) {
                throw new GameTestAssertException(
                        "observedServerTicks did not progress at Post NORMAL");
            }
            long flowAfter = pressureFlowSourceTag(source, level)
                    .getCompound("gt6modern_catalog_fluid_pipe")
                    .getLong("last_flow_game_time");
            if (flowAfter <= preTickFlowGameTime) {
                throw new GameTestAssertException(
                        "source last_flow_game_time did not advance: " + flowAfter
                                + " <= " + preTickFlowGameTime);
            }
            pressureFlowPureRead(level, source, sensorPos, sensor, 4000L, false);
            phase = 2;
        }

        private void pressureFlowPhase3Post() {
            org.gt6modern.neoforge.transport.CatalogTransportBlockEntity source =
                    pressureFlowPipe(sourcePos, "source");
            org.gt6modern.neoforge.transport.CatalogTransportBlockEntity sink =
                    pressureFlowPipe(sinkPos, "sink");
            org.gt6modern.neoforge.machine.MachineBlockEntity sensor = pressureFlowSensor();
            long sourceRaw = pressureFlowRaw(source);
            long sinkRaw = pressureFlowRaw(sink);
            if (sourceRaw != 2000L || sinkRaw != 2000L) {
                throw new GameTestAssertException("expected source2000 sink2000 got source"
                        + sourceRaw + " sink" + sinkRaw);
            }
            long conserved = sourceRaw + sinkRaw;
            if (conserved != 4000L) {
                throw new GameTestAssertException(
                        "source+sink conservation expected 4000 got " + conserved);
            }
            org.gt6modern.core.machine.sensor.SensorReading now = sensor.sensorReading().orElse(null);
            if (now == null || !now.equals(preTickReading)) {
                throw new GameTestAssertException(
                        "sensor reading changed at Post NORMAL before post-drain commit: " + now);
            }
            long flowBefore = pressureFlowSourceTag(source, level)
                    .getCompound("gt6modern_catalog_fluid_pipe")
                    .getLong("last_flow_game_time");
            if (flowBefore <= preTickFlowGameTime) {
                throw new GameTestAssertException(
                        "source last_flow_game_time did not advance after drain: " + flowBefore
                                + " <= " + preTickFlowGameTime);
            }
            if (sensor.observedServerTicks() <= preTickObservedTicks) {
                throw new GameTestAssertException(
                        "observedServerTicks did not progress after post-drain commit");
            }
            pressureFlowPureRead(level, source, sensorPos, sensor, 2000L, false);
            phase = 4;
        }
    }


    private static final class PressureLifecycleDirtyCounter {
        int count;
    }

    private static net.minecraft.nbt.CompoundTag pressureLifecyclePanel(MachineBlockEntity be) {
        return org.gt6modern.neoforge.machine.SensorPanelCodec.save(
                be.sensorState(), be.sensorFrontFacing(), be.sensorInputFacing());
    }

    private static MachineBlockEntity pressureLifecycleShell(BlockPos absPos, int id) {
        BlockState state = sensorState(id);
        if (!(state.getBlock() instanceof net.minecraft.world.level.block.EntityBlock entityBlock)) {
            throw new GameTestAssertException("Sensor block not an EntityBlock: " + id);
        }
        MachineBlockEntity be = (MachineBlockEntity) entityBlock.newBlockEntity(absPos, state);
        if (be == null) {
            throw new GameTestAssertException("newBlockEntity returned null for sensor " + id);
        }
        return be;
    }

    private static void pressureLifecycleConfigureMachine(MachineBlockEntity sensor) {
        SensorState state = sensor.sensorState();
        while (state.mode() != SensorMode.GREATER) {
            state.cycleMode();
        }
        state.setAveragingLength(3);
        if (!state.hexadecimal()) {
            state.toggleHexadecimal();
        }
        state.setSetPoint(1234);
        sensor.sensorPanelChanged(false);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 600)
    public static void pressureLifecyclePhysicalUnloadSaveRestore(GameTestHelper helper) {
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        BlockPos sensorPos = new BlockPos(92004, 200, 92004);
        BlockPos pipePos = sensorPos.north();
        int cx = sensorPos.getX() >> 4;
        int cz = sensorPos.getZ() >> 4;
        long chunkKey = net.minecraft.world.level.ChunkPos.asLong(cx, cz);

        if ((pipePos.getX() >> 4) != cx || (pipePos.getZ() >> 4) != cz) {
            throw new GameTestAssertException("pipe must be in the same chunk as the sensor");
        }
        if (level.getForcedChunks().contains(chunkKey)) {
            throw new GameTestAssertException("fixture chunk already force-loaded");
        }
        if (!level.getBlockState(sensorPos).isAir() || !level.getBlockState(pipePos).isAir()) {
            throw new GameTestAssertException("physical unload fixture would overwrite non-air");
        }

        final MachineBlockEntity[] oldSensor = new MachineBlockEntity[1];
        final CatalogTransportBlockEntity[] oldPipe = new CatalogTransportBlockEntity[1];
        final net.minecraft.world.level.chunk.LevelChunk[] oldChunk = new net.minecraft.world.level.chunk.LevelChunk[1];
        final net.minecraft.nbt.CompoundTag[] panelAtUnload = new net.minecraft.nbt.CompoundTag[1];
        final int[] dirtyAtUnload = new int[1];
        final SensorReading[] rawAtUnload = new SensorReading[1];
        final boolean[] cleaned = {false};

        Runnable cleanup = () -> {
            if (cleaned[0]) {
                return;
            }
            cleaned[0] = true;
            try {
                level.getChunk(cx, cz);
                level.setBlockAndUpdate(sensorPos, Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(pipePos, Blocks.AIR.defaultBlockState());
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

        PressureLifecycleDirtyCounter dirty = new PressureLifecycleDirtyCounter();

        try {
            level.setChunkForced(cx, cz, true);
            oldChunk[0] = level.getChunk(cx, cz);
            level.setBlock(sensorPos, sensorState(SENSOR_ID), 3);
            level.setBlock(pipePos, pipeState(FLUID_PIPE_ID), 3);

            if (!(level.getBlockEntity(sensorPos) instanceof MachineBlockEntity sensor)) {
                throw new GameTestAssertException("no sensor block entity after placement");
            }
            oldSensor[0] = sensor;
            sensor.setSensorFacings(Direction.SOUTH, Direction.NORTH);
            pressureLifecycleConfigureMachine(sensor);

            if (!(level.getBlockEntity(pipePos) instanceof CatalogTransportBlockEntity pipe)) {
                throw new GameTestAssertException("no pipe block entity after placement");
            }
            oldPipe[0] = pipe;
            assertPipeDefinition(pipe);
        } catch (RuntimeException e) {
            cleanup.run();
            throw e;
        }

        dirty.count = 0;
        oldSensor[0].observeChangedForTest(() -> dirty.count++);

        IFluidHandler handler = level.getCapability(
                Capabilities.FluidHandler.BLOCK, pipePos, Direction.UP);
        if (handler == null) {
            cleanup.run();
            throw new GameTestAssertException("Expected IFluidHandler at " + pipePos);
        }
        fillLong(handler, water(), FILL_AMOUNT);

        final int[] dirtyBaseline = new int[1];

        helper.startSequence()
                .thenWaitUntil(() -> {
                    if (oldSensor[0].observedServerTicks() <= 0) {
                        throw new GameTestAssertException("Awaiting observed server ticks");
                    }
                    Optional<SensorReading> reading = oldSensor[0].sensorReading();
                    if (reading.isEmpty()) {
                        throw new GameTestAssertException("Awaiting sensor reading");
                    }
                    SensorReading r = reading.get();
                    if (r.value() != EXPECTED_SCALED || r.max() != EXPECTED_MAX_SCALED) {
                        throw new GameTestAssertException(
                                "Awaiting (" + EXPECTED_SCALED + "," + EXPECTED_MAX_SCALED + ") but got " + r);
                    }
                    boolean nonzero = false;
                    for (int v : oldSensor[0].sensorState().averagingValues()) {
                        if (v != 0) {
                            nonzero = true;
                            break;
                        }
                    }
                    if (!nonzero) {
                        throw new GameTestAssertException("averaging ring must contain a nonzero sample");
                    }
                })
                .thenExecute(() -> {
                    dirtyBaseline[0] = dirty.count;
                    if (dirtyBaseline[0] <= 0) {
                        throw new GameTestAssertException("expected positive setChanged count after setup");
                    }
                })
                .thenIdle(5)
                .thenExecute(() -> {
                    if (dirty.count <= dirtyBaseline[0]) {
                        throw new GameTestAssertException("expected additional setChanged during 5 idle ticks");
                    }
                    assertRaw(oldPipe[0], EXPECTED_RAW, PIPE_CHANNEL_CAPACITY);
                    if (!oldSensor[0].sensorReading()
                            .equals(Optional.of(new SensorReading(EXPECTED_SCALED, EXPECTED_MAX_SCALED)))) {
                        throw new GameTestAssertException(
                                "expected sensor reading (" + EXPECTED_SCALED + "," + EXPECTED_MAX_SCALED + ")");
                    }
                })
                .thenExecute(() -> {
                    MachineBlockEntity sensor = oldSensor[0];
                    var registryAccess = level.registryAccess();
                    net.minecraft.nbt.CompoundTag full = sensor.saveWithoutMetadata(registryAccess);
                    net.minecraft.nbt.CompoundTag savedSensor =
                            full.getCompound("gt6modern_machine").getCompound("sensor");
                    if (savedSensor.getInt("schema_version") != 2) {
                        throw new GameTestAssertException("Expected sensor schema_version 2");
                    }
                    if (!savedSensor.contains("averaging", net.minecraft.nbt.Tag.TAG_INT_ARRAY)) {
                        throw new GameTestAssertException("full save must contain averaging array");
                    }
                    if (!savedSensor.contains("averaging_index") || !savedSensor.contains("current_value")
                            || !savedSensor.contains("current_max")) {
                        throw new GameTestAssertException("full save must contain authoritative scalars");
                    }
                    net.minecraft.nbt.CompoundTag codecPanel = pressureLifecyclePanel(sensor);
                    if (!savedSensor.equals(codecPanel)) {
                        throw new GameTestAssertException("full save codec panel mismatch");
                    }

                    MachineBlockEntity shell = pressureLifecycleShell(sensorPos, SENSOR_ID);
                    shell.loadWithComponents(full, registryAccess);
                    if (shell.sensorReading().isPresent()) {
                        throw new GameTestAssertException("raw sensor reading must not persist");
                    }
                    if (!pressureLifecyclePanel(shell).equals(codecPanel)) {
                        throw new GameTestAssertException("full-save round trip codec panel mismatch");
                    }

                    net.minecraft.nbt.CompoundTag update = sensor.getUpdateTag(registryAccess);
                    if (update.contains("gt6modern_machine")) {
                        throw new GameTestAssertException("update tag must not carry authoritative machine data");
                    }
                    if (!update.contains("gt6modern_sensor_visual", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
                        throw new GameTestAssertException("update tag must carry gt6modern_sensor_visual");
                    }
                    net.minecraft.nbt.CompoundTag visual = update.getCompound("gt6modern_sensor_visual");
                    if (visual.getInt("schema_version") != 1) {
                        throw new GameTestAssertException("visual payload must carry schema 1");
                    }
                    if (visual.contains("averaging") || visual.contains("current_value")
                            || visual.contains("current_max") || visual.contains("averaging_index")) {
                        throw new GameTestAssertException("visual payload must omit authoritative privacy fields");
                    }
                    if (visual.getInt("averaging_length") != 3) {
                        throw new GameTestAssertException("visual averaging_length must be 3");
                    }
                    if (!org.gt6modern.neoforge.machine.SensorPanelCodec.loadVisual(visual)
                            .equals(sensor.sensorPanelVisual())) {
                        throw new GameTestAssertException("live visual does not match decoded payload");
                    }

                    MachineBlockEntity clientShell = pressureLifecycleShell(sensorPos, SENSOR_ID);
                    net.minecraft.nbt.CompoundTag beforeClient = pressureLifecyclePanel(clientShell);
                    clientShell.handleUpdateTag(update, registryAccess);
                    if (!pressureLifecyclePanel(clientShell).equals(beforeClient)) {
                        throw new GameTestAssertException("client authority must stay untouched by update tag");
                    }
                    if (!org.gt6modern.neoforge.machine.SensorPanelCodec.loadVisual(visual)
                            .equals(clientShell.sensorPanelVisual())) {
                        throw new GameTestAssertException("applied shell visual mismatch");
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
                    if (!oldSensor[0].isRemoved() || !oldPipe[0].isRemoved()) {
                        throw new GameTestAssertException("old sensor/pipe block entities not removed on unload");
                    }
                })
                .thenExecute(() -> {
                    panelAtUnload[0] = pressureLifecyclePanel(oldSensor[0]);
                    rawAtUnload[0] = GameTestAssertions.present(oldSensor[0].sensorReading(), "B04PressureSensorGameTests.java:1290: oldSensor[0].sensorReading()");
                    dirtyAtUnload[0] = dirty.count;
                })
                .thenIdle(5)
                .thenExecute(() -> {
                    if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                        throw new GameTestAssertException("spontaneous chunk reload detected");
                    }
                    if (!pressureLifecyclePanel(oldSensor[0]).equals(panelAtUnload[0])) {
                        throw new GameTestAssertException("old sensor state changed while unloaded");
                    }
                    if (!oldSensor[0].sensorReading().equals(Optional.of(rawAtUnload[0]))) {
                        throw new GameTestAssertException("old sensor raw reading changed while unloaded");
                    }
                    if (dirty.count != dirtyAtUnload[0]) {
                        throw new GameTestAssertException("old sensor dirty counter changed while unloaded");
                    }
                })
                .thenExecute(() -> {
                    if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                        throw new GameTestAssertException("chunk unexpectedly present before sync reload");
                    }
                    level.setChunkForced(cx, cz, true);
                    net.minecraft.world.level.chunk.LevelChunk reloaded = level.getChunk(cx, cz);
                    if (reloaded == oldChunk[0]) {
                        throw new GameTestAssertException("expected fresh chunk instance after reload");
                    }
                    if (!(level.getBlockEntity(sensorPos) instanceof MachineBlockEntity fresh)
                            || fresh == oldSensor[0]) {
                        throw new GameTestAssertException("sensor not restored as fresh block entity");
                    }
                    if (!(level.getBlockEntity(pipePos) instanceof CatalogTransportBlockEntity newPipe)
                            || newPipe == oldPipe[0]) {
                        throw new GameTestAssertException("pipe not restored as fresh block entity");
                    }
                    if (fresh.sensorReading().isPresent()) {
                        throw new GameTestAssertException("fresh sensor raw reading must be empty before ticks");
                    }
                    if (!pressureLifecyclePanel(fresh).equals(panelAtUnload[0])) {
                        throw new GameTestAssertException("fresh panel does not match final-at-unload panel");
                    }
                    assertRaw(newPipe, EXPECTED_RAW, PIPE_CHANNEL_CAPACITY);
                    if (!pressureLifecyclePanel(oldSensor[0]).equals(panelAtUnload[0])) {
                        throw new GameTestAssertException("old sensor panel mutated by reload");
                    }
                    if (dirty.count != dirtyAtUnload[0]) {
                        throw new GameTestAssertException("old sensor dirty counter mutated by reload");
                    }
                })
                .thenWaitUntil(() -> {
                    MachineBlockEntity be = (MachineBlockEntity) level.getBlockEntity(sensorPos);
                    if (be == null) {
                        throw new GameTestAssertException("reloaded sensor missing");
                    }
                    if (be.observedServerTicks() <= 0) {
                        throw new GameTestAssertException("Awaiting reloaded observed server ticks");
                    }
                    Optional<SensorReading> r = be.sensorReading();
                    if (r.isEmpty()) {
                        throw new GameTestAssertException("Awaiting reloaded sensor reading");
                    }
                    SensorReading reading = r.get();
                    if (reading.value() != EXPECTED_SCALED || reading.max() != EXPECTED_MAX_SCALED) {
                        throw new GameTestAssertException("reloaded reading mismatch: " + reading);
                    }
                    if (!(level.getBlockEntity(pipePos) instanceof CatalogTransportBlockEntity reloadedPipe)) {
                        throw new GameTestAssertException("reloaded pipe missing");
                    }
                    assertRaw(reloadedPipe, EXPECTED_RAW, PIPE_CHANNEL_CAPACITY);
                    if (!oldSensor[0].sensorReading().equals(Optional.of(rawAtUnload[0]))) {
                        throw new GameTestAssertException("old sensor raw reading changed after reload");
                    }
                    if (!pressureLifecyclePanel(oldSensor[0]).equals(panelAtUnload[0])) {
                        throw new GameTestAssertException("old sensor state changed after reload");
                    }
                    if (dirty.count != dirtyAtUnload[0]) {
                        throw new GameTestAssertException("old sensor dirty counter changed after reload");
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 600)
    public static void pressureLifecycleRemovalReplacement(GameTestHelper helper) {
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        placeSensor(helper, SENSOR, 31023);
        MachineBlockEntity sensor = machine(helper, SENSOR);
        SensorState state = sensor.sensorState();
        while (state.mode() != SensorMode.GREATER) {
            state.cycleMode();
        }
        state.setAveragingLength(3);
        sensor.setSensorFacings(Direction.WEST, Direction.NORTH);

        helper.setBlock(PIPE, pipeState(FLUID_PIPE_ID));
        CatalogTransportBlockEntity source = transport(helper, PIPE);
        IFluidHandler handler = pipeHandler(helper, PIPE);
        fillLong(handler, water(), FILL_AMOUNT);

        PressureLifecycleDirtyCounter dirty = new PressureLifecycleDirtyCounter();
        sensor.observeChangedForTest(() -> dirty.count++);

        final MachineBlockEntity[] oldSensor = {sensor};
        final CatalogTransportBlockEntity[] sourceRef = {source};
        final net.minecraft.nbt.CompoundTag[] oldPanel = new net.minecraft.nbt.CompoundTag[1];
        final SensorReading[] oldRaw = new SensorReading[1];
        final int[] oldDirty = new int[1];
        final MachineBlockEntity[] freshSensor = new MachineBlockEntity[1];

        helper.startSequence()
                .thenWaitUntil(() -> {
                    if (oldSensor[0].observedServerTicks() <= 0) {
                        throw new GameTestAssertException("Awaiting observed server ticks");
                    }
                    Optional<SensorReading> reading = oldSensor[0].sensorReading();
                    if (reading.isEmpty()) {
                        throw new GameTestAssertException("Awaiting sensor reading");
                    }
                    SensorReading r = reading.get();
                    if (r.value() != 2147L || r.max() != 24000L) {
                        throw new GameTestAssertException("Awaiting (2147,24000) but got " + r);
                    }
                    assertRaw(sourceRef[0], FILL_AMOUNT, PIPE_CHANNEL_CAPACITY);
                })
                .thenExecute(() -> {
                    BlockPos abs = helper.absolutePos(SENSOR);
                    level.setBlock(abs, Blocks.AIR.defaultBlockState(), 3);
                })
                .thenExecute(() -> {
                    if (!oldSensor[0].isRemoved()) {
                        throw new GameTestAssertException("old sensor not removed after AIR placement");
                    }
                    if (level.getBlockEntity(helper.absolutePos(SENSOR)) instanceof MachineBlockEntity) {
                        throw new GameTestAssertException("unexpected sensor BE after AIR placement");
                    }
                    if (!(level.getBlockEntity(helper.absolutePos(PIPE)) instanceof CatalogTransportBlockEntity)) {
                        throw new GameTestAssertException("source removed by sensor removal");
                    }
                    oldPanel[0] = pressureLifecyclePanel(oldSensor[0]);
                    oldRaw[0] = GameTestAssertions.present(oldSensor[0].sensorReading(), "B04PressureSensorGameTests.java:1429: oldSensor[0].sensorReading()");
                    oldDirty[0] = dirty.count;
                })
                .thenExecute(() -> {
                    BlockPos abs = helper.absolutePos(SENSOR);
                    level.setBlock(abs, sensorState(31023), 3);
                })
                .thenExecute(() -> {
                    if (!(level.getBlockEntity(helper.absolutePos(SENSOR)) instanceof MachineBlockEntity fresh)
                            || fresh == oldSensor[0]) {
                        throw new GameTestAssertException("expected fresh replacement sensor block entity");
                    }
                    fresh.sensorState().setAveragingLength(3);
                    while (fresh.sensorState().mode() != SensorMode.GREATER) {
                        fresh.sensorState().cycleMode();
                    }
                    fresh.setSensorFacings(Direction.WEST, Direction.NORTH);
                    if (fresh.sensorReading().isPresent()) {
                        throw new GameTestAssertException("replacement reading must be empty before ticks");
                    }
                    freshSensor[0] = fresh;
                })
                .thenWaitUntil(() -> {
                    MachineBlockEntity be = (MachineBlockEntity) level.getBlockEntity(helper.absolutePos(SENSOR));
                    if (be == null) {
                        throw new GameTestAssertException("replacement sensor missing");
                    }
                    Optional<SensorReading> r = be.sensorReading();
                    if (r.isEmpty()) {
                        throw new GameTestAssertException("Awaiting replacement reading");
                    }
                    SensorReading reading = r.get();
                    if (reading.value() != 2147L || reading.max() != 24000L) {
                        throw new GameTestAssertException("replacement reading mismatch: " + reading);
                    }
                    if (!oldSensor[0].isRemoved()) {
                        throw new GameTestAssertException("old sensor unexpectedly alive");
                    }
                    if (!pressureLifecyclePanel(oldSensor[0]).equals(oldPanel[0])) {
                        throw new GameTestAssertException("old sensor panel changed after replacement");
                    }
                    if (!oldSensor[0].sensorReading().equals(Optional.of(oldRaw[0]))) {
                        throw new GameTestAssertException("old sensor raw reading changed after replacement");
                    }
                    if (dirty.count != oldDirty[0]) {
                        throw new GameTestAssertException("old sensor dirty counter changed after replacement");
                    }
                    assertRaw(sourceRef[0], FILL_AMOUNT, PIPE_CHANNEL_CAPACITY);
                })
                .thenExecute(() -> {
                    BlockPos up = helper.absolutePos(SENSOR.above());
                    level.setBlock(up, Blocks.AIR.defaultBlockState(), 3);
                    freshSensor[0].setSensorFacings(Direction.WEST, Direction.UP);
                })
                .thenIdle(2)
                .thenWaitUntil(() -> {
                    if (!freshSensor[0].sensorMeasurementSupported()) {
                        throw new GameTestAssertException("UP air: supported must remain true");
                    }
                    Optional<SensorReading> r = freshSensor[0].sensorReading();
                    if (r.isEmpty()) {
                        throw new GameTestAssertException("UP air: awaiting reading");
                    }
                    if (r.get().value() != 0L || r.get().max() != 0L) {
                        throw new GameTestAssertException("UP air: expected (0,0) got " + r.get());
                    }
                    if (freshSensor[0].sensorState().currentValue() != 0
                            || freshSensor[0].sensorState().currentMax() != 0) {
                        throw new GameTestAssertException("UP air: currentValue/currentMax not zero");
                    }
                    if (!sourceRef[0].pressureReading().isPresent()) {
                        throw new GameTestAssertException("UP air: source must retain its own reading");
                    }
                    assertRaw(sourceRef[0], FILL_AMOUNT, PIPE_CHANNEL_CAPACITY);
                    if (!pressureLifecyclePanel(oldSensor[0]).equals(oldPanel[0])) {
                        throw new GameTestAssertException("UP air: old panel changed");
                    }
                    if (dirty.count != oldDirty[0]) {
                        throw new GameTestAssertException("UP air: old dirty changed");
                    }
                })
                .thenExecute(() -> {
                    freshSensor[0].setSensorFacings(Direction.WEST, Direction.NORTH);
                })
                .thenWaitUntil(() -> {
                    Optional<SensorReading> r = freshSensor[0].sensorReading();
                    if (r.isEmpty() || r.get().value() != 2147L || r.get().max() != 24000L) {
                        throw new GameTestAssertException("Awaiting re-established NORTH reading (2147,24000)");
                    }
                })
                .thenExecute(() -> {
                    BlockPos east = helper.absolutePos(SENSOR.east());
                    level.setBlock(east, Blocks.CHEST.defaultBlockState(), 3);
                    freshSensor[0].setSensorFacings(Direction.WEST, Direction.EAST);
                })
                .thenIdle(2)
                .thenWaitUntil(() -> {
                    if (!freshSensor[0].sensorMeasurementSupported()) {
                        throw new GameTestAssertException("EAST chest: supported must remain true");
                    }
                    Optional<SensorReading> r = freshSensor[0].sensorReading();
                    if (r.isEmpty()) {
                        throw new GameTestAssertException("EAST chest: awaiting reading");
                    }
                    if (r.get().value() != 0L || r.get().max() != 0L) {
                        throw new GameTestAssertException("EAST chest: expected (0,0) got " + r.get());
                    }
                    if (freshSensor[0].sensorState().currentValue() != 0
                            || freshSensor[0].sensorState().currentMax() != 0) {
                        throw new GameTestAssertException("EAST chest: currentValue/currentMax not zero");
                    }
                    assertRaw(sourceRef[0], FILL_AMOUNT, PIPE_CHANNEL_CAPACITY);
                    if (!pressureLifecyclePanel(oldSensor[0]).equals(oldPanel[0])) {
                        throw new GameTestAssertException("EAST chest: old panel changed");
                    }
                    if (dirty.count != oldDirty[0]) {
                        throw new GameTestAssertException("EAST chest: old dirty changed");
                    }
                })
                .thenExecute(() -> {
                    freshSensor[0].setSensorFacings(Direction.WEST, Direction.NORTH);
                })
                .thenWaitUntil(() -> {
                    Optional<SensorReading> r = freshSensor[0].sensorReading();
                    if (r.isEmpty() || r.get().value() != 2147L || r.get().max() != 24000L) {
                        throw new GameTestAssertException("Awaiting re-established NORTH reading after EAST");
                    }
                })
                .thenExecute(() -> {
                    BlockPos south = helper.absolutePos(SENSOR.south());
                    level.setBlock(south, BuiltInRegistries.BLOCK
                            .get(ResourceLocation.parse("gt6modern:transport/item_pipe/25002"))
                            .defaultBlockState(), 3);
                    freshSensor[0].setSensorFacings(Direction.WEST, Direction.SOUTH);
                })
                .thenIdle(2)
                .thenWaitUntil(() -> {
                    if (!freshSensor[0].sensorMeasurementSupported()) {
                        throw new GameTestAssertException("SOUTH nonfluid: supported must remain true");
                    }
                    Optional<SensorReading> r = freshSensor[0].sensorReading();
                    if (r.isEmpty()) {
                        throw new GameTestAssertException("SOUTH nonfluid: awaiting reading");
                    }
                    if (r.get().value() != 0L || r.get().max() != 0L) {
                        throw new GameTestAssertException("SOUTH nonfluid: expected (0,0) got " + r.get());
                    }
                    if (freshSensor[0].sensorState().currentValue() != 0
                            || freshSensor[0].sensorState().currentMax() != 0) {
                        throw new GameTestAssertException("SOUTH nonfluid: currentValue/currentMax not zero");
                    }
                    net.minecraft.world.level.block.entity.BlockEntity southBe =
                            level.getBlockEntity(helper.absolutePos(SENSOR.south()));
                    if (!(southBe instanceof CatalogTransportBlockEntity itemPipe)) {
                        throw new GameTestAssertException("SOUTH nonfluid: item pipe BE missing");
                    }
                    if (itemPipe.pressureReading().isPresent()) {
                        throw new GameTestAssertException("SOUTH nonfluid: pressureReading must be empty");
                    }
                    assertRaw(sourceRef[0], FILL_AMOUNT, PIPE_CHANNEL_CAPACITY);
                    if (!pressureLifecyclePanel(oldSensor[0]).equals(oldPanel[0])) {
                        throw new GameTestAssertException("SOUTH nonfluid: old panel changed");
                    }
                    if (dirty.count != oldDirty[0]) {
                        throw new GameTestAssertException("SOUTH nonfluid: old dirty changed");
                    }
                })
                .thenExecute(() -> {
                    freshSensor[0].setSensorFacings(Direction.WEST, Direction.NORTH);
                })
                .thenWaitUntil(() -> {
                    Optional<SensorReading> r = freshSensor[0].sensorReading();
                    if (r.isEmpty() || r.get().value() != 2147L || r.get().max() != 24000L) {
                        throw new GameTestAssertException("Awaiting re-established NORTH reading after SOUTH");
                    }
                })
                .thenExecute(() -> {
                    var registryAccess = level.registryAccess();
                    net.minecraft.nbt.CompoundTag before =
                            sourceRef[0].saveWithoutMetadata(registryAccess);
                    for (int i = 0; i < 4; i++) {
                        SensorPressureMeasurements.measureSource(
                                org.gt6modern.core.machine.sensor.SensorMeasurementKind.GIBBLOMETER,
                                sourceRef[0]);
                        SensorPressureMeasurements.measureSource(
                                org.gt6modern.core.machine.sensor.SensorMeasurementKind.KILO_GIBBLOMETER,
                                sourceRef[0]);
                        sourceRef[0].pressureReading();
                    }
                    net.minecraft.nbt.CompoundTag after =
                            sourceRef[0].saveWithoutMetadata(registryAccess);
                    if (!before.equals(after)) {
                        throw new GameTestAssertException("synchronous measurement mutated source NBT");
                    }
                    assertRaw(sourceRef[0], FILL_AMOUNT, PIPE_CHANNEL_CAPACITY);
                })
                .thenExecute(() -> {
                    IFluidHandler h = level.getCapability(
                            Capabilities.FluidHandler.BLOCK, helper.absolutePos(PIPE), Direction.UP);
                    if (h == null) {
                        throw new GameTestAssertException("source handler missing at drain");
                    }
                    FluidStack first = h.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
                    assertDrained(first, Integer.MAX_VALUE);
                    FluidStack second = h.drain(1001, IFluidHandler.FluidAction.EXECUTE);
                    assertDrained(second, 1001);
                    assertRaw(sourceRef[0], 0L, PIPE_CHANNEL_CAPACITY);
                })
                .thenWaitUntil(() -> {
                    Optional<SensorReading> r = freshSensor[0].sensorReading();
                    if (r.isEmpty()) {
                        throw new GameTestAssertException("Awaiting post-drain reading");
                    }
                    if (r.get().value() != 0L || r.get().max() != 24000L) {
                        throw new GameTestAssertException("Awaiting post-drain (0,24000) got " + r.get());
                    }
                    assertRaw(sourceRef[0], 0L, PIPE_CHANNEL_CAPACITY);
                    if (!pressureLifecyclePanel(oldSensor[0]).equals(oldPanel[0])) {
                        throw new GameTestAssertException("post-drain: old panel changed");
                    }
                    if (!oldSensor[0].sensorReading().equals(Optional.of(oldRaw[0]))) {
                        throw new GameTestAssertException("post-drain: old raw reading changed");
                    }
                    if (dirty.count != oldDirty[0]) {
                        throw new GameTestAssertException("post-drain: old dirty counter changed");
                    }
                })
                .thenSucceed();
    }


    // ==================================================================
    // B04 pressure-source physical-unload GameTests.
    // Remote absolute coordinates; always level.setBlock + chunk lookups.
    // ==================================================================

    private static final TicketType<ChunkPos> PRESSURE_UNLOAD_TICKET =
            TicketType.create("b04_pressure_unload", Comparator.comparingLong(ChunkPos::toLong));

    private static final int PRESSURE_UNLOAD_TIMEOUT = 600;
    private static final long PRESSURE_UNLOAD_FILL = 2000L;
    private static final long PRESSURE_UNLOAD_RAW_MAX = PIPE_CHANNEL_CAPACITY;
    private static final long PRESSURE_UNLOAD_SCALED = PRESSURE_UNLOAD_FILL / SENSOR_DIVISOR;
    private static final long PRESSURE_UNLOAD_SCALED_MAX = PRESSURE_UNLOAD_RAW_MAX / SENSOR_DIVISOR;
    private static final int PRESSURE_UNLOAD_SENSOR_ID = 31001;
    private static final int PRESSURE_UNLOAD_PIPE_ID = 26604;

    private static final BlockPos PRESSURE_UNLOAD_DISPLAY_OWNER = new BlockPos(108015, 200, 108008);
    private static final BlockPos PRESSURE_UNLOAD_GREATER_OWNER = new BlockPos(112015, 200, 112008);
    private static final BlockPos PRESSURE_UNLOAD_DUST_OWNER = new BlockPos(116013, 200, 116008);
    private static final BlockPos PRESSURE_UNLOAD_DUST_POS = PRESSURE_UNLOAD_DUST_OWNER.east();
    private static final BlockPos PRESSURE_UNLOAD_DUST_PIPE = PRESSURE_UNLOAD_DUST_OWNER.west();

    private static final class PressureUnloadFixture implements AutoCloseable {
        final ServerLevel level;
        final ChunkPos ownerChunk;
        final ChunkPos sourceChunk;
        final List<BlockPos> preimagePositions = new ArrayList<>();
        final List<BlockState> preimageStates = new ArrayList<>();
        boolean ownerTicketAdded;
        boolean sourceTicketAdded;
        boolean cleaned;

        PressureUnloadFixture(ServerLevel level, ChunkPos ownerChunk, ChunkPos sourceChunk) {
            this.level = level;
            this.ownerChunk = ownerChunk;
            this.sourceChunk = sourceChunk;
        }

        void loadBoth() {
            level.getChunkSource().addRegionTicket(PRESSURE_UNLOAD_TICKET, ownerChunk, 0, ownerChunk);
            ownerTicketAdded = true;
            level.getChunkSource().addRegionTicket(PRESSURE_UNLOAD_TICKET, sourceChunk, 0, sourceChunk);
            sourceTicketAdded = true;
            level.getChunk(ownerChunk.x, ownerChunk.z);
            level.getChunk(sourceChunk.x, sourceChunk.z);
        }

        LevelChunk requireOwner() {
            LevelChunk c = level.getChunkSource().getChunkNow(ownerChunk.x, ownerChunk.z);
            if (c == null) {
                throw new GameTestAssertException("Owner chunk not loaded " + ownerChunk);
            }
            return c;
        }

        LevelChunk requireSource() {
            LevelChunk c = level.getChunkSource().getChunkNow(sourceChunk.x, sourceChunk.z);
            if (c == null) {
                throw new GameTestAssertException("Source chunk not loaded " + sourceChunk);
            }
            return c;
        }

        void capturePreimage(BlockPos pos) {
            LevelChunk c = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (c == null) {
                throw new GameTestAssertException("Cannot capture preimage at unloaded " + pos);
            }
            BlockState s = c.getBlockState(pos);
            if (!s.isAir()) {
                throw new GameTestAssertException("Expected air preimage at " + pos + " got " + s);
            }
            preimagePositions.add(pos.immutable());
            preimageStates.add(s);
        }

        void removeSourceTicket() {
            if (sourceTicketAdded) {
                level.getChunkSource().removeRegionTicket(PRESSURE_UNLOAD_TICKET, sourceChunk, 0, sourceChunk);
                sourceTicketAdded = false;
            }
        }

        @Override
        public void close() {
            if (cleaned) {
                return;
            }
            cleaned = true;
            try {
                level.getChunk(ownerChunk.x, ownerChunk.z);
                level.getChunk(sourceChunk.x, sourceChunk.z);
                for (int i = preimagePositions.size() - 1; i >= 0; i--) {
                    BlockPos pos = preimagePositions.get(i);
                    if (level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) {
                        level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
                    }
                    level.setBlock(pos, preimageStates.get(i), 3);
                }
            } finally {
                if (ownerTicketAdded) {
                    level.getChunkSource().removeRegionTicket(PRESSURE_UNLOAD_TICKET, ownerChunk, 0, ownerChunk);
                    ownerTicketAdded = false;
                }
                if (sourceTicketAdded) {
                    level.getChunkSource().removeRegionTicket(PRESSURE_UNLOAD_TICKET, sourceChunk, 0, sourceChunk);
                    sourceTicketAdded = false;
                }
            }
        }
    }

    private static void pressureUnloadAddCleanup(GameTestHelper helper, PressureUnloadFixture fixture) {
        helper.testInfo.addListener(new GameTestListener() {
            @Override
            public void testStructureLoaded(GameTestInfo info) {
            }

            @Override
            public void testPassed(GameTestInfo info, GameTestRunner runner) {
                fixture.close();
            }

            @Override
            public void testFailed(GameTestInfo info, GameTestRunner runner) {
                fixture.close();
            }

            @Override
            public void testAddedForRerun(GameTestInfo info, GameTestInfo oldInfo, GameTestRunner runner) {
                fixture.close();
            }
        });
    }

    private static void pressureUnloadAssertNoUnknownTicket(ServerLevel level, ChunkPos pos) {
        try {
            ServerChunkCache cache = level.getChunkSource();
            Field dmField = ServerChunkCache.class.getDeclaredField("distanceManager");
            dmField.setAccessible(true);
            DistanceManager dm = (DistanceManager) dmField.get(cache);
            Field ticketsField = DistanceManager.class.getDeclaredField("tickets");
            ticketsField.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<Long, SortedArraySet<Ticket<?>>> tickets =
                    (Map<Long, SortedArraySet<Ticket<?>>>) ticketsField.get(dm);
            SortedArraySet<Ticket<?>> set = tickets.get(pos.toLong());
            if (set != null) {
                for (Ticket<?> ticket : set) {
                    if (ticket.getType() == TicketType.UNKNOWN) {
                        throw new GameTestAssertException("UNKNOWN ticket for absent chunk " + pos);
                    }
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static MachineBlockEntity pressureUnloadSensor(ServerLevel level, BlockPos pos) {
        LevelChunk c = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (c == null) {
            throw new GameTestAssertException("Chunk not loaded for sensor " + pos);
        }
        var be = c.getBlockEntities().get(pos);
        if (!(be instanceof MachineBlockEntity sensor)) {
            throw new GameTestAssertException("Expected MachineBlockEntity at " + pos);
        }
        return sensor;
    }

    private static CatalogTransportBlockEntity pressureUnloadPipe(ServerLevel level, BlockPos pos) {
        LevelChunk c = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (c == null) {
            throw new GameTestAssertException("Chunk not loaded for pipe " + pos);
        }
        var be = c.getBlockEntities().get(pos);
        if (!(be instanceof CatalogTransportBlockEntity pipe)) {
            throw new GameTestAssertException("Expected pipe block entity at " + pos);
        }
        return pipe;
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = PRESSURE_UNLOAD_TIMEOUT)
    public static void pressureSourcePhysicalUnloadDisplay(GameTestHelper helper) {
        pressureUnloadRun(helper, PRESSURE_UNLOAD_DISPLAY_OWNER, SensorMode.DISPLAY);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = PRESSURE_UNLOAD_TIMEOUT)
    public static void pressureSourcePhysicalUnloadGreater(GameTestHelper helper) {
        pressureUnloadRun(helper, PRESSURE_UNLOAD_GREATER_OWNER, SensorMode.GREATER);
    }

    private static void pressureUnloadRun(GameTestHelper helper, BlockPos ownerPos, SensorMode mode) {
        ServerLevel level = helper.getLevel();
        BlockPos pipePos = ownerPos.east();
        ChunkPos ownerChunk = new ChunkPos(ownerPos);
        ChunkPos sourceChunk = new ChunkPos(pipePos);

        if (level.getForcedChunks().contains(ownerChunk.toLong())
                || level.getForcedChunks().contains(sourceChunk.toLong())) {
            throw new GameTestAssertException("Pre-existing forced ticket on fixture chunks");
        }

        PressureUnloadFixture fixture = new PressureUnloadFixture(level, ownerChunk, sourceChunk);
        pressureUnloadAddCleanup(helper, fixture);

        LevelChunk sourceAtSetup;
        MachineBlockEntity sensor;
        CatalogTransportBlockEntity pipe;
        try {
            fixture.loadBoth();
            LevelChunk ownerChunkNow = fixture.requireOwner();
            sourceAtSetup = fixture.requireSource();

            if (!ownerChunkNow.getBlockState(ownerPos).isAir()) {
                throw new GameTestAssertException("Expected air at sensor " + ownerPos);
            }
            if (!sourceAtSetup.getBlockState(pipePos).isAir()) {
                throw new GameTestAssertException("Expected air at pipe " + pipePos);
            }
            fixture.capturePreimage(ownerPos);
            fixture.capturePreimage(pipePos);

            level.setBlock(ownerPos, sensorState(PRESSURE_UNLOAD_SENSOR_ID), 3);
            sensor = pressureUnloadSensor(level, ownerPos);
            sensor.setSensorFacings(Direction.SOUTH, Direction.EAST);
            SensorState state = sensor.sensorState();
            while (state.mode() != mode) {
                state.cycleMode();
            }
            state.setSetPoint(0);
            state.setAveragingLength(1);
            MachineBlockEntity.serverTick(level, ownerPos, sensor.getBlockState(), sensor);

            level.setBlock(pipePos, pipeState(PRESSURE_UNLOAD_PIPE_ID), 3);
            pipe = pressureUnloadPipe(level, pipePos);
            if (pipe.definition().channelCount() != 1
                    || pipe.definition().capacity() != PRESSURE_UNLOAD_RAW_MAX) {
                throw new GameTestAssertException("Unexpected pipe definition");
            }
            IFluidHandler handler = level.getCapability(
                    Capabilities.FluidHandler.BLOCK, pipePos, Direction.UP);
            if (handler == null) {
                throw new GameTestAssertException("Expected IFluidHandler at " + pipePos);
            }
            fillLong(handler, water(), PRESSURE_UNLOAD_FILL);
        } catch (RuntimeException | Error e) {
            fixture.close();
            throw e;
        }

        MachineBlockEntity[] reloadedSensor = new MachineBlockEntity[1];

        try {
            helper.startSequence()
                    // Phase 1: initial actual reading (pipe filled 2000, sensor scaled 2).
                    .thenWaitUntil(() -> {
                        Optional<SensorReading> reading = sensor.sensorReading();
                        SensorReading r = reading.orElseThrow(() ->
                                new GameTestAssertException("Awaiting reading"));
                        if (r.value() != PRESSURE_UNLOAD_SCALED || r.max() != PRESSURE_UNLOAD_SCALED_MAX) {
                            throw new GameTestAssertException("Awaiting scaled " + r);
                        }
                        SensorState s = sensor.sensorState();
                        if (mode == SensorMode.DISPLAY) {
                            if (s.displayed() != 2) {
                                throw new GameTestAssertException("Awaiting displayed=2 got " + s.displayed());
                            }
                        } else {
                            if (s.redstone() != 15) {
                                throw new GameTestAssertException("Awaiting redstone=15 got " + s.redstone());
                            }
                        }
                    })
                    .thenExecute(() -> level.getChunkSource().save(true))
                    .thenExecute(fixture::removeSourceTicket)
                    // Source leaves FULL availability but remains generation-retained and inaccessible.
                    // We do NOT yet demand pipe.isRemoved: owner33 keeps source34 INACCESSIBLE, so the
                    // old pipe BE is retained (not physically unloaded) even though getChunkNow is null.
                    .thenWaitUntil(() -> {
                        if (level.getChunkSource().getChunkNow(sourceChunk.x, sourceChunk.z) != null) {
                            throw new GameTestAssertException("Awaiting source unavailable");
                        }
                    })
                    .thenExecute(() -> {
                        pressureUnloadAssertNoUnknownTicket(level, sourceChunk);
                        if (sensor.isRemoved()) {
                            throw new GameTestAssertException("Sensor removed while source left FULL availability");
                        }
                        if (level.getChunkSource().getChunkNow(ownerChunk.x, ownerChunk.z) == null) {
                            throw new GameTestAssertException("Owner chunk unloaded");
                        }
                    })
                    .thenWaitUntil(() -> {
                        Optional<SensorReading> reading = sensor.sensorReading();
                        SensorReading r = reading.orElseThrow(() ->
                                new GameTestAssertException("Awaiting ZERO reading"));
                        if (r.value() != 0L || r.max() != 0L) {
                            throw new GameTestAssertException("Awaiting (0,0) got " + r);
                        }
                        SensorState s = sensor.sensorState();
                        if (mode == SensorMode.DISPLAY) {
                            if (s.displayed() != 0) {
                                throw new GameTestAssertException("Awaiting displayed=0 got " + s.displayed());
                            }
                        } else {
                            if (s.redstone() != 0) {
                                throw new GameTestAssertException("Awaiting redstone=0 got " + s.redstone());
                            }
                        }
                    })
                    .thenExecuteFor(45, () -> {
                        if (level.getChunkSource().getChunkNow(sourceChunk.x, sourceChunk.z) != null) {
                            throw new GameTestAssertException("Source reloaded during hold");
                        }
                        if (pressureUnloadSensor(level, ownerPos) != sensor) {
                            throw new GameTestAssertException("Sensor BE replaced during hold");
                        }
                        if (sensor.isRemoved()) {
                            throw new GameTestAssertException("Sensor removed during hold");
                        }
                        Optional<SensorReading> reading = sensor.sensorReading();
                        if (reading.isEmpty() || reading.get().value() != 0L || reading.get().max() != 0L) {
                            throw new GameTestAssertException("Reading must stay ZERO during hold");
                        }
                        for (Direction face : Direction.values()) {
                            if (sensor.sensorRedstoneOn(face) != 0) {
                                throw new GameTestAssertException(
                                        "sensorRedstoneOn(" + face + ") must be 0 during hold");
                            }
                        }
                    })
                    // Phase 2: drop the owner's own region ticket so BOTH chunks are unpinned.
                    // This must produce TRUE physical unload evidence, never manual removal.
                    .thenExecute(() -> {
                        level.getChunkSource().save(true);
                        if (fixture.ownerTicketAdded) {
                            level.getChunkSource().removeRegionTicket(PRESSURE_UNLOAD_TICKET, ownerChunk, 0, ownerChunk);
                            fixture.ownerTicketAdded = false;
                        }
                    })
                    .thenWaitUntil(() -> {
                        if (level.getChunkSource().getChunkNow(ownerChunk.x, ownerChunk.z) != null) {
                            throw new GameTestAssertException("Awaiting owner physical unload");
                        }
                        if (level.getChunkSource().getChunkNow(sourceChunk.x, sourceChunk.z) != null) {
                            throw new GameTestAssertException("Awaiting source physical unload");
                        }
                        if (!sensor.isRemoved()) {
                            throw new GameTestAssertException("Awaiting old sensor removal");
                        }
                        if (!pipe.isRemoved()) {
                            throw new GameTestAssertException("Awaiting old pipe removal");
                        }
                    })
                    // Re-pin only the FULL owner; registration is explicit and later Posts are natural.
                    .thenExecute(() -> {
                        level.getChunkSource().addRegionTicket(PRESSURE_UNLOAD_TICKET, ownerChunk, 0, ownerChunk);
                        fixture.ownerTicketAdded = true;
                        level.getChunk(ownerChunk.x, ownerChunk.z);
                        MachineBlockEntity fresh = pressureUnloadSensor(level, ownerPos);
                        if (level.getChunkSource().getChunkNow(sourceChunk.x, sourceChunk.z) != null) {
                            throw new GameTestAssertException("Source must remain outside FULL availability after owner reload");
                        }
                        if (fresh == sensor) {
                            throw new GameTestAssertException("Fresh sensor must be a distinct BE");
                        }
                        if (fresh.isRemoved()) {
                            throw new GameTestAssertException("Fresh sensor must not be removed");
                        }
                        SensorState freshState = fresh.sensorState();
                        if (freshState.mode() != mode
                                || freshState.averagingLength() != 1
                                || freshState.setPoint() != 0
                                || fresh.sensorFrontFacing() != Direction.SOUTH
                                || fresh.sensorInputFacing() != Direction.EAST) {
                            throw new GameTestAssertException("Fresh sensor persisted config mismatch: "
                                    + freshState.mode() + "/" + freshState.averagingLength() + "/"
                                    + freshState.setPoint() + "/" + fresh.sensorFrontFacing() + "/"
                                    + fresh.sensorInputFacing());
                        }
                        if (!fresh.sensorReading().isEmpty()) {
                            throw new GameTestAssertException("Fresh sensor reading must be empty before first tick");
                        }
                        // FULL-only owner does not block-tick; one production serverTick registers this host.
                        MachineBlockEntity.serverTick(level, ownerPos, fresh.getBlockState(), fresh);
                        reloadedSensor[0] = fresh;
                    })
                    .thenWaitUntil(() -> {
                        MachineBlockEntity fresh = reloadedSensor[0];
                        if (fresh == null) {
                            throw new GameTestAssertException("Awaiting fresh sensor");
                        }
                        if (level.getChunkSource().getChunkNow(sourceChunk.x, sourceChunk.z) != null) {
                            throw new GameTestAssertException("Source must remain outside FULL availability while awaiting fresh ZERO");
                        }
                        if (!sensor.isRemoved()) {
                            throw new GameTestAssertException("Old sensor must be removed after reload");
                        }
                        Optional<SensorReading> reading = fresh.sensorReading();
                        SensorReading r = reading.orElseThrow(() ->
                                new GameTestAssertException("Awaiting fresh ZERO reading"));
                        if (r.value() != 0L || r.max() != 0L) {
                            throw new GameTestAssertException("Awaiting fresh (0,0) got " + r);
                        }
                        SensorState s = fresh.sensorState();
                        if (mode == SensorMode.DISPLAY) {
                            if (s.displayed() != 0) {
                                throw new GameTestAssertException("Awaiting fresh displayed=0 got " + s.displayed());
                            }
                        } else {
                            if (s.redstone() != 0) {
                                throw new GameTestAssertException("Awaiting fresh redstone=0 got " + s.redstone());
                            }
                        }
                    })
                    // Restore source FULL availability so its persisted pipe can be reconstructed.
                    .thenExecute(() -> {
                        level.getChunkSource().addRegionTicket(PRESSURE_UNLOAD_TICKET, sourceChunk, 0, sourceChunk);
                        fixture.sourceTicketAdded = true;
                        level.getChunk(sourceChunk.x, sourceChunk.z);
                    })
                    .thenExecute(() -> {
                        LevelChunk reloaded = fixture.requireSource();
                        if (reloaded == sourceAtSetup) {
                            throw new GameTestAssertException("Reloaded source must be distinct chunk");
                        }
                        CatalogTransportBlockEntity newPipe = pressureUnloadPipe(level, pipePos);
                        if (newPipe == pipe) {
                            throw new GameTestAssertException("Reloaded pipe must be distinct BE");
                        }
                        if (!pipe.isRemoved()) {
                            throw new GameTestAssertException("Old pipe must remain removed");
                        }
                        assertRaw(newPipe, PRESSURE_UNLOAD_FILL, PRESSURE_UNLOAD_RAW_MAX);
                    })
                    .thenWaitUntil(() -> {
                        MachineBlockEntity fresh = reloadedSensor[0];
                        if (fresh == null) {
                            throw new GameTestAssertException("Awaiting fresh sensor");
                        }
                        Optional<SensorReading> reading = fresh.sensorReading();
                        SensorReading r = reading.orElseThrow(() ->
                                new GameTestAssertException("Awaiting recovered reading"));
                        if (r.value() != PRESSURE_UNLOAD_SCALED || r.max() != PRESSURE_UNLOAD_SCALED_MAX) {
                            throw new GameTestAssertException("Awaiting recovered " + r);
                        }
                        SensorState s = fresh.sensorState();
                        if (mode == SensorMode.DISPLAY) {
                            if (s.displayed() != 2) {
                                throw new GameTestAssertException("Recovered displayed expected 2 got " + s.displayed());
                            }
                        } else {
                            if (s.redstone() != 15) {
                                throw new GameTestAssertException("Recovered redstone expected 15 got " + s.redstone());
                            }
                            Direction inputFacing = fresh.sensorInputFacing();
                            for (Direction face : Direction.values()) {
                                int expected = face == inputFacing ? 0 : 15;
                                if (fresh.sensorRedstoneOn(face) != expected) {
                                    throw new GameTestAssertException(
                                            "Recovered sensorRedstoneOn(" + face + ") must be " + expected);
                                }
                            }
                        }
                    })
                    .thenSucceed();
        } catch (RuntimeException | Error e) {
            fixture.close();
            throw e;
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = PRESSURE_UNLOAD_TIMEOUT)
    public static void pressureDustDependencyReloadRetriesUnchangedSignal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos sensorPos = PRESSURE_UNLOAD_DUST_OWNER;
        BlockPos pipePos = PRESSURE_UNLOAD_DUST_PIPE;
        BlockPos dustPos = PRESSURE_UNLOAD_DUST_POS;
        BlockPos supportPos = dustPos.below();
        ChunkPos ownerChunk = new ChunkPos(sensorPos);
        ChunkPos eastChunk = new ChunkPos(ownerChunk.x + 1, ownerChunk.z);

        if (level.getForcedChunks().contains(ownerChunk.toLong())
                || level.getForcedChunks().contains(eastChunk.toLong())) {
            throw new GameTestAssertException("Pre-existing forced ticket on fixture chunks");
        }

        PressureUnloadFixture fixture = new PressureUnloadFixture(level, ownerChunk, eastChunk);
        pressureUnloadAddCleanup(helper, fixture);

        MachineBlockEntity sensor;
        CatalogTransportBlockEntity pipe;
        IFluidHandler handler;
        try {
            fixture.loadBoth();
            fixture.requireOwner();
            fixture.requireSource();

            fixture.capturePreimage(sensorPos);
            fixture.capturePreimage(pipePos);
            fixture.capturePreimage(supportPos);
            fixture.capturePreimage(dustPos);

            level.setBlock(sensorPos, sensorState(PRESSURE_UNLOAD_SENSOR_ID), 3);
            sensor = pressureUnloadSensor(level, sensorPos);
            sensor.setSensorFacings(Direction.SOUTH, Direction.WEST);
            SensorState state = sensor.sensorState();
            while (state.mode() != SensorMode.GREATER) {
                state.cycleMode();
            }
            state.setSetPoint(0);
            state.setAveragingLength(1);
            MachineBlockEntity.serverTick(level, sensorPos, sensor.getBlockState(), sensor);

            level.setBlock(pipePos, pipeState(PRESSURE_UNLOAD_PIPE_ID), 3);
            pipe = pressureUnloadPipe(level, pipePos);
            handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pipePos, Direction.UP);
            if (handler == null) {
                throw new GameTestAssertException("Expected IFluidHandler at " + pipePos);
            }

            level.setBlock(supportPos, Blocks.STONE.defaultBlockState(), 3);
            level.setBlock(dustPos, Blocks.REDSTONE_WIRE.defaultBlockState(), 3);
        } catch (RuntimeException | Error e) {
            fixture.close();
            throw e;
        }

        try {
            helper.startSequence()
                    .thenWaitUntil(() -> {
                        Optional<SensorReading> reading = sensor.sensorReading();
                        SensorReading r = reading.orElseThrow(() ->
                                new GameTestAssertException("Awaiting initial (0,max)"));
                        if (r.value() != 0L || r.max() != PRESSURE_UNLOAD_SCALED_MAX) {
                            throw new GameTestAssertException("Awaiting initial (0,max) got " + r);
                        }
                        if (pressureUnloadDustPower(fixture.requireOwner(), dustPos) != 0) {
                            throw new GameTestAssertException("Awaiting dust=0 initially");
                        }
                    })
                    .thenExecute(fixture::removeSourceTicket)
                    .thenWaitUntil(() -> {
                        if (level.getChunkSource().getChunkNow(eastChunk.x, eastChunk.z) != null) {
                            throw new GameTestAssertException("Awaiting east dependency to leave FULL availability");
                        }
                        if (pipe.isRemoved()) {
                            throw new GameTestAssertException("Pipe must stay live across east unload");
                        }
                        if (sensor.isRemoved()) {
                            throw new GameTestAssertException("Sensor must stay live across east unload");
                        }
                    })
                    .thenExecute(() -> fillLong(handler, water(), PRESSURE_UNLOAD_FILL))
                    .thenWaitUntil(() -> {
                        Optional<SensorReading> reading = sensor.sensorReading();
                        SensorReading r = reading.orElseThrow(() ->
                                new GameTestAssertException("Awaiting scaled reading"));
                        if (r.value() != PRESSURE_UNLOAD_SCALED || r.max() != PRESSURE_UNLOAD_SCALED_MAX) {
                            throw new GameTestAssertException("Awaiting scaled " + r);
                        }
                        if (sensor.sensorState().redstone() != 15) {
                            throw new GameTestAssertException("Awaiting redstone=15 got " + sensor.sensorState().redstone());
                        }
                        if (level.getChunkSource().getChunkNow(eastChunk.x, eastChunk.z) != null) {
                            throw new GameTestAssertException("East must stay absent during observation");
                        }
                    })
                    .thenExecuteFor(45, () -> {
                        if (sensor.sensorState().redstone() != 15) {
                            throw new GameTestAssertException("Redstone must stay 15 during hold");
                        }
                        if (level.getChunkSource().getChunkNow(eastChunk.x, eastChunk.z) != null) {
                            throw new GameTestAssertException("East reloaded during hold");
                        }
                        LevelChunk ownerNow = fixture.requireOwner();
                        if (!ownerNow.getBlockState(sensorPos).is(sensorState(PRESSURE_UNLOAD_SENSOR_ID).getBlock())) {
                            throw new GameTestAssertException("Sensor block changed during hold");
                        }
                        if (pressureUnloadDustPower(ownerNow, dustPos) != 0) {
                            throw new GameTestAssertException("Dust must stay 0 during hold");
                        }
                        int eastBit = 1 << Direction.EAST.ordinal();
                        if ((pressureUnloadPendingDustFaces(sensor) & eastBit) == 0) {
                            throw new GameTestAssertException("Pending dust retry for EAST not registered during hold: "
                                    + pressureUnloadPendingDustFaces(sensor));
                        }
                        if (!pipe.isRemoved()) {
                            assertRaw(pipe, PRESSURE_UNLOAD_FILL, PRESSURE_UNLOAD_RAW_MAX);
                        } else {
                            throw new GameTestAssertException("Pipe must stay live during hold");
                        }
                        Optional<SensorReading> reading = sensor.sensorReading();
                        if (reading.isEmpty() || reading.get().value() != PRESSURE_UNLOAD_SCALED
                                || reading.get().max() != PRESSURE_UNLOAD_SCALED_MAX) {
                            throw new GameTestAssertException("Reading changed during hold");
                        }
                    })
                    .thenExecute(() -> {
                        if (level.getChunkSource().getChunkNow(eastChunk.x, eastChunk.z) != null) {
                            throw new GameTestAssertException("East present before reload");
                        }
                        level.getChunkSource().addRegionTicket(PRESSURE_UNLOAD_TICKET, eastChunk, 0, eastChunk);
                        fixture.sourceTicketAdded = true;
                        level.getChunk(eastChunk.x, eastChunk.z);
                        fixture.requireSource();
                        if (pressureUnloadDustPower(fixture.requireOwner(), dustPos) != 0) {
                            throw new GameTestAssertException("Dust must still be 0 right after reload");
                        }
                    })
                    .thenExecute(() -> {
                        Optional<SensorReading> reading = sensor.sensorReading();
                        if (reading.isEmpty() || reading.get().value() != PRESSURE_UNLOAD_SCALED
                                || reading.get().max() != PRESSURE_UNLOAD_SCALED_MAX) {
                            throw new GameTestAssertException("Sensor reading changed across recovery");
                        }
                        if (sensor.sensorState().redstone() != 15) {
                            throw new GameTestAssertException("Sensor redstone changed across recovery");
                        }
                        if (!pipe.isRemoved()) {
                            assertRaw(pipe, PRESSURE_UNLOAD_FILL, PRESSURE_UNLOAD_RAW_MAX);
                        } else {
                            throw new GameTestAssertException("Pipe must stay live across recovery");
                        }
                    })
                    .thenWaitUntil(() -> {
                        LevelChunk east = level.getChunkSource().getChunkNow(eastChunk.x, eastChunk.z);
                        if (east == null) {
                            throw new GameTestAssertException("Awaiting east reload");
                        }
                        if (pressureUnloadDustPower(fixture.requireOwner(), dustPos) != 15) {
                            throw new GameTestAssertException("Awaiting dust=15 from automatic retry");
                        }
                        SensorState state = sensor.sensorState();
                        if (state.redstone() != 15) {
                            throw new GameTestAssertException("Sensor redstone must remain 15 after dust recovery");
                        }
                        Optional<SensorReading> reading = sensor.sensorReading();
                        SensorReading r = reading.orElseThrow(() ->
                                new GameTestAssertException("Awaiting recovered pressure reading"));
                        if (r.value() != 2L || r.max() != 24_000_000L) {
                            throw new GameTestAssertException("Awaiting recovered (2,24000000) got " + r);
                        }
                        int eastBit = 1 << Direction.EAST.ordinal();
                        if ((pressureUnloadPendingDustFaces(sensor) & eastBit) != 0) {
                            throw new GameTestAssertException("Pending dust retry for EAST not consumed after recovery: "
                                    + pressureUnloadPendingDustFaces(sensor));
                        }
                    })
                    .thenSucceed();
        } catch (RuntimeException | Error e) {
            fixture.close();
            throw e;
        }
    }

    private static int pressureUnloadDustPower(LevelChunk chunk, BlockPos pos) {
        BlockState state = chunk.getBlockState(pos);
        if (!state.is(Blocks.REDSTONE_WIRE)) {
            throw new GameTestAssertException("Expected redstone wire at " + pos);
        }
        return state.getValue(BlockStateProperties.POWER);
    }

    private static int pressureUnloadPendingDustFaces(MachineBlockEntity sensor) {
        try {
            Field field = MachineBlockEntity.class.getDeclaredField("pendingSensorPostDustFaces");
            field.setAccessible(true);
            return field.getInt(sensor);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Unable to read pendingSensorPostDustFaces", e);
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = PRESSURE_UNLOAD_TIMEOUT)
    public static void dustLongChainMissingFrontier(GameTestHelper helper) {
        pressureDustCacheScenario(helper, new BlockPos(128009, 200, 128008), false);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = PRESSURE_UNLOAD_TIMEOUT)
    public static void dustChainShortenedAfterCachedFailure(GameTestHelper helper) {
        pressureDustCacheScenario(helper, new BlockPos(132009, 200, 132008), true);
    }

    private static void pressureDustCacheScenario(GameTestHelper helper, BlockPos sensorPos, boolean cutChain) {
        ServerLevel level = helper.getLevel();
        BlockPos pipePos = sensorPos.west();
        BlockPos dustPos = sensorPos.east();
        BlockPos supportPos = dustPos.below();
        ChunkPos ownerChunk = new ChunkPos(sensorPos);
        ChunkPos eastChunk = new ChunkPos(ownerChunk.x + 1, ownerChunk.z);

        if (level.getForcedChunks().contains(ownerChunk.toLong())
                || level.getForcedChunks().contains(eastChunk.toLong())) {
            throw new GameTestAssertException("Pre-existing forced ticket on fixture chunks");
        }

        PressureUnloadFixture fixture = new PressureUnloadFixture(level, ownerChunk, eastChunk);
        pressureUnloadAddCleanup(helper, fixture);

        MachineBlockEntity sensor;
        CatalogTransportBlockEntity pipe;
        IFluidHandler handler;
        try {
            fixture.loadBoth();
            fixture.requireOwner();
            fixture.requireSource();

            fixture.capturePreimage(sensorPos);
            fixture.capturePreimage(pipePos);

            level.setBlock(sensorPos, sensorState(PRESSURE_UNLOAD_SENSOR_ID), 3);
            sensor = pressureUnloadSensor(level, sensorPos);
            sensor.setSensorFacings(Direction.SOUTH, Direction.WEST);
            SensorState state = sensor.sensorState();
            while (state.mode() != SensorMode.GREATER) {
                state.cycleMode();
            }
            state.setSetPoint(0);
            state.setAveragingLength(1);
            MachineBlockEntity.serverTick(level, sensorPos, sensor.getBlockState(), sensor);

            level.setBlock(pipePos, pipeState(PRESSURE_UNLOAD_PIPE_ID), 3);
            pipe = pressureUnloadPipe(level, pipePos);
            handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pipePos, Direction.UP);
            if (handler == null) {
                throw new GameTestAssertException("Expected IFluidHandler at " + pipePos);
            }

            for (int i = 0; i < 5; i++) {
                BlockPos p = dustPos.east(i);
                fixture.capturePreimage(p.below());
                fixture.capturePreimage(p);
                level.setBlock(p.below(), Blocks.STONE.defaultBlockState(), 3);
                level.setBlock(p, Blocks.REDSTONE_WIRE.defaultBlockState(), 3);
            }
        } catch (RuntimeException | Error e) {
            fixture.close();
            throw e;
        }

        final BlockPos[] observedMissing = new BlockPos[1];
        final int[] observedCountdown = { -1 };
        try {
            helper.startSequence()
                    .thenWaitUntil(() -> {
                        Optional<SensorReading> reading = sensor.sensorReading();
                        SensorReading r = reading.orElseThrow(() ->
                                new GameTestAssertException("Awaiting initial (0,max)"));
                        if (r.value() != 0L || r.max() != PRESSURE_UNLOAD_SCALED_MAX) {
                            throw new GameTestAssertException("Awaiting initial (0,max) got " + r);
                        }
                        if (pressureUnloadDustPower(fixture.requireOwner(), dustPos) != 0) {
                            throw new GameTestAssertException("Awaiting dust=0 initially");
                        }
                    })
                    .thenExecute(fixture::removeSourceTicket)
                    .thenWaitUntil(() -> {
                        if (level.getChunkSource().getChunkNow(eastChunk.x, eastChunk.z) != null) {
                            throw new GameTestAssertException("Awaiting east dependency to leave FULL availability");
                        }
                        if (pipe.isRemoved()) {
                            throw new GameTestAssertException("Pipe must stay live across east unload");
                        }
                        if (sensor.isRemoved()) {
                            throw new GameTestAssertException("Sensor must stay live across east unload");
                        }
                    })
                    .thenExecute(() -> fillLong(handler, water(), PRESSURE_UNLOAD_FILL))
                    .thenWaitUntil(() -> {
                        Optional<SensorReading> reading = sensor.sensorReading();
                        SensorReading r = reading.orElseThrow(() ->
                                new GameTestAssertException("Awaiting scaled reading"));
                        if (r.value() != PRESSURE_UNLOAD_SCALED || r.max() != PRESSURE_UNLOAD_SCALED_MAX) {
                            throw new GameTestAssertException("Awaiting scaled " + r);
                        }
                        if (sensor.sensorState().redstone() != 15) {
                            throw new GameTestAssertException("Awaiting redstone=15 got " + sensor.sensorState().redstone());
                        }
                        if (level.getChunkSource().getChunkNow(eastChunk.x, eastChunk.z) != null) {
                            throw new GameTestAssertException("East must stay absent during observation");
                        }
                    })
                    // Native 45-tick observations, separate from controlled manual-commit checks below.
                    .thenExecuteFor(45, () -> {
                        try {
                            Field missingF = MachineBlockEntity.class.getDeclaredField("sensorPostDustMissing");
                            Field countF  = MachineBlockEntity.class.getDeclaredField("sensorPostDustCountdown100");
                            missingF.setAccessible(true);
                            countF.setAccessible(true);
                            BlockPos[] missing = (BlockPos[]) missingF.get(sensor);
                            int[] countdown = (int[]) countF.get(sensor);
                            int idxE = Direction.EAST.ordinal();
                            // require cache entry non-null and count > 0
                            if (missing[idxE] == null) {
                                throw new GameTestAssertException("EAST missing entry null at native tick");
                            }
                            if (countdown[idxE] <= 0) {
                                throw new GameTestAssertException("EAST countdown not > 0 at native tick: " + countdown[idxE]);
                            }
                            if (observedMissing[0] != null) {
                                // natural one-post between native ticks: same object identity, count decremented by 1
                                if (missing[idxE] != observedMissing[0]) {
                                    throw new GameTestAssertException("EAST entry identity changed across native ticks");
                                }
                                if (countdown[idxE] != observedCountdown[0] - 1) {
                                    throw new GameTestAssertException("EAST countdown did not decrement by 1: prev="
                                        + observedCountdown[0] + " now=" + countdown[idxE]);
                                }
                            }
                            observedMissing[0] = missing[idxE];
                            observedCountdown[0] = countdown[idxE];
                        } catch (ReflectiveOperationException e) {
                            throw new AssertionError(e);
                        }
                        if (sensor.sensorState().redstone() != 15) {
                            throw new GameTestAssertException("Redstone must stay 15 during hold");
                        }
                        if (level.getChunkSource().getChunkNow(eastChunk.x, eastChunk.z) != null) {
                            throw new GameTestAssertException("East reloaded during hold");
                        }
                        LevelChunk ownerNow = fixture.requireOwner();
                        if (!ownerNow.getBlockState(sensorPos).is(sensorState(PRESSURE_UNLOAD_SENSOR_ID).getBlock())) {
                            throw new GameTestAssertException("Sensor block changed during hold");
                        }
                        if (pressureUnloadDustPower(ownerNow, dustPos) != 0) {
                            throw new GameTestAssertException("Dust must stay 0 during hold");
                        }
                        int eastBit = 1 << Direction.EAST.ordinal();
                        if ((pressureUnloadPendingDustFaces(sensor) & eastBit) == 0) {
                            throw new GameTestAssertException("Pending dust retry for EAST not registered during hold: "
                                    + pressureUnloadPendingDustFaces(sensor));
                        }
                        if (!pipe.isRemoved()) {
                            assertRaw(pipe, PRESSURE_UNLOAD_FILL, PRESSURE_UNLOAD_RAW_MAX);
                        } else {
                            throw new GameTestAssertException("Pipe must stay live during hold");
                        }
                        Optional<SensorReading> reading = sensor.sensorReading();
                        if (reading.isEmpty() || reading.get().value() != PRESSURE_UNLOAD_SCALED
                                || reading.get().max() != PRESSURE_UNLOAD_SCALED_MAX) {
                            throw new GameTestAssertException("Reading changed during hold");
                        }
                    })
                    // Controlled manual-commit whitebox checks; these are not elapsed server ticks.
                    .thenExecute(() -> {
                        try {
                            final java.lang.reflect.Field missingField =
                                MachineBlockEntity.class.getDeclaredField("sensorPostDustMissing");
                            missingField.setAccessible(true);
                            final java.lang.reflect.Field countdownField =
                                MachineBlockEntity.class.getDeclaredField("sensorPostDustCountdown100");
                            countdownField.setAccessible(true);
                            final BlockPos[] cache = (BlockPos[]) missingField.get(sensor);
                            final int[] countdown = (int[]) countdownField.get(sensor);
                            final int index = Direction.EAST.ordinal();
                            final int eastX = dustPos.getX();
                            final int eastY = dustPos.getY();
                            final int eastZ = dustPos.getZ();

                            if (cache[index] == null) {
                                throw new GameTestAssertException("sensorPostDustMissing[EAST] unexpectedly null at start");
                            }
                            int c = countdown[index];
                            if (c < 1 || c > 100) {
                                throw new GameTestAssertException(
                                    "sensorPostDustCountdown100[EAST] expected 1..100 but was " + c);
                            }
                            final BlockPos firstRef = cache[index];

                            while (countdown[index] > 1) {
                                final int old = countdown[index];
                                final BlockPos refBefore = cache[index];
                                sensor.commitSensorPressurePost();
                                if (cache[index] != refBefore) {
                                    throw new GameTestAssertException(
                                        "cache[EAST] reference changed while countdown>1 (old=" + old + ")");
                                }
                                if (countdown[index] != old - 1) {
                                    throw new GameTestAssertException(
                                        "countdown[EAST] expected " + (old - 1) + " but was " + countdown[index]);
                                }
                            }

                            if (countdown[index] != 1) {
                                throw new GameTestAssertException(
                                    "countdown[EAST] expected exactly 1 before full closure but was " + countdown[index]);
                            }

                            sensor.commitSensorPressurePost();
                            if (cache[index] == null) {
                                throw new GameTestAssertException("cache[EAST] null after full closure commit");
                            }
                            if (cache[index] == firstRef) {
                                throw new GameTestAssertException("cache[EAST] not freshly allocated after full closure");
                            }
                            if (countdown[index] != 100) {
                                throw new GameTestAssertException(
                                    "countdown[EAST] expected 100 after full closure but was " + countdown[index]);
                            }
                            if (pressureUnloadDustPower(fixture.requireOwner(), dustPos) != 0) {
                                throw new GameTestAssertException("dust wire power expected 0 after full closure");
                            }
                            int mask = pressureUnloadPendingDustFaces(sensor);
                            int bit = 1 << Direction.EAST.ordinal();
                            if ((mask & bit) == 0) throw new AssertionError("EAST bit must be pending in mask: " + mask);
                            if (level.getChunkSource().getChunkNow(eastChunk.x, eastChunk.z) != null)
                                throw new AssertionError("east chunk must still be unloaded");

                            final BlockPos snapshot = cache[index];
                            for (int i = 0; i < 45; i++) {
                                final int old = countdown[index];
                                sensor.commitSensorPressurePost();
                                if (cache[index] != snapshot) {
                                    throw new GameTestAssertException(
                                        "cache[EAST] reference changed during manual commit " + i);
                                }
                                if (countdown[index] != old - 1) {
                                    throw new GameTestAssertException(
                                        "countdown[EAST] during manual commit " + i
                                            + " expected " + (old - 1) + " but was " + countdown[index]);
                                }
                            }

                            while (countdown[index] > 1) {
                                final int old = countdown[index];
                                final BlockPos refBefore = cache[index];
                                sensor.commitSensorPressurePost();
                                if (cache[index] != refBefore) {
                                    throw new GameTestAssertException(
                                        "cache[EAST] reference changed while countdown>1 (old=" + old + ")");
                                }
                                if (countdown[index] != old - 1) {
                                    throw new GameTestAssertException(
                                        "countdown[EAST] expected " + (old - 1) + " but was " + countdown[index]);
                                }
                            }

                            if (cutChain) {
                                // Controlled topology injection suppresses vanilla removal notifications;
                                // this is not an ordinary player break. Recovery uses the next natural Post.
                                for (int off = 1; off <= 4; off++) {
                                    fixture.requireOwner().setBlockState(
                                        new BlockPos(eastX + off, eastY, eastZ),
                                        Blocks.AIR.defaultBlockState(),
                                        true);
                                }

                                if (pressureUnloadDustPower(fixture.requireOwner(), dustPos) != 0) {
                                    throw new GameTestAssertException(
                                        "dust power nonzero before retry; isolation broken");
                                }
                                if (cache[index] != snapshot) {
                                    throw new GameTestAssertException(
                                        "cache slot mutated before retry");
                                }
                                if (countdown[index] != 1) {
                                    throw new GameTestAssertException(
                                        "countdown not 1 before retry");
                                }
                                if (level.getChunkSource().getChunkNow(eastChunk.x, eastChunk.z) != null) {
                                    throw new GameTestAssertException("east chunk unexpectedly loaded after chain cut");
                                }
                            } else {
                                sensor.commitSensorPressurePost();
                                if (cache[index] == null) {
                                    throw new GameTestAssertException("cache[EAST] null after second full closure");
                                }
                                if (countdown[index] != 100) {
                                    throw new GameTestAssertException(
                                        "countdown[EAST] expected 100 after second full closure but was " + countdown[index]);
                                }
                                if (pressureUnloadDustPower(fixture.requireOwner(), dustPos) != 0) {
                                    throw new GameTestAssertException("dust wire power expected 0 after second full closure");
                                }
                                if (level.getChunkSource().getChunkNow(eastChunk.x, eastChunk.z) != null) {
                                    throw new GameTestAssertException("east chunk unexpectedly loaded after second full closure");
                                }

                                level.getChunkSource().addRegionTicket(
                                    PRESSURE_UNLOAD_TICKET, eastChunk, 0, eastChunk);
                                fixture.sourceTicketAdded = true;
                                level.getChunk(eastChunk.x, eastChunk.z);
                            }

                            if (sensor.sensorState().redstone() != 15) {
                                throw new GameTestAssertException("sensor.sensorState().redstone() expected 15 at end but was " + sensor.sensorState().redstone());
                            }
                        } catch (final ReflectiveOperationException e) {
                            throw new AssertionError(e);
                        }
                    })
                    .thenWaitUntil(() -> {
                        if (sensor.sensorState().redstone() != 15) {
                            throw new GameTestAssertException("sensor redstone not 15 after native pressure tick");
                        }
                        if (pressureUnloadDustPower(fixture.requireOwner(), dustPos) != 15) {
                            throw new GameTestAssertException("dust power not 15 after native pressure tick");
                        }
                        if ((pressureUnloadPendingDustFaces(sensor) & (1 << Direction.EAST.ordinal())) != 0) {
                            throw new GameTestAssertException("EAST pending not cleared after automatic post");
                        }
                        try {
                            Field missingF = MachineBlockEntity.class.getDeclaredField("sensorPostDustMissing");
                            Field countF  = MachineBlockEntity.class.getDeclaredField("sensorPostDustCountdown100");
                            missingF.setAccessible(true);
                            countF.setAccessible(true);
                            BlockPos[] missing = (BlockPos[]) missingF.get(sensor);
                            int[] countdown = (int[]) countF.get(sensor);
                            int idxE = Direction.EAST.ordinal();
                            if (missing[idxE] != null) {
                                throw new GameTestAssertException("EAST cache entry not cleared after automatic post");
                            }
                            if (countdown[idxE] != 0) {
                                throw new GameTestAssertException("EAST countdown not 0 after automatic post: " + countdown[idxE]);
                            }
                        } catch (ReflectiveOperationException e) {
                            throw new AssertionError(e);
                        }
                        // If chain was cut, EAST chunk must no longer be loaded.
                        if (cutChain && level.getChunkSource().getChunkNow(eastChunk.x, eastChunk.z) != null) {
                            throw new GameTestAssertException("east chunk still loaded after chain cut");
                        }
                    })
                    .thenSucceed();
        } catch (RuntimeException | Error e) {
            fixture.close();
            throw e;
        }
    }


    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = PRESSURE_UNLOAD_TIMEOUT)
    public static void pressureDustUnavailableNotifiesRetryUnchangedPressure(GameTestHelper helper) {
        runPressureDustDirectFaceRecovery(helper, false);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = PRESSURE_UNLOAD_TIMEOUT)
    public static void pressureNonDustDirectFaceResolvesPending(GameTestHelper helper) {
        runPressureDustDirectFaceRecovery(helper, true);
    }

    private static void runPressureDustDirectFaceRecovery(GameTestHelper helper, boolean nonDust) {
        ServerLevel level = helper.getLevel();
        BlockPos sensorPos = nonDust
                ? new BlockPos(124015, 200, 124008)
                : new BlockPos(136015, 200, 136008);
        Direction facing = Direction.WEST;
        BlockPos pipePos = sensorPos.relative(facing);
        BlockPos directPos = sensorPos.relative(Direction.EAST);
        BlockPos supportPos = directPos.below();
        int initialSetPoint = (int) PRESSURE_UNLOAD_SCALED;
        ChunkPos ownerChunk = new ChunkPos(sensorPos);
        ChunkPos eastChunk = new ChunkPos(ownerChunk.x + 1, ownerChunk.z);

        if (level.getForcedChunks().contains(ownerChunk.toLong())
                || level.getForcedChunks().contains(eastChunk.toLong())) {
            throw new GameTestAssertException("Pre-existing forced ticket on owner or east chunk");
        }

        PressureUnloadFixture fixture = new PressureUnloadFixture(level, ownerChunk, eastChunk);
        pressureUnloadAddCleanup(helper, fixture);

        MachineBlockEntity sensor;
        CatalogTransportBlockEntity pipe;
        IFluidHandler handler;
        try {
            fixture.loadBoth();
            fixture.requireOwner();
            fixture.requireSource();

            // Direct neighbor placed in the adjacent source chunk.
            fixture.capturePreimage(directPos);
            fixture.capturePreimage(supportPos);
            level.setBlock(supportPos, Blocks.STONE.defaultBlockState(), 3);
            level.setBlock(directPos,
                    nonDust ? Blocks.STONE.defaultBlockState() : Blocks.REDSTONE_WIRE.defaultBlockState(), 3);

            fixture.capturePreimage(sensorPos);
            fixture.capturePreimage(pipePos);

            level.setBlock(sensorPos, sensorState(PRESSURE_UNLOAD_SENSOR_ID), 3);
            sensor = pressureUnloadSensor(level, sensorPos);
            sensor.setSensorFacings(Direction.SOUTH, facing);
            SensorState state = sensor.sensorState();
            while (state.mode() != SensorMode.GREATER) {
                state.cycleMode();
            }
            state.setSetPoint(initialSetPoint);
            state.setAveragingLength(1);

            level.setBlock(pipePos, pipeState(PRESSURE_UNLOAD_PIPE_ID), 3);
            pipe = pressureUnloadPipe(level, pipePos);
            handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pipePos, Direction.UP);
            if (handler == null) {
                throw new GameTestAssertException("Expected IFluidHandler at " + pipePos);
            }
            fillLong(handler, water(), PRESSURE_UNLOAD_FILL);
        } catch (RuntimeException | Error e) {
            fixture.close();
            throw e;
        }

        final MachineBlockEntity finalSensor = sensor;
        final CatalogTransportBlockEntity finalPipe = pipe;
        try {
            helper.startSequence()
                    .thenExecute(() -> {
                        if (finalSensor.sensorState().redstone() != 0) {
                            throw new GameTestAssertException("Awaiting initial redstone=0 got "
                                    + finalSensor.sensorState().redstone());
                        }
                        if (!nonDust && pressureUnloadDustPower(fixture.requireSource(), directPos) != 0) {
                            throw new GameTestAssertException("Awaiting initial dust=0 got "
                                    + pressureUnloadDustPower(fixture.requireSource(), directPos));
                        }
                        assertRaw(finalPipe, PRESSURE_UNLOAD_FILL, PRESSURE_UNLOAD_RAW_MAX);
                    })
                    .thenExecute(fixture::removeSourceTicket)
                    .thenWaitUntil(() -> {
                        if (level.getChunkSource().getChunkNow(eastChunk.x, eastChunk.z) != null) {
                            throw new GameTestAssertException("Awaiting east dependency to leave FULL availability");
                        }
                        if (finalPipe.isRemoved()) {
                            throw new GameTestAssertException("Pipe must stay live across east unload");
                        }
                        if (finalSensor.isRemoved()) {
                            throw new GameTestAssertException("Sensor must stay live across east unload");
                        }
                    })
                    // Starting Post only after source becomes non-FULL prevents setup comparator reads from
                    // renewing UNKNOWN tickets while multiple remote tests evict the chunk cache.
                    .thenExecute(() -> MachineBlockEntity.serverTick(level, sensorPos, finalSensor.getBlockState(), finalSensor))
                    .thenWaitUntil(() -> {
                        Optional<SensorReading> reading = finalSensor.sensorReading();
                        SensorReading r = reading.orElseThrow(() ->
                                new GameTestAssertException("Awaiting scaled reading"));
                        if (r.value() != PRESSURE_UNLOAD_SCALED || r.max() != PRESSURE_UNLOAD_SCALED_MAX) {
                            throw new GameTestAssertException("Awaiting scaled " + r);
                        }
                        if (finalSensor.sensorState().redstone() != 0) {
                            throw new GameTestAssertException("Awaiting output=0 got "
                                    + finalSensor.sensorState().redstone());
                        }
                        if (level.getChunkSource().getChunkNow(eastChunk.x, eastChunk.z) != null) {
                            throw new GameTestAssertException("East must stay absent during observation");
                        }
                    })
                    // Prefill above keeps west pipe dirty-free; lowering threshold here must not dirty
                    // the pipe and trigger a comparator callback that loads EAST through the solid sensor.
                    .thenExecute(() -> finalSensor.sensorState().setSetPoint(0))
                    .thenWaitUntil(() -> {
                        Optional<SensorReading> reading = finalSensor.sensorReading();
                        SensorReading r = reading.orElseThrow(() ->
                                new GameTestAssertException("Awaiting scaled reading"));
                        if (r.value() != PRESSURE_UNLOAD_SCALED || r.max() != PRESSURE_UNLOAD_SCALED_MAX) {
                            throw new GameTestAssertException("Awaiting scaled " + r);
                        }
                        if (finalSensor.sensorState().redstone() != 15) {
                            throw new GameTestAssertException("Awaiting redstone=15 got "
                                    + finalSensor.sensorState().redstone());
                        }
                        if (level.getChunkSource().getChunkNow(eastChunk.x, eastChunk.z) != null) {
                            throw new GameTestAssertException("East must stay absent during observation");
                        }
                    })
                    .thenExecuteFor(45, () -> {
                        if (finalSensor.sensorState().redstone() != 15) {
                            throw new GameTestAssertException("Redstone must stay 15 during hold");
                        }
                        if (level.getChunkSource().getChunkNow(eastChunk.x, eastChunk.z) != null) {
                            throw new GameTestAssertException("East reloaded during hold");
                        }
                        LevelChunk ownerNow = fixture.requireOwner();
                        if (!ownerNow.getBlockState(sensorPos).is(sensorState(PRESSURE_UNLOAD_SENSOR_ID).getBlock())) {
                            throw new GameTestAssertException("Sensor block changed during hold");
                        }
                        int eastBit = 1 << Direction.EAST.ordinal();
                        if ((pressureUnloadPendingDustFaces(finalSensor) & eastBit) == 0) {
                            throw new GameTestAssertException("Pending direct-face retry not registered during hold: "
                                    + pressureUnloadPendingDustFaces(finalSensor));
                        }
                        if (!finalPipe.isRemoved()) {
                            assertRaw(finalPipe, PRESSURE_UNLOAD_FILL, PRESSURE_UNLOAD_RAW_MAX);
                        } else {
                            throw new GameTestAssertException("Pipe must stay live during hold");
                        }
                        Optional<SensorReading> reading = finalSensor.sensorReading();
                        if (reading.isEmpty() || reading.get().value() != PRESSURE_UNLOAD_SCALED
                                || reading.get().max() != PRESSURE_UNLOAD_SCALED_MAX) {
                            throw new GameTestAssertException("Reading changed during hold");
                        }
                        pressureUnloadAssertNoUnknownTicket(level, eastChunk);
                    })
                    .thenExecute(() -> {
                        if (level.getChunkSource().getChunkNow(eastChunk.x, eastChunk.z) != null) {
                            throw new GameTestAssertException("East present before reload");
                        }
                        level.getChunkSource().addRegionTicket(PRESSURE_UNLOAD_TICKET, eastChunk, 0, eastChunk);
                        fixture.sourceTicketAdded = true;
                        level.getChunk(eastChunk.x, eastChunk.z);
                        LevelChunk source = fixture.requireSource();
                        if (!nonDust && pressureUnloadDustPower(source, directPos) != 0) {
                            throw new GameTestAssertException("Dust must still be 0 before automatic retry; dust="
                                    + pressureUnloadDustPower(source, directPos));
                        }
                    })
                    .thenExecute(() -> {
                        Optional<SensorReading> reading = finalSensor.sensorReading();
                        if (reading.isEmpty() || reading.get().value() != PRESSURE_UNLOAD_SCALED
                                || reading.get().max() != PRESSURE_UNLOAD_SCALED_MAX) {
                            throw new GameTestAssertException("Sensor reading changed across recovery");
                        }
                        if (finalSensor.sensorState().redstone() != 15) {
                            throw new GameTestAssertException("Sensor redstone changed across recovery");
                        }
                        if (!finalPipe.isRemoved()) {
                            assertRaw(finalPipe, PRESSURE_UNLOAD_FILL, PRESSURE_UNLOAD_RAW_MAX);
                        } else {
                            throw new GameTestAssertException("Pipe must stay live across recovery");
                        }
                    })
                    .thenWaitUntil(() -> {
                        LevelChunk east = level.getChunkSource().getChunkNow(eastChunk.x, eastChunk.z);
                        if (east == null) {
                            throw new GameTestAssertException("Awaiting east reload");
                        }
                        if (nonDust) {
                            if (!east.getBlockState(directPos).is(Blocks.STONE)) {
                                throw new GameTestAssertException("Stone must be retained at " + directPos);
                            }
                        } else {
                            if (pressureUnloadDustPower(east, directPos) != 15) {
                                throw new GameTestAssertException("Awaiting dust=15 from automatic retry");
                            }
                        }
                        SensorState state = finalSensor.sensorState();
                        if (state.redstone() != 15) {
                            throw new GameTestAssertException("Sensor redstone must remain 15 after recovery");
                        }
                        int eastBit = 1 << Direction.EAST.ordinal();
                        if ((pressureUnloadPendingDustFaces(finalSensor) & eastBit) != 0) {
                            throw new GameTestAssertException("Pending direct-face retry not consumed after recovery: "
                                    + pressureUnloadPendingDustFaces(finalSensor));
                        }
                    })
                    .thenSucceed();
        } catch (RuntimeException | Error e) {
            fixture.close();
            throw e;
        }
    }

}
