// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import org.gt6modern.neoforge.gametest.GameTestAssertions;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTest;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.ExtenderTargetResolver;
import org.gt6modern.neoforge.machine.SensorPanelCodec;
import org.gt6modern.neoforge.registration.Gt6Blocks;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public class B04FluidPipeThermalLifecycleGameTests {

    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_fluid_pipe_thermal_lifecycle";

    private static final long STEAM_KELVIN = 373L;
    private static final long STEAM_MAX = 1696L;

    // ---------------------------------------------------------------------
    // Reusable helpers
    // ---------------------------------------------------------------------

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static BlockState block(String path) {
        ResourceLocation id = ResourceLocation.parse("gt6modern:" + path);
        var holder = BuiltInRegistries.BLOCK.get(id);
        require(holder != null, "missing block " + id);
        BlockState state = holder.defaultBlockState();
        require(state.getBlock() != Blocks.AIR, "missing block " + id);
        return state;
    }

    private static BlockState blockFor(int legacyId) {
        var entry = MachineCatalog.loadDefault().getByLegacyId(legacyId).stream()
                .findFirst()
                .orElseThrow(() -> new GameTestAssertException("missing legacy id " + legacyId));
        var holder = Gt6Blocks.machineBlocks().get(
                ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()));
        require(holder != null, "missing block " + entry.id());
        BlockState state = holder.get().defaultBlockState();
        require(state.getBlock() != Blocks.AIR, "missing block " + entry.id());
        return state.setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH);
    }

    private static void configureSensor(MachineBlockEntity sensor) {
        setMode(sensor, SensorMode.GREATER);
        sensor.sensorState().setSetPoint(330);
        sensor.sensorState().setAveragingLength(3);
        if (!sensor.sensorState().hexadecimal()) {
            sensor.sensorState().toggleHexadecimal();
        }
        sensor.setSensorFacings(Direction.SOUTH, Direction.EAST);
        sensor.sensorPanelChanged(false);
    }

    private static void setMode(MachineBlockEntity sensor, SensorMode mode) {
        var state = sensor.sensorState();
        for (int i = 0; i < SensorMode.values().length && state.mode() != mode; i++) {
            state.cycleMode();
        }
        require(state.mode() == mode, "mode did not reach " + mode);
    }

    private static CompoundTag panel(MachineBlockEntity sensor) {
        return SensorPanelCodec.save(sensor.sensorState(),
                sensor.sensorFrontFacing(), sensor.sensorInputFacing());
    }

    private static Object sensorRuntime(MachineBlockEntity sensor) {
        try {
            Field f = MachineBlockEntity.class.getDeclaredField("sensor");
            f.setAccessible(true);
            return f.get(sensor);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static boolean sampleControlled(MachineBlockEntity sensor) {
        Object runtime = sensorRuntime(sensor);
        try {
            Method tick = runtime.getClass().getDeclaredMethod("tick",
                    Level.class, BlockPos.class, Direction.class);
            tick.setAccessible(true);
            tick.invoke(runtime, sensor.getLevel(), sensor.getBlockPos(),
                    sensor.sensorInputFacing());
            Method sampled = runtime.getClass().getDeclaredMethod("sampledThisTick");
            sampled.setAccessible(true);
            return Boolean.TRUE.equals(sampled.invoke(runtime));
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void assertFrozen(MachineBlockEntity sensor,
                                     CompoundTag expectedPanel,
                                     Optional<SensorReading> expectedRaw) {
        require(sensor.isRemoved(), "frozen sensor should be removed");
        require(panel(sensor).equals(expectedPanel), "frozen sensor panel must not change");
        require(sensor.sensorReading().equals(expectedRaw), "frozen sensor reading must not change");
    }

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

    // Remote class and tests will be mechanically inserted here before the final brace.

    private static final class Remote {
        final GameTestHelper helper;
        final ServerLevel level;
        final BlockPos sensorPos;
        final BlockPos relayPos;
        final BlockPos sourcePos;
        final ChunkPos ownerChunk;
        final ChunkPos relayChunk;
        final ChunkPos sourceChunk;
        final TicketType<ChunkPos> ticket;
        final Set<ChunkPos> ownedChunks = new HashSet<>();
        final Set<BlockPos> ownedBlocks = new HashSet<>();
        MachineBlockEntity sensor;
        MachineBlockEntity relay;
        CatalogTransportBlockEntity source;
        LevelChunk initialChunk;
        boolean closed;

        Remote(GameTestHelper helper, BlockPos sensorPos, BlockPos relayPos, BlockPos sourcePos) {
            this.helper = helper;
            this.level = helper.getLevel();
            this.sensorPos = sensorPos;
            this.relayPos = relayPos;
            this.sourcePos = sourcePos;
            this.ownerChunk = new ChunkPos(sensorPos);
            this.relayChunk = new ChunkPos(relayPos);
            this.sourceChunk = new ChunkPos(sourcePos);
            this.ticket = TicketType.create("b04_fluid_pipe_" + relayPos.toShortString(),
                    Comparator.comparingLong(ChunkPos::toLong));
        }

        void add(ChunkPos chunk) {
            if (!ownedChunks.add(chunk)) {
                return;
            }
            level.getChunkSource().addRegionTicket(ticket, chunk, 0, chunk);
            level.getChunk(chunk.x, chunk.z);
        }

        void drop(ChunkPos chunk) {
            if (!ownedChunks.remove(chunk)) {
                return;
            }
            level.getChunkSource().removeRegionTicket(ticket, chunk, 0, chunk);
        }

        void put(BlockPos pos, BlockState state) {
            add(new ChunkPos(pos));
            if (!ownedBlocks.contains(pos)) {
                require(level.getBlockState(pos).isAir(), "expected air at " + pos);
                ownedBlocks.add(pos);
            }
            level.setBlock(pos, state, 3);
        }

        <T extends BlockEntity> T machine(BlockPos pos, Class<T> type) {
            BlockEntity be = level.getBlockEntity(pos);
            require(type.isInstance(be), "unexpected block entity at " + pos + ": " + be);
            return type.cast(be);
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

                put(sensorPos, blockFor(31000));
                sensor = machine(sensorPos, MachineBlockEntity.class);

                put(relayPos, blockFor(30255));
                relay = machine(relayPos, MachineBlockEntity.class);

                put(sourcePos, block("transport/fluid_pipe/26123"));
                source = machine(sourcePos, CatalogTransportBlockEntity.class);
                require(source.definition().kind() == TransportKind.FLUID_PIPE,
                        "source block not fluid pipe");

                IFluidHandler handler = source.fluidHandler(Direction.UP);
                require(handler != null, "source pipe has no fluid handler");
                int filled = handler.fill(new FluidStack(Gt6Fluids.STEAM.get(), 100),
                        IFluidHandler.FluidAction.EXECUTE);
                require(filled == 100, "source pipe did not accept 100 steam, got " + filled);

                configureSensor(sensor);

                relay.extender().setFront(Direction.NORTH);
                relay.extender().setSecond(Direction.DOWN);
            } catch (RuntimeException | Error e) {
                close();
                throw e;
            }
        }

        public void close() {
            if (closed) {
                return;
            }
            closed = true;
            try {
                for (BlockPos pos : Set.copyOf(ownedBlocks)) {
                    level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                }
            } finally {
                for (ChunkPos chunkPos : Set.copyOf(ownedChunks)) {
                    drop(chunkPos);
                }
            }
        }
    }

    private static void runNonFull(GameTestHelper helper, boolean relayMissing) {
        BlockPos sensorPos = relayMissing
                ? new BlockPos(900335, 200, 900336)
                : new BlockPos(900008, 200, 900016);
        Remote f = new Remote(helper, sensorPos, sensorPos.east(), sensorPos.east().north());
        if (relayMissing) {
            // all three chunks must be distinct
            require(!f.sourceChunk.equals(f.ownerChunk), "source chunk must differ from owner chunk");
            require(!f.relayChunk.equals(f.ownerChunk), "relay chunk must differ from owner chunk");
        } else {
            // owner == relay, source differs
            require(f.ownerChunk.equals(f.relayChunk), "owner chunk must equal relay chunk");
            require(!f.ownerChunk.equals(f.sourceChunk), "owner chunk must differ from source chunk");
        }
        f.setup();

        CompoundTag[] frozenPanel = new CompoundTag[1];
        SensorReading[] frozenRaw = new SensorReading[1];
        int[] observations = new int[1];
        long[] previousTime = new long[] { Long.MIN_VALUE };
        ChunkPos missing = relayMissing ? f.relayChunk : f.sourceChunk;

        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    f.source.fluidPipeRuntime().tickServer(f.level, f.source);
                    SensorReading sr = GameTestAssertions.present(f.source.fluidPipeTemperatureReading(), "B04FluidPipeThermalLifecycleGameTests.java:347: f.source.fluidPipeTemperatureReading()");
                    require(new SensorReading(STEAM_KELVIN, STEAM_MAX).equals(sr), "source reading must be steam max");
                    require(sampleControlled(f.sensor), "sensor must be controlled (1)");
                    require(sampleControlled(f.sensor), "sensor must be controlled (2)");
                    require(sampleControlled(f.sensor), "sensor must be controlled (3)");
                    SensorReading raw = GameTestAssertions.present(f.sensor.sensorReading(), "B04FluidPipeThermalLifecycleGameTests.java:352: f.sensor.sensorReading()");
                    require(sr.equals(raw), "sensor reading must equal source reading");
                    require(f.sensor.sensorState().currentValue() == 373L, "current value must be 373");
                    require(f.sensor.sensorState().redstone() == 15, "redstone must be 15");
                    require(f.sensor.observedServerTicks() == 0L, "observed ticks must be 0");
                    frozenPanel[0] = panel(f.sensor);
                    frozenRaw[0] = raw;
                    f.drop(missing);
                })
                .thenWaitUntil(() -> {
                    assertAbsent(f, relayMissing);
                })
                .thenExecuteFor(45, () -> {
                    long gameTime = f.level.getGameTime();
                    require(gameTime > previousTime[0], "game time must advance");
                    previousTime[0] = gameTime;
                    assertAbsent(f, relayMissing);
                    require(!sampleControlled(f.sensor), "sensor must not be controlled");
                    require(frozenRaw[0].equals(f.sensor.sensorReading().orElseThrow()), "raw reading must be frozen");
                    require(frozenPanel[0].equals(panel(f.sensor)), "panel must be frozen");
                    require(f.sensor.sensorState().redstone() == 15, "redstone must remain 15");
                    require(f.sensor.observedServerTicks() == 0L, "observed ticks must remain 0");
                    assertAbsent(f, relayMissing);
                    observations[0]++;
                })
                .thenExecute(() -> {
                    require(observations[0] == 45, "observations must be 45");
                    f.add(missing);
                    Object loadedSource = f.level.getChunk(f.sourceChunk.x, f.sourceChunk.z)
                            .getBlockEntities().get(f.source.getBlockPos());
                    Object loadedRelay = f.level.getChunk(f.relayChunk.x, f.relayChunk.z)
                            .getBlockEntities().get(f.relay.getBlockPos());
                    require(f.source == loadedSource, "source must be identical after reload");
                    require(f.relay == loadedRelay, "relay must be identical after reload");
                    f.source.fluidPipeRuntime().tickServer(f.level, f.source);
                    int before = f.sensor.sensorState().averagingIndex();
                    require(sampleControlled(f.sensor), "sensor must be controlled after reload");
                    require(f.sensor.sensorState().averagingIndex() == (before + 1) % 3, "averaging index must advance by one");
                    SensorReading raw = GameTestAssertions.present(f.sensor.sensorReading(), "B04FluidPipeThermalLifecycleGameTests.java:390: f.sensor.sensorReading()");
                    require(raw.value() == 373L, "raw value must be 373");
                    require(raw.max() == 1696L, "raw max must be 1696");
                    require(f.sensor.sensorState().redstone() == 15, "redstone must be 15 after reload");
                    require(f.sensor.observedServerTicks() == 0L, "observed ticks must be 0 after reload");
                })
                .thenExecute(f::close)
                .thenSucceed();
    }

// Path: src/test/java/.../NonFullLoadGameTests.java (package as in the surrounding file)
// Adjust imports as required by the surrounding test class.

/**
 * Asserts the non-full state expected for a single absence window after
 * {@code 45} advancing natural-server observations, each observation invoking
 * only a controlled {@code SensorRuntime} measurement (no natural MBE ticks, no
 * Post, and no whole-MBE neighbor/redstone no-load logic outside of the
 * evidence gathered via controlled sampling).
 *
 * <p>The {@code sampleControlled} helper reports {@code sampledThisTick}
 * (a sampling event), not an MBE state-change.
 *
 * @param f               the assembled fixture under test
 * @param relayMissing    {@code true} if the relay chunk is the missing one;
 *                        {@code false} if the source chunk is the missing one
 */
private static void assertAbsent(Remote f, boolean relayMissing) {
    ChunkPos missing = relayMissing ? f.relayChunk : f.sourceChunk;

    // Caller is expected to have performed before/after UNKNOWN checks.

    // Missing chunk must not be loaded, and must not carry an unknown ticket.
    require(f.level.getChunkSource().getChunkNow(missing.x, missing.z) == null,
            "missing chunk should not be loaded: " + missing);
    assertNoUnknownTicket(f.level, missing);

    // Owner must not be the missing chunk.
    require(!f.ownerChunk.equals(missing), "owner chunk must not be the missing chunk");

    // Owner must be loaded and retain live identity.
    LevelChunk ownerNow = f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z);
    require(ownerNow != null, "owner chunk should stay loaded");
    require(ownerNow == f.initialChunk, "owner chunk identity changed");
    require(ownerNow.getBlockEntities().get(f.sensorPos) == f.sensor,
            "sensor identity changed");
    require(!f.sensor.isRemoved(), "sensor removed unexpectedly");

    // Retained relay/source must not be removed.
    require(!f.relay.isRemoved(), "relay removed unexpectedly");
    require(!f.source.isRemoved(), "source removed unexpectedly");

    if (relayMissing) {
        // Source is retained.
        require(!f.sourceChunk.equals(f.relayChunk), "sourceChunk must differ from relayChunk");

        LevelChunk sourceNow = f.level.getChunkSource().getChunkNow(f.sourceChunk.x, f.sourceChunk.z);
        require(sourceNow != null, "source chunk should stay loaded while relay missing");
        require(sourceNow.getBlockEntities().get(f.sourcePos) == f.source,
                "source identity changed while relay missing");
    } else {
        // Source is missing; relay is the owner chunk and must retain live identity.
        require(f.ownerChunk.equals(f.relayChunk), "ownerChunk must equal relayChunk");

        LevelChunk relayNow = f.level.getChunkSource().getChunkNow(f.relayChunk.x, f.relayChunk.z);
        require(relayNow != null, "relay chunk should stay loaded while source missing");
        require(relayNow.getBlockEntities().get(f.relayPos) == f.relay,
                "relay identity changed while source missing");
    }
}

