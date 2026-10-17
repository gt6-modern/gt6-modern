// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.lang.reflect.Field;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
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
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.Ticket;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.SortedArraySet;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.portal.PortalEndpoint;
import org.gt6modern.core.machine.portal.PortalPairing;
import org.gt6modern.core.machine.portal.PortalSide;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ForwardedProgressSensorLifecycleGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_forwarded_progress_lifecycle";

    static final class Fixture {
        final GameTestHelper helper;
        final ServerLevel level;
        final BlockPos sensorPos;
        final BlockPos relayPos;
        final BlockPos sourcePos;
        final ChunkPos ownerChunk;
        final ChunkPos relayChunk;
        final ChunkPos sourceChunk;
        final int relayId;
        final boolean ticking;
        final TicketType<ChunkPos> ticket;
        final Set<ChunkPos> ownedChunks = new HashSet<>();
        MachineBlockEntity sensor;
        MachineBlockEntity relay;
        SpawnerBlockEntity source;
        LevelChunk initialChunk;
        boolean placed;
        boolean closed;

        Fixture(GameTestHelper helper, BlockPos sensorPos, BlockPos relayPos, BlockPos sourcePos,
                int relayId, boolean ticking) {
            this.helper = helper;
            this.level = helper.getLevel();
            this.sensorPos = sensorPos;
            this.relayPos = relayPos;
            this.sourcePos = sourcePos;
            this.relayId = relayId;
            this.ticking = ticking;
            this.ownerChunk = new ChunkPos(this.sensorPos);
            this.relayChunk = new ChunkPos(this.relayPos);
            this.sourceChunk = new ChunkPos(this.sourcePos);
            this.ticket = TicketType.create(
                    "b04_forwarded_" + this.relayId + "_" + this.ticking,
                    Comparator.comparingLong(ChunkPos::toLong));
        }

        void add(ChunkPos chunk) {
            if (!ownedChunks.add(chunk)) {
                return;
            }
            if (ticking) {
                level.setChunkForced(chunk.x, chunk.z, true);
            } else {
                level.getChunkSource().addRegionTicket(ticket, chunk, 0, chunk);
            }
            level.getChunk(chunk.x, chunk.z);
        }

        void setup() {
            registerCleanup(helper, this::close);

            try {
                for (ChunkPos chunk : new HashSet<>(List.of(ownerChunk, relayChunk, sourceChunk))) {
                    require(!level.getForcedChunks().contains(chunk.toLong()),
                            "chunk already forced " + chunk);
                }

                add(ownerChunk);
                add(relayChunk);
                add(sourceChunk);

                initialChunk = level.getChunk(ownerChunk.x, ownerChunk.z);
                require(level.getBlockState(sensorPos).isAir(), "sensor pos not air");
                require(level.getBlockState(relayPos).isAir(), "relay pos not air");
                require(level.getBlockState(sourcePos).isAir(), "source pos not air");
                placed = true;

                placeMachine(level, sensorPos, 31018);
                placeMachine(level, relayPos, relayId);
                placeSpawner(level, sourcePos, 1234);

                BlockEntity sensorBe = level.getBlockEntity(sensorPos);
                BlockEntity relayBe = level.getBlockEntity(relayPos);
                BlockEntity sourceBe = level.getBlockEntity(sourcePos);
                require(sensorBe instanceof MachineBlockEntity, "sensor not MachineBlockEntity");
                require(relayBe instanceof MachineBlockEntity, "relay not MachineBlockEntity");
                require(sourceBe instanceof SpawnerBlockEntity, "source not spawner");

                sensor = (MachineBlockEntity) sensorBe;
                relay = (MachineBlockEntity) relayBe;
                source = (SpawnerBlockEntity) sourceBe;

                source.getSpawner().spawnDelay = 1234;
                source.setChanged();

                relay.extender().setFront(Direction.EAST);
                relay.extender().setSecond(Direction.DOWN);

                configureSensor(sensor);
            } catch (RuntimeException | Error t) {
                close();
                throw t;
            }
        }

        void drop(ChunkPos chunk) {
            if (!ownedChunks.remove(chunk)) {
                return;
            }
            if (ticking) {
                level.setChunkForced(chunk.x, chunk.z, false);
            } else {
                level.getChunkSource().removeRegionTicket(ticket, chunk, 0, chunk);
            }
        }

        void close() {
            if (closed) {
                return;
            }
            closed = true;

            try {
                if (sensor != null) {
                    sensor.observeChangedForTest(null);
                }
                if (placed) {
                    level.getChunk(ownerChunk.x, ownerChunk.z);
                    level.getChunk(relayChunk.x, relayChunk.z);
                    level.getChunk(sourceChunk.x, sourceChunk.z);
                    level.setBlock(sourcePos, Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(relayPos, Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(sensorPos, Blocks.AIR.defaultBlockState(), 3);
                }
            } finally {
                for (ChunkPos chunk : Set.copyOf(ownedChunks)) {
                    drop(chunk);
                }
            }
        }
    }

    private record FrozenSensor(MachineBlockEntity sensor, CompoundTag panel,
                                Optional<SensorReading> raw, int[] counter, int count) {
        static FrozenSensor capture(MachineBlockEntity sensor, int[] counter) {
            return new FrozenSensor(sensor,
                    B04ForwardedProgressSensorLifecycleGameTests.panel(sensor),
                    sensor.sensorReading(), counter, counter[0]);
        }

        void check() {
            require(sensor.isRemoved(), "sensor must be removed");
            require(panel.equals(B04ForwardedProgressSensorLifecycleGameTests.panel(sensor)),
                    "panel must be unchanged");
            require(sensor.sensorReading().equals(raw), "raw reading must be frozen");
            require(counter[0] == count, "counter must not advance");
        }
    }

    private static void configureSensor(MachineBlockEntity sensor) {
        while (sensor.sensorState().mode() != SensorMode.GREATER) {
            sensor.sensorState().cycleMode();
        }
        sensor.sensorState().setSetPoint(17);
        sensor.sensorState().setAveragingLength(3);
        if (!sensor.sensorState().hexadecimal()) {
            sensor.sensorState().toggleHexadecimal();
        }
        sensor.setSensorFacings(Direction.SOUTH, Direction.EAST);
        sensor.sensorPanelChanged(false);
    }

    private static SensorReading reading(BlockEntity source) {
        return presentProgressReading(SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, source));
    }

    private static SensorReading measure(Fixture f) {
        return presentProgressReading(SensorProgressMeasurements.measure(
                SensorMeasurementKind.PROGRESSMETER, f.level, f.sensorPos, Direction.EAST));
    }

    private static void expectSensor(MachineBlockEntity sensor, long value, long max) {
        SensorReading r = sensor.sensorReading().orElseThrow(
                () -> new GameTestAssertException("awaiting sensor"));
        require(r.value() == value, "sensor value " + r.value() + " != " + value);
        require(r.max() == max, "sensor max " + r.max() + " != " + max);
    }

    private static CompoundTag panel(MachineBlockEntity sensor) {
        return SensorPanelCodec.save(
                sensor.sensorState(), sensor.sensorFrontFacing(), sensor.sensorInputFacing());
    }

    static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    static BlockState blockFor(int legacyId) {
        var entry = MachineCatalog.loadDefault().getByLegacyId(legacyId).stream()
                .findFirst()
                .orElseThrow(() -> new GameTestAssertException("missing legacy id " + legacyId));
        var holder = Gt6Blocks.machineBlocks().get(
                ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()));
        require(holder != null, "missing block " + entry.id());
        return holder.get().defaultBlockState();
    }

    static MachineBlockEntity placeMachine(ServerLevel level, BlockPos pos, int legacyId) {
        BlockState state = blockFor(legacyId).setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH);
        level.setBlock(pos, state, 3);
        BlockEntity be = level.getBlockEntity(pos);
        require(be instanceof MachineBlockEntity, "placed machine not MachineBlockEntity at " + pos);
        return (MachineBlockEntity) be;
    }

    static SpawnerBlockEntity placeSpawner(ServerLevel level, BlockPos pos, int delay) {
        level.setBlock(pos, Blocks.SPAWNER.defaultBlockState(), 3);
        BlockEntity be = level.getBlockEntity(pos);
        require(be instanceof SpawnerBlockEntity, "placed spawner not SpawnerBlockEntity at " + pos);
        SpawnerBlockEntity spawner = (SpawnerBlockEntity) be;
        spawner.getSpawner().spawnDelay = delay;
        spawner.setChanged();
        return spawner;
    }

    static void registerCleanup(GameTestHelper helper, Runnable cleanup) {
        helper.testInfo.addListener(new GameTestListener() {
            @Override
            public void testStructureLoaded(GameTestInfo info) {
                // no-op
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

    @SuppressWarnings("unchecked")
    static void assertNoUnknownTicket(ServerLevel level, ChunkPos pos) {
        try {
            Field distanceManagerField = ServerChunkCache.class.getDeclaredField("distanceManager");
            distanceManagerField.setAccessible(true);
            DistanceManager distanceManager = (DistanceManager) distanceManagerField.get(level.getChunkSource());

            Field ticketsField = DistanceManager.class.getDeclaredField("tickets");
            ticketsField.setAccessible(true);
            Map<Long, SortedArraySet<Ticket<?>>> tickets =
                    (Map<Long, SortedArraySet<Ticket<?>>>) ticketsField.get(distanceManager);

            SortedArraySet<Ticket<?>> set = tickets.get(pos.toLong());
            if (set == null) {
                return;
            }
            for (Ticket<?> ticket : set) {
                if (ticket.getType() == TicketType.UNKNOWN) {
                    throw new GameTestAssertException("unknown ticket lingering at " + pos.toLong());
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("ticket reflection failed", e);
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public void forwardedReplacementRejectsStaleRelay(GameTestHelper helper) {
        BlockPos sensorPos = new BlockPos(384324, 200, 384004);
        BlockPos relayPos = sensorPos.east();
        BlockPos sourcePos = relayPos.east();
        Fixture f = new Fixture(helper, sensorPos, relayPos, sourcePos, 30255, true);
        f.setup();

        MachineBlockEntity oldRelay = f.relay;
        SpawnerBlockEntity oldSource = f.source;

        helper.startSequence()
                .thenWaitUntil(() -> expectSensor(f.sensor, 1234, Long.MAX_VALUE))
                .thenExecute(() -> {
                    require(reading(oldSource).equals(new SensorReading(1234, Long.MAX_VALUE)),
                            "live source reading must be 1234/max");
                    f.level.setBlock(sourcePos, Blocks.AIR.defaultBlockState(), 3);
                    require(oldSource.isRemoved(), "old source must be removed");
                    require(reading(oldSource).equals(SensorReading.ZERO),
                            "removed source reading must be ZERO");
                    require(measure(f).equals(SensorReading.ZERO),
                            "removed source measure must be ZERO");
                })
                .thenWaitUntil(() -> expectSensor(f.sensor, 0, 0))
                .thenExecute(() -> {
                    f.source = placeSpawner(f.level, sourcePos, 2345);
                    require(f.source != oldSource, "new source must differ from old");
                    require(!f.source.isRemoved(), "new source must not be removed");
                    require(reading(f.source).equals(new SensorReading(2345, Long.MAX_VALUE)),
                            "new source reading must be 2345/max");
                    require(reading(oldSource).equals(SensorReading.ZERO),
                            "old source reading must remain ZERO");
                })
                .thenWaitUntil(() -> expectSensor(f.sensor, 2345, Long.MAX_VALUE))
                .thenExecute(() -> {
                    f.level.setBlock(relayPos, Blocks.AIR.defaultBlockState(), 3);
                    require(oldRelay.isRemoved(), "old relay must be removed");
                    require(ExtenderTargetResolver.progressTarget(oldRelay, Direction.WEST) == null,
                            "removed relay target must be null");
                    require(measure(f).equals(SensorReading.ZERO), "removed relay measure must be ZERO");
                })
                .thenWaitUntil(() -> expectSensor(f.sensor, 0, 0))
                .thenExecute(() -> {
                    f.relay = placeMachine(f.level, relayPos, 30255);
                    f.relay.extender().setFront(Direction.EAST);
                    f.relay.extender().setSecond(Direction.UP);
                    require(f.relay != oldRelay, "new relay must differ from old");
                    require(!f.relay.isRemoved(), "new relay must not be removed");
                    require(measure(f).equals(new SensorReading(2345, Long.MAX_VALUE)),
                            "new relay measure must be 2345/max");
                    var target = ExtenderTargetResolver.progressTarget(f.relay, Direction.WEST);
                    require(target != null, "new relay target must be present");
                    require(target.blockEntity() == f.source, "new relay target must be new source");
                    require(target.pos().equals(sourcePos), "new relay target pos must be source pos");
                    require(target.face() == Direction.WEST, "new relay target face must be WEST");

                    // Isolates stale identity guard after genuine replacement.
                    oldRelay.clearRemoved();
                    try {
                        require(!oldRelay.isRemoved() && ExtenderTargetResolver.progressTarget(
                                oldRelay, Direction.WEST) == null,
                                "stale relay must not resurrect live identity after real replacement");
                    } finally {
                        oldRelay.setRemoved();
                    }
                })
                .thenWaitUntil(() -> expectSensor(f.sensor, 2345, Long.MAX_VALUE))
                .thenExecute(() -> {
                    require(oldSource.isRemoved(), "old source must stay removed");
                    require(reading(oldSource).equals(SensorReading.ZERO), "old source leaf reading ZERO");
                    require(oldRelay.isRemoved(), "old relay must stay removed");
                    require(ExtenderTargetResolver.progressTarget(oldRelay, Direction.WEST) == null,
                            "old relay target must stay null");
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void forwardedRejectsRelayChainsWithoutLoadingDownstream(GameTestHelper helper) {
        Fixture[] fs = new Fixture[4];
        MachineBlockEntity[] blockers = new MachineBlockEntity[4];
        int[] ids = {30255, 30755, 30256, 32001};
        CompoundTag[] sourceNbt = new CompoundTag[4];

        for (int i = 0; i < 4; i++) {
            BlockPos sensorPos = new BlockPos(388653, 200, 388648 + i * 160);
            BlockPos relayPos = sensorPos.east();
            BlockPos sourcePos = sensorPos.east(3);
            Fixture f = new Fixture(helper, sensorPos, relayPos, sourcePos, 30255, false);
            fs[i] = f;
            f.setup();

            try {
                BlockPos blockerPos = sensorPos.east(2);
                require(new ChunkPos(blockerPos).equals(f.ownerChunk), "blocker not in owner chunk");
                require(f.ownerChunk.equals(f.relayChunk), "relay not owner chunk");
                require(!f.ownerChunk.equals(f.sourceChunk), "source shares owner chunk");
                require(blockerPos.getX() % 16 == 15, "blocker not at x%16==15");
                require(f.relayPos.getX() % 16 == 14, "relay not at x%16==14");
                require(f.sourceChunk.x == f.ownerChunk.x + 1, "source chunk x offset");

                if (i == 0) {
                    f.relay.extender().setFront(Direction.WEST);
                    f.relay.extender().setSecond(Direction.WEST);
                    var target = ExtenderTargetResolver.progressTarget(f.relay, Direction.WEST);
                    require(target != null, "backward target null");
                    require(target.blockEntity() == f.sensor, "backward target not sensor");
                    require(measure(f).equals(SensorReading.ZERO), "backward measure not ZERO");
                    f.relay.extender().setFront(Direction.EAST);
                    f.relay.extender().setSecond(Direction.DOWN);
                }

                require(f.level.getBlockState(blockerPos).isAir(), "blocker pos not air");
                MachineBlockEntity blocker = placeMachine(f.level, blockerPos, ids[i]);
                blockers[i] = blocker;

                final BlockPos bp = blockerPos;
                registerCleanup(helper, () -> {
                    f.level.getChunk(f.ownerChunk.x, f.ownerChunk.z);
                    f.level.setBlock(bp, Blocks.AIR.defaultBlockState(), 3);
                });

                if (i == 3) {
                    var portal = blocker.portal();
                    require(portal != null, "portal blocker missing portal");
                    var pairing = PortalChannels.pairingFor(portal.channel());
                    final long localId = 9_400_040_001L;
                    final long targetId = 9_400_040_002L;
                    registerCleanup(helper, () -> {
                        pairing.unregister(localId);
                        pairing.unregister(targetId);
                        PortalRedstoneChannels.unregister(localId);
                        PortalRedstoneChannels.unregister(targetId);
                        portal.unregister();
                    });
                    require(blocker.activatePortalByPlayer(true), "portal activation failed");
                    portal.registerForTest(localId);
                    BlockPos remotePortalPos = new BlockPos(388976, 200, 388976);
                    PortalEndpoint local = new PortalEndpoint(localId, portal.channel(),
                            PortalSide.A, f.level.dimension().location().toString(),
                            blockerPos.getX(), blockerPos.getY(), blockerPos.getZ(), true);
                    PortalEndpoint remote = new PortalEndpoint(targetId, portal.channel(),
                            PortalSide.B, f.level.dimension().location().toString(),
                            remotePortalPos.getX(), remotePortalPos.getY(), remotePortalPos.getZ(), true);
                    pairing.register(local);
                    pairing.register(remote);
                    require(portal.targetNodeId() == targetId, "target node id mismatch");
                    // Same-level A/B endpoint fixture: this tests paired-runtime rejection only,
                    // not cross-dimensional discovery nor two physical portals.
                    var relayTarget = portal.relay(f.level, Direction.WEST);
                    require(relayTarget != null, "relay target null");
                    require(relayTarget.level() == f.level, "relay target level mismatch");
                    require(relayTarget.pos().equals(remotePortalPos.east()), "relay target pos mismatch");
                    require(f.level.getChunkSource().getChunkNow(
                            remotePortalPos.east().getX() >> 4, remotePortalPos.east().getZ() >> 4) == null,
                            "remote chunk loaded prematurely");
                }

                if (i < 2) {
                    blocker.extender().setFront(Direction.EAST);
                    blocker.extender().setSecond(Direction.DOWN);
                }
                if (i == 2) {
                    require(blocker.extender() == null, "filter blocker has extender");
                    require(blocker.entry().legacyClass().startsWith("MultiTileEntityFilter"), "filter class");
                }
            } catch (RuntimeException | Error t) {
                f.close();
                throw t;
            }
        }

        for (int i = 0; i < 4; i++) {
            Fixture f = fs[i];
            sourceNbt[i] = f.source.saveWithoutMetadata(f.level.registryAccess());
            require(f.source.getSpawner().spawnDelay == 1234, "source delay not 1234");
            require(reading(f.source).equals(new SensorReading(1234, Long.MAX_VALUE)), "source reading mismatch");
        }

        for (int i = 0; i < 4; i++) {
            Fixture f = fs[i];
            require(ExtenderTargetResolver.progressTarget(f.relay, Direction.WEST) == null,
                    "relay chain target not null i=" + i);
            require(measure(f).equals(SensorReading.ZERO), "chain measure not ZERO i=" + i);
        }

        helper.startSequence()
                .thenExecute(() -> {
                    for (int i = 0; i < 4; i++) {
                        fs[i].drop(fs[i].sourceChunk);
                    }
                })
                .thenWaitUntil(() -> {
                    for (int i = 0; i < 4; i++) {
                        Fixture f = fs[i];
                        require(f.level.getChunkSource().getChunkNow(
                                f.sourceChunk.x, f.sourceChunk.z) == null, "source chunk loaded i=" + i);
                        require(f.level.getChunkSource().getChunkNow(
                                f.ownerChunk.x, f.ownerChunk.z) != null, "owner chunk not full i=" + i);
                        require(f.level.getChunkSource().getChunkNow(
                                f.ownerChunk.x, f.ownerChunk.z).getBlockEntities().get(f.sensorPos) == f.sensor,
                                "sensor gone i=" + i);
                        require(f.level.getChunkSource().getChunkNow(
                                f.ownerChunk.x, f.ownerChunk.z).getBlockEntities().get(f.relayPos) == f.relay,
                                "relay gone i=" + i);
                        require(f.level.getChunkSource().getChunkNow(
                                f.ownerChunk.x, f.ownerChunk.z).getBlockEntities().get(f.sensorPos.east(2)) == blockers[i],
                                "blocker gone i=" + i);
                        require(!blockers[i].isRemoved(), "blocker removed i=" + i);
                        assertNoUnknownTicket(f.level, f.sourceChunk);
                    }
                })
                .thenExecute(() -> {
                    for (int i = 0; i < 4; i++) {
                        SensorPostTickEvents.register(fs[i].sensor);
                    }
                })
                .thenWaitUntil(() -> {
                    for (int i = 0; i < 4; i++) {
                        expectSensor(fs[i].sensor, 0, 0);
                    }
                })
                .thenExecuteFor(8, () -> {
                    for (int i = 0; i < 4; i++) {
                        Fixture f = fs[i];
                        require(measure(f).equals(SensorReading.ZERO), "post measure not ZERO i=" + i);
                        require(ExtenderTargetResolver.progressTarget(f.relay, Direction.WEST) == null,
                                "post chain target not null i=" + i);
                        expectSensor(f.sensor, 0, 0);
                        require(f.level.getChunkSource().getChunkNow(
                                f.sourceChunk.x, f.sourceChunk.z) == null, "post source loaded i=" + i);
                        require(f.level.getChunkSource().getChunkNow(
                                f.ownerChunk.x, f.ownerChunk.z) != null, "post owner not full i=" + i);
                        require(f.level.getChunkSource().getChunkNow(
                                f.ownerChunk.x, f.ownerChunk.z).getBlockEntities().get(f.sensorPos) == f.sensor,
                                "post sensor gone i=" + i);
                        require(f.level.getChunkSource().getChunkNow(
                                f.ownerChunk.x, f.ownerChunk.z).getBlockEntities().get(f.relayPos) == f.relay,
                                "post relay gone i=" + i);
                        require(f.level.getChunkSource().getChunkNow(
                                f.ownerChunk.x, f.ownerChunk.z).getBlockEntities().get(f.sensorPos.east(2)) == blockers[i],
                                "post blocker gone i=" + i);
                        require(!blockers[i].isRemoved(), "post blocker removed i=" + i);
                        assertNoUnknownTicket(f.level, f.sourceChunk);
                        require(f.source.saveWithoutMetadata(f.level.registryAccess())
                                .equals(sourceNbt[i]), "source NBT mutated i=" + i);
                        if (i == 3) {
                            var portal = blockers[3].portal();
                            require(portal.targetNodeId() == 9_400_040_002L, "portal target changed");
                            var relayTarget = portal.relay(f.level, Direction.WEST);
                            require(relayTarget != null, "post relay target null");
                            BlockPos remotePortalPos = new BlockPos(388976, 200, 388976);
                            require(relayTarget.pos().equals(remotePortalPos.east()), "post relay target pos");
                            require(f.level.getChunkSource().getChunkNow(
                                    remotePortalPos.east().getX() >> 4,
                                    remotePortalPos.east().getZ() >> 4) == null,
                                    "post remote chunk loaded");
                            assertNoUnknownTicket(f.level, new ChunkPos(remotePortalPos));
                        }
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public void forwardedSourceNonFullKeepsFullMode(GameTestHelper helper) {
        runNonFull(helper, false);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public void forwardedRelayNonFullKeepsFullMode(GameTestHelper helper) {
        runNonFull(helper, true);
    }

    private static void runNonFull(GameTestHelper helper, boolean relayMissing) {
        ServerLevel level = helper.getLevel();
        BlockPos sensorPos = relayMissing
                ? new BlockPos(388335, 200, 388336)
                : new BlockPos(388008, 200, 388016);
        BlockPos relayPos = sensorPos.east();
        // relay is a full cube that conducts a straight secondhop vanilla setChanged comparator;
        // turning source NORTH from relay keeps the direct-secondhop fixture from
        // accidentally forcing the target chunk through that unrelated vanilla path.
        BlockPos sourcePos = relayPos.north();
        Fixture f = new Fixture(helper, sensorPos, relayPos, sourcePos, 30255, false);
        f.setup();

        require(f.relay.getBlockState().isRedstoneConductor(level, f.relayPos),
                "fixture relay must be conductor");
        require(!sourcePos.equals(sensorPos.east(2)),
                "source must avoid vanilla comparator straight second hop");

        // source-only and relay-missing share the NORTH-turn geometry; only the
        // removed chunk and the retained-source assertions differ between them.
        f.relay.extender().setFront(Direction.NORTH);

        if (relayMissing) {
            require(!f.ownerChunk.equals(f.relayChunk), "sensor/relay chunks must differ");
            require(!f.ownerChunk.equals(f.sourceChunk), "sensor/source chunks must differ");
            require(!f.relayChunk.equals(f.sourceChunk), "relay/source chunks must differ");
        } else {
            require(f.ownerChunk.equals(f.relayChunk), "sensor/relay chunks must match");
            require(!f.ownerChunk.equals(f.sourceChunk), "sensor/source chunks must differ");
        }

        while (f.sensor.sensorState().mode() != SensorMode.FULL) {
            f.sensor.sensorState().cycleMode();
        }
        f.sensor.sensorPanelChanged(false);

        require(f.sensor.sensorState().mode() == SensorMode.FULL, "sensor must be FULL");
        require(measure(f).equals(new SensorReading(1234, Long.MAX_VALUE)), "seeded measure 1234/max");
        require(reading(f.source).equals(new SensorReading(1234, Long.MAX_VALUE)), "seeded source leaf 1234/max");

        CompoundTag sourceNbt = f.source.saveWithFullMetadata(level.registryAccess());
        CompoundTag relayNbt = f.relay.extender().save();

        ChunkPos missing = relayMissing ? f.relayChunk : f.sourceChunk;
        f.drop(missing);

        int[] dirty = {0};
        int[] windowStart = {0};
        long[] lastTick = {-1};
        int[] lastDirty = {0};
        int[] lastIndex = {0};

        helper.startSequence()
                .thenWaitUntil(() -> {
                    require(level.getChunkSource().getChunkNow(missing.x, missing.z) == null,
                            "missing chunk must be unloaded");
                })
                .thenExecute(() -> {
                    // FULL-only fixture is registered once after absence is proven;
                    // all subsequent commits are natural ServerTickEvent.Post,
                    // not ordinary host block ticks.
                    f.sensor.observeChangedForTest(() -> dirty[0]++);
                    SensorPostTickEvents.register(f.sensor);
                })
                .thenWaitUntil(() -> {
                    assertNonFull(f, relayMissing, missing, sourceNbt, relayNbt);
                    expectSensor(f.sensor, 0, 0);
                })
                .thenExecute(() -> {
                    windowStart[0] = dirty[0];
                })
                .thenExecuteFor(45, () -> {
                    assertNonFull(f, relayMissing, missing, sourceNbt, relayNbt);
                    expectSensor(f.sensor, 0, 0);

                    long now = level.getServer().getTickCount();
                    if (lastTick[0] != -1) {
                        long delta = now - lastTick[0];
                        require(delta > 0, "tick delta must be positive");
                        require(dirty[0] - lastDirty[0] == delta, "dirty delta mismatch");
                        int expected = Math.floorMod(lastIndex[0] + (int) delta, 3);
                        require(f.sensor.sensorState().averagingIndex() == expected, "sample index mismatch");
                    }
                    lastTick[0] = now;
                    lastDirty[0] = dirty[0];
                    lastIndex[0] = f.sensor.sensorState().averagingIndex();
                })
                .thenExecute(() -> {
                    require(dirty[0] - windowStart[0] >= 45, "must observe at least 45 dirty ticks");
                })
                .thenExecute(() -> {
                    f.add(missing);
                })
                .thenWaitUntil(() -> {
                    LevelChunk missingChunk = level.getChunkSource().getChunkNow(missing.x, missing.z);
                    require(missingChunk != null, "missing chunk must be reloaded");
                    if (relayMissing) {
                        require(missingChunk.getBlockEntities().get(f.relayPos) == f.relay,
                                "relay BE identity lost");
                        require(reading(f.source).equals(new SensorReading(1234, Long.MAX_VALUE)),
                                "leaf must stay 1234/max");
                    } else {
                        require(missingChunk.getBlockEntities().get(f.sourcePos) == f.source,
                                "source BE identity lost");
                    }
                    LevelChunk ownerChunk = level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z);
                    require(ownerChunk != null, "owner chunk must be present");
                    require(ownerChunk.getBlockEntities().get(f.sensorPos) == f.sensor,
                            "sensor identity lost");
                    expectSensor(f.sensor, 1234, Long.MAX_VALUE);
                    require(f.sensor.sensorState().redstone() == 0, "redstone must settle to 0");
                    require(f.sensor.sensorState().mode() == SensorMode.FULL, "mode stays FULL");
                    require(f.source.saveWithFullMetadata(level.registryAccess()).equals(sourceNbt),
                            "source NBT must stay unchanged");
                    require(f.relay.extender().save().equals(relayNbt),
                            "relay extender must stay unchanged");
                })
                .thenSucceed();
    }

    private static void assertNonFull(Fixture f, boolean relayMissing, ChunkPos missing,
                                      CompoundTag sourceNbt, CompoundTag relayNbt) {
        ServerLevel level = f.helper.getLevel();
        require(level.getChunkSource().getChunkNow(missing.x, missing.z) == null,
                "missing chunk must stay unloaded");
        assertNoUnknownTicket(level, missing);
        require(measure(f).equals(SensorReading.ZERO), "world measure must stay zero");
        require(!f.sensor.isRemoved(), "sensor must stay retained");
        require(!f.relay.isRemoved(), "relay must stay retained");
        require(!f.source.isRemoved(), "source must stay retained");
        LevelChunk ownerChunk = level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z);
        require(ownerChunk != null, "owner chunk must be present");
        require(ownerChunk.getBlockEntities().get(f.sensorPos) == f.sensor,
                "sensor BE identity mismatched");
        require(f.ownerChunk.equals(new ChunkPos(f.sensor.getBlockPos())), "owner chunk mismatch");
        require(f.sensor.sensorState().redstone() == 15, "redstone output must hold 15");
        require(f.sensor.sensorState().mode() == SensorMode.FULL, "mode stays FULL");
        require(reading(f.source).equals(new SensorReading(1234, Long.MAX_VALUE)),
                "source leaf must stay 1234/max");
        if (relayMissing) {
            LevelChunk sourceChunk = level.getChunkSource().getChunkNow(f.sourceChunk.x, f.sourceChunk.z);
            require(sourceChunk != null, "source chunk must be present");
            require(sourceChunk.getBlockEntities().get(f.sourcePos) == f.source,
                    "source BE identity mismatched");
            require(f.source.getSpawner().spawnDelay == 1234, "source delay must be 1234");
            require(ExtenderTargetResolver.progressTarget(f.relay, Direction.WEST) == null,
                    "held relay must have no progress target");
        } else {
            LevelChunk relayChunk = level.getChunkSource().getChunkNow(f.relayChunk.x, f.relayChunk.z);
            require(relayChunk != null, "relay chunk must be present");
            require(relayChunk.getBlockEntities().get(f.relayPos) == f.relay,
                    "relay BE identity mismatched");
        }
        require(f.source.saveWithFullMetadata(level.registryAccess()).equals(sourceNbt),
                "source NBT must be unchanged");
        require(f.relay.extender().save().equals(relayNbt), "relay extender must be unchanged");
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public void forwardedExtenderPhysicalReload(GameTestHelper helper) {
        runPhysical(helper, 30255, 384004);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public void forwardedBridgePhysicalReload(GameTestHelper helper) {
        runPhysical(helper, 30755, 384164);
    }

    private static void runPhysical(GameTestHelper helper, int relayId, int x) {
        Fixture f = new Fixture(helper, new BlockPos(x, 200, 384004),
                new BlockPos(x + 1, 200, 384004), new BlockPos(x + 2, 200, 384004), relayId, true);
        f.setup();

        require(f.ownerChunk.equals(f.relayChunk) && f.ownerChunk.equals(f.sourceChunk),
                "positions must share a chunk");
        require(f.source.getSpawner().spawnDelay == 1234, "source delay mismatch");

        MachineBlockEntity oldSensor = f.sensor;
        MachineBlockEntity oldRelay = f.relay;
        SpawnerBlockEntity oldSource = f.source;
        LevelChunk oldChunk = f.initialChunk;

        int[] oldDirty = {0};
        oldSensor.observeChangedForTest(() -> oldDirty[0]++);
        int[] liveDirty = {0};
        FrozenSensor[] frozen = {null};
        CompoundTag[] sourceNbt = {null};
        CompoundTag[] relayNbt = {null};
        long[] lastTick = {-1};
        int[] lastDirty = {0};
        int[] lastIndex = {0};

        registerCleanup(helper, () -> oldSensor.observeChangedForTest(null));

        helper.startSequence()
                .thenWaitUntil(() -> {
                    expectSensor(f.sensor, 1234L, Long.MAX_VALUE);
                    require(f.sensor.sensorState().currentValue() == 1234L, "current value");
                    require(f.sensor.sensorState().redstone() == 15, "redstone");
                })
                .thenExecute(() -> {
                    f.level.getChunkSource().save(true);
                    f.drop(f.ownerChunk);
                })
                .thenWaitUntil(() -> {
                    require(f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z) == null,
                            "owner chunk still loaded");
                    require(oldSensor.isRemoved() && oldRelay.isRemoved() && oldSource.isRemoved(),
                            "old block entities not removed");
                })
                .thenExecute(() -> {
                    frozen[0] = FrozenSensor.capture(oldSensor, oldDirty);
                    sourceNbt[0] = oldSource.saveWithFullMetadata(helper.getLevel().registryAccess());
                    relayNbt[0] = oldRelay.extender().save();
                    require(reading(oldSource).equals(SensorReading.ZERO), "removed source leaf must be ZERO");
                    require(ExtenderTargetResolver.progressTarget(oldRelay, Direction.WEST) == null,
                            "relay progressTarget not null");
                })
                .thenIdle(5)
                .thenExecute(() -> {
                    frozen[0].check();
                    require(oldSource.saveWithFullMetadata(helper.getLevel().registryAccess())
                            .equals(sourceNbt[0]), "source nbt changed");
                    require(oldRelay.extender().save().equals(relayNbt[0]), "relay nbt changed");
                    require(f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z) == null,
                            "owner chunk reloaded early");
                })
                .thenExecute(() -> {
                    f.add(f.ownerChunk);
                    LevelChunk newChunk =
                            f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z);
                    require(newChunk != null && newChunk != oldChunk, "chunk not reloaded");
                    BlockEntity sensorBe = newChunk.getBlockEntities().get(f.sensorPos);
                    BlockEntity relayBe = newChunk.getBlockEntities().get(f.relayPos);
                    BlockEntity sourceBe = newChunk.getBlockEntities().get(f.sourcePos);
                    require(sensorBe instanceof MachineBlockEntity, "sensor type");
                    require(relayBe instanceof MachineBlockEntity, "relay type");
                    require(sourceBe instanceof SpawnerBlockEntity, "source type");
                    f.sensor = (MachineBlockEntity) sensorBe;
                    f.relay = (MachineBlockEntity) relayBe;
                    f.source = (SpawnerBlockEntity) sourceBe;
                    require(f.sensor != oldSensor && !f.sensor.isRemoved(), "sensor identity");
                    require(f.relay != oldRelay && !f.relay.isRemoved(), "relay identity");
                    require(f.source != oldSource && !f.source.isRemoved(), "source identity");
                    require(panel(f.sensor).equals(frozen[0].panel()), "panel not persisted");
                    require(f.relay.extender().save().equals(relayNbt[0]), "relay extender not persisted");
                    require(f.relay.extender().front() == Direction.EAST, "front not EAST");
                    require(f.relay.extender().second() == Direction.DOWN, "second not DOWN");
                    require(f.source.saveWithFullMetadata(helper.getLevel().registryAccess())
                            .equals(sourceNbt[0]), "source nbt not persisted");
                    require(f.sensor.sensorReading().isEmpty(), "sensor reading not empty before sample");
                    require(reading(f.source).equals(new SensorReading(1234L, Long.MAX_VALUE)),
                            "reloaded source reading");
                    f.sensor.observeChangedForTest(() -> liveDirty[0]++);
                })
                .thenWaitUntil(() -> {
                    expectSensor(f.sensor, 1234L, Long.MAX_VALUE);
                    require(f.sensor.sensorState().redstone() == 15, "redstone after reload");
                })
                .thenExecuteFor(8, () -> {
                    long delta = f.level.getServer().getTickCount() - lastTick[0];
                    if (lastTick[0] >= 0) {
                        require(liveDirty[0] - lastDirty[0] == delta, "dirty delta != tick delta");
                        require(delta > 0, "no tick advance");
                        require(f.sensor.sensorState().averagingIndex()
                                == (lastIndex[0] + delta) % 3, "averaging index");
                    }
                    lastTick[0] = f.level.getServer().getTickCount();
                    lastDirty[0] = liveDirty[0];
                    lastIndex[0] = f.sensor.sensorState().averagingIndex();

                    frozen[0].check();
                    require(ExtenderTargetResolver.progressTarget(oldRelay, Direction.WEST) == null,
                            "old relay target revived");
                    require(reading(oldSource).equals(SensorReading.ZERO), "old source leaf nonzero");
                    SensorReading world = measure(f);
                    require(world.value() == 1234L && world.max() == Long.MAX_VALUE,
                            "world measure mismatch");
                })
                .thenSucceed();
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
