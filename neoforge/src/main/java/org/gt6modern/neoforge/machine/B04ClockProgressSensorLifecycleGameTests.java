// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import org.gt6modern.neoforge.gametest.GameTestAssertions;
import java.lang.reflect.Field;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.Ticket;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.SortedArraySet;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.neoforge.fluid.Gt6Fluids;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ClockProgressSensorLifecycleGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_clock_progress_lifecycle";

    static final class Fixture {
        final GameTestHelper helper;
        final ServerLevel level;
        final int kind;
        final boolean physical;
        final BlockPos sensorPos;
        final BlockPos sourcePos;
        final ChunkPos ownerChunk;
        final ChunkPos sourceChunk;
        final TicketType<ChunkPos> ticket;
        MachineBlockEntity sensor;
        BlockEntity source;
        boolean placed;
        boolean ownerOwned;
        boolean sourceOwned;
        boolean closed;
        Consumer<ServerTickEvent.Post> observer;
        LevelChunk initialChunk;

        Fixture(GameTestHelper helper, int kind, boolean physical) {
            this.helper = helper;
            this.level = helper.getLevel();
            this.kind = kind;
            this.physical = physical;
            this.sensorPos = physical
                    ? new BlockPos(284004 + kind * 160, 200, 284004)
                    : new BlockPos(288015 + kind * 160, 200, 288008);
            this.sourcePos = physical
                    ? this.sensorPos.above()
                    : this.sensorPos.east();
            // sourcePos is EAST of sensorPos in the non-physical case
            this.ownerChunk = new ChunkPos(this.sensorPos);
            this.sourceChunk = new ChunkPos(this.sourcePos);
            this.ticket = TicketType.create(
                    "b04_clock_" + kind + "_" + physical,
                    Comparator.comparingLong(ChunkPos::toLong));
        }

        void setup() {
            registerCleanup(helper, this::close);
            require(!level.getForcedChunks().contains(ownerChunk.toLong()), "owner chunk already forced");
            require(!level.getForcedChunks().contains(sourceChunk.toLong()), "source chunk already forced");

            if (physical) {
                level.setChunkForced(ownerChunk.x, ownerChunk.z, true);
                ownerOwned = true;
            } else {
                level.getChunkSource().addRegionTicket(ticket, ownerChunk, 0, ownerChunk);
                ownerOwned = true;
                level.getChunkSource().addRegionTicket(ticket, sourceChunk, 0, sourceChunk);
                sourceOwned = true;
            }

            initialChunk = level.getChunk(ownerChunk.x, ownerChunk.z);
            if (!physical) {
                level.getChunk(sourceChunk.x, sourceChunk.z);
            }

            require(level.getBlockState(sensorPos).isAir(), "sensor pos not air");
            require(level.getBlockState(sourcePos).isAir(), "source pos not air");
            placed = true;

            level.setBlock(sensorPos, sensorBlock(), 3);
            level.setBlock(sourcePos, sourceState(kind), 3);

            BlockEntity sensorBe = level.getBlockEntity(sensorPos);
            BlockEntity sourceBe = level.getBlockEntity(sourcePos);
            require(sensorBe instanceof MachineBlockEntity, "sensor not MachineBlockEntity");
            if (kind == 0) {
                require(sourceBe instanceof org.gt6modern.neoforge.machine.CatalogFluidStorageBlockEntity, "source not CatalogFluidStorageBlockEntity");
            } else if (kind == 1) {
                require(sourceBe instanceof org.gt6modern.neoforge.machine.BronzeDrumBlockEntity, "source not BronzeDrumBlockEntity");
            } else {
                require(sourceBe instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity, "source not spawner");
            }

            sensor = (MachineBlockEntity) sensorBe;
            source = sourceBe;

            Direction input = physical ? Direction.UP : Direction.EAST;
            configureSensor(sensor, input);

            if (kind < 2) {
                IFluidHandler handler = fluid(source);
                FluidStack stack = new FluidStack(
                        Gt6Fluids.source(FluidId.gt6Modern(kind == 0 ? "potion_thick" : "milk")).get(),
                        50);
                int filled = handler.fill(stack, FluidAction.EXECUTE);
                require(filled == 50, "expected 50 mB filled, got " + filled);

                CompoundTag root = source.saveWithFullMetadata(level.registryAccess());
                CompoundTag modeCompound = new CompoundTag();
                modeCompound.putInt("mode", 2);
                modeCompound.putLong("sealed_ticks", physical ? 0L : 75L);
                root.put("gt6modern_barrel", modeCompound);
                source.loadWithComponents(root, level.registryAccess());
                source.setChanged();
            } else {
                net.minecraft.world.level.block.entity.SpawnerBlockEntity spawner =
                        (net.minecraft.world.level.block.entity.SpawnerBlockEntity) source;
                spawner.getSpawner().spawnDelay = 1234;
                spawner.setChanged();
            }
        }

        void close() {
            if (closed) {
                return;
            }
            closed = true;

            if (observer != null) {
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(observer);
                observer = null;
            }

            try {
                if (placed) {
                    level.getChunk(ownerChunk.x, ownerChunk.z);
                    level.getChunk(sourceChunk.x, sourceChunk.z);
                    level.setBlock(sourcePos, Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(sensorPos, Blocks.AIR.defaultBlockState(), 3);
                }
            } finally {
                if (ownerOwned) {
                    if (physical) {
                        level.setChunkForced(ownerChunk.x, ownerChunk.z, false);
                    } else {
                        level.getChunkSource().removeRegionTicket(ticket, ownerChunk, 0, ownerChunk);
                    }
                    ownerOwned = false;
                }
                if (sourceOwned) {
                    level.getChunkSource().removeRegionTicket(ticket, sourceChunk, 0, sourceChunk);
                    sourceOwned = false;
                }
            }
        }
    }


    private static void configureSensor(MachineBlockEntity sensor, Direction input) {
        while (sensor.sensorState().mode() != SensorMode.GREATER) {
            sensor.sensorState().cycleMode();
        }
        sensor.sensorState().setSetPoint(0);
        sensor.sensorState().setAveragingLength(3);
        if (!sensor.sensorState().hexadecimal()) {
            sensor.sensorState().toggleHexadecimal();
        }
        sensor.setSensorFacings(Direction.SOUTH, input);
        sensor.sensorPanelChanged(false);
    }

    private static void roundTrips(Fixture f) {
        SensorReading expected = reading(f.source);
        FluidStack stored = contents(f.source);
        CompoundTag root = f.source.saveWithFullMetadata(f.level.registryAccess());

        BlockEntity copy = fresh(f.source);
        copy.loadWithComponents(root, f.level.registryAccess());

        if (f.kind < 2) {
            expectSource(copy, expected.value(), 0);
            requireFluid(fluid(copy).getFluidInTank(0), stored);
            require(expected.max() == 1024 && expected.value() > 2,
                    "expected max 1024 and value > 2");
            CompoundTag barrel = root.getCompound("gt6modern_barrel");
            require(barrel.getInt("mode") == 2, "barrel mode must be 2");
            require(barrel.getLong("sealed_ticks") == expected.value(),
                    "sealed_ticks must equal value");

            ItemStack itemStack = new ItemStack(f.source.getBlockState().getBlock());
            if (f.source instanceof CatalogFluidStorageBlockEntity catalog) {
                catalog.writeToItem(itemStack);
            } else {
                ((BronzeDrumBlockEntity) f.source).writeToItem(itemStack);
            }
            BlockEntity portable = fresh(f.source);
            if (portable instanceof CatalogFluidStorageBlockEntity catalog) {
                catalog.loadFromItem(itemStack);
            } else {
                ((BronzeDrumBlockEntity) portable).loadFromItem(itemStack);
            }
            expectSource(portable, expected.value(), 0);
            requireFluid(fluid(portable).getFluidInTank(0), stored);
        } else {
            require(root.contains("Delay", Tag.TAG_SHORT), "Delay tag present");
            require(root.getShort("Delay") == 1234, "Delay must be 1234");
            expectSource(copy, 1234, Long.MAX_VALUE);
            require(reading(f.source).value() == 1234
                            && reading(f.source).max() == Long.MAX_VALUE,
                    "original provider must remain 1234/Long.MAX_VALUE");
        }

        expectSource(f.source, expected.value(), expected.max());
        requireFluid(contents(f.source), stored);

        MachineBlockEntity sensorCopy = (MachineBlockEntity) fresh(f.sensor);
        CompoundTag sensorRoot = f.sensor.saveWithFullMetadata(f.level.registryAccess());
        sensorCopy.loadWithComponents(sensorRoot, f.level.registryAccess());
        require(panel(sensorCopy).equals(panel(f.sensor)), "panel must round-trip");
        require(sensorCopy.sensorReading().isEmpty(), "no natural sample fabricated");
    }

    private record FrozenSensor(MachineBlockEntity sensor, CompoundTag panel,
                                Optional<SensorReading> raw, int[] counter, int count) {
        static FrozenSensor capture(MachineBlockEntity sensor, int[] counter) {
            return new FrozenSensor(sensor,
                    B04ClockProgressSensorLifecycleGameTests.panel(sensor),
                    sensor.sensorReading(), counter, counter[0]);
        }

        void check() {
            require(sensor.isRemoved(), "sensor must be removed");
            require(panel.equals(B04ClockProgressSensorLifecycleGameTests.panel(sensor)),
                    "panel must be unchanged");
            require(sensor.sensorReading().equals(raw), "raw reading must be frozen");
            require(counter[0] == count, "counter must not advance");
        }
    }

    private static void watchDiscovery(Fixture f, long expectedN, boolean[] discovered) {
        if (f.kind == 2) {
            discovered[0] = true;
            return;
        }
        f.observer = event -> {
            if (event.getServer() != f.level.getServer() || discovered[0]) {
                return;
            }
            try {
                SensorReading r = reading(f.source);
                if (r.max() == 0) {
                    return;
                }
                require(r.value() == expectedN && r.max() == 1024,
                        "rediscovered value=" + r.value() + " max=" + r.max());
                discovered[0] = true;
            } catch (RuntimeException | Error e) {
                f.helper.testInfo.fail(e);
            }
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false,
                ServerTickEvent.Post.class, f.observer);
    }


    static void runPhysical(GameTestHelper helper, int kind) {
        net.minecraft.nbt.CompoundTag[] finalSourceNbt = {null};
        net.minecraft.nbt.CompoundTag[] removedSourceNbt = {null};
        FrozenSensor[] frozenOld = {null};
        FrozenSensor[] frozenRemoved = {null};
        long[] savedN = {0};
        net.neoforged.neoforge.fluids.FluidStack[] savedFluid = {null};
        net.minecraft.world.level.block.entity.BlockEntity[] removedSource = {null};
        boolean[] discovered = {false};
        long[] lastTick = {-1};
        int[] lastDirty = {0};
        int[] lastIndex = {0};

        Fixture f = new Fixture(helper, kind, true);
        try {
            f.setup();
        } catch (RuntimeException | Error t) {
            f.close();
            throw t;
        }

        final MachineBlockEntity oldSensor = f.sensor;
        final net.minecraft.world.level.block.entity.BlockEntity oldSource = f.source;
        final int[] oldDirty = {0};
        oldSensor.observeChangedForTest(() -> oldDirty[0]++);
        final int[] liveDirty = {0};

        helper.startSequence()
            .thenWaitUntil(() -> {
                if (kind == 2) {
                    expectSource(f.source, 1234L, Long.MAX_VALUE);
                    expectSensor(f.sensor, 1234L, Long.MAX_VALUE);
                } else {
                    SensorReading p = reading(f.source);
                    if (p.value() <= 2L || p.max() != 1024L) {
                        throw new GameTestAssertException("barrel provider n=" + p.value() + " not in (2,1024]");
                    }
                    SensorReading r = f.sensor.sensorReading().orElseThrow(() -> new GameTestAssertException("awaiting sensor"));
                    if (r.value() <= 0L || r.max() != 1024L) {
                        throw new GameTestAssertException("barrel sensor value " + r.value() + " not in (0,1024]");
                    }
                }
            })
            .thenExecute(() -> roundTrips(f))
            .thenExecute(() -> {
                f.level.getChunkSource().save(true);
                f.level.setChunkForced(f.ownerChunk.x, f.ownerChunk.z, false);
                f.ownerOwned = false;
            })
            .thenWaitUntil(() -> {
                if (f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z) != null) {
                    throw new GameTestAssertException("ownerChunk still loaded");
                }
                if (!oldSensor.isRemoved()) {
                    throw new GameTestAssertException("oldSensor not removed");
                }
                if (!oldSource.isRemoved()) {
                    throw new GameTestAssertException("oldSource not removed");
                }
            })
            .thenExecute(() -> {
                finalSourceNbt[0] = oldSource.saveWithFullMetadata(f.level.registryAccess());
                if (kind == 2) {
                    if (!finalSourceNbt[0].contains("Delay", net.minecraft.nbt.Tag.TAG_SHORT)) {
                        throw new GameTestAssertException("spawner final Delay missing");
                    }
                    long n = finalSourceNbt[0].getShort("Delay");
                    if (n != 1234L) {
                        throw new GameTestAssertException("spawner final Delay " + n + " != 1234");
                    }
                    savedN[0] = n;
                } else {
                    savedN[0] = finalSourceNbt[0].getCompound("gt6modern_barrel").getLong("sealed_ticks");
                    if (savedN[0] <= 2L) {
                        throw new GameTestAssertException("barrel final sealed_ticks " + savedN[0] + " <= 2");
                    }
                }
                savedFluid[0] = contents(oldSource);
                frozenOld[0] = FrozenSensor.capture(oldSensor, oldDirty);
                expectSource(oldSource, 0L, 0L);
            })
            .thenIdle(5)
            .thenExecute(() -> {
                frozenOld[0].check();
                net.minecraft.nbt.CompoundTag nowNbt = oldSource.saveWithFullMetadata(f.level.registryAccess());
                if (!nowNbt.equals(finalSourceNbt[0])) {
                    throw new GameTestAssertException("oldSource nbt mutated after removal");
                }
                if (f.level.getChunkSource().getChunkNow(f.sourceChunk.x, f.sourceChunk.z) != null) {
                    throw new GameTestAssertException("sourceChunk reloaded prematurely");
                }
            })
            .thenExecute(() -> {
                f.level.setChunkForced(f.ownerChunk.x, f.ownerChunk.z, true);
                f.ownerOwned = true;
                net.minecraft.world.level.chunk.LevelChunk loaded =
                    f.level.getChunk(f.ownerChunk.x, f.ownerChunk.z);
                if (loaded == f.initialChunk) {
                    throw new GameTestAssertException("ownerChunk reloaded same instance");
                }
                f.sensor = (MachineBlockEntity) f.level.getBlockEntity(f.sensorPos);
                f.source = f.level.getBlockEntity(f.sourcePos);
                if (f.sensor == null || f.sensor == oldSensor || f.sensor.isRemoved()) {
                    throw new GameTestAssertException("replacement sensor invalid");
                }
                if (f.source == null || f.source == oldSource || f.source.isRemoved()) {
                    throw new GameTestAssertException("replacement source invalid");
                }
                if (!panel(f.sensor).equals(frozenOld[0].panel())) {
                    throw new GameTestAssertException("sensor panel changed across reload");
                }
                if (!f.sensor.sensorReading().isEmpty()) {
                    throw new GameTestAssertException("fresh raw not empty");
                }
                if (kind == 2) {
                    expectSource(f.source, 1234L, Long.MAX_VALUE);
                } else {
                    expectSource(f.source, savedN[0], 0L);
                    requireFluid(contents(f.source), savedFluid[0]);
                }
                f.sensor.observeChangedForTest(() -> liveDirty[0]++);
                watchDiscovery(f, savedN[0], discovered);
            })
            .thenWaitUntil(() -> {
                if (!discovered[0]) {
                    throw new GameTestAssertException("discovery not flagged");
                }
                if (kind == 2) {
                    expectSensor(f.sensor, 1234L, Long.MAX_VALUE);
                } else {
                    SensorReading r = f.sensor.sensorReading().orElseThrow(() -> new GameTestAssertException("awaiting sensor"));
                    if (r.value() <= 0L || r.max() != 1024L) {
                        throw new GameTestAssertException("live sensor value " + r.value() + " not in (0,1024]");
                    }
                    requireFluid(contents(f.source), savedFluid[0]);
                }
            })
            .thenExecuteFor(8, () -> {
                long now = helper.getLevel().getServer().getTickCount();
                if (lastTick[0] != -1L) {
                    long delta = now - lastTick[0];
                    if (delta <= 0L) {
                        throw new GameTestAssertException("tick delta " + delta + " <= 0");
                    }
                    long dirtyDelta = (long) liveDirty[0] - (long) lastDirty[0];
                    if (dirtyDelta != delta) {
                        throw new GameTestAssertException("dirty delta " + dirtyDelta + " != tick delta " + delta);
                    }
                    int expectedIndex = (int) ((lastIndex[0] + delta) % 3L);
                    if (f.sensor.sensorState().averagingIndex() != expectedIndex) {
                        throw new GameTestAssertException("averagingIndex " + f.sensor.sensorState().averagingIndex()
                            + " != " + expectedIndex);
                    }
                }
                lastTick[0] = now;
                lastDirty[0] = liveDirty[0];
                lastIndex[0] = f.sensor.sensorState().averagingIndex();
                frozenOld[0].check();
            })
            .thenExecute(() -> {
                removedSource[0] = f.source;
                f.level.setBlock(f.sourcePos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                if (!removedSource[0].isRemoved()) {
                    throw new GameTestAssertException("removedSource not removed");
                }
                expectSource(removedSource[0], 0L, 0L);
                removedSourceNbt[0] = removedSource[0].saveWithFullMetadata(f.level.registryAccess());
            })
            .thenWaitUntil(() -> expectSensor(f.sensor, 0L, 0L))
            .thenExecute(() -> {
                f.level.setBlock(f.sourcePos, sourceState(kind), 3);
                f.source = f.level.getBlockEntity(f.sourcePos);
                if (f.source == null) {
                    throw new GameTestAssertException("replacement source absent after recreate");
                }
                if (f.source == removedSource[0] || f.source.isRemoved()) {
                    throw new GameTestAssertException("replacement source invalid after recreate");
                }
                if (kind == 2) {
                    expectSource(f.source, 20L, Long.MAX_VALUE);
                } else {
                    expectSource(f.source, 0L, 0L);
                    requireFluid(contents(f.source), net.neoforged.neoforge.fluids.FluidStack.EMPTY);
                }
            })
            .thenWaitUntil(() -> {
                if (kind == 2) {
                    expectSensor(f.sensor, 20L, Long.MAX_VALUE);
                } else {
                    expectSensor(f.sensor, 0L, 0L);
                }
            })
            .thenExecute(() -> {
                MachineBlockEntity removed = f.sensor;
                f.level.setBlock(f.sensorPos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                if (!removed.isRemoved()) {
                    throw new GameTestAssertException("removed sensor not removed");
                }
                frozenRemoved[0] = FrozenSensor.capture(removed, liveDirty);
                f.level.setBlock(f.sensorPos, sensorBlock(), 3);
                f.sensor = (MachineBlockEntity) f.level.getBlockEntity(f.sensorPos);
                if (f.sensor == null || f.sensor == removed || f.sensor.isRemoved()) {
                    throw new GameTestAssertException("replacement sensor invalid after recreate");
                }
                configureSensor(f.sensor, net.minecraft.core.Direction.UP);
            })
            .thenWaitUntil(() -> {
                if (kind == 2) {
                    expectSensor(f.sensor, 20L, Long.MAX_VALUE);
                } else {
                    expectSensor(f.sensor, 0L, 0L);
                }
            })
            .thenIdle(5)
            .thenExecute(() -> {
                frozenOld[0].check();
                frozenRemoved[0].check();
                net.minecraft.nbt.CompoundTag nowNbt = removedSource[0].saveWithFullMetadata(f.level.registryAccess());
                if (!nowNbt.equals(removedSourceNbt[0])) {
                    throw new GameTestAssertException("removedSource nbt mutated");
                }
                expectSource(removedSource[0], 0L, 0L);
                if (kind != 2) {
                    requireFluid(contents(f.source), net.neoforged.neoforge.fluids.FluidStack.EMPTY);
                }
            })
            .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void catalogClockPhysicalLifecycle(GameTestHelper helper) {
        runPhysical(helper, 0);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void drumClockPhysicalLifecycle(GameTestHelper helper) {
        runPhysical(helper, 1);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void spawnerClockPhysicalLifecycle(GameTestHelper helper) {
        runPhysical(helper, 2);
    }


    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void catalogClockNonFullNeighbor(GameTestHelper helper) {
        runNonFull(helper, 0);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void drumClockNonFullNeighbor(GameTestHelper helper) {
        runNonFull(helper, 1);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void spawnerClockNonFullNeighbor(GameTestHelper helper) {
        runNonFull(helper, 2);
    }

    private static void runNonFull(GameTestHelper helper, int kind) {
        Fixture f = new Fixture(helper, kind, false);
        try {
            f.setup();
        } catch (RuntimeException | Error e) {
            f.close();
            throw e;
        }

        final BlockEntity originalSource = f.source;
        final MachineBlockEntity originalSensor = f.sensor;
        final ServerLevel level = f.level;
        final ChunkPos sourceChunk = f.sourceChunk;
        final CompoundTag saved = originalSource.saveWithFullMetadata(level.registryAccess());

        if (kind == 2) {
            expectSource(originalSource, 1234L, Long.MAX_VALUE);
        } else {
            expectSource(originalSource, 75L, 0L);
        }

        helper.startSequence()
            .thenExecute(() -> {
                level.getChunkSource().removeRegionTicket(f.ticket, sourceChunk, 0, sourceChunk);
                f.sourceOwned = false;
            })
            .thenWaitUntil(() -> {
                helper.assertTrue(level.getChunkSource().getChunkNow(sourceChunk.x, sourceChunk.z) == null, "source chunk should be unloaded");
                helper.assertTrue(level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z) != null, "owner chunk should be loaded");
                helper.assertTrue(!originalSource.isRemoved(), "source should not be removed");
                helper.assertTrue(!originalSensor.isRemoved(), "sensor should not be removed");
            })
            .thenExecute(() -> SensorPostTickEvents.register(f.sensor))
            .thenWaitUntil(() -> expectSensor(originalSensor, 0L, 0L))
            .thenExecuteFor(45, () -> {
                expectSensor(originalSensor, 0L, 0L);
                helper.assertTrue(level.getChunkSource().getChunkNow(sourceChunk.x, sourceChunk.z) == null, "source chunk should remain unloaded");
                helper.assertTrue(level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z) != null, "owner chunk should remain loaded");
                helper.assertTrue(level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z).getBlockEntities().get(f.sensorPos) == originalSensor, "sensor block entity should be present");
                helper.assertTrue(!originalSource.isRemoved(), "source should not be removed");
                helper.assertTrue(!originalSensor.isRemoved(), "sensor should not be removed");
                helper.assertTrue(saved.equals(originalSource.saveWithFullMetadata(level.registryAccess())), "source NBT should be unchanged");
                if (kind == 2) {
                    expectSource(originalSource, 1234L, Long.MAX_VALUE);
                } else {
                    expectSource(originalSource, 75L, 0L);
                }
                assertNoUnknownTicket(level, sourceChunk);
            })
            .thenExecute(() -> {
                level.getChunkSource().addRegionTicket(f.ticket, sourceChunk, 0, sourceChunk);
                f.sourceOwned = true;
                level.getChunk(sourceChunk.x, sourceChunk.z);
                helper.assertTrue(level.getBlockEntity(f.sourcePos) == originalSource, "source block entity should be original");
                helper.assertTrue(level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z).getBlockEntities().get(f.sensorPos) == originalSensor, "sensor block entity should be original");
                helper.assertTrue(saved.equals(originalSource.saveWithFullMetadata(level.registryAccess())), "source NBT should be unchanged after reload");
            })
            .thenWaitUntil(() -> {
                if (kind == 2) {
                    expectSensor(originalSensor, 1234L, Long.MAX_VALUE);
                } else {
                    expectSensor(originalSensor, 75L, 0L);
                }
            })
            .thenExecute(() -> {
                helper.assertTrue(saved.equals(originalSource.saveWithFullMetadata(level.registryAccess())), "source NBT should remain unchanged");
                helper.assertTrue(!originalSource.isRemoved(), "source should not be removed");
            })
            .thenSucceed();
    }

    private static CompoundTag panel(MachineBlockEntity sensor) {
        return SensorPanelCodec.save(sensor.sensorState(), sensor.sensorFrontFacing(), sensor.sensorInputFacing());
    }


    static BlockState block(String id) {
        ResourceLocation key = ResourceLocation.parse(id);
        Block block = BuiltInRegistries.BLOCK.get(key);
        require(block != Blocks.AIR, "unregistered block " + id);
        return block.defaultBlockState();
    }

    static BlockState sourceState(int kind) {
        if (kind == 0) {
            return block("gt6modern:machine/fluid_tank/32070");
        }
        if (kind == 1) {
            return block("gt6modern:machine/fluid_tank/32102");
        }
        return Blocks.SPAWNER.defaultBlockState();
    }

    static BlockState sensorBlock() {
        return block("gt6modern:machine/sensor/31018")
                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.SOUTH);
    }

    static SensorReading reading(BlockEntity source) {
        return presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, source));
    }

    static void expectSource(BlockEntity source, long value, long max) {
        SensorReading actual = reading(source);
        SensorReading expected = new SensorReading(value, max);
        require(expected.equals(actual), "source reading expected " + expected + " got " + actual);
    }

    static void expectSensor(MachineBlockEntity sensor, long value, long max) {
        Optional<SensorReading> maybe = sensor.sensorReading();
        require(maybe.isPresent(), "sensor reading absent");
        SensorReading expected = new SensorReading(value, max);
        require(expected.equals(maybe.get()), "sensor reading expected " + expected + " got " + maybe.get());
    }

    static IFluidHandler fluid(BlockEntity source) {
        if (source instanceof CatalogFluidStorageBlockEntity catalog) {
            return catalog.fluidHandler(Direction.UP);
        }
        if (source instanceof BronzeDrumBlockEntity drum) {
            return drum.fluidHandler(Direction.UP);
        }
        throw new GameTestAssertException("no fluid handler for " + source);
    }

    static FluidStack contents(BlockEntity source) {
        if (source instanceof SpawnerBlockEntity) {
            return FluidStack.EMPTY;
        }
        return fluid(source).getFluidInTank(0).copy();
    }

    static void requireFluid(FluidStack expected, FluidStack actual) {
        require(expected.getAmount() == actual.getAmount(),
                "fluid amount expected " + expected.getAmount() + " got " + actual.getAmount());
        require(FluidStack.isSameFluidSameComponents(expected, actual),
                "fluid mismatch expected " + expected + " got " + actual);
    }

    static BlockEntity fresh(BlockEntity original) {
        BlockState state = original.getBlockState();
        Block block = state.getBlock();
        require(block instanceof net.minecraft.world.level.block.EntityBlock, "block not EntityBlock");
        BlockEntity created = ((net.minecraft.world.level.block.EntityBlock) block)
                .newBlockEntity(original.getBlockPos(), state);
        require(created != null, "newBlockEntity returned null");
        return created;
    }

    static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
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
            public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) {
                cleanup.run();
            }
        });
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

    private static org.gt6modern.core.machine.sensor.SensorReading presentProgressReading(
            java.util.Optional<org.gt6modern.core.machine.sensor.SensorReading> reading) {
        if (reading.isEmpty()) {
            throw new net.minecraft.gametest.framework.GameTestAssertException(
                "existing progress source must remain representable");
        }
        return GameTestAssertions.present(reading, "B04ClockProgressSensorLifecycleGameTests.java:771: reading");
    }
}