/**
 * GameTest wrapper for the non-full load scenario where the source chunk is the
 * missing one during the absence window.
 *
 * <p>The absence window comprises {@code 45} advancing natural-server
 * observations, each invoking only a controlled {@code SensorRuntime}
 * measurement; no natural MBE ticks, no Post, and no whole-MBE
 * neighbor/redstone no-load logic outside the controlled sampling evidence.
 * {@code sampleControlled} reports {@code sampledThisTick}, not a state-change.
 *
 * @param helper the GameTest helper
 */
@GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 1000)
public static void sourceNonFull(GameTestHelper helper) {
    runNonFull(helper, false);
}

/**
 * GameTest wrapper for the non-full load scenario where the relay chunk is the
 * missing one during the absence window.
 *
 * <p>The absence window comprises {@code 45} advancing natural-server
 * observations, each invoking only a controlled {@code SensorRuntime}
 * measurement; no natural MBE ticks, no Post, and no whole-MBE
 * neighbor/redstone no-load logic outside the controlled sampling evidence.
 * {@code sampleControlled} reports {@code sampledThisTick}, not a state-change.
 *
 * @param helper the GameTest helper
 */
@GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 1000)
public static void relayNonFull(GameTestHelper helper) {
    runNonFull(helper, true);
}


    private static void runMissing(GameTestHelper helper, boolean relayMissing) {
        BlockPos sensorPos = relayMissing
                ? new BlockPos(901324, 200, 901324)
                : new BlockPos(901004, 200, 901004);
        Remote f = new Remote(helper, sensorPos, sensorPos.east(), sensorPos.east().north());
        // all participants share one chunk
        require(f.sourceChunk.equals(f.ownerChunk), "source chunk must equal owner chunk");
        require(f.relayChunk.equals(f.ownerChunk), "relay chunk must equal owner chunk");
        require(f.sourceChunk.equals(f.relayChunk), "source chunk must equal relay chunk");
        f.setup();

        BlockPos targetPos = relayMissing ? f.relay.getBlockPos() : f.source.getBlockPos();
        BlockEntity target = relayMissing ? f.relay : f.source;
        IFluidHandler oldHandler = f.source.fluidHandler(Direction.UP);
        LevelChunk initialChunk = f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z);

        CompoundTag[] savedPanel = new CompoundTag[1];
        SensorReading[] savedRaw = new SensorReading[1];
        long[] lastTime = new long[] { Long.MIN_VALUE };
        int[] count = new int[1];

        Runnable observation = () -> {
            long now = f.level.getGameTime();
            require(now > lastTime[0], "game time must advance");
            lastTime[0] = now;
            require(target.isRemoved(), "target must be removed");
            require(f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z)
                    .getBlockState(targetPos).hasBlockEntity(), "blockstate must have block entity");
            require(!sampleControlled(f.sensor), "sensor must not be controlled");
            require(savedRaw[0].equals(f.sensor.sensorReading().orElseThrow()), "raw reading must be frozen");
            require(savedPanel[0].equals(panel(f.sensor)), "panel must be frozen");
            require(f.sensor.sensorState().redstone() == 15, "redstone must remain 15");
            require(f.sensor.observedServerTicks() == 0L, "observed ticks must remain 0");
            count[0]++;
        };

        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    f.source.fluidPipeRuntime().tickServer(f.level, f.source);
                    require(sampleControlled(f.sensor), "sensor must be controlled (1)");
                    require(sampleControlled(f.sensor), "sensor must be controlled (2)");
                    require(sampleControlled(f.sensor), "sensor must be controlled (3)");
                    SensorReading raw = GameTestAssertions.present(f.sensor.sensorReading(), "B04FluidPipeThermalLifecycleGameTests.java:539: f.sensor.sensorReading()");
                    require(new SensorReading(373L, 1696L).equals(raw), "raw reading must be 373/1696");
                    require(f.sensor.sensorState().currentValue() == 373L, "current value must be 373");
                    require(f.sensor.sensorState().redstone() == 15, "redstone must be 15");
                    savedPanel[0] = panel(f.sensor);
                    savedRaw[0] = raw;
                    target.setRemoved();
                    require(f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z) == initialChunk, "chunk must be identical");
                    require(f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z)
                            .getBlockEntities().get(targetPos) == target, "map must still hold target");
                })
                .thenExecuteFor(45, observation)
                .thenExecute(() -> {
                    require(count[0] == 45, "observations must be 45");
                    f.level.removeBlockEntity(targetPos);
                    require(f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z)
                            .getBlockEntities().get(targetPos) == null, "map must drop target");
                    require(f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z)
                            .getBlockState(targetPos).hasBlockEntity(), "blockstate must keep block entity");
                })
                .thenExecuteFor(45, observation)
                .thenExecute(() -> {
                    require(count[0] == 90, "observations must be 90");
                    require(f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z)
                            .getBlockEntities().get(targetPos) == null, "map must remain null");
                    recoverMissing(f, relayMissing, target, oldHandler);
                })
                .thenExecute(f::close)
                .thenSucceed();
    }

    private static void recoverMissing(Remote f, boolean relayMissing, BlockEntity oldTarget, IFluidHandler oldSourceHandler) {
        BlockPos targetPos = relayMissing ? f.relayPos : f.sourcePos;
        f.put(targetPos, Blocks.AIR.defaultBlockState());
        if (relayMissing) {
            f.put(f.relayPos, blockFor(30255));
            f.relay = f.machine(f.relayPos, MachineBlockEntity.class);
            require(f.relay != oldTarget, "relay not replaced");
            f.relay.extender().setFront(Direction.NORTH); f.relay.extender().setSecond(Direction.DOWN);
            FluidStack drained = f.source.fluidHandler(Direction.UP).drain(new FluidStack(Gt6Fluids.STEAM.get(), 100), IFluidHandler.FluidAction.EXECUTE);
            require(FluidStack.isSameFluidSameComponents(drained, new FluidStack(Gt6Fluids.STEAM.get(), 100)), "steam identity");
            require(drained.getAmount() == 100, "steam amount");
        } else {
            f.put(f.sourcePos, block("transport/fluid_pipe/26123"));
            f.source = f.machine(f.sourcePos, CatalogTransportBlockEntity.class);
            require(f.source != oldTarget, "source not replaced");
            require(f.source.fluidPipeTemperatureReading().orElseThrow().value() == 293, "empty source 293");
        }
        int filled = f.source.fluidHandler(Direction.UP).fill(new FluidStack(Gt6Fluids.DISTILLED_WATER.get(), 100), IFluidHandler.FluidAction.EXECUTE);
        require(filled == 100, "distilled fill exact");
        f.source.fluidPipeRuntime().tickServer(f.level, f.source);
        require(f.source.fluidPipeTemperatureReading().orElseThrow().value() == 300, "source reading 300");
        require(f.source.fluidPipeTemperatureReading().orElseThrow().max() == 1696, "source reading max");
        int beforeIndex = f.sensor.sensorState().averagingIndex();
        require(sampleControlled(f.sensor), "controlled sample true");
        require(f.sensor.sensorReading().orElseThrow().value() == 300, "raw 300 after sample");
        require(f.sensor.sensorReading().orElseThrow().max() == 1696, "raw max after sample");
        require(f.sensor.sensorState().averagingIndex() == (beforeIndex + 1) % 3, "index advance");
        require(oldTarget.isRemoved(), "old target removed");
        if (!relayMissing) {
            assertStaleFluid(oldSourceHandler);
        }
        oldTarget.clearRemoved();
        try {
            if (relayMissing) {
                require(retainedRelayTarget((MachineBlockEntity) oldTarget) == null, "no retained relay target");
            }
            require(sampleControlled(f.sensor), "controlled sample must be true");
            require(f.sensor.sensorReading().orElseThrow().value() == 300, "raw 300 during cleared");
            require(f.sensor.sensorReading().orElseThrow().max() == 1696, "raw max during cleared");
        } finally {
            oldTarget.setRemoved();
        }
        require(oldTarget.isRemoved(), "old target restored removed");
        if (!relayMissing) {
            assertStaleFluid(oldSourceHandler);
        }
        f.put(f.sourcePos, Blocks.AIR.defaultBlockState());
        require(sampleControlled(f.sensor), "controlled sample true after air");
        long ambient = org.gt6modern.neoforge.machine.ToolThermalEnvironment.ambientKelvin(f.level, f.sourcePos);
        require(f.sensor.sensorReading().orElseThrow().value() == ambient, "sensor ambient value");
        require(f.sensor.sensorReading().orElseThrow().max() == 0, "sensor ambient max 0");
    }

@GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 1000)
public static void sourceRemovedMissingAndStale(GameTestHelper helper) {
    // Two 45-tick natural-observation windows driven by controlled SensorRuntime calls, not the natural BE scheduler.
    runMissing(helper, false);
}

@GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 1000)
public static void relayRemovedMissingAndStale(GameTestHelper helper) {
    // Two 45-tick natural-observation windows driven by controlled SensorRuntime calls, not the natural BE scheduler.
    runMissing(helper, true);
}

private static void assertStaleFluid(IFluidHandler handler) {
    for (IFluidHandler.FluidAction action : new IFluidHandler.FluidAction[]{IFluidHandler.FluidAction.SIMULATE, IFluidHandler.FluidAction.EXECUTE}) {
        require(handler.fill(new FluidStack(Gt6Fluids.STEAM.get(), 1), action) == 0, "stale fill must be rejected");
        require(handler.drain(1, action).isEmpty(), "stale drain must be empty");
        require(handler.drain(new FluidStack(Gt6Fluids.STEAM.get(), 1), action).isEmpty(), "stale drain stack must be empty");
    }
}

private static Object retainedRelayTarget(MachineBlockEntity host) {
    try {
        Method m = ExtenderTargetResolver.class.getDeclaredMethod("sensorTarget", MachineBlockEntity.class, Direction.class);
        m.setAccessible(true);
        return m.invoke(null, host, Direction.WEST);
    } catch (ReflectiveOperationException e) {
        throw new AssertionError(e);
    }
}


    private static final class Physical {
        final Remote f;
        final BlockPos drumPos;
        CatalogTransportBlockEntity oldSource;
        MachineBlockEntity oldSensor;
        MachineBlockEntity oldRelay;
        LevelChunk oldChunk;
        IFluidHandler oldHandler;
        IFluidHandler drumHandler;
        CompoundTag savedPipe;
        CompoundTag savedCovers;
        CompoundTag savedPanel;
        CompoundTag savedRelay;
        SensorReading savedRaw;
        SensorReading savedSourceThermal;

        Physical(GameTestHelper helper) {
            BlockPos sensorPos = new BlockPos(902004, 200, 902004);
            BlockPos relayPos = sensorPos.east();
            BlockPos sourcePos = relayPos.north();
            this.f = new Remote(helper, sensorPos, relayPos, sourcePos);
            this.f.setup();
            this.drumPos = sourcePos.east();

            this.f.put(sourcePos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            this.f.put(sourcePos, block("transport/fluid_pipe/26125"));

            this.f.source = this.f.machine(sourcePos, CatalogTransportBlockEntity.class);
            this.f.put(this.drumPos, block("machine/fluid_tank/32102"));

            this.drumHandler = this.f.level.getCapability(
                    net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                    this.drumPos, net.minecraft.core.Direction.WEST);
            require(this.drumHandler != null, "drum handler");

            this.oldHandler = this.f.source.fluidHandler(net.minecraft.core.Direction.UP);
            require(this.oldHandler != null, "source pipe handler");
            require(this.oldHandler.fill(
                    named(true, 900),
                    net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE) == 900,
                    "hot charge");
            require(this.oldHandler.fill(
                    named(false, 400),
                    net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE) == 400,
                    "cold charge");

            this.f.source.attachments().install(
                    org.gt6modern.core.attachment.AttachmentSide.NORTH,
                    org.gt6modern.neoforge.attachment.Gt6Attachments.SHUTTER.defaultAttachment()
                            .withState(org.gt6modern.core.attachment.AttachmentFields.of("mode", "inverted")));

            this.f.relay.extender().setFront(net.minecraft.core.Direction.NORTH);
            this.f.relay.extender().setSecond(net.minecraft.core.Direction.UP);

            this.oldSource = this.f.source;
            this.oldSensor = this.f.sensor;
            this.oldRelay = this.f.relay;
            this.oldChunk = this.f.initialChunk;
        }

void seed() {
    FluidStack hot450 = named(true, 450);
    FluidStack cold400 = named(false, 400);
    FluidStack hot50 = named(true, 50);

    CatalogTransportBlockEntity real26125 = f.source;
    real26125.fluidPipeRuntime().tickServer(f.level, real26125);
    require(new SensorReading(505, 1696).equals(real26125.fluidPipeTemperatureReading().orElseThrow()), "temperature reading mismatch");

    checkTank(oldHandler, 0, hot450);
    checkTank(oldHandler, 1, cold400);
    checkTank(drumHandler, 0, hot450);

    int filled = oldHandler.fill(hot50, IFluidHandler.FluidAction.EXECUTE);
    require(filled == 50, "fill returned wrong amount");
    checkTank(oldHandler, 0, named(true, 500));
    checkTank(oldHandler, 1, cold400);

    savedPipe = real26125.fluidPipeRuntime().save(f.level.registryAccess());
    require(savedPipe.getLong("transferred_amount") == 450, "transferred_amount mismatch");
    require(savedPipe.getLong("last_flow_game_time") == f.level.getGameTime(), "last_flow_game_time mismatch");
    CompoundTag channel0 = savedPipe.getList("channels", net.minecraft.nbt.Tag.TAG_COMPOUND).getCompound(0);
    require((channel0.getInt("received_from") & (1 << Direction.UP.get3DDataValue())) != 0, "received_from bit mismatch");

    require(sampleControlled(f.sensor), "sampleControlled mismatch");
    require(sampleControlled(f.sensor), "sampleControlled mismatch");
    require(sampleControlled(f.sensor), "sampleControlled mismatch");

    savedRaw = f.sensor.sensorReading().orElseThrow();
    require(new SensorReading(505, 1696).equals(savedRaw), "sensor reading mismatch");
    require(f.sensor.sensorState().redstone() == 15, "redstone mismatch");
    require(f.sensor.observedServerTicks() == 0, "observed server ticks mismatch");

    savedCovers = f.source.attachments().savePersistent();
    savedSourceThermal = real26125.fluidPipeTemperatureReading().orElseThrow();
    savedPanel = panel(f.sensor);
    savedRelay = f.relay.extender().save();
}

static FluidStack named(boolean hot, int amount) {
    FluidStack stack = new FluidStack(hot ? Gt6Fluids.MOLTEN_TIN.get() : Gt6Fluids.DISTILLED_WATER.get(), amount);
    stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal(hot ? "thermal-alpha" : "thermal-beta"));
    return stack;
}

    }


    private static void checkTank(IFluidHandler handler, int index, FluidStack expected) {
        FluidStack actual = handler.getFluidInTank(index);
        require(FluidStack.isSameFluidSameComponents(actual, expected),
            "tank " + index + " fluid type/components mismatch: expected " + expected + ", got " + actual);
        require(actual.getAmount() == expected.getAmount(),
            "tank " + index + " amount mismatch: expected " + expected.getAmount() + ", got " + actual.getAmount());
    }

    // Isolated runtime deserialization / same-epoch guard check. This does not
    // cover real physical chunk or new block-entity reconstruction, which is
    // tested separately.
    private static void assertSavedEpochGuard(Physical p) {
        CatalogFluidPipeRuntime reconstructed = new CatalogFluidPipeRuntime(
            p.f.source.definition(),
            p.f.source.attachments(),
            () -> {},
            () -> false);
        reconstructed.load(p.savedPipe.copy(), p.f.level.registryAccess());

        require(reconstructed.temperatureReading().equals(new SensorReading(293, 1696)),
            "reconstructed runtime temperatureReading did not match expected: " + reconstructed.temperatureReading());

        require(p.savedPipe.getLong("last_flow_game_time") == p.f.level.getGameTime(),
            "saved pipe last_flow_game_time mismatch: expected " + p.f.level.getGameTime()
                + ", got " + p.savedPipe.getLong("last_flow_game_time"));

        // World time is intentionally NOT advanced here; the cloned runtime is
        // not ticked again later, which would duplicate fixture fluids.
        long result = reconstructed.tickServer(p.f.level, p.f.source);
        require(result == 0,
            "reconstructed tickServer returned " + result + ", expected 0");

        require(reconstructed.temperatureReading().equals(new SensorReading(293, 1696)),
            "reconstructed temperatureReading after tick did not stay 293/1696: " + reconstructed.temperatureReading());

        require(reconstructed.save(p.f.level.registryAccess()).equals(p.savedPipe),
            "reconstructed save did not equal savedPipe after tick");
    }

@GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 1200)
public static void physicalSaveUnloadNewBlockEntities(GameTestHelper helper) {
    // Real same-JVM save/unload/new LevelChunk and new BE, controlled real
    // flow and SensorRuntime in a FULL-only chunk. Not a cross-process
    // restart and not a natural BE schedule.
    Physical p = new Physical(helper);
    final ChunkPos ownerChunk = p.oldChunk.getPos();

    require(p.oldSource == p.f.source, "owner/source same");
    require(p.oldSensor == p.f.sensor, "owner/sensor same");
    require(p.oldRelay == p.f.relay, "owner/relay same");
    require(p.f.level.getChunkAt(p.drumPos).getPos().equals(ownerChunk), "drum same chunk");
    require(p.f.level.getChunkAt(p.f.source.getBlockPos()).getPos().equals(ownerChunk), "source same chunk");
    require(p.f.level.getChunkAt(p.f.sensor.getBlockPos()).getPos().equals(ownerChunk), "sensor same chunk");
    require(p.f.level.getChunkAt(p.f.relay.getBlockPos()).getPos().equals(ownerChunk), "relay same chunk");

    final long[] last = { Long.MIN_VALUE };
    final int[] observations = { 0 };

    var sequence = helper.startSequence();

    sequence.thenIdle(5);
    sequence.thenExecute(() -> {
        p.seed();
        assertSavedEpochGuard(p);
        require(p.f.level.getGameTime() == p.savedPipe.getLong("last_flow_game_time"), "saved epoch must match current gameTime");
        p.f.level.getChunkSource().save(true);
        p.f.drop(ownerChunk);
    });

    sequence.thenWaitUntil(() -> {
        require(p.f.level.getChunkSource().getChunkNow(ownerChunk.x, ownerChunk.z) == null, "owner chunk must be unloaded");
        require(p.oldSource.isRemoved(), "old source removed");
        require(p.oldSensor.isRemoved(), "old sensor removed");
        require(p.oldRelay.isRemoved(), "old relay removed");
    });

    sequence.thenExecuteFor(45, () -> {
        long now = p.f.level.getGameTime();
        require(now > last[0], "gameTime must strictly increase");
        last[0] = now;
        require(p.f.level.getChunkSource().getChunkNow(ownerChunk.x, ownerChunk.z) == null, "owner chunk must stay unloaded");
        assertNoUnknownTicket((ServerLevel) p.f.level, ownerChunk);
        assertFrozenPhysical(p);
        assertNoUnknownTicket((ServerLevel) p.f.level, ownerChunk);
        observations[0]++;
    });

    sequence.thenExecute(() -> {
        require(observations[0] == 45, "expected 45 observations, got " + observations[0]);
        restorePhysical(p);
    });

    sequence.thenIdle(1);
    sequence.thenExecute(() -> firstRebuiltFlow(p));
    sequence.thenExecute(p.f::close);
    sequence.thenSucceed();
}

