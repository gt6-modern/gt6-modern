// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/**
 * B04 natural two-test: EU battery box and LU crystal charger expose live
 * progress through the production progressmeter path. Source and sink are real
 * {@link BatteryBoxBlockEntity} instances; the sensor is a real registered
 * progressmeter. All advancement is natural server ticking; the only synthetic
 * actions are the real external EU/LU receptions performed at each Pre
 * observation and the one-time NBT buffer seed.
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = "gt6modern")
public final class B04BatteryProgressSensorGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_battery_progress";

    private static final int SOURCE_EU = 10080;
    private static final int SOURCE_LU = 10130;
    private static final int CELL_EU = 14010;
    private static final int CELL_LU = 14500;
    private static final int SENSOR = 31018;

    private static final BlockPos SOURCE_REL = new BlockPos(3, 2, 3);
    private static final BlockPos SINK_REL = SOURCE_REL.north();
    private static final BlockPos SENSOR_REL = SOURCE_REL.south();
    private static final BlockPos LAMP_REL = SENSOR_REL.south();

    private static final long SOURCE_SEED = 400;
    private static final long CELL_CAPACITY_EU = 32000;
    private static final long CELL_CAPACITY_LU = 3200000;
    private static final long INJECT_UNITS = 8;
    private static final int INJECT_PACKETS = 2;
    private static final int REQUIRED_TICKS = 42;
    private static final int AVERAGING = 3;
    private static final String BOX_DATA = "gt6modern_battery_box";
    private static final int EXPECTED_MAX = 10240;

    private static final Set<Probe> PROBES = Collections.newSetFromMap(new IdentityHashMap<>());

    private B04BatteryProgressSensorGameTests() {
    }

    static Block catalogBlock(int legacyId) {
        List<MachineCatalogEntry> entries = MachineCatalog.loadDefault().getByLegacyId(legacyId);
        MachineCatalogEntry entry = entries.stream().findFirst().orElseThrow(
            () -> new GameTestAssertException("no catalog entry for legacy id " + legacyId));
        ResourceLocation id = ResourceLocation.parse(entry.id().toString());
        var holder = Gt6Blocks.machineBlocks().get(id);
        if (holder == null) {
            throw new GameTestAssertException("no registered block holder for " + id);
        }
        Block block = holder.get();
        if (block == null) {
            throw new GameTestAssertException("no registered block for " + id);
        }
        return block;
    }

    static BlockState facingState(Block block, Direction facing) {
        BlockState state = block.defaultBlockState();
        if (state.hasProperty(BlockStateProperties.FACING)) {
            state = state.setValue(BlockStateProperties.FACING, facing);
        } else if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
            state = state.setValue(HorizontalDirectionalBlock.FACING, facing);
        }
        return state;
    }

    static BatteryBoxBlockEntity placeBox(GameTestHelper helper, BlockPos pos, int legacyId, Direction facing) {
        helper.setBlock(pos, facingState(catalogBlock(legacyId), facing));
        BlockEntity be = helper.getBlockEntity(pos);
        if (!(be instanceof BatteryBoxBlockEntity box)) {
            throw new GameTestAssertException("block at " + pos + " is not a battery box");
        }
        return box;
    }

    static MachineBlockEntity placeSensor(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, facingState(catalogBlock(SENSOR), Direction.SOUTH));
        BlockEntity be = helper.getBlockEntity(pos);
        if (!(be instanceof MachineBlockEntity machine)) {
            throw new GameTestAssertException("block at " + pos + " is not a machine block entity");
        }
        machine.setSensorFacings(Direction.SOUTH, Direction.NORTH);
        return machine;
    }

    static ItemStack batteryCell(Block block, long stored, long capacity) {
        ItemStack stack = new ItemStack(block);
        stack.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(stored, capacity));
        return stack;
    }

    static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    static long cellEnergy(BatteryBoxBlockEntity box) {
        long total = 0;
        var handler = box.itemHandler(Direction.NORTH);
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            BatteryItemEnergy component = stack.get(Gt6DataComponents.BATTERY_ENERGY.get());
            if (component != null) {
                total += component.stored();
                continue;
            }
            PortableBatteryItem cell = PortableBatteryItem.of(stack);
            if (cell != null) {
                total += cell.storedFor(stack);
            }
        }
        return total;
    }

    static long bufferEnergy(BatteryBoxBlockEntity box) {
        return box.energyStored();
    }

    static void seedBuffer(BatteryBoxBlockEntity box, ServerLevel level, long energy) {
        CompoundTag saved = box.saveWithoutMetadata(level.registryAccess());
        if (!saved.contains(BOX_DATA)) {
            throw new GameTestAssertException("battery box payload missing from snapshot");
        }
        CompoundTag data = saved.getCompound(BOX_DATA);
        data.putLong("energy", energy);
        saved.put(BOX_DATA, data);
        box.loadWithComponents(saved, level.registryAccess());
        require(box.energyStored() == energy, "buffer seed failed: " + box.energyStored());
    }

    static CompoundTag snapshot(BatteryBoxBlockEntity box, ServerLevel level) {
        return box.saveWithoutMetadata(level.registryAccess());
    }

    // ==================================================================
    // natural probe
    // ==================================================================

    static final class Probe {
        final ServerLevel level;
        final BlockPos sourcePos;
        final BlockPos sinkPos;
        final BlockPos sensorPos;
        final Direction sourceFront;
        final Direction sensorInput;
        final Direction sensorOutput;
        final EnergyTypeId packetType;
        final long cellCapacity;

        final int[] oracle = new int[AVERAGING];
        int oracleIndex;

        long initialTotal;
        long initialSourceCell;
        long initialSinkTotal;
        long initialEmitted;
        long injected;

        long startTick;
        int samples;
        int dirty;

        // memory of the previous confirmed sample
        boolean pending;
        long prevSourceBuffer;
        long prevSourceCell;
        long prevEmit;
        long prevSinkTotal;

        // snapshot captured at Pre of the sample now awaiting production Post
        boolean rawPresent;
        long rawValue;
        int expectedAverage;
        int expectedMax;
        int expectedRingIndex;
        int dirtyBeforeCommit;

        // normal-phase baseline captured at Pre, asserted unchanged at Post
        boolean preRawPresent;
        long preRawValue;
        long preRawMax;
        int preCurrentValue;
        int preCurrentMax;
        int preAveragingIndex;
        int preDirty;

        boolean initialized;

        boolean sawScan;
        boolean sawEmit;
        boolean sawBufferChange;
        boolean sawReception;

        MachineBlockEntity observedSensor;

        volatile boolean done;
        RuntimeException failure;

        Probe(ServerLevel level, BlockPos sourcePos, BlockPos sinkPos, BlockPos sensorPos,
              EnergyTypeId packetType, long cellCapacity) {
            this.level = level;
            this.sourcePos = sourcePos;
            this.sinkPos = sinkPos;
            this.sensorPos = sensorPos;
            this.packetType = packetType;
            this.cellCapacity = cellCapacity;
            this.sourceFront = Direction.NORTH;
            this.sensorInput = Direction.NORTH;
            this.sensorOutput = Direction.SOUTH;
        }

        BatteryBoxBlockEntity source() {
            BlockEntity be = level.getBlockEntity(sourcePos);
            if (!(be instanceof BatteryBoxBlockEntity box)) {
                throw new GameTestAssertException("source missing at " + sourcePos);
            }
            return box;
        }

        BatteryBoxBlockEntity sink() {
            BlockEntity be = level.getBlockEntity(sinkPos);
            if (!(be instanceof BatteryBoxBlockEntity box)) {
                throw new GameTestAssertException("sink missing at " + sinkPos);
            }
            return box;
        }

        MachineBlockEntity sensor() {
            BlockEntity be = level.getBlockEntity(sensorPos);
            if (!(be instanceof MachineBlockEntity machine)) {
                throw new GameTestAssertException("sensor missing at " + sensorPos);
            }
            return machine;
        }

        void finish() {
            if (done) {
                return;
            }
            done = true;
            PROBES.remove(this);
            if (observedSensor != null) {
                observedSensor.observeChangedForTest(null);
                observedSensor = null;
            }
        }

        void fail(RuntimeException cause) {
            if (failure == null) {
                failure = cause;
            } else {
                failure.addSuppressed(cause);
            }
            finish();
        }

        void fail(String message) {
            fail(new GameTestAssertException(message));
        }
    }

    // ==================================================================
    // sequence setup
    // ==================================================================

    static void runProbe(GameTestHelper helper, EnergyTypeId packetType, long capacity, int sourceId, int cellId) {
        ServerLevel level = helper.getLevel();
        Direction inputSide = Direction.NORTH;

        BlockPos sourcePos = helper.absolutePos(SOURCE_REL);
        BlockPos sinkPos = helper.absolutePos(SINK_REL);
        BlockPos sensorPos = helper.absolutePos(SENSOR_REL);

        BatteryBoxBlockEntity source = placeBox(helper, SOURCE_REL, sourceId, Direction.NORTH);
        BatteryBoxBlockEntity sink = placeBox(helper, SINK_REL, sourceId, Direction.NORTH);
        placeSensor(helper, SENSOR_REL);
        helper.setBlock(LAMP_REL, Blocks.REDSTONE_LAMP.defaultBlockState());

        Block cellBlock = catalogBlock(cellId);

        ItemStack sourceCell = batteryCell(cellBlock, 1000, capacity);
        ItemStack sinkCell = batteryCell(cellBlock, 0, capacity);
        require(source.energyStored() == 0, "new source not empty: " + source.energyStored());

        require(source.itemHandler(inputSide).insertItem(0, sourceCell, false).isEmpty(),
            "source cell insert left remainder");
        require(sink.itemHandler(inputSide).insertItem(0, sinkCell, false).isEmpty(),
            "sink cell insert left remainder");

        seedBuffer(source, level, SOURCE_SEED);

        sink.setMachineOn(false);

        Probe probe = new Probe(level, sourcePos, sinkPos, sensorPos, packetType, capacity);
        PROBES.add(probe);

        helper.testInfo.addListener(new GameTestListener() {
            @Override
            public void testStructureLoaded(GameTestInfo info) {
            }

            @Override
            public void testPassed(GameTestInfo info, GameTestRunner runner) {
                probe.finish();
            }

            @Override
            public void testFailed(GameTestInfo info, GameTestRunner runner) {
                probe.finish();
            }

            @Override
            public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) {
                probe.finish();
            }
        });

        helper.startSequence()
            .thenWaitUntil(() -> {
                require(probe.done, "awaiting natural battery Post");
            })
            .thenExecute(() -> {
                if (probe.failure != null) {
                    throw probe.failure;
                }
                require(probe.sawScan, "no cell scan observed");
                require(probe.sawEmit, "no emission observed");
                require(probe.sawBufferChange, "no buffer change observed");
                require(probe.sawReception, "no external reception observed");
                require(probe.samples >= REQUIRED_TICKS,
                    "insufficient verified samples: " + probe.samples);
            })
            .thenSucceed();
    }

    static void cycleTo(MachineBlockEntity sensor, SensorMode target) {
        for (int i = 0; i < SensorMode.values().length + 1; i++) {
            if (sensor.sensorState().mode() == target) {
                return;
            }
            sensor.cycleSensorModeByPlayer();
        }
        if (sensor.sensorState().mode() != target) {
            throw new GameTestAssertException("sensor mode not reached: " + target);
        }
    }

    // ==================================================================
    // pre / post event flow
    // ==================================================================

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onServerTickPre(ServerTickEvent.Pre event) {
        MinecraftServer server = event.getServer();
        if (PROBES.isEmpty()) {
            return;
        }
        List<Probe> copy = List.copyOf(PROBES);
        for (Probe probe : copy) {
            if (probe.done || probe.level.getServer() != server) {
                continue;
            }
            try {
                preProbe(probe);
            } catch (RuntimeException e) {
                probe.fail(e);
            }
        }
    }

    static void preProbe(Probe probe) {
        MachineBlockEntity machine = probe.sensor();

        if (!probe.initialized) {
            machine.setSensorFacings(probe.sensorOutput, probe.sensorInput);
            machine.sensorState().setAveragingLength(AVERAGING);
            machine.sensorState().setSetPoint(0);
            cycleTo(machine, SensorMode.GREATER);
            machine.observeChangedForTest(() -> probe.dirty++);
            probe.observedSensor = machine;

            probe.oracleIndex = machine.sensorState().averagingIndex();
            probe.startTick = probe.level.getServer().getTickCount();
            probe.initialSourceCell = cellEnergy(probe.source());
            probe.initialSinkTotal = bufferEnergy(probe.sink()) + cellEnergy(probe.sink());
            probe.initialEmitted = probe.source().totalEmittedUnits();
            probe.initialTotal = bufferEnergy(probe.source()) + probe.initialSourceCell
                + probe.initialSinkTotal;
            probe.prevSourceBuffer = bufferEnergy(probe.source());
            probe.prevSourceCell = probe.initialSourceCell;
            probe.prevEmit = probe.initialEmitted;
            probe.prevSinkTotal = probe.initialSinkTotal;

            // capture ALL normal-phase baseline fields from the machine so the
            // first Post sees actual values rather than default zeros. This
            // first Pre intentionally skips reception-budget initialization.
            Optional<SensorReading> firstRead = machine.sensorReading();
            probe.preRawPresent = firstRead.isPresent();
            probe.preRawValue = firstRead.map(SensorReading::value).orElse(0L);
            probe.preRawMax = firstRead.map(SensorReading::max).orElse(0L);
            probe.preCurrentValue = machine.sensorState().currentValue();
            probe.preCurrentMax = machine.sensorState().currentMax();
            probe.preAveragingIndex = machine.sensorState().averagingIndex();
            probe.preDirty = probe.dirty;
            probe.initialized = true;
            return;
        }

        // verify the pending sample that was captured before the previous Post
        if (probe.pending) {
            Optional<SensorReading> read = machine.sensorReading();
            require(read.isPresent(), "sensor reading missing on verify");
            require(read.get().value() == probe.rawValue,
                "raw mismatch expected " + probe.rawValue + " got " + read.get().value());
            require(read.get().max() == EXPECTED_MAX,
                "raw max mismatch expected " + EXPECTED_MAX + " got " + read.get().max());
            require(machine.sensorState().currentValue() == probe.expectedAverage,
                "average mismatch expected " + probe.expectedAverage
                    + " got " + machine.sensorState().currentValue());
            require(machine.sensorState().currentMax() == EXPECTED_MAX,
                "currentMax mismatch expected " + EXPECTED_MAX
                    + " got " + machine.sensorState().currentMax());
            require(machine.sensorState().averagingIndex() == probe.expectedRingIndex,
                "ring index mismatch expected " + probe.expectedRingIndex
                    + " got " + machine.sensorState().averagingIndex());
            require(probe.dirty == probe.dirtyBeforeCommit + 1,
                "dirty mismatch expected " + (probe.dirtyBeforeCommit + 1) + " got " + probe.dirty);
            require(machine.sensorState().redstone() == 15,
                "redstone expected 15 got " + machine.sensorState().redstone());

            BlockState sensorState = probe.level.getBlockState(probe.sensorPos);
            require(sensorState.getSignal(probe.level, probe.sensorPos, Direction.NORTH) == 15,
                "actual sensor signal not 15");
            BlockState lampState = probe.level.getBlockState(probe.sensorPos.south());
            require(lampState.getValue(BlockStateProperties.LIT),
                "south lamp not lit");

            probe.samples++;
            probe.pending = false;
        }

        if (probe.samples >= REQUIRED_TICKS
            && probe.level.getServer().getTickCount() - probe.startTick >= REQUIRED_TICKS) {
            probe.finish();
            return;
        }

        // real external reception on the SOUTH side (never the front NORTH)
        BatteryBoxBlockEntity source = probe.source();
        Gt6EnergyHandler handler = source.nativeEnergyHandler(Direction.SOUTH);
        require(handler != null, "source has no native handler on south");
        long acceptedPackets = handler.receive(
            new EnergyPacket(probe.packetType, INJECT_UNITS, INJECT_PACKETS), false).acceptedPackets();
        require(acceptedPackets == 2, "external packets not accepted: " + acceptedPackets);
        probe.injected += acceptedPackets * INJECT_UNITS;
        probe.sawReception = true;

        // capture the normal-phase baseline (production Post runs later this tick)
        Optional<SensorReading> preRead = machine.sensorReading();
        probe.preRawPresent = preRead.isPresent();
        probe.preRawValue = preRead.map(SensorReading::value).orElse(0L);
        probe.preRawMax = preRead.map(SensorReading::max).orElse(0L);
        probe.preCurrentValue = machine.sensorState().currentValue();
        probe.preCurrentMax = machine.sensorState().currentMax();
        probe.preAveragingIndex = machine.sensorState().averagingIndex();
        probe.preDirty = probe.dirty;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onServerTickPost(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (PROBES.isEmpty()) {
            return;
        }
        List<Probe> copy = List.copyOf(PROBES);
        for (Probe probe : copy) {
            if (probe.done || probe.level.getServer() != server) {
                continue;
            }
            try {
                postProbe(probe);
            } catch (RuntimeException e) {
                probe.fail(e);
            }
        }
    }

    static void postProbe(Probe probe) {
        if (!probe.initialized || probe.pending || probe.done) {
            return;
        }

        MachineBlockEntity machine = probe.sensor();

        BatteryBoxBlockEntity source = probe.source();

        long scanCell = cellEnergy(source);
        long scanEmit = source.totalEmittedUnits();
        if (scanCell < probe.prevSourceCell) {
            probe.sawScan = true;
        }
        if (scanEmit > probe.prevEmit) {
            probe.sawEmit = true;
        }

        // normal phase unchanged between Pre and now (production LOWEST Post has not run)
        Optional<SensorReading> now = machine.sensorReading();
        require(now.isPresent() == probe.preRawPresent, "raw presence changed in normal phase");
        if (probe.preRawPresent) {
            require(now.get().value() == probe.preRawValue, "raw changed in normal phase");
            require(now.get().max() == probe.preRawMax, "raw max changed in normal phase");
        }
        require(machine.sensorState().currentValue() == probe.preCurrentValue,
            "currentValue changed in normal phase");
        require(machine.sensorState().currentMax() == probe.preCurrentMax,
            "currentMax changed in normal phase");
        require(machine.sensorState().averagingIndex() == probe.preAveragingIndex,
            "ring index changed in normal phase");
        require(probe.dirty == probe.preDirty, "dirty changed in normal phase");

        long buffer = source.energyStored();
        SensorReading expected = new SensorReading(buffer, EXPECTED_MAX);
        require(presentProgressReading(SensorProgressMeasurements.measureSource(
            SensorMeasurementKind.PROGRESSMETER, source)).equals(expected),
            "measureSource max mismatch");
        require(presentProgressReading(SensorProgressMeasurements.measure(
            SensorMeasurementKind.PROGRESSMETER, probe.level, probe.sensorPos, probe.sensorInput))
                .equals(expected),
            "measure max mismatch");
        require(source.bufferMax() == EXPECTED_MAX, "bufferMax mismatch");

        // repeated reads must not mutate source NBT or cell energy
        CompoundTag before = snapshot(source, probe.level);
        long beforeCell = cellEnergy(source);
        require(presentProgressReading(SensorProgressMeasurements.measureSource(
            SensorMeasurementKind.PROGRESSMETER, source)).equals(expected),
            "second measureSource mismatch");
        require(presentProgressReading(SensorProgressMeasurements.measure(
            SensorMeasurementKind.PROGRESSMETER, probe.level, probe.sensorPos, probe.sensorInput))
                .equals(expected),
            "second measure mismatch");
        CompoundTag after = snapshot(source, probe.level);
        require(before.equals(after), "measure mutated source NBT");
        require(cellEnergy(source) == beforeCell, "measure mutated cell energy");

        // oracle ring from the captured source value
        int value = saturateInt(buffer);
        probe.oracleIndex = (probe.oracleIndex + 1) % AVERAGING;
        probe.oracle[probe.oracleIndex] = value;
        long sum = 0;
        for (int entry : probe.oracle) {
            sum += entry;
        }
        probe.expectedAverage = (int) (sum / AVERAGING);
        probe.expectedMax = EXPECTED_MAX;
        probe.rawValue = buffer;
        probe.rawPresent = true;
        probe.expectedRingIndex = probe.oracleIndex;
        probe.dirtyBeforeCommit = probe.dirty;
        probe.pending = true;

        if (buffer != probe.prevSourceBuffer) {
            probe.sawBufferChange = true;
        }

        long sinkTotal = bufferEnergy(probe.sink()) + cellEnergy(probe.sink());
        long total = buffer + cellEnergy(source) + sinkTotal;
        long expectedTotal = probe.initialTotal + probe.injected;
        require(total == expectedTotal, "conservation broken: expected " + expectedTotal + " got " + total);

        long emittedDelta = source.totalEmittedUnits() - probe.initialEmitted;
        long sinkDelta = sinkTotal - probe.initialSinkTotal;
        require(sinkDelta == emittedDelta,
            "sink delta " + sinkDelta + " != emitted delta " + emittedDelta);

        // update prev snapshots AFTER the sawScan/sawEmit comparisons above
        probe.prevSourceBuffer = buffer;
        probe.prevSourceCell = scanCell;
        probe.prevEmit = scanEmit;
        probe.prevSinkTotal = sinkTotal;
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        MinecraftServer server = event.getServer();
        List<Probe> copy = List.copyOf(PROBES);
        for (Probe probe : copy) {
            if (probe.level.getServer() == server) {
                probe.finish();
            }
        }
    }

    // ==================================================================
    // tests
    // ==================================================================

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 160)
    public static void batteryEuNaturalBufferPostConsumer(GameTestHelper helper) {
        runProbe(helper, StarterEnergyTypes.ELECTRICITY, CELL_CAPACITY_EU, SOURCE_EU, CELL_EU);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 160)
    public static void crystalLuNaturalBufferPostConsumer(GameTestHelper helper) {
        runProbe(helper, StarterEnergyTypes.LIGHT, CELL_CAPACITY_LU, SOURCE_LU, CELL_LU);
    }

    // ==================================================================
    // numeric helpers
    // ==================================================================

    static int saturateInt(long value) {
        return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, value));
    }


    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void batteryProgressRelayProfiles(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos sourcePos = new BlockPos(3, 3, 2);
        BlockPos relayPos = new BlockPos(3, 3, 3);
        BatteryBoxBlockEntity source = placeBox(helper, sourcePos, 10080, Direction.NORTH);
        seedBuffer(source, level, 1234L);
        for (int slot = 0; slot < source.itemHandler(null).getSlots(); slot++) {
            require(source.itemHandler(null).getStackInSlot(slot).isEmpty(),
                    "source slot empty " + slot);
        }
        MachineBlockEntity sensor = placeSensor(helper, new BlockPos(3, 3, 4));
        int[] universals = {30255, 30755};
        int[] rejected = {30000, 30001, 30002, 30500, 30501, 30502};
        for (int id : universals) {
            helper.setBlock(relayPos, Blocks.AIR);
            helper.setBlock(relayPos, catalogBlock(id).defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
            BlockEntity be = helper.getBlockEntity(relayPos);
            require(be instanceof MachineBlockEntity, "relay must be machine");
            MachineBlockEntity relay = (MachineBlockEntity) be;
            relay.extender().setFront(Direction.NORTH);
            relay.extender().setSecond(Direction.EAST);
            sensor.commitSensorProgressPost();
            SensorReading reading = sensor.sensorReading().orElseThrow();
            require(reading.value() == 1234L && reading.max() == 10240L,
                    "universal raw " + id);
            ExtenderTargetResolver.Target target =
                    ExtenderTargetResolver.progressTarget(relay, Direction.SOUTH);
            require(target != null, "universal target nonnull " + id);
            require(target.blockEntity() == source, "target identity " + id);
            require(target.pos().equals(helper.absolutePos(sourcePos)), "target pos " + id);
            require(target.face() == Direction.SOUTH, "target face " + id);
        }
        for (int id : rejected) {
            helper.setBlock(relayPos, Blocks.AIR);
            helper.setBlock(relayPos, catalogBlock(id).defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
            BlockEntity be = helper.getBlockEntity(relayPos);
            require(be instanceof MachineBlockEntity, "rejected relay machine");
            MachineBlockEntity relay = (MachineBlockEntity) be;
            relay.extender().setFront(Direction.NORTH);
            relay.extender().setSecond(Direction.EAST);
            sensor.commitSensorProgressPost();
            SensorReading reading = sensor.sensorReading().orElseThrow();
            require(reading.value() == 0L && reading.max() == 0L,
                    "rejected raw " + id);
            require(ExtenderTargetResolver.progressTarget(relay, Direction.SOUTH) == null,
                    "rejected target null " + id);
        }
        helper.setBlock(sourcePos, Blocks.AIR);
        BlockPos luPos = new BlockPos(3, 3, 2);
        BatteryBoxBlockEntity lu = placeBox(helper, luPos, 10130, Direction.NORTH);
        seedBuffer(lu, level, 2345L);
        for (int slot = 0; slot < lu.itemHandler(null).getSlots(); slot++) {
            require(lu.itemHandler(null).getStackInSlot(slot).isEmpty(),
                    "lu slot empty " + slot);
        }
        for (int id : universals) {
            helper.setBlock(relayPos, Blocks.AIR);
            helper.setBlock(relayPos, catalogBlock(id).defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
            BlockEntity be = helper.getBlockEntity(relayPos);
            require(be instanceof MachineBlockEntity, "lu relay machine");
            MachineBlockEntity relay = (MachineBlockEntity) be;
            relay.extender().setFront(Direction.NORTH);
            relay.extender().setSecond(Direction.EAST);
            sensor.commitSensorProgressPost();
            SensorReading reading = sensor.sensorReading().orElseThrow();
            require(reading.value() == 2345L && reading.max() == 10240L,
                    "lu universal raw " + id);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void batteryProgressSixFacesRotationIdentityNoChain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos sourcePos = new BlockPos(3, 3, 2);
        BatteryBoxBlockEntity source = placeBox(helper, sourcePos, 10080, Direction.NORTH);
        seedBuffer(source, level, 1234L);
        for (Direction side : Direction.values()) {
            BlockPos virtualPos = helper.absolutePos(sourcePos.relative(side));
            SensorReading reading = presentProgressReading(SensorProgressMeasurements.measure(
                    SensorMeasurementKind.PROGRESSMETER, level, virtualPos, side.getOpposite()));
            require(reading.value() == 1234L && reading.max() == 10240L,
                    "face raw " + side);
        }
        BlockPos relayPos = new BlockPos(3, 3, 3);
        MachineBlockEntity sensor = placeSensor(helper, new BlockPos(3, 3, 4));
        helper.setBlock(relayPos, catalogBlock(30255).defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        BlockEntity be = helper.getBlockEntity(relayPos);
        require(be instanceof MachineBlockEntity, "extender machine");
        MachineBlockEntity extender = (MachineBlockEntity) be;
        BlockPos eastPos = relayPos.east();
        BatteryBoxBlockEntity east = placeBox(helper, eastPos, 10080, Direction.NORTH);
        seedBuffer(east, level, 2345L);
        for (int slot = 0; slot < east.itemHandler(null).getSlots(); slot++) {
            require(east.itemHandler(null).getStackInSlot(slot).isEmpty(),
                    "east slot empty " + slot);
        }
        extender.extender().setFront(Direction.NORTH);
        extender.extender().setSecond(Direction.EAST);
        sensor.commitSensorProgressPost();
        SensorReading reading = sensor.sensorReading().orElseThrow();
        require(reading.value() == 1234L && reading.max() == 10240L,
                "extender front NORTH");
        extender.extender().setFront(Direction.SOUTH);
        sensor.commitSensorProgressPost();
        reading = sensor.sensorReading().orElseThrow();
        require(reading.value() == 2345L && reading.max() == 10240L,
                "extender second EAST");
        extender.extender().setSecond(Direction.NORTH);
        sensor.commitSensorProgressPost();
        reading = sensor.sensorReading().orElseThrow();
        require(reading.value() == 1234L && reading.max() == 10240L,
                "extender second NORTH");
        extender.extender().setFront(Direction.NORTH);
        int[] downstream = {30255, 30755};
        BlockPos batteryPos = sourcePos.north();
        for (int id : downstream) {
            helper.setBlock(sourcePos, Blocks.AIR);
            helper.setBlock(sourcePos, catalogBlock(id).defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
            BlockEntity downstreamBe = helper.getBlockEntity(sourcePos);
            require(downstreamBe instanceof MachineBlockEntity, "downstream machine");
            MachineBlockEntity downstreamRelay = (MachineBlockEntity) downstreamBe;
            downstreamRelay.extender().setFront(Direction.NORTH);
            downstreamRelay.extender().setSecond(Direction.EAST);
            BatteryBoxBlockEntity battery = placeBox(helper, batteryPos, 10090, Direction.NORTH);
            seedBuffer(battery, level, 3456L);
            for (int slot = 0; slot < battery.itemHandler(null).getSlots(); slot++) {
                require(battery.itemHandler(null).getStackInSlot(slot).isEmpty(),
                        "battery slot empty " + slot);
            }
            sensor.commitSensorProgressPost();
            reading = sensor.sensorReading().orElseThrow();
            require(reading.value() == 0L && reading.max() == 0L,
                    "no relay chain " + id);
        }
        helper.setBlock(sourcePos, Blocks.AIR);
        BlockPos largePos = new BlockPos(3, 3, 2);
        BatteryBoxBlockEntity large = placeBox(helper, largePos, 10090, Direction.NORTH);
        seedBuffer(large, level, 4567L);
        for (int slot = 0; slot < large.itemHandler(null).getSlots(); slot++) {
            require(large.itemHandler(null).getStackInSlot(slot).isEmpty(),
                    "large slot empty " + slot);
        }
        require(large != source, "replacement distinct");
        require(source.isRemoved(), "old source removed");
        SensorReading oldReading = presentProgressReading(SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, source));
        require(oldReading.value() == 0L && oldReading.max() == 0L,
                "old source reading zero");
        sensor.commitSensorProgressPost();
        reading = sensor.sensorReading().orElseThrow();
        require(reading.value() == 4567L && reading.max() == 40960L,
                "large raw");
        helper.setBlock(relayPos, Blocks.AIR);
        helper.setBlock(relayPos, catalogBlock(30255).defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        BlockEntity freshBe = helper.getBlockEntity(relayPos);
        require(freshBe instanceof MachineBlockEntity, "fresh relay machine");
        MachineBlockEntity freshRelay = (MachineBlockEntity) freshBe;
        freshRelay.extender().setFront(Direction.NORTH);
        freshRelay.extender().setSecond(Direction.EAST);
        sensor.commitSensorProgressPost();
        reading = sensor.sensorReading().orElseThrow();
        require(reading.value() == 4567L && reading.max() == 40960L,
                "fresh relay raw");
        require(extender.isRemoved(), "old relay removed");
        require(ExtenderTargetResolver.progressTarget(extender, Direction.SOUTH) == null,
                "old relay target null");
        try {
            extender.clearRemoved();
            require(!extender.isRemoved(), "old relay not removed after clearRemoved");
            require(ExtenderTargetResolver.progressTarget(extender, Direction.SOUTH) == null,
                    "old relay live mismatch null");
        } finally {
            extender.setRemoved();
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void batteryProgressReadPurityStoppedCovered(GameTestHelper helper) {
        int[] hostIds = {10080, 10130};
        for (int hostId : hostIds) {
            BlockPos sourcePos = new BlockPos(3, 3, 3);
            helper.setBlock(sourcePos, net.minecraft.world.level.block.Blocks.AIR);
            BatteryBoxBlockEntity source = placeBox(helper, sourcePos, hostId, Direction.NORTH);

            int itemId;
            long capacity;
            EnergyTypeId type;
            if (hostId == 10080) {
                itemId = 14010;
                capacity = 32000L;
                type = StarterEnergyTypes.ELECTRICITY;
            } else {
                itemId = 14500;
                capacity = 3200000L;
                type = StarterEnergyTypes.LIGHT;
            }

            long[] stored = {200L, 300L, 400L, 500L};
            String[] names = {"Alpha", "Beta", "Gamma", "Delta"};
            var inventory = source.itemHandler(null);
            for (int slot = 0; slot < 4; slot++) {
                ItemStack stack = new ItemStack(catalogBlock(itemId));
                stack.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(stored[slot], capacity));
                stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                        net.minecraft.network.chat.Component.literal(names[slot]));
                ItemStack remainder = inventory.insertItem(slot, stack, false);
                require(remainder.isEmpty(), "fixture insert must fully consume slot " + slot);
            }

            // Fixture setup: seed provider NBT fields and perform one manual authoritative tick.
            CompoundTag saved = source.saveWithoutMetadata(helper.getLevel().registryAccess());
            CompoundTag box = saved.getCompound("gt6modern_battery_box");
            box.putLong("energy", 5000L);
            box.putInt("mode", 2);
            box.putBoolean("stopped", true);
            box.putLong("total_emitted", 77L);
            source.loadWithComponents(saved, helper.getLevel().registryAccess());

            BatteryBoxBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(sourcePos),
                    source.getBlockState(), source);

            require(source.energyStored() == 5000L, "buffer must remain 5000");
            require(source.totalEmittedUnits() == 77L, "total emitted must remain 77");

            source.attachments().install(
                    org.gt6modern.core.attachment.AttachmentSide.EAST,
                    org.gt6modern.neoforge.attachment.Gt6Attachments.SHUTTER.defaultAttachment()
                            .withState(org.gt6modern.core.attachment.AttachmentFields.of("mode", "inverted")));

            require(source.nativeEnergyHandler(Direction.EAST) == null, "EAST must be covered by shutter");

            var northHandler = source.nativeEnergyHandler(Direction.NORTH);
            require(northHandler != null, "NORTH handler must exist");
            long northAccepted = northHandler.receive(new EnergyPacket(type, 8L, 100L), true).acceptedPackets();
            require(northAccepted == 0L, "NORTH front must reject emission");

            var southHandler = source.nativeEnergyHandler(Direction.SOUTH);
            require(southHandler != null, "SOUTH handler must exist");
            long budgetAccepted = southHandler.receive(new EnergyPacket(type, 8L, 100L), true).acceptedPackets();
            require(budgetAccepted > 0L, "SOUTH budget must accept a positive offer");

            CompoundTag captured = source.saveWithoutMetadata(helper.getLevel().registryAccess());
            ItemStack[] copies = new ItemStack[4];
            long storedSum = 0L;
            for (int slot = 0; slot < 4; slot++) {
                copies[slot] = inventory.getStackInSlot(slot).copy();
                BatteryItemEnergy energy = copies[slot].get(Gt6DataComponents.BATTERY_ENERGY.get());
                require(energy != null, "stack must carry battery energy at slot " + slot);
                storedSum += energy.stored();
            }
            require(storedSum == 1400L, "portable stored sum must be 1400");
            require(source.energyStored() == 5000L, "buffer must remain 5000 after budget");
            require(source.totalEmittedUnits() == 77L, "total must remain 77 after budget");
            require(source.energyStored() != storedSum, "buffer and portable quantities must differ");

            BlockPos absSource = helper.absolutePos(sourcePos);

            net.minecraft.world.level.chunk.LevelChunk chunk = helper.getLevel().getChunkAt(absSource);
            chunk.setUnsaved(false);
            try {
                for (int rep = 0; rep < 8; rep++) {
                    for (Direction side : Direction.values()) {
                        SensorReading leaf = presentProgressReading(SensorProgressMeasurements.measureSource(
                                SensorMeasurementKind.PROGRESSMETER, source));
                        SensorReading leafExpected = new SensorReading(5000, 10240);
                        require(leaf.value() == leafExpected.value() && leaf.max() == leafExpected.max(),
                                "leaf reading must be 5000/10240");
                        SensorReading world = presentProgressReading(SensorProgressMeasurements.measure(
                                SensorMeasurementKind.PROGRESSMETER, helper.getLevel(),
                                absSource.relative(side), side.getOpposite()));
                        require(world.value() == leafExpected.value() && world.max() == leafExpected.max(),
                                "world reading must match leaf at " + side);
                    }
                }
                require(!chunk.isUnsaved(), "read-only probes must not dirty the chunk");
            } finally {
                chunk.setUnsaved(true);
            }

            CompoundTag finalTag = source.saveWithoutMetadata(helper.getLevel().registryAccess());
            require(finalTag.equals(captured), "full source NBT must be unchanged");
            for (int slot = 0; slot < 4; slot++) {
                ItemStack now = inventory.getStackInSlot(slot);
                require(ItemStack.isSameItemSameComponents(now, copies[slot]), "stack identity at " + slot);
                require(now.getCount() == copies[slot].getCount(), "stack count at " + slot);
            }
            CompoundTag boxTag = finalTag.getCompound("gt6modern_battery_box");
            require(boxTag.getLong("energy") == 5000L, "saved energy must be 5000");
            require(boxTag.getLong("total_emitted") == 77L, "saved total must be 77");
            require(boxTag.getInt("mode") == 2, "saved mode must be 2");
            require(boxTag.getBoolean("stopped"), "saved stopped must be true");

            long budgetAgain = source.nativeEnergyHandler(Direction.SOUTH)
                    .receive(new EnergyPacket(type, 8L, 100L), true).acceptedPackets();
            require(budgetAgain == budgetAccepted, "budget acceptance must be identical without ticks");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void batteryProgressHighTierRawAndClampedSensor(GameTestHelper helper) {
        int[] hostIds = new int[] {10089, 10099, 10139, 10149};
        for (int hostId : hostIds) {
            int slots = (hostId == 10089 || hostId == 10139) ? 4 : 16;
            long capacity = 2097152L * 320L * (long) slots;
            BlockPos sourcePos = new BlockPos(3, 3, 3);
            BlockPos sensorPos = sourcePos.south();
            helper.setBlock(sourcePos, Blocks.AIR);
            helper.setBlock(sensorPos, Blocks.AIR);
            BatteryBoxBlockEntity source = placeBox(helper, sourcePos, hostId, Direction.NORTH);
            require(source.bufferMax() == capacity, "bufferMax must equal tier capacity");
            MachineBlockEntity sensor = placeSensor(helper, sensorPos);
            ServerLevel level = helper.getLevel();
            long seeded = 2147495992L;
            seedBuffer(source, level, seeded);
            require(source.energyStored() == seeded, "seed energy must be accepted raw");
            cycleTo(sensor, SensorMode.DISPLAY);
            sensor.sensorState().setAveragingLength(1);

            long rawMax = capacity;
            SensorReading leaf = presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, source));
            require(leaf.value() == seeded, "raw leaf value must retain long");
            require(leaf.max() == rawMax, "raw leaf max must retain long");

            sensor.commitSensorProgressPost();
            SensorReading reading = sensor.sensorReading().orElseThrow();
            require(reading.value() == seeded, "sensor reading must retain long value");
            require(reading.max() == rawMax, "sensor reading must retain long max");

            sensor.commitSensorProgressPost();
            require(sensor.sensorState().currentValue() == Integer.MAX_VALUE, "currentValue must saturate");
            require(sensor.sensorState().currentMax() == Integer.MAX_VALUE, "currentMax must saturate");

            cycleTo(sensor, SensorMode.FULL);
            sensor.commitSensorProgressPost();
            require(sensor.sensorState().redstone() == 15, "FULL redstone must be 15");

            cycleTo(sensor, SensorMode.PERCENT);
            sensor.commitSensorProgressPost();
            require(sensor.sensorState().displayed() == 100, "PERCENT displayed must be 100");
            require(sensor.sensorState().redstone() == 15, "PERCENT redstone must be 15");

            cycleTo(sensor, SensorMode.NOT_FULL);
            sensor.commitSensorProgressPost();
            require(sensor.sensorState().redstone() == 0, "NOT_FULL redstone must be 0");

            cycleTo(sensor, SensorMode.DISPLAY);
            sensor.commitSensorProgressPost();
            require(sensor.sensorState().displayed() == 65535, "DISPLAY displayed must be 65535");
            require(sensor.sensorState().redstone() == 0, "DISPLAY redstone must be 0");

            helper.setBlock(sourcePos, Blocks.AIR);
            helper.setBlock(sensorPos, Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void batteryProgressActualPacketOvershoot(GameTestHelper helper) {
        BlockPos boxPos = new BlockPos(3, 3, 3);
        BlockPos sensorPos = boxPos.south();
        BatteryBoxBlockEntity box = placeBox(helper, boxPos, 10080, Direction.NORTH);
        MachineBlockEntity sensor = placeSensor(helper, sensorPos);
        ServerLevel level = helper.getLevel();

        ItemStack item = batteryCell(catalogBlock(14010), 0, 32000);
        ItemStack remainder = box.itemHandler(Direction.UP).insertItem(0, item, false);
        require(remainder.isEmpty(), "insert must leave empty remainder");

        box.setMachineOn(false);
        BatteryBoxBlockEntity.serverTick(level, helper.absolutePos(boxPos), helper.getBlockState(boxPos), box);
        long max = box.bufferMax();
        require(max == 10240, "EU box buffer max must be 10240");
        seedBuffer(box, level, max - 1);

        Gt6EnergyHandler south = box.nativeEnergyHandler(Direction.SOUTH);
        require(south != null, "SOUTH energy handler must be nonnull");
        EnergyPacket packet = new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8L, 1L);
        var sim = south.receive(packet, true);
        require(sim.acceptedPackets() == 1, "simulate must accept one packet");
        require(box.energyStored() == max - 1, "simulate must not change buffer");

        var exec = south.receive(packet, false);
        require(exec.acceptedPackets() == 1, "execute must accept one packet");
        require(box.energyStored() == max + 7, "execute must overshoot buffer max");

        // This overshoot comes from a controlled fixture packet, not natural elapsed-time physics.
        SensorReading raw = presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, box));
        require(raw.value() == max + 7, "adapter raw value must be max+7");
        require(raw.max() == 10240, "adapter raw max must remain 10240");

        cycleTo(sensor, SensorMode.FULL);
        sensor.commitSensorProgressPost();
        require(sensor.sensorState().redstone() == 15, "FULL must output 15");

        cycleTo(sensor, SensorMode.NOT_FULL);
        sensor.commitSensorProgressPost();
        require(sensor.sensorState().redstone() == 0, "NOT_FULL must output 0");

        cycleTo(sensor, SensorMode.PERCENT);
        sensor.commitSensorProgressPost();
        require(sensor.sensorState().displayed() == 100, "PERCENT must display 100");

        CompoundTag saved = snapshot(box, level);
        require(saved.getCompound("gt6modern_battery_box").getLong("energy") == max + 7, "saved energy must be max+7");
        box.loadWithComponents(saved, level.registryAccess());
        SensorReading reloaded = presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, box));
        require(reloaded.value() == max, "reloaded raw value must be max");
        require(reloaded.max() == max, "reloaded raw max must be max");

        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void batteryProgressAverageLatestMaxAndSetpoint(GameTestHelper helper) {
        BlockPos sourcePos = new BlockPos(3, 3, 3);
        BlockPos sensorPos = sourcePos.south();
        ServerLevel level = helper.getLevel();
        BatteryBoxBlockEntity source = placeBox(helper, sourcePos, 10080, Direction.NORTH);
        MachineBlockEntity sensor = placeSensor(helper, sensorPos);

        seedBuffer(source, level, 600);
        sensor.sensorState().setAveragingLength(3);
        cycleTo(sensor, SensorMode.DISPLAY);
        sensor.commitSensorProgressPost();
        require(sensor.sensorState().currentValue() == 200, "average must be 200");
        require(sensor.sensorState().currentMax() == 10240, "latest max must be 10240");

        SensorReading rawOptional = sensor.sensorReading().orElseThrow();
        CompoundTag fullPanel = SensorPanelCodec.save(sensor.sensorState(), sensor.sensorFrontFacing(), sensor.sensorInputFacing());
        int[] dirty = new int[1];
        sensor.observeChangedForTest(() -> dirty[0]++);
        try {
            MachineBlockEntity.serverTick(level, helper.absolutePos(sensorPos), helper.getBlockState(sensorPos), sensor);
            require(sensor.sensorReading().orElseThrow().value() == rawOptional.value(), "raw value unchanged after tick");
            require(sensor.sensorReading().orElseThrow().max() == rawOptional.max(), "raw max unchanged after tick");
            CompoundTag after = SensorPanelCodec.save(sensor.sensorState(), sensor.sensorFrontFacing(), sensor.sensorInputFacing());
            require(after.equals(fullPanel), "full panel unchanged after tick");
            require(dirty[0] == 0, "dirty counter must be 0");
        } finally {
            sensor.observeChangedForTest(null);
        }

        helper.setBlock(sourcePos, Blocks.AIR);
        require(source.isRemoved(), "old source must be removed");
        require(presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, source)).equals(SensorReading.ZERO), "old leaf must be ZERO");

        BatteryBoxBlockEntity large = placeBox(helper, sourcePos, 10090, Direction.NORTH);
        seedBuffer(large, level, 1800);
        sensor.commitSensorProgressPost();
        require(sensor.sensorState().currentValue() == 800, "average must be 800");
        require(sensor.sensorState().currentMax() == 40960, "max must be 40960");
        sensor.commitSensorProgressPost();
        require(sensor.sensorState().currentValue() == 1400, "average must be 1400");
        require(sensor.sensorState().currentMax() == 40960, "max must be 40960");
        sensor.commitSensorProgressPost();
        require(sensor.sensorState().currentValue() == 1800, "average must be 1800");
        require(sensor.sensorState().currentMax() == 40960, "max must be 40960");
        require(sensor.sensorState().displayed() == 1800, "DISPLAY must show 1800");
        require(sensor.sensorState().redstone() == 0, "DISPLAY must not emit redstone");

        cycleTo(sensor, SensorMode.PERCENT);
        sensor.commitSensorProgressPost();
        require(sensor.sensorState().displayed() == 4, "PERCENT must display 4");
        require(sensor.sensorState().redstone() == 1, "PERCENT must emit redstone 1");

        cycleTo(sensor, SensorMode.EQUAL);
        sensor.sensorState().setSetPoint(1800);
        sensor.commitSensorProgressPost();
        require(sensor.sensorState().redstone() == 15, "EQUAL at 1800 must emit 15");

        cycleTo(sensor, SensorMode.GREATER);
        sensor.sensorState().setSetPoint(1799);
        sensor.commitSensorProgressPost();
        require(sensor.sensorState().redstone() == 15, "GREATER above 1799 must emit 15");
        sensor.sensorState().setSetPoint(1800);
        sensor.commitSensorProgressPost();
        require(sensor.sensorState().redstone() == 0, "GREATER at 1800 must emit 0");

        cycleTo(sensor, SensorMode.FULL);
        sensor.commitSensorProgressPost();
        require(sensor.sensorState().redstone() == 0, "FULL must emit 0");

        cycleTo(sensor, SensorMode.NOT_FULL);
        sensor.commitSensorProgressPost();
        require(sensor.sensorState().redstone() == 15, "NOT_FULL must emit 15");

        helper.setBlock(sourcePos, Blocks.AIR);
        for (int i = 0; i < 3; i++) {
            sensor.commitSensorProgressPost();
        }
        SensorReading cleared = sensor.sensorReading().orElseThrow();
        require(cleared.value() == 0, "cleared raw value must be 0");
        require(cleared.max() == 0, "cleared raw max must be 0");
        require(sensor.sensorState().currentValue() == 0, "cleared current value must be 0");
        cycleTo(sensor, SensorMode.FULL);
        sensor.commitSensorProgressPost();
        require(sensor.sensorState().redstone() == 15, "cleared FULL must emit 15");
        cycleTo(sensor, SensorMode.NOT_FULL);
        sensor.commitSensorProgressPost();
        require(sensor.sensorState().redstone() == 0, "cleared NOT_FULL must emit 0");

        helper.succeed();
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
