// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.lang.reflect.Field;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.Ticket;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.SortedArraySet;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.machine.sensor.SensorState;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.PassiveBatteryBlockEntity;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/**
 * Exercises the electric lifecycle across source-availability transitions.
 * When the source chunk is non-FULL (unavailable) the sensor reads 0/0, but the
 * source block entity survives and retains its packet epoch; restoring FULL
 * (without ticking) reveals the retained 1/rating. Physically unloading the
 * chunk destroys the old block entity, and a fresh reconstruction resets the
 * counter to 0/rating while preserving the sensor configuration and ring.
 */

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ElectricProgressSensorLifecycleGameTests {

    private static final String TEMPLATE =
            "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_electric_progress_sensor_lifecycle";
    private static final int TIMEOUT = 600;

    private static final int PROGRESS_SENSOR_ID = 31018;

    private static final ResourceLocation CABLE =
            ResourceLocation.parse("gt6modern:transport/electric_cable/28066");
    private static final ResourceLocation BATTERY_14000 =
            ResourceLocation.parse("gt6modern:machine/battery_box/14000");

    /** One routed EU packet offer. */
    private static final long PACKET_SIZE = 8L;

    // Remote fixture: owner chunk (10500,10500) local x15, source chunk (10501,...) local x0.
    private static final int REMOTE_X = 168015;
    private static final int REMOTE_Y = 200;
    private static final int REMOTE_Z = 168008;

    private B04ElectricProgressSensorLifecycleGameTests() {
    }

    // ------------------------------------------------------------------
    // Minimal helpers
    // ------------------------------------------------------------------

    private static BlockState sensorState(int id, Direction facing) {
        ResourceLocation rl = ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/sensor/" + id);
        Block block = BuiltInRegistries.BLOCK.get(rl);
        if (block == Blocks.AIR) {
            throw new GameTestAssertException("Missing sensor block registered at " + rl);
        }
        return block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
    }

    private static BlockState cableState() {
        Block block = BuiltInRegistries.BLOCK.get(CABLE);
        if (block == Blocks.AIR) {
            throw new GameTestAssertException("Missing cable block registered at " + CABLE);
        }
        return block.defaultBlockState();
    }

    private static BlockState batteryState(Direction facing) {
        Block block = BuiltInRegistries.BLOCK.get(BATTERY_14000);
        if (block == Blocks.AIR) {
            throw new GameTestAssertException("Missing battery block registered at " + BATTERY_14000);
        }
        BlockState state = block.defaultBlockState();
        if (state.hasProperty(BlockStateProperties.FACING)) {
            state = state.setValue(BlockStateProperties.FACING, facing);
        }
        return state;
    }

    private static MachineBlockEntity machine(ServerLevel level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof MachineBlockEntity machine)) {
            throw new GameTestAssertException("Expected MachineBlockEntity at " + pos + " but got " + be);
        }
        return machine;
    }

    private static CatalogTransportBlockEntity cable(ServerLevel level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof CatalogTransportBlockEntity cable)) {
            throw new GameTestAssertException("Expected CatalogTransportBlockEntity at " + pos + " but got " + be);
        }
        return cable;
    }

    private static PassiveBatteryBlockEntity battery(ServerLevel level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof PassiveBatteryBlockEntity battery)) {
            throw new GameTestAssertException("Expected PassiveBatteryBlockEntity at " + pos + " but got " + be);
        }
        return battery;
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

    private static void assertEmptyReading(MachineBlockEntity sensor, String phase) {
        if (sensor.sensorReading().isPresent()) {
            throw new GameTestAssertException(
                    "Expected empty raw reading " + phase + " but got " + sensor.sensorReading().get());
        }
    }

    /** Rejects UNKNOWN tickets on the given chunk. */
    private static void assertNoUnknownTicket(ServerLevel level, ChunkPos pos) {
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

    private static void registerCleanup(GameTestHelper helper, Runnable cleanup) {
        helper.testInfo.addListener(new GameTestListener() {
            @Override
            public void testStructureLoaded(GameTestInfo info) {
            }

            @Override
            public void testPassed(GameTestInfo info, GameTestRunner runner) {
                cleanup.run();
            }

            @Override
            public void testFailed(GameTestInfo info, GameTestRunner runner) {
                cleanup.run();
            }

            @Override
            public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo,
                                          GameTestRunner runner) {
                cleanup.run();
            }
        });
    }

    // ------------------------------------------------------------------
    // Test: remote non-FULL source returns ZERO but survives and recovers
    // ------------------------------------------------------------------

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void remoteElectricSourceNonFullRetainsRawEpochAndRecovers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ownerPos = new BlockPos(REMOTE_X, REMOTE_Y, REMOTE_Z);
        BlockPos sourcePos = ownerPos.east();
        BlockPos sinkPos = sourcePos.east();
        ChunkPos ownerChunk = new ChunkPos(ownerPos);
        ChunkPos sourceChunk = new ChunkPos(sourcePos);

        if (ownerChunk.toLong() == sourceChunk.toLong()) {
            throw new GameTestAssertException("owner and source must be in different chunks");
        }
        if (!new ChunkPos(sinkPos).equals(sourceChunk)) {
            throw new GameTestAssertException("sink must share the source chunk");
        }
        if (level.getForcedChunks().contains(ownerChunk.toLong())
                || level.getForcedChunks().contains(sourceChunk.toLong())) {
            throw new GameTestAssertException("fixture chunks already force-loaded");
        }

        final boolean[] placed = {false};
        final boolean[] ownerTicketOwned = {false};
        final boolean[] sourceTicketOwned = {false};
        TicketType<ChunkPos> fixtureTicket = TicketType.create("b04_electric_progress_remote",
                Comparator.comparingLong(ChunkPos::toLong));

        Runnable cleanup = () -> {
            try {
                // Explicitly load both chunks, then AIR only our own placed blocks.
                if (placed[0]) {
                    level.getChunk(ownerChunk.x, ownerChunk.z);
                    level.getChunk(sourceChunk.x, sourceChunk.z);
                    level.setBlock(ownerPos, Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(sourcePos, Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(sinkPos, Blocks.AIR.defaultBlockState(), 3);
                    placed[0] = false;
                }
            } finally {
                if (sourceTicketOwned[0]) {
                    sourceTicketOwned[0] = false;
                    level.getChunkSource().removeRegionTicket(fixtureTicket, sourceChunk, 0, sourceChunk);
                }
                if (ownerTicketOwned[0]) {
                    ownerTicketOwned[0] = false;
                    level.getChunkSource().removeRegionTicket(fixtureTicket, ownerChunk, 0, ownerChunk);
                }
            }
        };
        registerCleanup(helper, cleanup);

        final MachineBlockEntity sensor;
        final CatalogTransportBlockEntity source;

        try {
            level.getChunkSource().addRegionTicket(fixtureTicket, ownerChunk, 0, ownerChunk);
            ownerTicketOwned[0] = true;
            level.getChunkSource().addRegionTicket(fixtureTicket, sourceChunk, 0, sourceChunk);
            sourceTicketOwned[0] = true;
            level.getChunk(ownerChunk.x, ownerChunk.z);
            level.getChunk(sourceChunk.x, sourceChunk.z);

            // Air check BEFORE marking placed so cleanup never deletes preexisting non-air.
            if (!level.getBlockState(ownerPos).isAir() || !level.getBlockState(sourcePos).isAir()
                    || !level.getBlockState(sinkPos).isAir()) {
                throw new GameTestAssertException("fixture would overwrite non-air");
            }
            placed[0] = true;

            level.setBlock(ownerPos, sensorState(PROGRESS_SENSOR_ID, Direction.SOUTH), 3);
            level.setBlock(sourcePos, cableState(), 3);
            level.setBlock(sinkPos, batteryState(Direction.EAST), 3);

            sensor = machine(level, ownerPos);
            sensor.setSensorFacings(Direction.SOUTH, Direction.EAST);
            SensorState st = sensor.sensorState();
            while (st.mode() != SensorMode.DISPLAY) {
                st.cycleMode();
            }
            st.setAveragingLength(1);
            sensor.sensorPanelChanged(false);

            source = cable(level, sourcePos);
            battery(level, sinkPos);
        } catch (RuntimeException | Error e) {
            cleanup.run();
            throw e;
        }

        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    // Route exactly one real EU packet into the live source; no ticks needed.
                    long accepted = source.energyRuntime().handler(Direction.WEST)
                            .receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, PACKET_SIZE, 1L), false)
                            .acceptedPackets();
                    if (accepted != 1L) {
                        throw new GameTestAssertException("Expected 1 accepted packet but got " + accepted);
                    }
                    if (source.energyRuntime().state().packetsThisTick() != 1L) {
                        throw new GameTestAssertException(
                                "Source packetsThisTick expected 1 but got "
                                        + source.energyRuntime().state().packetsThisTick());
                    }
                    long rating = source.energyRuntime().state().packetBandwidth();
                    if (rating <= 0L) {
                        throw new GameTestAssertException("Source rating must be > 0 but was " + rating);
                    }
                    long sinkExpected = PACKET_SIZE - 1L;
                    if (battery(level, sinkPos).energyStored() != sinkExpected) {
                        throw new GameTestAssertException(
                                "Sink energy expected " + sinkExpected + " but got "
                                        + battery(level, sinkPos).energyStored());
                    }
                })
                .thenExecute(() -> {
                    // Drop ONLY the source ticket: owner stays FULL, source becomes non-FULL.
                    level.getChunkSource().removeRegionTicket(fixtureTicket, sourceChunk, 0, sourceChunk);
                    sourceTicketOwned[0] = false;
                })
                .thenWaitUntil(() -> {
                    if (level.getChunkSource().getChunkNow(sourceChunk.x, sourceChunk.z) != null) {
                        throw new GameTestAssertException("source chunk still loaded");
                    }
                    if (level.getChunkSource().getChunkNow(ownerChunk.x, ownerChunk.z) == null) {
                        throw new GameTestAssertException("owner chunk must stay loaded");
                    }
                    if (sensor.isRemoved()) {
                        throw new GameTestAssertException("retained owner sensor must not be removed");
                    }
                    if (source.isRemoved()) {
                        throw new GameTestAssertException("retained non-FULL source must not be removed");
                    }
                })
                .thenExecute(() -> {
                    // While source is non-FULL, an out-of-band server tick must not produce a stale epoch.
                    assertEmptyReading(sensor, "owner raw before out-of-band tick over non-FULL source");
                    MachineBlockEntity.serverTick(level, ownerPos, sensor.getBlockState(), sensor);
                    assertEmptyReading(sensor, "owner raw immediately after out-of-band tick");
                })
                .thenWaitUntil(() -> assertReading(sensor, 0L, 0L, "over non-FULL source"))
                .thenExecuteFor(45, () -> {
                    assertReading(sensor, 0L, 0L, "during non-FULL source hold");
                    if (source.energyRuntime().state().packetsThisTick() != 1L) {
                        throw new GameTestAssertException(
                                "retained non-FULL source epoch must stay 1 but was "
                                        + source.energyRuntime().state().packetsThisTick());
                    }
                    if (source.isRemoved()) {
                        throw new GameTestAssertException("retained non-FULL source removed during hold");
                    }
                    if (level.getChunkSource().getChunkNow(sourceChunk.x, sourceChunk.z) != null) {
                        throw new GameTestAssertException("source chunk reloaded during hold");
                    }
                    if (level.getChunkSource().getChunkNow(ownerChunk.x, ownerChunk.z) == null) {
                        throw new GameTestAssertException("owner chunk unloaded during hold");
                    }
                    if (level.getChunkSource().getChunkNow(ownerChunk.x, ownerChunk.z).getBlockEntities().get(ownerPos) != sensor) {
                        throw new GameTestAssertException("retained owner sensor identity lost during hold");
                    }
                    if (sensor.isRemoved()) {
                        throw new GameTestAssertException("retained owner sensor removed during hold");
                    }
                    assertNoUnknownTicket(level, sourceChunk);
                })
                .thenExecute(() -> {
                    level.getChunkSource().addRegionTicket(fixtureTicket, sourceChunk, 0, sourceChunk);
                    sourceTicketOwned[0] = true;
                    level.getChunk(sourceChunk.x, sourceChunk.z);
                })
                .thenWaitUntil(() -> {
                    if (level.getChunkSource().getChunkNow(sourceChunk.x, sourceChunk.z) == null) {
                        throw new GameTestAssertException("source chunk must be loaded again");
                    }
                    if (level.getBlockEntity(sourcePos) != source) {
                        throw new GameTestAssertException("source identity must be retained");
                    }
                    if (level.getBlockEntity(ownerPos) != sensor) {
                        throw new GameTestAssertException("sensor identity must be retained");
                    }
                    if (source.energyRuntime().state().packetsThisTick() != 1L) {
                        throw new GameTestAssertException(
                                "retained source epoch must remain 1 but was "
                                        + source.energyRuntime().state().packetsThisTick());
                    }
                    long rating = source.energyRuntime().state().packetBandwidth();
                    assertReading(sensor, 1L, rating, "after source resumes FULL");
                    if (sensor.sensorState().displayed() != 1) {
                        throw new GameTestAssertException(
                                "Sensor displayed value expected 1 after source resumes FULL but got "
                                        + sensor.sensorState().displayed());
                    }
                })
                .thenSucceed();
    }
    private static final class ElectricLifecycleFixture {
        private final GameTestHelper helper;
        private final ServerLevel level;
        private final BlockPos sensorPos = new BlockPos(172004, 200, 172004);
        private final BlockPos wirePos = sensorPos.above();
        private final BlockPos sinkPos = wirePos.east();
        private int cx;
        private int cz;
        private boolean forcedOwned;
        private boolean placed;
        private boolean closed;
        private boolean producerEnabled;
        private LevelChunk oldChunk;
        private MachineBlockEntity oldSensor;
        private MachineBlockEntity liveSensor;
        private MachineBlockEntity removedSensor;
        private CatalogTransportBlockEntity oldWire;
        private CatalogTransportBlockEntity liveWire;
        private CatalogTransportBlockEntity removedWire;
        private int oldDirty;
        private int oldFrozenDirty;
        private int liveDirty;
        private int removedDirty;
        private CompoundTag oldPanel;
        private CompoundTag removedPanel;
        private Optional<SensorReading> oldRaw;
        private Optional<SensorReading> removedRaw;
        private long rating;
        private final Consumer<net.neoforged.neoforge.event.tick.ServerTickEvent.Post> producer;

        ElectricLifecycleFixture(GameTestHelper helper) {
            this.helper = helper;
            this.level = helper.getLevel();
            this.producer = this::produce;
        }

        void setup() {
            this.cx = sensorPos.getX() >> 4;
            this.cz = sensorPos.getZ() >> 4;
            require(!level.getForcedChunks().contains(net.minecraft.world.level.ChunkPos.asLong(cx, cz)), "chunk already forced");
            level.setChunkForced(cx, cz, true);
            this.forcedOwned = true;
            this.oldChunk = level.getChunk(cx, cz);
            require(level.getBlockState(sensorPos).isAir(), "sensor not air");
            require(level.getBlockState(wirePos).isAir(), "wire not air");
            require(level.getBlockState(sinkPos).isAir(), "sink not air");
            this.placed = true;
            level.setBlock(sensorPos, sensorState(31018, net.minecraft.core.Direction.WEST), 3);
            level.setBlock(wirePos, cableState(), 3);
            level.setBlock(sinkPos, batteryState(net.minecraft.core.Direction.EAST), 3);
            this.oldSensor = machine(level, sensorPos);
            this.oldWire = cable(level, wirePos);
            this.liveSensor = oldSensor;
            this.liveWire = oldWire;
            this.rating = oldWire.energyRuntime().state().packetBandwidth();
            configureSensor(oldSensor, 3);
            oldSensor.observeChangedForTest(() -> oldDirty++);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                net.neoforged.bus.api.EventPriority.NORMAL,
                false,
                net.neoforged.neoforge.event.tick.ServerTickEvent.Post.class,
                producer);
            this.producerEnabled = true;
        }

        private long lastProducedEpoch = Long.MIN_VALUE;

        private void produce(net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) {
            if (e.getServer() != level.getServer()) return;
            if (!producerEnabled) return;
            LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
            if (chunk == null) return;
            var be = chunk.getBlockEntities().get(wirePos);
            if (!(be instanceof CatalogTransportBlockEntity wire) || wire.isRemoved()) return;
            long now = level.getGameTime();
            if (lastProducedEpoch == now) return;
            lastProducedEpoch = now;
            try {
                PassiveBatteryBlockEntity sink = (PassiveBatteryBlockEntity) chunk.getBlockEntities().get(sinkPos);
                long before = sink.energyStored();
                long accepted = wire.energyRuntime().handler(net.minecraft.core.Direction.WEST)
                    .receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 1), false)
                    .acceptedPackets();
                require(accepted == 1, "accepted packets " + accepted);
                require(sink.energyStored() == before + 7, "energy " + sink.energyStored() + " expected " + (before + 7));
            } catch (RuntimeException ex) {
                helper.fail("producer: " + ex.getMessage());
            }
        }

        void close() {
            if (closed) return;
            closed = true;
            producerEnabled = false;
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(producer);
            try {
                if (placed) {
                    level.getChunk(cx, cz);
                    level.setBlock(sensorPos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(wirePos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(sinkPos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                }
            } finally {
                if (forcedOwned) {
                    level.setChunkForced(cx, cz, false);
                }
            }
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = TIMEOUT)
    public static void physicalTeardownAndReplacementReroute(GameTestHelper helper) {
        ElectricLifecycleFixture f = new ElectricLifecycleFixture(helper);
        registerCleanup(helper, f::close);
        try {
            f.setup();
        } catch (RuntimeException | Error e) {
            f.close();
            throw e;
        }

        helper.startSequence().thenWaitUntil(() -> {
            assertReading(f.oldSensor, 1, f.rating, "initial");
            for (int v : f.oldSensor.sensorState().averagingValues()) {
                require(v == 1, "averaging ring should be all ones, got " + v);
            }
        }).thenExecute(() -> {
            f.producerEnabled = false;

            if (f.oldWire.energyRuntime().state().packetsThisTick() == 0) {
                require(f.oldWire.energyRuntime().handler(Direction.WEST)
                        .receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 1), false)
                        .acceptedPackets() == 1L, "expected exactly one accepted packet on direct probe");
                f.lastProducedEpoch = f.level.getGameTime();
            }
            require(f.oldWire.energyRuntime().state().packetsThisTick() > 0, "wire should have routed at least one packet");

            net.minecraft.nbt.CompoundTag oldWireTag = f.oldWire.saveWithFullMetadata(f.level.registryAccess());
            CatalogTransportBlockEntity shellWire = (CatalogTransportBlockEntity)
                    ((net.minecraft.world.level.block.EntityBlock) f.oldWire.getBlockState().getBlock())
                            .newBlockEntity(f.wirePos, f.oldWire.getBlockState());
            require(shellWire != null, "could not create wire scratch entity");
            shellWire.loadWithComponents(oldWireTag, f.level.registryAccess());
            require(shellWire.energyRuntime().state().packetsThisTick() == 0, "transient packet counter must not persist");
            require(shellWire.energyRuntime().state().packetBandwidth() == f.oldWire.energyRuntime().state().packetBandwidth(), "wire rating must round-trip");

            net.minecraft.nbt.CompoundTag oldSensorTag = f.oldSensor.saveWithFullMetadata(f.level.registryAccess());
            MachineBlockEntity shellSensor = (MachineBlockEntity)
                    ((net.minecraft.world.level.block.EntityBlock) f.oldSensor.getBlockState().getBlock())
                            .newBlockEntity(f.sensorPos, f.oldSensor.getBlockState());
            require(shellSensor != null, "could not create sensor scratch entity");
            shellSensor.loadWithComponents(oldSensorTag, f.level.registryAccess());
            require(panel(shellSensor).equals(panel(f.oldSensor)), "sensor panel must round-trip");
            require(shellSensor.sensorReading().isEmpty(), "transient reading must not persist");

            f.producerEnabled = true;
            f.level.getChunkSource().save(true);
            f.level.setChunkForced(f.cx, f.cz, false);
            f.forcedOwned = false;
        }).thenWaitUntil(() -> {
            require(f.level.getChunkSource().getChunkNow(f.cx, f.cz) == null, "chunk should have unloaded");
            require(f.oldSensor.isRemoved(), "old sensor should be removed");
            require(f.oldWire.isRemoved(), "old wire should be removed");
        }).thenExecute(() -> {
            f.producerEnabled = false;
            f.oldPanel = panel(f.oldSensor);
            f.oldRaw = f.oldSensor.sensorReading();
            f.oldFrozenDirty = f.oldDirty;
        }).thenIdle(5).thenExecute(() -> {
            require(f.level.getChunkSource().getChunkNow(f.cx, f.cz) == null, "chunk should still be unloaded");

            assertFrozen(f.oldSensor, f.oldPanel, f.oldRaw, f.oldDirty, f.oldFrozenDirty);

            f.level.setChunkForced(f.cx, f.cz, true);
            f.forcedOwned = true;
            net.minecraft.world.level.chunk.LevelChunk reloaded = f.level.getChunk(f.cx, f.cz);
            require(reloaded != f.oldChunk, "chunk should be a fresh instance");
            f.liveSensor = machine(f.level, f.sensorPos);
            f.liveWire = cable(f.level, f.wirePos);
            require(f.liveSensor != null && f.liveSensor != f.oldSensor, "live sensor must be a fresh entity");
            require(f.liveWire != null && f.liveWire != f.oldWire, "live wire must be a fresh entity");

            assertEmptyReading(f.liveSensor, "rebuilt idle");
            require(f.liveWire.energyRuntime().state().packetsThisTick() == 0, "fresh wire packet counter should be zero");
            require(f.liveWire.energyRuntime().state().packetBandwidth() == f.oldWire.energyRuntime().state().packetBandwidth(), "fresh wire rating should match");
            require(panel(f.liveSensor).equals(f.oldPanel), "rebuilt sensor panel should match");

            f.liveSensor.observeChangedForTest(() -> f.liveDirty++);
        }).thenWaitUntil(() -> assertReading(f.liveSensor, 0, f.rating, "idle rebuilt"))
                .thenExecute(() -> f.producerEnabled = true)
                .thenWaitUntil(() -> assertReading(f.liveSensor, 1, f.rating, "resumed"))
                .thenExecute(() -> {
                    assertFrozen(f.oldSensor, f.oldPanel, f.oldRaw, f.oldDirty, f.oldFrozenDirty);
                    require(f.oldWire.energyRuntime().handler(Direction.WEST)
                            .receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 1), false)
                            .acceptedPackets() == 0L, "removed wire must not accept packets");

                    f.removedSensor = f.liveSensor;
                    f.level.setBlock(f.sensorPos, Blocks.AIR.defaultBlockState(), 3);
                    require(f.removedSensor.isRemoved(), "removed sensor should be removed");
                    f.removedPanel = panel(f.removedSensor);
                    f.removedRaw = f.removedSensor.sensorReading();
                    f.removedDirty = f.liveDirty;

                    f.level.setBlock(f.sensorPos, sensorState(31018, Direction.WEST), 3);
                    f.liveSensor = machine(f.level, f.sensorPos);
                    require(f.liveSensor != null && f.liveSensor != f.removedSensor, "replacement sensor must be fresh");
                    configureSensor(f.liveSensor, 1);
                }).thenWaitUntil(() -> assertReading(f.liveSensor, 1, f.rating, "replacement sensor"))
                .thenExecute(() -> {
                    assertFrozen(f.removedSensor, f.removedPanel, f.removedRaw, f.liveDirty, f.removedDirty);

                    f.producerEnabled = false;
                    f.removedWire = f.liveWire;
                    f.level.setBlock(f.wirePos, Blocks.AIR.defaultBlockState(), 3);
                    require(f.removedWire.isRemoved(), "removed wire should be removed");
                }).thenWaitUntil(() -> assertReading(f.liveSensor, 0, 0, "source absent"))
                .thenExecute(() -> {
                    f.level.setBlock(f.wirePos, cableState(), 3);
                    f.liveWire = cable(f.level, f.wirePos);
                    require(f.liveWire != null && f.liveWire != f.removedWire, "replacement wire must be fresh");
                    require(!f.liveWire.isRemoved(), "replacement wire should be live");
                    require(f.liveWire.energyRuntime().state().packetsThisTick() == 0, "replacement wire packet counter should be zero");
                    require(f.liveWire.energyRuntime().state().packetBandwidth() == f.removedWire.energyRuntime().state().packetBandwidth(), "replacement wire rating should match");
                }).thenWaitUntil(() -> assertReading(f.liveSensor, 0, f.rating, "new empty source"))
                .thenExecute(() -> f.producerEnabled = true)
                .thenWaitUntil(() -> assertReading(f.liveSensor, 1, f.rating, "replacement routing"))
                .thenExecute(() -> {
                    assertFrozen(f.oldSensor, f.oldPanel, f.oldRaw, f.oldDirty, f.oldFrozenDirty);
                    assertFrozen(f.removedSensor, f.removedPanel, f.removedRaw, f.liveDirty, f.removedDirty);
                    require(f.oldWire.energyRuntime().handler(Direction.WEST)
                            .receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 1), false)
                            .acceptedPackets() == 0L, "old wire must be inert");
                    require(f.removedWire.energyRuntime().handler(Direction.WEST)
                            .receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 8, 1), false)
                            .acceptedPackets() == 0L, "removed wire must be inert");
                }).thenSucceed();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static void configureSensor(MachineBlockEntity sensor, int averaging) {
        SensorState state = sensor.sensorState();
        if (state.mode() != SensorMode.GREATER) {
            while (state.mode() != SensorMode.GREATER) {
                state.cycleMode();
            }
        }
        state.setSetPoint(0);
        state.setAveragingLength(averaging);
        if (!state.hexadecimal()) {
            state.toggleHexadecimal();
        }
        sensor.setSensorFacings(Direction.WEST, Direction.UP);
        sensor.sensorPanelChanged(false);
    }

    private static net.minecraft.nbt.CompoundTag panel(MachineBlockEntity sensor) {
        return SensorPanelCodec.save(sensor.sensorState(), sensor.sensorFrontFacing(), sensor.sensorInputFacing());
    }

    private static void assertFrozen(MachineBlockEntity sensor,
                                     net.minecraft.nbt.CompoundTag expectedPanel,
                                     Optional<SensorReading> expectedRaw,
                                     int expectedDirty,
                                     int expectedFrozenDirty) {
        require(sensor.isRemoved(), "frozen sensor should be removed");
        require(panel(sensor).equals(expectedPanel), "frozen sensor panel must not change");
        require(sensor.sensorReading().equals(expectedRaw), "frozen sensor reading must not change");
        require(expectedDirty == expectedFrozenDirty, "frozen sensor dirty counter advanced unexpectedly");
    }

}
