// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import org.gt6modern.neoforge.gametest.GameTestAssertions;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.machine.sensor.SensorState;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.neoforge.item.MaterialFormStacks;
import org.gt6modern.neoforge.machine.CatalogMassStorageRuntime;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.SensorProgressMeasurements;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ProgressSensorGameTests {

    private static final String TEMPLATE =
            "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_progress_sensor";
    private static final int TIMEOUT = 400;

    private static final int PROGRESS_SENSOR_ID = 31018;
    private static final int MASS_BOX_ID = 6996;

    private static final int WIRE_ID = 27000;
    private static final long RAW_SCALE = 2147483647L;
    private static final long LOSS = 134217727L;
    private static final long FULL_RAW = 15L * RAW_SCALE - LOSS;
    private static final long TWO_LEG_RAW = 15L * RAW_SCALE - 2L * LOSS;
    private static final long TWO_LEG_PROGRESS = 1000L * TWO_LEG_RAW / RAW_SCALE;

    private static final int MAX_16000 = 16000;

    public B04ProgressSensorGameTests() {
    }

    private static BlockState sensorState(int id, Direction facing) {
        ResourceLocation rl = ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/sensor/" + id);
        Block block = BuiltInRegistries.BLOCK.get(rl);
        if (block == Blocks.AIR) {
            throw new GameTestAssertException("Missing sensor block registered at " + rl);
        }
        return block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing);
    }

    private static BlockState massBoxState(int id, Direction facing) {
        ResourceLocation rl = ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/storage_item/" + id);
        Block block = BuiltInRegistries.BLOCK.get(rl);
        if (block == Blocks.AIR) {
            throw new GameTestAssertException("Missing mass box block registered at " + rl);
        }
        BlockState state = block.defaultBlockState();
        if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
            state = state.setValue(HorizontalDirectionalBlock.FACING, facing);
        }
        return state;
    }

    private static BlockState wireState(int id) {
        ResourceLocation rl = ResourceLocation.fromNamespaceAndPath("gt6modern", "transport/redstone_wire/" + id);
        Block block = BuiltInRegistries.BLOCK.get(rl);
        if (block == Blocks.AIR) {
            throw new GameTestAssertException("Missing wire block registered at " + rl);
        }
        return block.defaultBlockState();
    }

    private static MachineBlockEntity machine(GameTestHelper helper, BlockPos pos) {
        if (!(helper.getBlockEntity(pos) instanceof MachineBlockEntity be)) {
            throw new GameTestAssertException("Expected MachineBlockEntity at " + pos);
        }
        return be;
    }

    private static CatalogTransportBlockEntity node(GameTestHelper helper, BlockPos pos) {
        if (!(helper.getBlockEntity(pos) instanceof CatalogTransportBlockEntity be)) {
            throw new GameTestAssertException("Expected CatalogTransportBlockEntity at " + pos);
        }
        return be;
    }

    private static CatalogMassStorageRuntime massRuntime(MachineBlockEntity be) {
        CatalogMassStorageRuntime runtime = be.massStorage();
        if (runtime == null) {
            throw new GameTestAssertException("Expected mass storage runtime on " + be);
        }
        return runtime;
    }

    private static IItemHandler insertHandler(MachineBlockEntity be) {
        IItemHandler handler = be.itemHandler(Direction.UP);
        if (handler == null) {
            throw new GameTestAssertException("Expected item handler on UP side");
        }
        return handler;
    }

    private static boolean lampLit(GameTestHelper helper, BlockPos pos) {
        BlockState state = helper.getBlockState(pos);
        if (!state.hasProperty(RedstoneLampBlock.LIT)) {
            throw new GameTestAssertException("Expected LIT property at " + pos);
        }
        return state.getValue(RedstoneLampBlock.LIT);
    }

    private static void assertLamp(GameTestHelper helper, BlockPos pos, boolean lit, String phase) {
        if (lampLit(helper, pos) != lit) {
            throw new GameTestAssertException(
                    "Lamp expected LIT=" + lit + " " + phase + " at " + pos);
        }
    }

    private static void assertReading(MachineBlockEntity sensor, long value, long max, String phase) {
        Optional<SensorReading> reading = sensor.sensorReading();
        if (reading.isEmpty()) {
            throw new GameTestAssertException("Awaiting sensor reading " + phase);
        }
        SensorReading r = reading.get();
        if (r.value() != value || r.max() != max) {
            throw new GameTestAssertException(
                    "Sensor expected (" + value + "," + max + ") " + phase + " but got " + r);
        }
    }

    private static void assertState(MachineBlockEntity sensor, long value, long max, String phase) {
        SensorState state = sensor.sensorState();
        if (state.currentValue() != value || state.currentMax() != max) {
            throw new GameTestAssertException(
                    "SensorState expected (" + value + "," + max + ") " + phase
                            + " but got (" + state.currentValue() + "," + state.currentMax() + ")");
        }
    }

    private static void configureGreater(MachineBlockEntity sensor, int setPoint, int averaging) {
        SensorState state = sensor.sensorState();
        while (state.mode() != SensorMode.GREATER) {
            state.cycleMode();
        }
        state.setSetPoint(setPoint);
        state.setAveragingLength(averaging);
    }

    private static void assertSixFaces(GameTestHelper helper, MachineBlockEntity sensor, BlockPos rel,
                                       long value, Direction input) {
        BlockPos absolute = helper.absolutePos(rel);
        SensorState state = sensor.sensorState();
        int on = value > state.setPoint() ? 15 : 0;
        BlockState sensorBlock = sensor.getBlockState();
        for (Direction physicalFace : Direction.values()) {
            int expected = physicalFace == input ? 0 : on;
            if (sensor.sensorRedstoneOn(physicalFace) != expected) {
                throw new GameTestAssertException(
                        "sensorRedstoneOn(" + physicalFace + ") must be " + expected);
            }
            int weak = sensorBlock.getSignal(helper.getLevel(), absolute, physicalFace.getOpposite());
            if (weak != expected) {
                throw new GameTestAssertException(
                        "weak getSignal(" + physicalFace.getOpposite() + ") must be " + expected
                                + " but was " + weak);
            }
            int strong = sensorBlock.getDirectSignal(helper.getLevel(), absolute, physicalFace.getOpposite());
            if (strong != 0) {
                throw new GameTestAssertException(
                        "strong getDirectSignal(" + physicalFace.getOpposite() + ") must be 0 but was " + strong);
            }
        }
    }

    private static ItemStack copperIngots(int count) {
        return MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", count);
    }

    private static ItemStack copperNugget() {
        return MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "nugget", 1);
    }

    private static CompoundTag sourceSave(MachineBlockEntity box, GameTestHelper helper) {
        return box.saveWithFullMetadata(helper.getLevel().registryAccess());
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void massStorageWholeAndFractionalInsertion(GameTestHelper helper) {
        BlockPos sensorPos = new BlockPos(3, 3, 3);
        BlockPos boxPos = sensorPos.north();
        BlockPos lampPos = sensorPos.east();

        helper.setBlock(sensorPos, sensorState(PROGRESS_SENSOR_ID, Direction.SOUTH));
        MachineBlockEntity sensor = machine(helper, sensorPos);
        sensor.setSensorFacings(Direction.SOUTH, Direction.NORTH);
        configureGreater(sensor, 0, 1);

        helper.setBlock(boxPos, massBoxState(MASS_BOX_ID, Direction.SOUTH));
        MachineBlockEntity box = machine(helper, boxPos);
        CatalogMassStorageRuntime runtime = massRuntime(box);

        helper.setBlock(lampPos, Blocks.REDSTONE_LAMP.defaultBlockState());

        final int capacity = runtime.capacity();
        if (capacity <= 0) {
            throw new GameTestAssertException("Expected positive capacity but got " + capacity);
        }

        if (runtime.wholeCount() != 0 || runtime.partialUnits() != 0) {
            throw new GameTestAssertException(
                    "Expected empty mass storage but got whole=" + runtime.wholeCount()
                            + " partial=" + runtime.partialUnits());
        }

        helper.startSequence()
                .thenWaitUntil(() -> {
                    assertReading(sensor, 0L, capacity, "after placement");
                    assertLamp(helper, lampPos, false, "after placement");
                })
                .thenExecute(() -> {
                    IItemHandler handler = insertHandler(box);
                    if (!handler.getStackInSlot(0).isEmpty()) {
                        throw new GameTestAssertException(
                                "Expected empty insert slot but got " + handler.getStackInSlot(0));
                    }
                    ItemStack remain = handler.insertItem(0, copperIngots(3), false);
                    if (!remain.isEmpty()) {
                        throw new GameTestAssertException(
                                "Expected fully accepted ingot insert but got remainder " + remain);
                    }
                    if (!handler.getStackInSlot(0).isEmpty()) {
                        throw new GameTestAssertException(
                                "Insert slot must be empty after forwarding, got "
                                        + handler.getStackInSlot(0));
                    }
                    ItemStack stored = handler.getStackInSlot(1);
                    if (stored.getCount() != 3) {
                        throw new GameTestAssertException(
                                "Expected stored slot count 3 but got " + stored.getCount());
                    }
                })
                .thenWaitUntil(() -> {
                    if (runtime.wholeCount() != 3) {
                        throw new GameTestAssertException(
                                "Awaiting whole=3 but got " + runtime.wholeCount());
                    }
                    assertReading(sensor, 3L, capacity, "after whole insert");
                    assertState(sensor, 3L, capacity, "after whole insert");
                    assertLamp(helper, lampPos, true, "after whole insert");
                    assertSixFaces(helper, sensor, sensorPos, 3L, Direction.NORTH);
                })
                .thenExecute(() -> {
                    IItemHandler handler = insertHandler(box);
                    ItemStack remain = handler.insertItem(0, copperNugget(), false);
                    if (!remain.isEmpty()) {
                        throw new GameTestAssertException(
                                "Expected nugget accepted but got remainder " + remain);
                    }
                })
                .thenWaitUntil(() -> {
                    if (runtime.wholeCount() != 3 || runtime.partialUnits() <= 0) {
                        throw new GameTestAssertException(
                                "Awaiting whole=3 partial>0 but got whole=" + runtime.wholeCount()
                                        + " partial=" + runtime.partialUnits());
                    }
                    assertReading(sensor, 3L, capacity, "after partial unit");
                    assertLamp(helper, lampPos, true, "after partial unit");
                    assertSixFaces(helper, sensor, sensorPos, 3L, Direction.NORTH);
                })
                .thenExecute(() -> {
                    BlockPos absSensor = helper.absolutePos(sensorPos);
                    CompoundTag beforeBox = sourceSave(box, helper);
                    CompoundTag beforeRuntime = runtime.save(helper.getLevel().registryAccess());
                    CompoundTag beforeSensor = sourceSave(sensor, helper);
                    SensorReading direct = presentProgressReading(SensorProgressMeasurements.measure(
                            SensorMeasurementKind.PROGRESSMETER, helper.getLevel(), absSensor,
                            Direction.NORTH));
                    if (direct == null || direct.value() != 3L || direct.max() != capacity) {
                        throw new GameTestAssertException(
                                "Direct measure expected (3," + capacity + ") but got " + direct);
                    }
                    CompoundTag afterBox = sourceSave(box, helper);
                    CompoundTag afterRuntime = runtime.save(helper.getLevel().registryAccess());
                    CompoundTag afterSensor = sourceSave(sensor, helper);
                    if (!beforeBox.equals(afterBox)) {
                        throw new GameTestAssertException("Measure mutated source save data");
                    }
                    if (!beforeRuntime.equals(afterRuntime)) {
                        throw new GameTestAssertException("Measure mutated runtime save data");
                    }
                    if (!beforeSensor.equals(afterSensor)) {
                        throw new GameTestAssertException("Measure mutated sensor save data");
                    }
                    for (int i = 0; i < 20; i++) {
                        SensorReading r = presentProgressReading(SensorProgressMeasurements.measure(
                                SensorMeasurementKind.PROGRESSMETER, helper.getLevel(), absSensor,
                                Direction.NORTH));
                        if (r == null || r.value() != 3L || r.max() != capacity) {
                            throw new GameTestAssertException(
                                    "Repeated measure iteration " + i + " expected (3," + capacity
                                            + ") but got " + r);
                        }
                    }
                    if (!beforeBox.equals(sourceSave(box, helper))
                            || !beforeRuntime.equals(runtime.save(helper.getLevel().registryAccess()))
                            || !beforeSensor.equals(sourceSave(sensor, helper))) {
                        throw new GameTestAssertException("Repeated measure mutated save data");
                    }
                    if (runtime.wholeCount() != 3 || runtime.partialUnits() <= 0) {
                        throw new GameTestAssertException(
                                "Repeated measure changed source whole=" + runtime.wholeCount()
                                        + " partial=" + runtime.partialUnits());
                    }
                    assertReading(sensor, 3L, capacity, "after repeated measure");
                    assertState(sensor, 3L, capacity, "after repeated measure");
                })
                .thenExecute(() -> {
                    IItemHandler handler = insertHandler(box);
                    for (int i = 0; i < 3; i++) {
                        ItemStack extracted = handler.extractItem(1, 1, false);
                        if (extracted.isEmpty() || extracted.getCount() != 1) {
                            throw new GameTestAssertException(
                                    "Expected to extract one whole item at iteration " + i);
                        }
                    }
                    if (runtime.wholeCount() != 0) {
                        throw new GameTestAssertException(
                                "Expected whole=0 after full extraction but got " + runtime.wholeCount());
                    }
                    if (runtime.partialUnits() <= 0) {
                        throw new GameTestAssertException(
                                "Expected fractional partial to remain but got " + runtime.partialUnits());
                    }
                })
                .thenWaitUntil(() -> {
                    assertReading(sensor, 0L, capacity, "after extraction");
                    assertState(sensor, 0L, capacity, "after extraction");
                    assertLamp(helper, lampPos, false, "after extraction");
                    assertSixFaces(helper, sensor, sensorPos, 0L, Direction.NORTH);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void massStorageVerticalSourceSixFaces(GameTestHelper helper) {
        BlockPos sensorPos = new BlockPos(3, 3, 3);
        BlockPos boxPos = sensorPos.above();

        helper.setBlock(sensorPos, sensorState(PROGRESS_SENSOR_ID, Direction.SOUTH));
        MachineBlockEntity sensor = machine(helper, sensorPos);
        sensor.setSensorFacings(Direction.SOUTH, Direction.UP);
        configureGreater(sensor, 0, 1);

        helper.setBlock(boxPos, massBoxState(MASS_BOX_ID, Direction.SOUTH));
        MachineBlockEntity box = machine(helper, boxPos);
        CatalogMassStorageRuntime runtime = massRuntime(box);

        final int capacity = runtime.capacity();
        if (capacity <= 0) {
            throw new GameTestAssertException("Expected positive capacity but got " + capacity);
        }

        if (runtime.wholeCount() != 0 || runtime.partialUnits() != 0) {
            throw new GameTestAssertException(
                    "Expected empty mass storage but got whole=" + runtime.wholeCount()
                            + " partial=" + runtime.partialUnits());
        }

        helper.startSequence()
                .thenWaitUntil(() -> {
                    assertReading(sensor, 0L, capacity, "vertical source empty");
                    assertSixFaces(helper, sensor, sensorPos, 0L, Direction.UP);
                })
                .thenExecute(() -> {
                    IItemHandler handler = box.itemHandler(Direction.UP);
                    if (handler == null) {
                        throw new GameTestAssertException("Expected UP item handler on mass box");
                    }
                    ItemStack remain = handler.insertItem(0, copperIngots(3), false);
                    if (!remain.isEmpty()) {
                        throw new GameTestAssertException(
                                "Expected vertical insert accepted but got remainder " + remain);
                    }
                })
                .thenWaitUntil(() -> {
                    if (runtime.wholeCount() != 3) {
                        throw new GameTestAssertException(
                                "Awaiting whole=3 via vertical insert but got " + runtime.wholeCount());
                    }
                    assertReading(sensor, 3L, capacity, "vertical source after insert");
                    assertState(sensor, 3L, capacity, "vertical source after insert");
                    assertSixFaces(helper, sensor, sensorPos, 3L, Direction.UP);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void twoWireAttenuatedFractionalProgress(GameTestHelper helper) {
        BlockPos sensorPos = new BlockPos(3, 3, 3);
        BlockPos wire1 = sensorPos.north();
        BlockPos wire2 = wire1.north();
        BlockPos power = wire2.north();
        BlockPos lampPos = sensorPos.east();

        helper.setBlock(sensorPos, sensorState(PROGRESS_SENSOR_ID, Direction.SOUTH));
        MachineBlockEntity sensor = machine(helper, sensorPos);
        sensor.setSensorFacings(Direction.SOUTH, Direction.NORTH);
        configureGreater(sensor, 0, 1);

        helper.setBlock(lampPos, Blocks.REDSTONE_LAMP.defaultBlockState());

        helper.setBlock(wire1, wireState(WIRE_ID));
        helper.setBlock(wire2, wireState(WIRE_ID));
        CatalogTransportBlockEntity node1 = node(helper, wire1);
        CatalogTransportBlockEntity node2 = node(helper, wire2);

        helper.startSequence()
                .thenWaitUntil(() -> {
                    if (node1.redstoneRuntime().rawSignal() != 0L
                            || node2.redstoneRuntime().rawSignal() != 0L) {
                        throw new GameTestAssertException("Awaiting unpowered wires at raw 0");
                    }
                    if (node1.redstoneRuntime().progressValue() != 0L
                            || node2.redstoneRuntime().progressValue() != 0L) {
                        throw new GameTestAssertException("Awaiting unpowered wires at progress 0");
                    }
                    assertReading(sensor, 0L, MAX_16000, "unpowered");
                    assertState(sensor, 0L, MAX_16000, "unpowered");
                    assertLamp(helper, lampPos, false, "unpowered");
                })
                .thenExecute(() -> helper.setBlock(power, Blocks.REDSTONE_BLOCK))
                .thenIdle(2)
                .thenExecute(() -> {
                    long raw1 = node1.redstoneRuntime().rawSignal();
                    long raw2 = node2.redstoneRuntime().rawSignal();
                    if (raw2 != FULL_RAW) {
                        throw new GameTestAssertException(
                                "Node2 nearest power raw expected " + FULL_RAW + " but was " + raw2);
                    }
                    if (raw1 != TWO_LEG_RAW) {
                        throw new GameTestAssertException(
                                "Node1 two-leg raw expected " + TWO_LEG_RAW + " but was " + raw1);
                    }
                    long progress1 = node1.redstoneRuntime().progressValue();
                    if (progress1 != TWO_LEG_PROGRESS) {
                        throw new GameTestAssertException(
                                "Expected node1 progress " + TWO_LEG_PROGRESS + " but was " + progress1);
                    }
                    if (progress1 == 14000L || progress1 == 15000L || progress1 % 1000L == 0L) {
                        throw new GameTestAssertException(
                                "Expected fractional progress, got integer-level " + progress1);
                    }
                })
                .thenWaitUntil(() -> {
                    assertReading(sensor, TWO_LEG_PROGRESS, MAX_16000, "attenuated progress");
                    assertState(sensor, TWO_LEG_PROGRESS, MAX_16000, "attenuated progress");
                    assertLamp(helper, lampPos, true, "attenuated progress");
                    assertSixFaces(helper, sensor, sensorPos, TWO_LEG_PROGRESS, Direction.NORTH);
                })
                .thenExecute(() -> helper.setBlock(power, Blocks.AIR))
                .thenWaitUntil(() -> {
                    if (node1.redstoneRuntime().rawSignal() != 0L
                            || node2.redstoneRuntime().rawSignal() != 0L) {
                        throw new GameTestAssertException(
                                "Awaiting raw 0 after source removal but got "
                                        + node1.redstoneRuntime().rawSignal() + "/"
                                        + node2.redstoneRuntime().rawSignal());
                    }
                    assertReading(sensor, 0L, MAX_16000, "after source removal");
                    assertState(sensor, 0L, MAX_16000, "after source removal");
                    assertLamp(helper, lampPos, false, "after source removal");
                })
                .thenExecute(() -> helper.setBlock(wire1, Blocks.AIR))
                .thenWaitUntil(() -> {
                    assertReading(sensor, 0L, 0L, "after measured wire removal");
                    assertState(sensor, 0L, 0L, "after measured wire removal");
                    assertLamp(helper, lampPos, false, "after measured wire removal");
                })
                .thenSucceed();
    }

private static net.minecraft.nbt.CompoundTag progressLifecyclePanel(MachineBlockEntity be) {
        return org.gt6modern.neoforge.machine.SensorPanelCodec.save(
                be.sensorState(), be.sensorFrontFacing(), be.sensorInputFacing());
    }

    private static MachineBlockEntity progressLifecycleShell(BlockPos absPos, int id, Direction facing) {
        BlockState state = sensorState(id, facing);
        if (!(state.getBlock() instanceof net.minecraft.world.level.block.EntityBlock entityBlock)) {
            throw new GameTestAssertException("Sensor block not an EntityBlock: " + id);
        }
        MachineBlockEntity be = (MachineBlockEntity) entityBlock.newBlockEntity(absPos, state);
        if (be == null) {
            throw new GameTestAssertException("newBlockEntity returned null for sensor " + id);
        }
        return be;
    }

    private static void progressLifecycleCleanup(GameTestHelper helper, Runnable cleanup) {
        helper.testInfo.addListener(new net.minecraft.gametest.framework.GameTestListener() {
            @Override
            public void testStructureLoaded(net.minecraft.gametest.framework.GameTestInfo info) {
            }

            @Override
            public void testPassed(net.minecraft.gametest.framework.GameTestInfo info,
                                   net.minecraft.gametest.framework.GameTestRunner runner) {
                cleanup.run();
            }

            @Override
            public void testFailed(net.minecraft.gametest.framework.GameTestInfo info,
                                   net.minecraft.gametest.framework.GameTestRunner runner) {
                cleanup.run();
            }

            @Override
            public void testAddedForRerun(net.minecraft.gametest.framework.GameTestInfo oldInfo,
                                          net.minecraft.gametest.framework.GameTestInfo newInfo,
                                          net.minecraft.gametest.framework.GameTestRunner runner) {
                cleanup.run();
            }
        });
    }

    private static void progressLifecycleFrozen(MachineBlockEntity be, net.minecraft.nbt.CompoundTag panel,
                                                SensorReading raw, int actualDirty, int expectedDirty,
                                                String label) {
        if (!progressLifecyclePanel(be).equals(panel)) {
            throw new GameTestAssertException(label + " panel changed: expected " + panel
                    + " but got " + progressLifecyclePanel(be));
        }
        Optional<SensorReading> reading = be.sensorReading();
        if (reading.isEmpty() || !reading.get().equals(raw)) {
            throw new GameTestAssertException(label + " raw reading changed: expected " + raw
                    + " but got " + reading);
        }
        if (actualDirty != expectedDirty) {
            throw new GameTestAssertException(label + " dirty count changed: expected "
                    + expectedDirty + " but got " + actualDirty);
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 600)
    public static void progressMassLifecyclePhysicalUnloadSaveRestoreAndReplacement(GameTestHelper helper) {
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        BlockPos sensorPos = new BlockPos(152004, 200, 152004);
        BlockPos massPos = sensorPos.above();
        int cx = sensorPos.getX() >> 4;
        int cz = sensorPos.getZ() >> 4;
        long chunkKey = net.minecraft.world.level.ChunkPos.asLong(cx, cz);

        if ((massPos.getX() >> 4) != cx || (massPos.getZ() >> 4) != cz) {
            throw new GameTestAssertException("mass must be in same chunk as sensor");
        }
        if (level.getForcedChunks().contains(chunkKey)) {
            throw new GameTestAssertException("fixture chunk already force-loaded");
        }
        if (!level.getBlockState(sensorPos).isAir() || !level.getBlockState(massPos).isAir()) {
            throw new GameTestAssertException("lifecycle fixture would overwrite non-air");
        }

        final boolean[] placed = {false};
        final boolean[] forcedOwned = {false};
        Runnable cleanup = () -> {
            try {
                if (placed[0]) {
                    level.setBlockAndUpdate(sensorPos, Blocks.AIR.defaultBlockState());
                    level.setBlockAndUpdate(massPos, Blocks.AIR.defaultBlockState());
                }
            } finally {
                placed[0] = false;
                if (forcedOwned[0]) {
                    forcedOwned[0] = false;
                    level.setChunkForced(cx, cz, false);
                }
            }
        };
        progressLifecycleCleanup(helper, cleanup);

        final MachineBlockEntity oldSensor;
        final MachineBlockEntity oldMass;
        final net.minecraft.world.level.chunk.LevelChunk oldChunk;
        final CatalogMassStorageRuntime runtime;
        final int capacity;

        final int[] oldDirtyAtUnload = new int[1];
        final net.minecraft.nbt.CompoundTag[] panelAtUnload = new net.minecraft.nbt.CompoundTag[1];
        final SensorReading[] rawAtUnload = new SensorReading[1];

        final net.minecraft.nbt.CompoundTag[] removedSensorPanel = new net.minecraft.nbt.CompoundTag[1];
        final SensorReading[] removedSensorRaw = new SensorReading[1];
        final int[] removedSensorDirty = new int[1];
        final int[] oldDirty = {0};
        final int[] freshDirty = {0};
        final MachineBlockEntity[] removedFresh = {null};

        try {
            level.setChunkForced(cx, cz, true);
            forcedOwned[0] = true;
            oldChunk = level.getChunk(cx, cz);
            placed[0] = true;
            level.setBlock(sensorPos, sensorState(PROGRESS_SENSOR_ID, Direction.WEST), 3);
            level.setBlock(massPos, massBoxState(MASS_BOX_ID, Direction.SOUTH), 3);

            if (!(level.getBlockEntity(sensorPos) instanceof MachineBlockEntity sensor)) {
                throw new GameTestAssertException("no sensor block entity after placement");
            }
            oldSensor = sensor;
            sensor.setSensorFacings(Direction.WEST, Direction.UP);
            configureGreater(sensor, 2, 3);
            SensorState state = sensor.sensorState();
            if (!state.hexadecimal()) {
                state.toggleHexadecimal();
            }
            sensor.sensorPanelChanged(false);
            sensor.observeChangedForTest(() -> oldDirty[0]++);

            if (!(level.getBlockEntity(massPos) instanceof MachineBlockEntity mass)) {
                throw new GameTestAssertException("no mass block entity after placement");
            }
            oldMass = mass;
            runtime = massRuntime(mass);
            capacity = runtime.capacity();
            if (capacity <= 0) {
                throw new GameTestAssertException("expected positive mass capacity but got " + capacity);
            }
            IItemHandler massHandler = mass.itemHandler(Direction.UP);
            if (massHandler == null) {
                throw new GameTestAssertException("expected UP item handler on mass box");
            }
            ItemStack ingotRemain = massHandler.insertItem(0, copperIngots(9), false);
            if (!ingotRemain.isEmpty()) {
                throw new GameTestAssertException("expected 9 ingots accepted but got " + ingotRemain);
            }
            ItemStack nuggetRemain = massHandler.insertItem(0, copperNugget(), false);
            if (!nuggetRemain.isEmpty()) {
                throw new GameTestAssertException("expected nugget accepted but got " + nuggetRemain);
            }
        } catch (RuntimeException | Error e) {
            cleanup.run();
            throw e;
        }

        helper.startSequence()
                .thenWaitUntil(() -> {
                    if (runtime.wholeCount() != 9 || runtime.partialUnits() <= 0) {
                        throw new GameTestAssertException(
                                "awaiting mass whole=9 partial>0 but got whole="
                                        + runtime.wholeCount() + " partial=" + runtime.partialUnits());
                    }
                    assertReading(oldSensor, 9L, capacity, "before unload");
                    assertState(oldSensor, 9L, capacity, "before unload");
                    for (int v : oldSensor.sensorState().averagingValues()) {
                        if (v != 9) {
                            throw new GameTestAssertException("averaging entry must be 9 but was " + v);
                        }
                    }
                })
                .thenExecute(() -> {
                    net.minecraft.nbt.CompoundTag full = sourceSave(oldSensor, helper);
                    net.minecraft.nbt.CompoundTag savedSensor =
                            full.getCompound("gt6modern_machine").getCompound("sensor");
                    if (savedSensor.getInt("schema_version") != 2) {
                        throw new GameTestAssertException("expected sensor schema_version 2");
                    }
                    net.minecraft.nbt.CompoundTag codecPanel = progressLifecyclePanel(oldSensor);
                    if (!savedSensor.equals(codecPanel)) {
                        throw new GameTestAssertException(
                                "full save authoritative tag must equal SensorPanelCodec.save");
                    }
                    if (!codecPanel.contains("averaging", net.minecraft.nbt.Tag.TAG_INT_ARRAY)) {
                        throw new GameTestAssertException("codec panel must contain averaging array");
                    }

                    MachineBlockEntity shell =
                            progressLifecycleShell(sensorPos, PROGRESS_SENSOR_ID, Direction.WEST);
                    shell.loadWithComponents(full, level.registryAccess());
                    if (shell.sensorReading().isPresent()) {
                        throw new GameTestAssertException("shell raw reading must be empty after load");
                    }
                    if (!progressLifecyclePanel(shell).equals(codecPanel)) {
                        throw new GameTestAssertException("shell panel must match full-save panel");
                    }

                    net.minecraft.nbt.CompoundTag update = oldSensor.getUpdateTag(level.registryAccess());
                    if (update.contains("gt6modern_machine")) {
                        throw new GameTestAssertException(
                                "update tag must not carry authoritative machine data");
                    }
                    if (!update.contains("gt6modern_sensor_visual", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
                        throw new GameTestAssertException(
                                "update tag must carry gt6modern_sensor_visual");
                    }
                    net.minecraft.nbt.CompoundTag visual =
                            update.getCompound("gt6modern_sensor_visual");
                    if (visual.getInt("schema_version") != 1) {
                        throw new GameTestAssertException("visual payload must carry schema 1");
                    }
                    if (visual.contains("averaging") || visual.contains("current_value")
                            || visual.contains("current_max") || visual.contains("averaging_index")) {
                        throw new GameTestAssertException("visual payload must omit authoritative fields");
                    }
                    var visualPanel =
                            org.gt6modern.neoforge.machine.SensorPanelCodec.loadVisual(visual);
                    if (!visualPanel.equals(oldSensor.sensorPanelVisual())) {
                        throw new GameTestAssertException("visual must match live sensorPanelVisual");
                    }
                    MachineBlockEntity clientShell =
                            progressLifecycleShell(sensorPos, PROGRESS_SENSOR_ID, Direction.WEST);
                    net.minecraft.nbt.CompoundTag beforeClient = progressLifecyclePanel(clientShell);
                    clientShell.handleUpdateTag(update, level.registryAccess());
                    if (!progressLifecyclePanel(clientShell).equals(beforeClient)) {
                        throw new GameTestAssertException(
                                "client authority must stay untouched by update tag");
                    }
                    var decodedVisual =
                            org.gt6modern.neoforge.machine.SensorPanelCodec.loadVisual(visual);
                    if (!decodedVisual.equals(clientShell.sensorPanelVisual())) {
                        throw new GameTestAssertException(
                                "decoded visual must match shell sensorPanelVisual");
                    }
                })
                .thenExecute(() -> {
                    if (oldSensor.observedServerTicks() <= 0) {
                        throw new GameTestAssertException("awaiting native observed ticks before unload");
                    }
                    level.getChunkSource().save(true);
                    level.setChunkForced(cx, cz, false);
                    forcedOwned[0] = false;
                })
                .thenWaitUntil(() -> {
                    if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                        throw new GameTestAssertException("fixture chunk not unloaded yet");
                    }
                    if (!oldSensor.isRemoved() || !oldMass.isRemoved()) {
                        throw new GameTestAssertException(
                                "old sensor/mass block entities not removed on unload");
                    }
                })
                .thenExecute(() -> {
                    panelAtUnload[0] = progressLifecyclePanel(oldSensor);
                    rawAtUnload[0] = GameTestAssertions.present(oldSensor.sensorReading(), "B04ProgressSensorGameTests.java:759: oldSensor.sensorReading()");
                    oldDirtyAtUnload[0] = oldDirty[0];
                })
                .thenIdle(5)
                .thenExecute(() -> {
                    if (level.getChunkSource().getChunkNow(cx, cz) != null) {
                        throw new GameTestAssertException("spontaneous chunk reload detected");
                    }
                    progressLifecycleFrozen(oldSensor, panelAtUnload[0], rawAtUnload[0],
                            oldDirty[0], oldDirtyAtUnload[0], "unloaded old sensor");
                })
                .thenExecute(() -> {
                    level.setChunkForced(cx, cz, true);
                    forcedOwned[0] = true;
                    net.minecraft.world.level.chunk.LevelChunk reloaded = level.getChunk(cx, cz);
                    if (reloaded == oldChunk) {
                        throw new GameTestAssertException("expected fresh chunk instance after reload");
                    }
                    if (!(level.getBlockEntity(sensorPos) instanceof MachineBlockEntity fresh)
                            || fresh == oldSensor) {
                        throw new GameTestAssertException("sensor not restored as fresh block entity");
                    }
                    if (!(level.getBlockEntity(massPos) instanceof MachineBlockEntity freshMass)
                            || freshMass == oldMass) {
                        throw new GameTestAssertException("mass not restored as fresh block entity");
                    }
                    if (fresh.sensorFrontFacing() != Direction.WEST
                            || fresh.sensorInputFacing() != Direction.UP) {
                        throw new GameTestAssertException(
                                "restored facings must be WEST/UP but were "
                                        + fresh.sensorFrontFacing() + "/" + fresh.sensorInputFacing());
                    }
                    SensorState freshState = fresh.sensorState();
                    if (freshState.mode() != SensorMode.GREATER || freshState.setPoint() != 2
                            || freshState.averagingLength() != 3 || !freshState.hexadecimal()) {
                        throw new GameTestAssertException(
                                "restored sensor config mismatch: mode=" + freshState.mode()
                                        + " setpoint=" + freshState.setPoint()
                                        + " avg=" + freshState.averagingLength()
                                        + " hex=" + freshState.hexadecimal());
                    }
                    if (fresh.sensorReading().isPresent()) {
                        throw new GameTestAssertException("fresh sensor raw reading must be empty");
                    }
                    if (!progressLifecyclePanel(fresh).equals(panelAtUnload[0])) {
                        throw new GameTestAssertException("fresh panel must equal final-at-unload panel");
                    }
                    fresh.observeChangedForTest(() -> freshDirty[0]++);
                    CatalogMassStorageRuntime freshRuntime = massRuntime(freshMass);
                    if (freshRuntime.wholeCount() != 9 || freshRuntime.partialUnits() <= 0) {
                        throw new GameTestAssertException(
                                "fresh mass must retain whole=9 partial>0 but got whole="
                                        + freshRuntime.wholeCount() + " partial="
                                        + freshRuntime.partialUnits());
                    }
                })
                .thenWaitUntil(() -> {
                    MachineBlockEntity be = (MachineBlockEntity) level.getBlockEntity(sensorPos);
                    if (be == null) {
                        throw new GameTestAssertException("reloaded sensor missing");
                    }
                    if (be.observedServerTicks() <= 0) {
                        throw new GameTestAssertException("awaiting native observed ticks after reload");
                    }
                    assertReading(be, 9L, capacity, "reloaded");
                    assertState(be, 9L, capacity, "reloaded");
                })
                .thenExecute(() -> {
                    MachineBlockEntity be = (MachineBlockEntity) level.getBlockEntity(sensorPos);
                    level.setBlockAndUpdate(sensorPos, Blocks.AIR.defaultBlockState());
                    if (!be.isRemoved()) {
                        throw new GameTestAssertException("removed sensor must report isRemoved");
                    }
                    removedFresh[0] = be;
                    removedSensorPanel[0] = progressLifecyclePanel(be);
                    removedSensorRaw[0] = GameTestAssertions.present(be.sensorReading(), "B04ProgressSensorGameTests.java:834: be.sensorReading()");
                    removedSensorDirty[0] = freshDirty[0];

                    MachineBlockEntity liveMass =
                            (MachineBlockEntity) level.getBlockEntity(massPos);
                    IItemHandler liveHandler = liveMass.itemHandler(Direction.UP);
                    if (liveHandler == null) {
                        throw new GameTestAssertException("expected UP item handler on live mass box");
                    }
                    ItemStack remain = liveHandler.insertItem(0, copperIngots(1), false);
                    if (!remain.isEmpty()) {
                        throw new GameTestAssertException(
                                "expected further ingot accepted but got " + remain);
                    }
                })
                .thenWaitUntil(() -> {
                    CatalogMassStorageRuntime liveRuntime =
                            massRuntime((MachineBlockEntity) level.getBlockEntity(massPos));
                    if (liveRuntime.wholeCount() != 10) {
                        throw new GameTestAssertException(
                                "awaiting live mass whole=10 but got " + liveRuntime.wholeCount());
                    }
                })
                .thenExecute(() -> {
                    level.setBlock(sensorPos, sensorState(PROGRESS_SENSOR_ID, Direction.WEST), 3);
                    if (!(level.getBlockEntity(sensorPos) instanceof MachineBlockEntity replacement)
                            || replacement == oldSensor) {
                        throw new GameTestAssertException(
                                "replacement sensor must be fresh block entity");
                    }
                    replacement.setSensorFacings(Direction.WEST, Direction.UP);
                    configureGreater(replacement, 0, 1);
                    progressLifecycleFrozen(oldSensor, panelAtUnload[0], rawAtUnload[0],
                            oldDirty[0], oldDirtyAtUnload[0], "old unloaded sensor");
                })
                .thenWaitUntil(() -> {
                    MachineBlockEntity replacement =
                            (MachineBlockEntity) level.getBlockEntity(sensorPos);
                    if (replacement == null) {
                        throw new GameTestAssertException("replacement sensor missing");
                    }
                    if (replacement.observedServerTicks() <= 0) {
                        throw new GameTestAssertException("awaiting replacement observed ticks");
                    }
                    assertReading(replacement, 10L, capacity, "replacement");
                    progressLifecycleFrozen(oldSensor, panelAtUnload[0], rawAtUnload[0],
                            oldDirty[0], oldDirtyAtUnload[0], "old unloaded sensor");
                })
                .thenExecute(() -> {
                    MachineBlockEntity removedMass = (MachineBlockEntity) level.getBlockEntity(massPos);
                    if (removedMass == null) {
                        throw new GameTestAssertException("live source mass missing before removal");
                    }
                    level.setBlockAndUpdate(massPos, Blocks.AIR.defaultBlockState());
                    if (!removedMass.isRemoved()) {
                        throw new GameTestAssertException("source mass must report isRemoved");
                    }
                })
                .thenWaitUntil(() -> {
                    MachineBlockEntity replacement = (MachineBlockEntity) level.getBlockEntity(sensorPos);
                    if (replacement == null) {
                        throw new GameTestAssertException("sensor missing after source removal");
                    }
                    assertReading(replacement, 0L, 0L, "sensor after source removal");
                })
                .thenExecute(() -> {
                    level.setBlock(massPos, massBoxState(MASS_BOX_ID, Direction.SOUTH), 3);
                    if (!level.getBlockState(massPos).isAir()
                            && !(level.getBlockEntity(massPos) instanceof MachineBlockEntity)) {
                        throw new GameTestAssertException("replacement mass not present");
                    }
                    MachineBlockEntity newMass =
                            (MachineBlockEntity) level.getBlockEntity(massPos);
                    if (newMass == null) {
                        throw new GameTestAssertException("replacement mass block entity missing");
                    }
                    CatalogMassStorageRuntime newRuntime = massRuntime(newMass);
                    if (newRuntime.wholeCount() != 0 || newRuntime.partialUnits() != 0) {
                        throw new GameTestAssertException(
                                "replacement mass must start empty but got whole="
                                        + newRuntime.wholeCount() + " partial="
                                        + newRuntime.partialUnits());
                    }
                    IItemHandler newHandler = newMass.itemHandler(Direction.UP);
                    if (newHandler == null) {
                        throw new GameTestAssertException(
                                "expected UP item handler on replacement mass box");
                    }
                    ItemStack remain = newHandler.insertItem(0, copperIngots(4), false);
                    if (!remain.isEmpty()) {
                        throw new GameTestAssertException(
                                "expected 4 ingots accepted but got " + remain);
                    }
                })
                .thenWaitUntil(() -> {
                    MachineBlockEntity replacement =
                            (MachineBlockEntity) level.getBlockEntity(sensorPos);
                    if (replacement == null) {
                        throw new GameTestAssertException("replacement sensor missing");
                    }
                    assertReading(replacement, 4L, capacity, "replacement after refill");
                })
                .thenExecute(() -> {
                    progressLifecycleFrozen(removedFresh[0], removedSensorPanel[0],
                            removedSensorRaw[0], freshDirty[0], removedSensorDirty[0],
                            "removed fresh sensor");
                    progressLifecycleFrozen(oldSensor, panelAtUnload[0], rawAtUnload[0],
                            oldDirty[0], oldDirtyAtUnload[0], "old unloaded sensor");
                })
                .thenSucceed();
    }


    private static final int OWNER_X = 156015;
    private static final int OWNER_Y = 200;
    private static final int OWNER_Z = 156008;


    // ---- 夹具：由 PressureUnloadFixture 精简而来，仅保留本测试所需 ----

    private static final class ProgressNonFullFixture implements AutoCloseable {
        final net.minecraft.server.level.ServerLevel level;
        final net.minecraft.world.level.ChunkPos ownerChunk;
        final net.minecraft.world.level.ChunkPos sourceChunk;
        final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> ownTicket =
                net.minecraft.server.level.TicketType.create("b04_progress_nonfull", java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong));

        boolean ownerTicketAdded;
        boolean sourceTicketAdded;
        boolean placed;
        boolean cleaned;

        ProgressNonFullFixture(net.minecraft.server.level.ServerLevel level, net.minecraft.world.level.ChunkPos ownerChunk, net.minecraft.world.level.ChunkPos sourceChunk) {
            this.level = level;
            this.ownerChunk = ownerChunk;
            this.sourceChunk = sourceChunk;
        }

        void loadBoth() {
            level.getChunkSource().addRegionTicket(ownTicket, ownerChunk, 0, ownerChunk);
            ownerTicketAdded = true;
            level.getChunkSource().addRegionTicket(ownTicket, sourceChunk, 0, sourceChunk);
            sourceTicketAdded = true;
            level.getChunk(ownerChunk.x, ownerChunk.z);
            level.getChunk(sourceChunk.x, sourceChunk.z);
        }

        net.minecraft.world.level.chunk.LevelChunk requireOwner() {
            net.minecraft.world.level.chunk.LevelChunk c = level.getChunkSource().getChunkNow(ownerChunk.x, ownerChunk.z);
            if (c == null) {
                throw new GameTestAssertException("Owner chunk not loaded " + ownerChunk);
            }
            return c;
        }

        net.minecraft.world.level.chunk.LevelChunk requireSource() {
            net.minecraft.world.level.chunk.LevelChunk c = level.getChunkSource().getChunkNow(sourceChunk.x, sourceChunk.z);
            if (c == null) {
                throw new GameTestAssertException("Source chunk not loaded " + sourceChunk);
            }
            return c;
        }

        void removeSourceTicket() {
            if (sourceTicketAdded) {
                level.getChunkSource().removeRegionTicket(ownTicket, sourceChunk, 0, sourceChunk);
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
                if (placed) {
                    BlockPos ownerPos = new BlockPos(OWNER_X, OWNER_Y, OWNER_Z);
                    BlockPos sourcePos = ownerPos.east();
                    if (!level.getChunkSource().getChunkNow(ownerPos.getX() >> 4, ownerPos.getZ() >> 4).getBlockState(ownerPos).isAir()) {
                        level.setBlock(ownerPos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                    }
                    if (!level.getChunkSource().getChunkNow(sourcePos.getX() >> 4, sourcePos.getZ() >> 4).getBlockState(sourcePos).isAir()) {
                        level.setBlock(sourcePos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            } finally {
                if (ownerTicketAdded) {
                    level.getChunkSource().removeRegionTicket(ownTicket, ownerChunk, 0, ownerChunk);
                    ownerTicketAdded = false;
                }
                if (sourceTicketAdded) {
                    level.getChunkSource().removeRegionTicket(ownTicket, sourceChunk, 0, sourceChunk);
                    sourceTicketAdded = false;
                }
            }
        }
    }

    // 由 pressureUnloadAssertNoUnknownTicket 原样拷贝（只读），类型完全一致。
    private static void progressNoUnknownTicket(net.minecraft.server.level.ServerLevel level, net.minecraft.world.level.ChunkPos pos) {
        try {
            net.minecraft.server.level.ServerChunkCache cache = level.getChunkSource();
            java.lang.reflect.Field dmField = net.minecraft.server.level.ServerChunkCache.class.getDeclaredField("distanceManager");
            dmField.setAccessible(true);
            net.minecraft.server.level.DistanceManager dm =
                    (net.minecraft.server.level.DistanceManager) dmField.get(cache);
            java.lang.reflect.Field ticketsField = net.minecraft.server.level.DistanceManager.class.getDeclaredField("tickets");
            ticketsField.setAccessible(true);
            @SuppressWarnings("unchecked")
            java.util.Map<Long, net.minecraft.util.SortedArraySet<net.minecraft.server.level.Ticket<?>>> tickets =
                    (java.util.Map<Long, net.minecraft.util.SortedArraySet<net.minecraft.server.level.Ticket<?>>>) ticketsField.get(dm);
            net.minecraft.util.SortedArraySet<net.minecraft.server.level.Ticket<?>> set = tickets.get(pos.toLong());
            if (set != null) {
                for (net.minecraft.server.level.Ticket<?> ticket : set) {
                    if (ticket.getType() == net.minecraft.server.level.TicketType.UNKNOWN) {
                        throw new GameTestAssertException("UNKNOWN ticket for absent chunk " + pos);
                    }
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    // ---- 测试本体 ----

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 600)
    public static void progressMassSourceNonFullDoesNotLoadAndRecovers(GameTestHelper helper) {
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        BlockPos ownerPos = new BlockPos(OWNER_X, OWNER_Y, OWNER_Z);
        BlockPos sourcePos = ownerPos.east();
        net.minecraft.world.level.ChunkPos ownerChunk = new net.minecraft.world.level.ChunkPos(ownerPos);
        net.minecraft.world.level.ChunkPos sourceChunk = new net.minecraft.world.level.ChunkPos(sourcePos);

        if (level.getForcedChunks().contains(ownerChunk.toLong())
                || level.getForcedChunks().contains(sourceChunk.toLong())) {
            throw new GameTestAssertException("Pre-existing forced ticket on fixture chunks");
        }

        ProgressNonFullFixture fixture = new ProgressNonFullFixture(level, ownerChunk, sourceChunk);
        progressLifecycleCleanup(helper, fixture::close);

        try {
            // 全部 FULL 可用时初始化源（质量箱）与传感器。
            fixture.loadBoth();
            net.minecraft.world.level.chunk.LevelChunk ownerChunkNow = fixture.requireOwner();
            net.minecraft.world.level.chunk.LevelChunk sourceChunkNow = fixture.requireSource();

            if (!ownerChunkNow.getBlockState(ownerPos).isAir()) {
                throw new GameTestAssertException("Expected air at sensor " + ownerPos);
            }
            if (!sourceChunkNow.getBlockState(sourcePos).isAir()) {
                throw new GameTestAssertException("Expected air at pipe " + sourcePos);
            }

            // 源：MASS_BOX 面向 SOUTH，插入 7 铜锭且无剩余。
            level.setBlock(sourcePos, massBoxState(MASS_BOX_ID, Direction.SOUTH), 3);
            fixture.placed = true;
            MachineBlockEntity mass = (MachineBlockEntity) fixture.requireSource().getBlockEntities().get(sourcePos);
            if (mass == null) {
                throw new GameTestAssertException("Missing source block entity");
            }
            if (mass.massStorage() == null) {
                throw new GameTestAssertException("Missing mass storage");
            }
            IItemHandler sourceHandler = mass.itemHandler(Direction.UP);
            if (sourceHandler == null) {
                throw new GameTestAssertException("Expected IItemHandler at " + sourcePos);
            }
            net.minecraft.world.item.ItemStack remainder =
                    sourceHandler.insertItem(0, copperIngots(7), false);
            if (!remainder.isEmpty()) {
                throw new GameTestAssertException("Mass box insert remainder " + remainder);
            }
            long capacity = mass.massStorage().capacity();

            // 主：SENSOR31018 面向 SOUTH，配置 facings / mode / averagingLen。
            level.setBlock(ownerPos, sensorState(PROGRESS_SENSOR_ID, Direction.SOUTH), 3);
            MachineBlockEntity sensor = (MachineBlockEntity) fixture.requireOwner().getBlockEntities().get(ownerPos);
            if (sensor == null) {
                throw new GameTestAssertException("Missing sensor block entity");
            }
            sensor.setSensorFacings(Direction.SOUTH, Direction.EAST);
            SensorState state = sensor.sensorState();
            while (state.mode() != SensorMode.DISPLAY) {
                state.cycleMode();
            }
            state.setAveragingLength(1);
            sensor.sensorPanelChanged(false);

            // 不调用任何 serverTick 于 setup。

            helper.startSequence()
                    .thenIdle(3)
                    .thenExecute(fixture::removeSourceTicket)
                    .thenWaitUntil(() -> {
                        if (level.getChunkSource().getChunkNow(sourceChunk.x, sourceChunk.z) != null) {
                            throw new GameTestAssertException("Awaiting source unavailable");
                        }
                        if (level.getChunkSource().getChunkNow(ownerChunk.x, ownerChunk.z) == null) {
                            throw new GameTestAssertException("Owner chunk unloaded");
                        }
                        if (sensor.isRemoved()) {
                            throw new GameTestAssertException("Sensor removed while source left FULL availability");
                        }
                    })
                    .thenExecute(() -> {
                        // 传感器读数应为空（无有效源）。
                        if (sensor.sensorReading().isPresent()) {
                            throw new GameTestAssertException("Expected empty reading while source unavailable");
                        }
                        // 显式注册 BE（区域 33，原生 BE tick 不自动；注册仅一次）。
                        MachineBlockEntity.serverTick(level, ownerPos, sensor.getBlockState(), sensor);
                        if (sensor.sensorReading().isPresent()) {
                            throw new GameTestAssertException("Reading must stay empty right after registration");
                        }
                    })
                    .thenWaitUntil(() -> {
                        assertReading(sensor, 0L, 0L, "awaiting ZERO");
                    })
                    .thenExecuteFor(45, () -> {
                        if (level.getChunkSource().getChunkNow(sourceChunk.x, sourceChunk.z) != null) {
                            throw new GameTestAssertException("Source reloaded during hold");
                        }
                        if (sensor.isRemoved()) {
                            throw new GameTestAssertException("Sensor removed during hold");
                        }
                        if (mass.isRemoved()) {
                            throw new GameTestAssertException("Non-FULL source must retain generation-loaded block entity");
                        }
                        if (mass.massStorage().wholeCount() != 7) {
                            throw new GameTestAssertException("Non-FULL source mass count drifted");
                        }
                        for (Direction face : Direction.values()) {
                            if (sensor.sensorRedstoneOn(face) != 0) {
                                throw new GameTestAssertException("Sensor emitted redstone while non-FULL");
                            }
                        }
                        // owner BE map 必须是同一实例。
                        if (fixture.requireOwner().getBlockEntities().get(ownerPos) != sensor) {
                            throw new GameTestAssertException("Sensor BE replaced during hold");
                        }
                        assertReading(sensor, 0L, 0L, "reading must stay ZERO during hold");
                        progressNoUnknownTicket(level, sourceChunk);
                    })
                    .thenExecute(() -> {
                        // 恢复源：重新添加 ownTicket 并主动 getChunk。
                        level.getChunkSource().addRegionTicket(fixture.ownTicket, sourceChunk, 0, sourceChunk);
                        fixture.sourceTicketAdded = true;
                        level.getChunk(sourceChunk.x, sourceChunk.z);
                    })
                    .thenWaitUntil(() -> {
                        assertReading(sensor, 7L, capacity, "awaiting recovery 7/cap");
                        SensorState s = sensor.sensorState();
                        if (s.displayed() != 7) {
                            throw new GameTestAssertException("Awaiting displayed=7 got " + s.displayed());
                        }
                        if (fixture.requireOwner().getBlockEntities().get(ownerPos) != sensor) {
                            throw new GameTestAssertException("Sensor BE replaced during recovery");
                        }
                    })
                    .thenSucceed();
        } catch (RuntimeException | Error e) {
            fixture.close();
            throw e;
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
