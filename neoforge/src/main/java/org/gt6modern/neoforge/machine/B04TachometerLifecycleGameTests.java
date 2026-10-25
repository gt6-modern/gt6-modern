// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04TachometerGameTests.*;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.assertNoUnknownTicket;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.placeMachine;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.registerCleanup;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.require;

import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;

/** Opt-in physical world eviction and separate-JVM restart, without manual Post/tick calls. */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
@PrefixGameTestTemplate(false)
public final class B04TachometerLifecycleGameTests {
    private static final TicketType<ChunkPos> FULL = TicketType.create("b04_tachometer_full",
        Comparator.comparingLong(ChunkPos::toLong));
    private static final String PROCESS = UUID.randomUUID().toString();
    private static final String PROCESS_START = ProcessHandle.current().pid() + ":"
        + ProcessHandle.current().info().startInstant().orElseThrow();
    private static final BlockPos RESTART_SENSOR = new BlockPos(622596, 200, 622596);
    // A FULL marker ticket must not retain the source holder inside its generation-dependency radius.
    private static final BlockPos MARKER = RESTART_SENSOR.east(16 * (ChunkLevel.RADIUS_AROUND_FULL_CHUNK + 1));
    private static final EnergyPacket RU = new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, -16, 1);

    @SubscribeEvent public static void register(RegisterGameTestsEvent event) {
        if (Boolean.getBoolean("gt6modern.tachometerLifecycleTests")) event.register(B04TachometerLifecycleGameTests.class);
    }

    private static void full(ServerLevel level, ChunkPos chunk) {
        level.getChunkSource().addRegionTicket(FULL, chunk, 0, chunk);
        level.getChunk(chunk.x, chunk.z);
    }

    private static void drop(ServerLevel level, ChunkPos chunk) {
        level.getChunkSource().removeRegionTicket(FULL, chunk, 0, chunk);
    }

    private static void missing(GameTestHelper helper, int scenario) {
        var level = helper.getLevel();
        // scenario0: direct source missing;1: source missing beyond loaded relay;2: relay itself missing.
        BlockPos sensorPos = new BlockPos(617000 + scenario * 160 + (scenario == 1 ? 6 : 7), 200, 617000);
        BlockPos relayPos = scenario == 0 ? null : sensorPos.east();
        BlockPos sourcePos = sensorPos.east(scenario == 0 ? 1 : 2);
        ChunkPos ownerChunk = new ChunkPos(sensorPos), sourceChunk = new ChunkPos(sourcePos);
        require(!ownerChunk.equals(sourceChunk), "fixture must cross source chunk boundary");
        full(level, ownerChunk); full(level, sourceChunk);
        require(level.isEmptyBlock(sensorPos) && level.isEmptyBlock(sourcePos)
            && (relayPos == null || level.isEmptyBlock(relayPos)), "missing-chunk fixture occupied");
        var sensor = sensor(level, sensorPos, Direction.EAST, 1);
        level.setBlockAndUpdate(sourcePos, axleState(24810, Direction.NORTH));
        if (relayPos != null) {
            var relay = placeMachine(level, relayPos, 30255);
            relay.extender().setFront(Direction.EAST); relay.extender().setSecond(Direction.DOWN);
        }
        registerCleanup(helper, () -> {
            full(level, ownerChunk); full(level, sourceChunk);
            level.setBlockAndUpdate(sensorPos, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(sourcePos, Blocks.AIR.defaultBlockState());
            if (relayPos != null) level.setBlockAndUpdate(relayPos, Blocks.AIR.defaultBlockState());
            drop(level, ownerChunk); drop(level, sourceChunk);
        });
        require(SensorTransportMeasurements.measure(KIND, level, sensorPos, Direction.EAST).equals(new SensorReading(0, 128)),
            "loaded direct/relay source should expose real rating");
        drop(level, sourceChunk);
        helper.startSequence().thenWaitUntil(() -> require(
            level.getChunkSource().getChunkNow(sourceChunk.x, sourceChunk.z) == null, "waiting for source/relay non-FULL"))
            .thenExecuteFor(25, () -> {
                require(SensorTransportMeasurements.measure(KIND, level, sensorPos, Direction.EAST).equals(SensorReading.ZERO),
                    "missing target exposed stale rating");
                require(level.getChunkSource().getChunkNow(sourceChunk.x, sourceChunk.z) == null,
                    "read loaded missing source/relay chunk");
                require(level.getChunkSource().getChunkNow(ownerChunk.x, ownerChunk.z) != null, "owner must remain loaded");
                require(sensor.observedServerTicks() == 0, "this is isolated read-only loaded-target acceptance");
                assertNoUnknownTicket(level, sourceChunk);
            }).thenExecute(() -> {
                full(level, sourceChunk);
                require(SensorTransportMeasurements.measure(KIND, level, sensorPos, Direction.EAST).equals(new SensorReading(0, 128)),
                    "restored loaded identity did not recover rating");
            }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", timeoutTicks = 400)
    public static void missingDirectSourceNeverLoadsOrTickets(GameTestHelper helper) { missing(helper, 0); }
    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", timeoutTicks = 400)
    public static void missingSourceBeyondLoadedRelayNeverLoadsOrTickets(GameTestHelper helper) { missing(helper, 1); }
    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", timeoutTicks = 400)
    public static void missingRelayNeverLoadsOrTickets(GameTestHelper helper) { missing(helper, 2); }

    private static final class Fixture {
        final GameTestHelper helper;
        final ServerLevel level;
        final BlockPos sensorPos;
        final BlockPos axlePos;
        final BlockPos pumpPos;
        final ChunkPos chunk;
        final LevelChunk oldChunk;
        final MachineBlockEntity oldSensor;
        final CatalogTransportBlockEntity oldAxle;
        final RotationalPumpBlockEntity oldPump;
        final Consumer<ServerTickEvent.Post> producer;
        boolean producing = true;
        boolean keepBlocks;
        int dirty;
        int frozenDirty;
        CompoundTag frozenPanel;
        Optional<SensorReading> frozenRaw;
        MachineBlockEntity freshSensor;
        CatalogTransportBlockEntity freshAxle;

        Fixture(GameTestHelper helper, BlockPos pos, boolean keepBlocks) {
            this.helper = helper; this.level = helper.getLevel(); this.sensorPos = pos;
            this.axlePos = pos.above(); this.pumpPos = axlePos.east(); this.chunk = new ChunkPos(pos);
            this.keepBlocks = keepBlocks;
            require(!level.getForcedChunks().contains(chunk.toLong()), "fixture chunk already forced");
            full(level, chunk);
            require(level.isEmptyBlock(sensorPos) && level.isEmptyBlock(axlePos) && level.isEmptyBlock(pumpPos), "fixture occupied");
            oldChunk = level.getChunk(chunk.x, chunk.z);
            oldSensor = sensor(level, sensorPos, Direction.UP, 3);
            oldSensor.sensorState().setSetPoint(7); oldSensor.sensorState().toggleHexadecimal(); oldSensor.sensorPanelChanged(false);
            level.setBlockAndUpdate(axlePos, axleState(24810, Direction.EAST));
            level.setBlockAndUpdate(pumpPos, machineState("fluid_pump/16001", Direction.EAST));
            oldAxle = (CatalogTransportBlockEntity) level.getBlockEntity(axlePos);
            oldPump = (RotationalPumpBlockEntity) level.getBlockEntity(pumpPos);
            oldSensor.observeChangedForTest(() -> dirty++);
            producer = event -> {
                if (!producing || event.getServer() != level.getServer()) return;
                var current = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
                if (current == null || !level.isPositionEntityTicking(axlePos) || oldSensor.observedServerTicks() == 0) return;
                if (current.getBlockEntities().get(axlePos) instanceof CatalogTransportBlockEntity axle && !axle.isRemoved()) {
                    long accepted = axle.nativeEnergyHandler(Direction.WEST).receive(RU, false).acceptedPackets();
                    if (accepted != 1) {
                        producing = false;
                        // A fixture failure belongs to the GameTest, not the server event dispatcher.
                        helper.runAfterDelay(1, () -> helper.fail("real lifecycle RU offer refused"));
                    }
                }
            };
            NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ServerTickEvent.Post.class, producer);
            registerCleanup(helper, this::close);
            level.setChunkForced(chunk.x, chunk.z, true); drop(level, chunk);
        }

        void close() {
            producing = false; NeoForge.EVENT_BUS.unregister(producer);
            oldSensor.observeChangedForTest(null);
            if (freshSensor != null) freshSensor.observeChangedForTest(null);
            level.setChunkForced(chunk.x, chunk.z, false);
            if (!keepBlocks) {
                full(level, chunk);
                for (BlockPos pos : new BlockPos[]{sensorPos, axlePos, pumpPos}) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
            drop(level, chunk);
        }

        void ready() {
            expect(oldSensor, 16, 128);
            for (int value : oldSensor.sensorState().averagingValues()) require(value == 16, "awaiting real nonzero averaging history");
        }

        void evict() {
            level.getChunkSource().save(true);
            level.setChunkForced(chunk.x, chunk.z, false);
        }

        void awaitRemoved() {
            require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null
                && oldSensor.isRemoved() && oldAxle.isRemoved(), "waiting for actual chunk eviction and host removal");
        }

        void freeze() {
            producing = false; frozenDirty = dirty; frozenPanel = panel(oldSensor); frozenRaw = oldSensor.sensorReading();
            require(reading(oldAxle).equals(SensorReading.ZERO), "removed axle still readable");
        }

        void frozen() {
            require(dirty == frozenDirty && panel(oldSensor).equals(frozenPanel)
                && oldSensor.sensorReading().equals(frozenRaw), "unloaded Post host kept advancing");
            require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null, "evicted fixture was force-loaded");
        }
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", timeoutTicks = 650)
    public static void physicalUnloadRebuildsHistoryAndPrunesThenRegistersPost(GameTestHelper helper) {
        var f = new Fixture(helper, new BlockPos(620004, 200, 620004), false);
        int[] liveDirty = {0};
        helper.startSequence().thenWaitUntil(f::ready).thenExecute(f::evict).thenWaitUntil(f::awaitRemoved)
            .thenExecute(f::freeze).thenExecuteFor(5, f::frozen).thenExecute(() -> {
                full(f.level, f.chunk);
                require(f.level.getChunk(f.chunk.x, f.chunk.z) != f.oldChunk, "physical reload reused chunk");
                f.freshSensor = (MachineBlockEntity) f.level.getBlockEntity(f.sensorPos);
                f.freshAxle = (CatalogTransportBlockEntity) f.level.getBlockEntity(f.axlePos);
                require(f.freshSensor != f.oldSensor && f.freshAxle != f.oldAxle, "physical reload reused old host");
                require(panel(f.freshSensor).equals(f.frozenPanel) && f.freshSensor.sensorReading().isEmpty(),
                    "fresh sensor history/config did not persist separately from raw reading");
                require(reading(f.freshAxle).equals(new SensorReading(0, 128)), "transient axle telemetry survived eviction");
                require(((RotationalPumpBlockEntity) f.level.getBlockEntity(f.pumpPos)).state().storedRu() == f.oldPump.state().storedRu(),
                    "real paid pump energy did not persist");
                require(f.oldAxle.nativeEnergyHandler(Direction.WEST).receive(RU, false).acceptedPackets() == 0,
                    "old axle handle regained authority");
                f.freshSensor.observeChangedForTest(() -> liveDirty[0]++);
                f.level.setChunkForced(f.chunk.x, f.chunk.z, true); drop(f.level, f.chunk);
            }).thenWaitUntil(() -> {
                expect(f.freshSensor, 0, 128);
                require(f.freshSensor.observedServerTicks() > 0 && liveDirty[0] > 0, "fresh host did not naturally register Post");
            }).thenExecute(() -> f.producing = true).thenWaitUntil(() -> expect(f.freshSensor, 16, 128))
            .thenExecute(() -> {
                require(panel(f.oldSensor).equals(f.frozenPanel) && f.dirty == f.frozenDirty, "old host resumed after replacement");
                require(f.freshSensor.sensorFrontFacing() == Direction.SOUTH && f.freshSensor.sensorInputFacing() == Direction.UP
                    && f.freshSensor.sensorState().setPoint() == 7 && f.freshSensor.sensorState().hexadecimal()
                    && f.freshSensor.sensorState().averagingLength() == 3, "persisted panel configuration changed");
            }).thenSucceed();
    }

    private static Container markerContainer(ServerLevel level) {
        require(level.getBlockEntity(MARKER) instanceof Container, "restart marker missing; reuse the same disposable world");
        return (Container) level.getBlockEntity(MARKER);
    }

    private static void marker(ServerLevel level, CompoundTag tag) {
        var paper = new ItemStack(Items.PAPER); paper.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        markerContainer(level).setItem(0, paper);
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 650)
    public static void restartAPersistRealHistoryAfterPhysicalEviction(GameTestHelper helper) {
        var level = helper.getLevel();
        require(level.getWorldBorder().isWithinBounds(MARKER), "restart marker must remain inside the world border");
        full(level, new ChunkPos(MARKER));
        require(level.isEmptyBlock(MARKER), "restart A requires a fresh disposable world");
        level.setBlockAndUpdate(MARKER, Blocks.CHEST.defaultBlockState());
        var f = new Fixture(helper, RESTART_SENSOR, true);
        helper.startSequence().thenWaitUntil(f::ready).thenExecute(f::evict).thenWaitUntil(f::awaitRemoved)
            .thenExecute(f::freeze).thenExecuteFor(5, f::frozen).thenExecute(() -> {
                var tag = new CompoundTag();
                tag.putString("phase", "A_PREPARED"); tag.putString("process", PROCESS); tag.putString("process_start", PROCESS_START);
                tag.putString("run", UUID.randomUUID().toString()); tag.put("panel", f.frozenPanel);
                tag.put("axle", f.oldAxle.saveWithoutMetadata(level.registryAccess()));
                tag.putLong("pump_ru", f.oldPump.state().storedRu());
                marker(level, tag); level.getChunkSource().save(true);
                com.mojang.logging.LogUtils.getLogger().info("B04_TACHOMETER_RESTART A_PREPARED process={} processStart={} run={}",
                    PROCESS, PROCESS_START, tag.getString("run"));
            }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 150)
    public static void restartBVerifyDiskHistoryAndNaturalPostRecovery(GameTestHelper helper) {
        var level = helper.getLevel(); full(level, new ChunkPos(MARKER));
        var data = markerContainer(level).getItem(0).get(DataComponents.CUSTOM_DATA);
        require(data != null, "restart A marker not saved");
        var tag = data.copyTag();
        require(tag.getString("phase").equals("A_PREPARED") && !tag.getString("run").isEmpty()
            && !PROCESS.equals(tag.getString("process")) && !PROCESS_START.equals(tag.getString("process_start")),
            "restart B requires an independent dedicated-server JVM after A save/stop");
        ChunkPos chunk = new ChunkPos(RESTART_SENSOR); full(level, chunk);
        var sensor = (MachineBlockEntity) level.getBlockEntity(RESTART_SENSOR);
        var axle = (CatalogTransportBlockEntity) level.getBlockEntity(RESTART_SENSOR.above());
        var pump = (RotationalPumpBlockEntity) level.getBlockEntity(RESTART_SENSOR.above().east());
        require(sensor != null && axle != null && sensor.observedServerTicks() == 0, "verify disk before any fresh host tick");
        require(panel(sensor).equals(tag.getCompound("panel")) && sensor.sensorReading().isEmpty(),
            "disk panel/ring differs or transient raw reading survived restart");
        require(axle.saveWithoutMetadata(level.registryAccess()).equals(tag.getCompound("axle")), "disk axle configuration differs");
        require(reading(axle).equals(new SensorReading(0, 128)), "saved history was mistaken for newly measured axle telemetry");
        int[] dirty = {0}; sensor.observeChangedForTest(() -> dirty[0]++);
        registerCleanup(helper, () -> {
            sensor.observeChangedForTest(null); level.setChunkForced(chunk.x, chunk.z, false); drop(level, chunk);
        });
        level.setChunkForced(chunk.x, chunk.z, true); drop(level, chunk);
        helper.startSequence().thenWaitUntil(() -> {
            expect(sensor, 0, 128);
            require(sensor.observedServerTicks() > 0 && dirty[0] >= 3, "fresh JVM did not register ordinary tick/Post history");
            for (int value : sensor.sensorState().averagingValues()) require(value == 0, "idle fresh samples did not replace saved history");
            require(pump.state().storedRu() == tag.getLong("pump_ru"), "restart replayed an old axle impulse into pump");
            // The persisted visual rotation latch clears only after the provider's natural idle ticks.
            // Wait for that actual idle state before requiring the next offer to be spin-up consumption.
            require(axle.axleRuntime().rotation() == 0, "waiting for restored axle rotation latch to idle naturally");
        }).thenExecute(() -> {
            require(axle.nativeEnergyHandler(Direction.WEST).receive(RU, false).acceptedPackets() == 1, "fresh actual axle refused spin-up");
            require(reading(axle).value() == 0, "fresh write advanced publication immediately");
            require(pump.state().storedRu() == tag.getLong("pump_ru"), "fresh spin-up must consume its own RU");
        }).thenWaitUntil(() -> expect(sensor, 16, 128)).thenExecute(() -> {
            tag.putString("phase", "B_VERIFIED"); tag.putString("verify_process", PROCESS); tag.putString("verify_process_start", PROCESS_START);
            marker(level, tag); level.getChunkSource().save(true);
            com.mojang.logging.LogUtils.getLogger().info("B04_TACHOMETER_RESTART B_VERIFIED process={} processStart={} run={}",
                PROCESS, PROCESS_START, tag.getString("run"));
        }).thenSucceed();
    }
}
