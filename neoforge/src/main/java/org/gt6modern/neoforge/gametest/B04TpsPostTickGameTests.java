// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.machine.sensor.SensorState;
import org.gt6modern.neoforge.machine.MachineBlock;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/**
 * B04 real Post-tick TPS coverage for the actual catalog TPSmeter 31016 machine.
 *
 * <p>The test places the real machine block and a real adjacent lamp, then waits
 * for a real level tick whose count mod 20 is between 5 and 10 and derives the
 * next multiple-of-20 target tick. A private {@link Probe} is registered so that
 * the real production sensor subscribers run their own sampling; the test does
 * not call any production handler, {@code SensorState.tick}, commit, fake event
 * or manual {@code serverTick}.</p>
 */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = "gt6modern")
public final class B04TpsPostTickGameTests {
    private static final String TEMPLATE =
        "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";

    private static final int TIMEOUT = 120;
    private static final BlockPos SENSOR = new BlockPos(3, 2, 3);

    private static final List<Probe> PROBES = new ArrayList<>();

    private static final class Probe {
        final ServerLevel level;
        final MinecraftServer host;
        final BlockPos sensor;
        final BlockPos lamp;
        final int targetTick;
        boolean postSeen;
        boolean done;
        RuntimeException failure;
        boolean replaceBeforeCommit;
        MachineBlockEntity original;
        MachineBlockEntity replacement;

        Probe(ServerLevel level, MinecraftServer host, BlockPos sensor, BlockPos lamp, int targetTick) {
            this(level, host, sensor, lamp, targetTick, false);
        }