private static void assertFrozenPhysical(Physical p) {
    require(p.oldSource.isRemoved(), "oldSource removed");
    require(p.oldSensor.isRemoved(), "oldSensor removed");
    require(p.oldRelay.isRemoved(), "oldRelay removed");

    require(p.oldSource.fluidPipeRuntime().tickServer(p.f.level, p.oldSource) == 0L,
            "removed source runtime tick must return 0");

    require(p.savedPipe.equals(p.oldSource.fluidPipeRuntime().save(p.f.level.registryAccess())),
            "savedPipe must match old runtime save");
    require(p.savedSourceThermal.equals(p.oldSource.fluidPipeTemperatureReading().orElseThrow()),
            "savedSourceThermal must match old provider");
    require(p.savedCovers.equals(p.oldSource.attachments().savePersistent()),
            "savedCovers must match old attachments");
    require(p.savedPanel.equals(panel(p.oldSensor)),
            "savedPanel must match panel(oldSensor)");
    require(p.savedRaw.equals(p.oldSensor.sensorReading().orElseThrow()),
            "savedRaw must match oldSensor reading");
    require(p.savedRelay.equals(p.oldRelay.extender().save()),
            "savedRelay must match old relay extender save");
    require(retainedRelayTarget(p.oldRelay) == null,
            "retained relay target must be null");
    assertStaleFluid(p.oldHandler);
}

    private static void restorePhysical(Physical p) {
        assertFrozenPhysical(p);

        p.f.add(p.f.ownerChunk);
        LevelChunk loadedChunk = p.f.level.getChunkSource()
                .getChunkNow(p.f.ownerChunk.x, p.f.ownerChunk.z);
        require(loadedChunk != null, "chunk must be physically loaded");
        require(loadedChunk != p.oldChunk, "chunk instance must be a fresh load");

        Map<BlockPos, BlockEntity> beMap = loadedChunk.getBlockEntities();
        BlockEntity sourceBe = beMap.get(p.f.sourcePos);
        BlockEntity sensorBe = beMap.get(p.f.sensorPos);
        BlockEntity relayBe = beMap.get(p.f.relayPos);
        require(sourceBe instanceof CatalogTransportBlockEntity, "source BE present");
        require(sensorBe instanceof MachineBlockEntity, "sensor BE present");
        require(relayBe instanceof MachineBlockEntity, "relay BE present");

        p.f.source = (CatalogTransportBlockEntity) sourceBe;
        p.f.sensor = (MachineBlockEntity) sensorBe;
        p.f.relay = (MachineBlockEntity) relayBe;

        require(p.f.source != p.oldSource, "source must be a new instance");
        require(p.f.sensor != p.oldSensor, "sensor must be a new instance");
        require(p.f.relay != p.oldRelay, "relay must be a new instance");
        require(!p.f.source.isRemoved(), "new source not removed");
        require(!p.f.sensor.isRemoved(), "new sensor not removed");
        require(!p.f.relay.isRemoved(), "new relay not removed");

        require(p.f.source.fluidPipeTemperatureReading().orElseThrow()
                .equals(new SensorReading(293, 1696)), "fresh source provider reading");
        require(p.oldSource.fluidPipeTemperatureReading().orElseThrow()
                .equals(p.savedSourceThermal), "old source provider frozen");

        CompoundTag newPipe = p.f.source.fluidPipeRuntime()
                .save(p.f.level.registryAccess());
        require(newPipe.equals(p.savedPipe), "pipe tag round-trips");
        require(newPipe.getLong("transferred_amount") == 450L, "transferred stays 450");
        require(newPipe.getLong("last_flow_game_time")
                == p.savedPipe.getLong("last_flow_game_time"), "last flow time preserved");

        require(p.f.source.attachments().savePersistent().equals(p.savedCovers),
                "covers round-trip");
        require(panel(p.f.sensor).equals(p.savedPanel), "panel round-trip");
        require(p.f.sensor.sensorReading().isEmpty(), "new sensor unread");
        require(p.f.sensor.observedServerTicks() == 0, "new sensor not ticked");
        require(p.f.relay.extender().save().equals(p.savedRelay), "relay round-trip");

        checkTank(p.f.source.fluidHandler(Direction.UP), 0, Physical.named(true, 500));
        checkTank(p.f.source.fluidHandler(Direction.UP), 1, Physical.named(false, 400));

        p.drumHandler = p.f.level.getCapability(
                net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                p.drumPos, Direction.WEST);
        require(p.drumHandler != null, "drum handler present");
        checkTank(p.drumHandler, 0, Physical.named(true, 450));

        assertFrozenPhysical(p);
    }

    private static void firstRebuiltFlow(Physical p) {
        require(p.f.source.fluidPipeTemperatureReading().orElseThrow()
                .equals(new SensorReading(293, 1696)), "source starts at 293/1696");
        long lastFlow = p.savedPipe.getLong("last_flow_game_time");
        long now = p.f.level.getGameTime();
        require(now > lastFlow, "game time advanced past last saved flow");
        require(p.f.source.fluidPipeRuntime().save(p.f.level.registryAccess())
                .equals(p.savedPipe), "no intervening flow during idle");

        long moved = p.f.source.fluidPipeRuntime().tickServer(p.f.level, p.f.source);
        require(moved == 250L, "single tick moves exactly 250");
        require(p.f.source.fluidPipeTemperatureReading().orElseThrow()
                .equals(new SensorReading(505, 1696)), "source provider 505/1696 after tick");

        checkTank(p.f.source.fluidHandler(Direction.UP), 0, Physical.named(true, 250));
        checkTank(p.f.source.fluidHandler(Direction.UP), 1, Physical.named(false, 400));
        checkTank(p.drumHandler, 0, Physical.named(true, 700));

        CompoundTag afterFlow = p.f.source.fluidPipeRuntime()
                .save(p.f.level.registryAccess());
        require(afterFlow.getLong("transferred_amount") == 250L,
                "transferred_amount now 250");
        require(afterFlow.getLong("last_flow_game_time") == now,
                "last flow game time is current epoch");
        for (int i = 0; i < 4; i++) {
            require(afterFlow.getList("channels", net.minecraft.nbt.Tag.TAG_COMPOUND)
                            .getCompound(i).getInt("received_from") == 0,
                    "received_from channel " + i + " still zero");
        }

        int beforeIndex = p.f.sensor.sensorState().averagingIndex();
        require(sampleControlled(p.f.sensor), "sampleControlled accepts sample");
        require(p.f.sensor.sensorReading().orElseThrow()
                .equals(new SensorReading(505, 1696)), "raw sample 505/1696");
        require(p.f.sensor.sensorState().averagingIndex()
                == (beforeIndex + 1) % 3, "ring index advances by one mod 3");
        require(p.f.sensor.sensorState().redstone() == 15, "sample drives redstone 15");
        require(p.f.sensor.observedServerTicks() == 0, "sample does not tick sensor");

        CompoundTag afterSample = p.f.source.fluidPipeRuntime()
                .save(p.f.level.registryAccess());
        long duplicate = p.f.source.fluidPipeRuntime()
                .tickServer(p.f.level, p.f.source);
        require(duplicate == 0L, "duplicate tick at same game time moves nothing");
        require(p.f.source.fluidPipeTemperatureReading().orElseThrow()
                .equals(new SensorReading(505, 1696)), "provider unchanged by duplicate");
        require(p.f.source.fluidPipeRuntime().save(p.f.level.registryAccess())
                .equals(afterSample), "NBT unchanged by duplicate tick");
        checkTank(p.f.source.fluidHandler(Direction.UP), 0, Physical.named(true, 250));
        checkTank(p.f.source.fluidHandler(Direction.UP), 1, Physical.named(false, 400));
        checkTank(p.drumHandler, 0, Physical.named(true, 700));

        assertFrozenPhysical(p);
    }
}