        Probe(ServerLevel level, MinecraftServer host, BlockPos sensor, BlockPos lamp, int targetTick,
                boolean replaceBeforeCommit) {
            this.level = level;
            this.host = host;
            this.sensor = sensor;
            this.lamp = lamp;
            this.targetTick = targetTick;
            this.replaceBeforeCommit = replaceBeforeCommit;
        }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = TIMEOUT)
    public void tpsMeterCommitsOnRealPostTick(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer host = level.getServer();

        // Own the probe through a local box so later phases never depend on the
        // shared PROBES list lookup. The box is scheduled on entry so cleanup
        // fires at the real timeout deadline regardless of phase progress.
        final Probe[] box = new Probe[1];
        helper.runAfterDelay(TIMEOUT - 1, () -> PROBES.remove(box[0]));

        helper.startSequence().thenWaitUntil(() -> {
                int mod = level.getServer().getTickCount() % 20;
                if (mod < 5 || mod > 10) {
                    throw new GameTestAssertException("waiting for tick mod 20 in [5,10], saw " + mod);
                }
            })
            .thenExecute(() -> {
                MachineBlock machineBlock = tpsMeterBlock();
                helper.setBlock(SENSOR, machineBlock.defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));

                MachineBlockEntity be = (MachineBlockEntity) helper.getBlockEntity(SENSOR);
                if (be == null) throw new GameTestAssertException("placed TPSmeter carries no block entity");
                SensorState state = be.sensorState();
                if (state == null) throw new GameTestAssertException("placed TPSmeter carries no sensor runtime");
                while (state.mode() != SensorMode.FULL) state.cycleMode();

                BlockPos absoluteSensor = helper.absolutePos(SENSOR);
                // Lamp directly adjacent on the non-connection face: SENSOR.east().
                BlockPos absoluteLamp = absoluteSensor.east();
                helper.setBlock(LAMP_RELATIVE(helper), Blocks.REDSTONE_LAMP.defaultBlockState());

                int target = host.getTickCount() + (20 - (host.getTickCount() % 20));
                Probe probe = new Probe(level, host, absoluteSensor, absoluteLamp, target);
                box[0] = probe;
                PROBES.add(probe);
            })
            .thenWaitUntil(() -> {
                Probe probe = box[0];
                if (probe == null) {
                    throw new GameTestAssertException("probe not yet registered");
                }
                if (probe.failure != null) throw probe.failure;
                if (!probe.done) throw new GameTestAssertException("waiting for TPSmeter Post-tick commit");
            })
            .thenExecute(() -> PROBES.remove(box[0]))
            .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 150)
    public void tpsMeterReplacementAtPostPrunesStaleOriginal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer host = level.getServer();

        final Probe[] box = new Probe[1];
        helper.runAfterDelay(149, () -> PROBES.remove(box[0]));

        helper.startSequence().thenWaitUntil(() -> {
                int mod = level.getServer().getTickCount() % 20;
                if (mod < 5 || mod > 10) {
                    throw new GameTestAssertException("waiting for tick mod 20 in [5,10], saw " + mod);
                }
            })
            .thenExecute(() -> {
                MachineBlock machineBlock = tpsMeterBlock();
                helper.setBlock(SENSOR, machineBlock.defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));

                MachineBlockEntity be = (MachineBlockEntity) helper.getBlockEntity(SENSOR);
                if (be == null) throw new GameTestAssertException("placed TPSmeter carries no block entity");
                SensorState state = be.sensorState();
                if (state == null) throw new GameTestAssertException("placed TPSmeter carries no sensor runtime");
                while (state.mode() != SensorMode.FULL) state.cycleMode();

                BlockPos absoluteSensor = helper.absolutePos(SENSOR);
                BlockPos absoluteLamp = absoluteSensor.east();
                helper.setBlock(LAMP_RELATIVE(helper), Blocks.REDSTONE_LAMP.defaultBlockState());

                int target = host.getTickCount() + (20 - (host.getTickCount() % 20));
                Probe probe = new Probe(level, host, absoluteSensor, absoluteLamp, target, true);
                box[0] = probe;
                PROBES.add(probe);
            })
            .thenWaitUntil(() -> {
                Probe probe = box[0];
                if (probe == null) {
                    throw new GameTestAssertException("probe not yet registered");
                }
                if (probe.failure != null) throw probe.failure;
                if (!probe.done) throw new GameTestAssertException("waiting for TPSmeter replacement Post-tick commit");
            })
            .thenIdle(25)
            .thenExecute(() -> {
                Probe probe = box[0];
                MachineBlockEntity current = (MachineBlockEntity) probe.level.getBlockEntity(probe.sensor);
                if (current != probe.replacement) {
                    throw new GameTestAssertException("current block entity is not the replacement");
                }
                if (!probe.replacement.sensorReading().isPresent()) {
                    throw new GameTestAssertException("replacement committed reading must be present");
                }
                SensorReading committed = probe.replacement.sensorReading().get();
                if (committed.max() != 2000L) {
                    throw new GameTestAssertException("replacement committed max must be 2000, saw " + committed.max());
                }
                if (probe.original.sensorReading().isPresent()) {
                    throw new GameTestAssertException("stale original must remain reading-empty after replacement");
                }
            })
            .thenExecute(() -> PROBES.remove(box[0]))
            .thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 600)
    public void tpsMeterRealChunkUnloadStopsOldPostCommits(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = new BlockPos(24000, 200, 24000);
        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        long chunkKey = net.minecraft.world.level.ChunkPos.asLong(cx, cz);

        if (level.getForcedChunks().contains(chunkKey)) {
            throw new GameTestAssertException("fixture chunk already force-loaded");
        }

        final BlockState[] originalState = new BlockState[1];
        final MachineBlockEntity[] oldBE = new MachineBlockEntity[1];
        final MachineBlockEntity[] newBE = new MachineBlockEntity[1];
        final SensorReading[] capturedReading = new SensorReading[1];

        Runnable cleanup = () -> {
            try {
                // Test-cleanup load only: this explicit getChunk restores the
                // fixture's own known chunk even on far/unloaded timeout; it is
                // distinct from the production no-load observation waits and
                // never runs during assertion/wait phases.
                if (originalState[0] != null && originalState[0].isAir()) {
                    level.getChunk(cx, cz);
                    level.setBlockAndUpdate(pos, originalState[0]);
                }
            } finally {
                level.setChunkForced(cx, cz, false);
            }
        };

        helper.runAfterDelay(599L, cleanup);

        try {
            level.setChunkForced(cx, cz, true);
            if (level.getForcedChunks().contains(chunkKey) == false) {
                throw new GameTestAssertException("force ticket not registered");
            }
            level.getChunk(cx, cz);
            originalState[0] = level.getBlockState(pos);
            if (originalState[0].isAir() == false) {
                throw new GameTestAssertException("fixture position not air; refusing to overwrite existing BE data");
            }
            level.setBlock(pos, tpsMeterBlock().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), 3);
            BlockEntity be = level.getBlockEntity(pos);
            if (!(be instanceof MachineBlockEntity)) {
                throw new GameTestAssertException("no machine BE after placement");
            }
            oldBE[0] = (MachineBlockEntity) be;
        } catch (RuntimeException e) {
            cleanup.run();
            throw e;
        }

        helper.startSequence()
                .thenWaitUntil(() -> {
                    if (oldBE[0].sensorReading().isEmpty()) {
                        throw new GameTestAssertException("old BE produced no reading yet");
                    }
                })
                .thenExecute(() -> {
                    level.getChunkSource().save(true);
                    level.setChunkForced(cx, cz, false);
                })
                .thenWaitUntil(() -> {
                    if (level.hasChunkAt(pos)) {
                        throw new GameTestAssertException("chunk still loaded");
                    }
                    capturedReading[0] = oldBE[0].sensorReading().orElseThrow(() -> new GameTestAssertException("reading missing at capture"));
                })
                .thenIdle(45)
                .thenExecute(() -> {
                    try {
                        if (level.hasChunkAt(pos)) {
                            throw new GameTestAssertException("chunk reloaded unexpectedly");
                        }
                        if (oldBE[0].sensorReading().orElse(null) != capturedReading[0]) {
                            throw new GameTestAssertException("new post commit after unload");
                        }
                        level.setChunkForced(cx, cz, true);
                    } catch (RuntimeException e) {
                        cleanup.run();
                        throw e;
                    }
                })
                .thenWaitUntil(() -> {
                    if (!level.hasChunkAt(pos)) {
                        throw new GameTestAssertException("chunk not loaded yet");
                    }
                    BlockEntity be = level.getBlockEntity(pos);
                    if (!(be instanceof MachineBlockEntity)) {
                        throw new GameTestAssertException("no machine BE after reload");
                    }
                    MachineBlockEntity mbe = (MachineBlockEntity) be;
                    if (mbe == oldBE[0]) {
                        throw new GameTestAssertException("old BE identity retained");
                    }
                    if (mbe.sensorReading().isEmpty()) {
                        throw new GameTestAssertException("no reading after reload");
                    }
                    newBE[0] = mbe;
                })
                .thenExecute(() -> {
                    try {
                        if (newBE[0] == oldBE[0]) {
                            throw new GameTestAssertException("BE identity unchanged");
                        }
                        if (newBE[0].sensorReading().isEmpty()) {
                            throw new GameTestAssertException("reading vanished");
                        }
                        if (newBE[0].sensorReading().get().max() != 2000) {
                            throw new GameTestAssertException("max not 2000");
                        }
                    } finally {
                        cleanup.run();
                    }
                })
                .thenSucceed();
    }

    private static BlockPos LAMP_RELATIVE(GameTestHelper helper) {
        return SENSOR.east();
    }

    private static MachineBlock tpsMeterBlock() {
        MachineCatalogEntry entry = MachineCatalog.loadDefault().getByLegacyId(31016).stream()
            .findFirst().orElseThrow();
        Block block = Gt6Blocks.machineBlocks()
            .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()))
            .get();
        if (!(block instanceof MachineBlock machineBlock)) {
            throw new GameTestAssertException("the catalog TPSmeter block is not a MachineBlock");
        }
        return machineBlock;
    }

    // ------------------------------------------------------------------
    // Real production subscribers observe the actual Post/Pre tick cycle.
    // ------------------------------------------------------------------

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPostHigh(ServerTickEvent.Post event) {
        MinecraftServer host = event.getServer();
        for (Probe probe : List.copyOf(PROBES)) {
            if (probe.host != host || probe.postSeen || probe.done) continue;
            if (host.getTickCount() != probe.targetTick) continue;
            try {
                MachineBlockEntity be = (MachineBlockEntity) probe.level.getBlockEntity(probe.sensor);
                if (be == null) throw new GameTestAssertException("TPSmeter block entity vanished");
                Optional<SensorReading> reading = be.sensorReading();
                if (reading.isPresent()) {
                    throw new GameTestAssertException("pre-commit reading must be empty, saw " + reading.get().value());
                }
                if (probe.level.getSignal(probe.sensor, Direction.EAST) != 0) {
                    throw new GameTestAssertException("pre-commit sensor signal must be 0");
                }
                BlockState lampState = probe.level.getBlockState(probe.lamp);
                if (lampState.getValue(BlockStateProperties.LIT)) {
                    throw new GameTestAssertException("pre-commit lamp must be unlit");
                }
                if (probe.replaceBeforeCommit) {
                    probe.original = be;
                    BlockState tpsState = be.getBlockState();
                    probe.level.setBlock(probe.sensor, Blocks.AIR.defaultBlockState(), 3);
                    probe.level.setBlock(probe.sensor, tpsState, 3);
                    MachineBlockEntity replaced = (MachineBlockEntity) probe.level.getBlockEntity(probe.sensor);
                    if (replaced == null) throw new GameTestAssertException("replacement TPSmeter carries no block entity");
                    SensorState replacedState = replaced.sensorState();
                    if (replacedState == null) throw new GameTestAssertException("replacement TPSmeter carries no sensor runtime");
                    while (replacedState.mode() != SensorMode.FULL) replacedState.cycleMode();
                    if (replaced == probe.original) {
                        throw new GameTestAssertException("replacement block entity must differ from original");
                    }
                    probe.replacement = replaced;
                }
            } catch (RuntimeException e) {
                probe.failure = e;
                probe.done = true;
                PROBES.remove(probe);
                continue;
            }
            probe.postSeen = true;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPreHigh(ServerTickEvent.Pre event) {
        MinecraftServer host = event.getServer();
        for (Probe probe : List.copyOf(PROBES)) {
            if (probe.host != host || !probe.postSeen || probe.done) continue;
            try {
                MachineBlockEntity be = (MachineBlockEntity) probe.level.getBlockEntity(probe.sensor);
                if (be == null) throw new GameTestAssertException("TPSmeter block entity vanished");
                if (probe.replaceBeforeCommit) {
                    if (probe.original.sensorReading().isPresent()) {
                        throw new GameTestAssertException("stale original must remain reading-empty at Post-tick Pre");
                    }
                    if (be != probe.replacement) {
                        throw new GameTestAssertException("current block entity must be the replacement");
                    }
                    if (be.sensorReading().isPresent()) {
                        throw new GameTestAssertException("replacement must remain reading-empty before its first real tick");
                    }
                    if (probe.level.getSignal(probe.sensor, Direction.EAST) != 0) {
                        throw new GameTestAssertException("replacement sensor signal must be 0");
                    }
                    BlockState replacementLampState = probe.level.getBlockState(probe.lamp);
                    if (replacementLampState.getValue(BlockStateProperties.LIT)) {
                        throw new GameTestAssertException("replacement lamp must be unlit");
                    }
                    probe.done = true;
                    PROBES.remove(probe);
                    continue;
                }
                SensorReading reading = be.sensorReading().orElseThrow(() ->
                    new GameTestAssertException("committed reading must be present"));
                if (reading.value() != 2000L || reading.max() != 2000L) {
                    throw new GameTestAssertException(
                        "fresh window must read 2000/2000, saw " + reading.value() + "/" + reading.max());
                }
                if (probe.level.getSignal(probe.sensor, Direction.EAST) != 15) {
                    throw new GameTestAssertException("post-commit sensor signal must be 15");
                }
                BlockState lampState = probe.level.getBlockState(probe.lamp);
                if (!lampState.getValue(BlockStateProperties.LIT)) {
                    throw new GameTestAssertException("post-commit lamp must be lit");
                }
            } catch (RuntimeException e) {
                probe.failure = e;
                probe.done = true;
                PROBES.remove(probe);
                continue;
            }
            probe.done = true;
            PROBES.remove(probe);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PROBES.clear();
    }
}
