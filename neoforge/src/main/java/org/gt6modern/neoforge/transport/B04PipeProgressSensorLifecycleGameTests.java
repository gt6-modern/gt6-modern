// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.lang.reflect.Field;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.util.SortedArraySet;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.machine.SensorPanelCodec;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04PipeProgressSensorLifecycleGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_pipe_progress_lifecycle";
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void itemRemoteNonFullRecovery(GameTestHelper helper) {
        runRemote(helper, false);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void fluidRemoteNonFullRecovery(GameTestHelper helper) {
        runRemote(helper, true);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void itemPhysicalUnloadReconstructAndReplace(GameTestHelper helper) {
        runPhysical(helper, false);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void fluidPhysicalUnloadReconstructAndReplace(GameTestHelper helper) {
        runPhysical(helper, true);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void fluidRealRemovalFlush(GameTestHelper helper) {
        removalFlush(helper);
    }

    static final class Fixture {
            final ServerLevel level;
            final boolean fluid;
            final BlockPos sensorPos, sourcePos, sinkPos;
            MachineBlockEntity sensor;
            CatalogTransportBlockEntity source;
            boolean placed;

            Fixture(ServerLevel level, boolean fluid, BlockPos sensorPos, boolean remote) {
                this.level = level;
                this.fluid = fluid;
                this.sensorPos = sensorPos;
                this.sourcePos = remote ? sensorPos.east() : sensorPos.above();
                this.sinkPos = sourcePos.east();
            }

            void setup() {
                require(level.getBlockState(sensorPos).isAir(), "sensor air");
                require(level.getBlockState(sourcePos).isAir(), "source air");
                require(level.getBlockState(sinkPos).isAir(), "sink air");
                placed = true;
                level.setBlock(sensorPos, block("machine/sensor/31018")
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), 3);
                level.setBlock(sourcePos, block(fluid ? "transport/fluid_pipe/26125" : "transport/item_pipe/25003"), 3);
                level.setBlock(sinkPos, fluid ? block("transport/fluid_pipe/26125") : Blocks.CHEST.defaultBlockState(), 3);
                sensor = (MachineBlockEntity) level.getBlockEntity(sensorPos);
                source = (CatalogTransportBlockEntity) level.getBlockEntity(sourcePos);
                configure(1);
            }

            void configure(int n) {
                var st = sensor.sensorState();
                while (st.mode() != SensorMode.GREATER) {
                    st.cycleMode();
                }
                st.setSetPoint(0);
                st.setAveragingLength(n);
                if (!st.hexadecimal()) {
                    st.toggleHexadecimal();
                }
                sensor.setSensorFacings(Direction.SOUTH, sourcePos.equals(sensorPos.east()) ? Direction.EAST : Direction.UP);
                sensor.sensorPanelChanged(false);
            }

            SensorReading reading() {
                return (fluid ? source.fluidPipeProgressReading() : source.itemPipeProgressReading(level.getGameTime())).orElseThrow();
            }

            void feed() {
                if (fluid) {
                    require(source.fluidHandler(null).fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE) > 0, "fill");
                } else {
                    var handler = source.itemHandler(null);
                    if (handler.getStackInSlot(0).isEmpty()) {
                        require(handler.insertItem(0, new ItemStack(Items.STONE, 1), false).isEmpty(), "insert");
                    }
                }
            }

            long destination() {
                if (fluid) {
                    return ((CatalogTransportBlockEntity) level.getBlockEntity(sinkPos)).fluidPipeRuntime().storedAmount(0);
                }
                Container container = (Container) level.getBlockEntity(sinkPos);
                long sum = 0;
                for (int i = 0; i < container.getContainerSize(); i++) {
                    sum += container.getItem(i).getCount();
                }
                return sum;
            }

            void drainSink() {
                if (fluid) {
                    ((CatalogTransportBlockEntity) level.getBlockEntity(sinkPos)).fluidHandler(null).drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
                } else {
                    ((Container) level.getBlockEntity(sinkPos)).clearContent();
                }
            }

            void drive() {
                if (fluid) {
                    source.fluidPipeRuntime().tickServer(level, source);
                } else {
                    source.itemPipeRuntime().tickServer(level, source);
                }
            }

            CompoundTag saveSource() {
                return source.saveWithFullMetadata(level.registryAccess());
            }

            void removeOwn() {
                if (!placed) {
                    return;
                }
                level.getChunk(sensorPos);
                level.getChunk(sourcePos);
                level.setBlock(sourcePos, Blocks.AIR.defaultBlockState(), 3);
                level.setBlock(sinkPos, Blocks.AIR.defaultBlockState(), 3);
                level.setBlock(sensorPos, Blocks.AIR.defaultBlockState(), 3);
                placed = false;
            }
        }

    private static void runRemote(GameTestHelper helper, boolean fluid) {
        Fixture f = new Fixture(helper.getLevel(), fluid,
                new BlockPos(fluid ? 188015 : 184015, 200, fluid ? 188008 : 184008), true);
        ChunkPos ownerChunk = new ChunkPos(f.sensorPos);
        ChunkPos sourceChunk = new ChunkPos(f.sourcePos);
        TicketType<ChunkPos> ticket = TicketType.create(
                "b04_pipe_" + (fluid ? "fluid" : "item"),
                Comparator.comparingLong(ChunkPos::toLong));
        boolean[] owned = {false, false};
        boolean[] closed = {false};
        Runnable cleanup = () -> {
            if (closed[0]) {
                return;
            }
            closed[0] = true;
            try {
                f.removeOwn();
            } finally {
                if (owned[0]) {
                    f.level.getChunkSource().removeRegionTicket(ticket, ownerChunk, 0, ownerChunk);
                    owned[0] = false;
                }
                if (owned[1]) {
                    f.level.getChunkSource().removeRegionTicket(ticket, sourceChunk, 0, sourceChunk);
                    owned[1] = false;
                }
            }
        };
        registerCleanup(helper, cleanup);
        require(!f.level.getForcedChunks().contains(ownerChunk.toLong()),
                "sensor chunk already forced");
        require(!f.level.getForcedChunks().contains(sourceChunk.toLong()),
                "source chunk already forced");
        f.level.getChunkSource().addRegionTicket(ticket, ownerChunk, 0, ownerChunk);
        owned[0] = true;
        f.level.getChunkSource().addRegionTicket(ticket, sourceChunk, 0, sourceChunk);
        owned[1] = true;
        f.level.getChunk(ownerChunk.x, ownerChunk.z);
        f.level.getChunk(sourceChunk.x, sourceChunk.z);
        try {
            f.setup();
        } catch (RuntimeException | Error ex) {
            cleanup.run();
            throw ex;
        }

        boolean[] routed = {false};
        SensorReading[] first = {null};
        CompoundTag[] saved = {null};

        helper.startSequence()
                .thenExecute(() -> f.feed())
                .thenWaitUntil(() -> {
                    if (!routed[0]) {
                        f.drive();
                        if (f.reading().value() > 0 && f.destination() > 0) {
                            first[0] = f.reading();
                            saved[0] = f.saveSource();
                            routed[0] = true;
                        }
                    }
                    require(routed[0], "no transport observed");
                })
                .thenExecute(() -> {
                    if (owned[1]) {
                        f.level.getChunkSource().removeRegionTicket(ticket, sourceChunk, 0, sourceChunk);
                        owned[1] = false;
                    }
                })
                .thenWaitUntil(() -> {
                    require(f.level.getChunkSource().getChunkNow(sourceChunk.x, sourceChunk.z) == null,
                            "source chunk still loaded");
                    require(f.level.getChunkSource().getChunkNow(ownerChunk.x, ownerChunk.z) != null,
                            "sensor chunk not loaded");
                    require(!f.sensor.isRemoved(), "sensor removed");
                    require(!f.source.isRemoved(), "source removed");
                })
                .thenExecute(() -> MachineBlockEntity.serverTick(f.level, f.sensorPos, f.sensor.getBlockState(), f.sensor))
                .thenWaitUntil(() -> assertReading(f.sensor, 0, 0, "sensor not zeroed"))
                .thenExecuteFor(45, () -> {
                    assertReading(f.sensor, 0, 0, "sensor not stable zero");
                    require(f.level.getChunkSource().getChunkNow(sourceChunk.x, sourceChunk.z) == null,
                            "source chunk reloaded");
                    require(f.level.getChunkSource().getChunkNow(ownerChunk.x, ownerChunk.z) != null,
                            "sensor chunk unloaded");
                    require(f.level.getChunkSource().getChunkNow(ownerChunk.x, ownerChunk.z)
                                    .getBlockEntities().get(f.sensorPos) == f.sensor,
                            "sensor identity");
                    require(!f.source.isRemoved(), "source removed");
                    f.reading();
                    f.reading();
                    require(f.saveSource().equals(saved[0]), "source NBT changed");
                    assertNoUnknownTicket(f.level, sourceChunk);
                })
                .thenExecute(() -> {
                    f.level.getChunkSource().addRegionTicket(ticket, sourceChunk, 0, sourceChunk);
                    owned[1] = true;
                    f.level.getChunk(sourceChunk.x, sourceChunk.z);
                    require(f.level.getBlockEntity(f.sourcePos) == f.source, "source identity changed");
                    require(f.level.getBlockEntity(f.sensorPos) == f.sensor, "sensor identity changed");
                    require(f.saveSource().equals(saved[0]), "source NBT changed after reload");
                    if (fluid) {
                        require(f.reading().equals(first[0]), "fluid reading changed");
                    } else {
                        SensorReading now = f.reading();
                        require(now.value() == 0, "item reading not zero");
                        require(now.max() == first[0].max(), "item max changed");
                    }
                })
                .thenWaitUntil(() -> assertReading(f.sensor, fluid ? first[0].value() : 0, first[0].max(),
                        "final reading mismatch"))
                .thenExecute(() -> {
                    f.drainSink();
                    f.feed();
                    routed[0] = false;
                })
                .thenWaitUntil(() -> {
                    if (!routed[0]) {
                        f.drive();
                        if (f.reading().value() > 0 && f.destination() > 0) {
                            routed[0] = true;
                        }
                    }
                    require(routed[0], "no second transport observed");
                })
                .thenWaitUntil(() -> {
                    Optional<SensorReading> r = f.sensor.sensorReading();
                    require(r.isPresent(), "sensor reading absent");
                    require(r.get().value() > 0, "sensor value not positive");
                    require(r.get().max() == first[0].max(), "sensor max changed");
                })
                .thenSucceed();
    }

    static final class PhysicalFixture implements AutoCloseable {
        final GameTestHelper helper;
        final ServerLevel level;
        final boolean fluid;
        final Fixture f;
        final int cx, cz;
        boolean forcedOwned, producerEnabled, closed;
        LevelChunk oldChunk;
        MachineBlockEntity oldSensor, removedSensor;
        CatalogTransportBlockEntity oldSource, removedSource;
        CompoundTag oldPanel, removedPanel;
        Optional<SensorReading> oldRaw, removedRaw;
        long rating;
        final Consumer<ServerTickEvent.Pre> producer;

        PhysicalFixture(GameTestHelper helper, boolean fluid) {
            this.helper = helper;
            this.level = helper.getLevel();
            this.fluid = fluid;
            this.f = new Fixture(level, fluid, new BlockPos(fluid ? 196004 : 192004, 200, fluid ? 196004 : 192004), false);
            this.cx = f.sensorPos.getX() >> 4;
            this.cz = f.sensorPos.getZ() >> 4;
            this.producer = this::produce;
        }

        void setup() {
            helper.assertTrue(!level.getForcedChunks().contains(ChunkPos.asLong(cx, cz)), "already forced");
            level.setChunkForced(cx, cz, true);
            forcedOwned = true;
            oldChunk = level.getChunk(cx, cz);
            f.setup();
            f.configure(3);
            oldSensor = f.sensor;
            oldSource = f.source;
            rating = f.reading().max();
            NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ServerTickEvent.Pre.class, producer);
            producerEnabled = true;
        }

        void produce(ServerTickEvent.Pre e) {
            if (e.getServer() != level.getServer() || !producerEnabled) return;
            LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
            if (chunk == null) return;
            BlockEntity be = chunk.getBlockEntities().get(f.sourcePos);
            if (be != f.source || f.source.isRemoved()) return;
            try {
                f.drainSink();
                if (fluid) f.source.fluidHandler(null).drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
                f.feed();
            } catch (RuntimeException ex) {
                helper.fail("producer: " + ex.getMessage());
            }
        }

        void clearInputs() {
            if (fluid) {
                f.source.fluidHandler(null).drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
            } else {
                for (int i = 0; i < f.source.itemHandler(null).getSlots(); i++) {
                    f.source.itemHandler(null).extractItem(i, Integer.MAX_VALUE, false);
                }
            }
            f.drainSink();
        }

        @Override
        public void close() {
            if (closed) return;
            closed = true;
            producerEnabled = false;
            NeoForge.EVENT_BUS.unregister(producer);
            try {
                f.removeOwn();
            } finally {
                if (forcedOwned) {
                    level.setChunkForced(cx, cz, false);
                    forcedOwned = false;
                }
            }
        }
    }

    private static void runPhysical(GameTestHelper helper, boolean fluid) {
        PhysicalFixture p = new PhysicalFixture(helper, fluid);
        registerCleanup(helper, p::close);
        try {
            p.setup();
        } catch (RuntimeException | Error e) {
            p.close();
            throw e;
        }
        helper.startSequence().thenWaitUntil(() -> {
            positive(p.f.sensor, p.rating);
            for (int v : p.f.sensor.sensorState().averagingValues()) {
                require(v > 0, "ring");
            }
        })
          .thenExecute(() -> {
              p.producerEnabled = false;
              shellRoundTrip(p);
              p.clearInputs();
              p.level.getChunkSource().save(true);
              p.level.setChunkForced(p.cx, p.cz, false);
              p.forcedOwned = false;
          })
          .thenWaitUntil(() -> {
              require(p.level.getChunkSource().getChunkNow(p.cx, p.cz) == null, "chunk unloaded");
              require(p.oldSensor.isRemoved(), "old sensor removed");
              require(p.oldSource.isRemoved(), "old source removed");
          })
          .thenExecute(() -> {
              p.oldPanel = panel(p.oldSensor);
              p.oldRaw = p.oldSensor.sensorReading();
          })
          .thenIdle(30)
          .thenExecute(() -> {
              require(p.level.getChunkSource().getChunkNow(p.cx, p.cz) == null, "chunk still null");
              assertFrozen(p.oldSensor, p.oldPanel, p.oldRaw);
              p.level.setChunkForced(p.cx, p.cz, true);
              p.forcedOwned = true;
              LevelChunk reloaded = p.level.getChunk(p.cx, p.cz);
              require(reloaded != p.oldChunk, "reloaded chunk is new");
              p.f.sensor = (MachineBlockEntity) reloaded.getBlockEntities().get(p.f.sensorPos);
              p.f.source = (CatalogTransportBlockEntity) reloaded.getBlockEntities().get(p.f.sourcePos);
              require(p.f.sensor != null && p.f.sensor != p.oldSensor, "new sensor instance");
              require(p.f.source != null && p.f.source != p.oldSource, "new source instance");
              require(p.f.sensor.sensorReading().isEmpty(), "new sensor reading empty");
              require(panel(p.f.sensor).equals(p.oldPanel), "panel preserved on rebuild");
              if (!fluid) {
                  require(p.f.source.itemPipeRuntime().state().snapshot()
                          .equals(p.oldSource.itemPipeRuntime().state().snapshot()), "item snapshot preserved");
                  require(p.f.reading().value() == 0, "reading zero on rebuild");
              } else {
                  require(p.f.source.fluidPipeProgressReading()
                          .equals(p.oldSource.fluidPipeProgressReading()), "fluid progress preserved");
              }
          })
          .thenWaitUntil(() -> assertReading(p.f.sensor, 0, p.rating, "idle rebuilt"))
          .thenExecute(() -> p.producerEnabled = true)
          .thenWaitUntil(() -> positive(p.f.sensor, p.rating))
          .thenExecute(() -> {
              assertFrozen(p.oldSensor, p.oldPanel, p.oldRaw);
              assertInert(p.oldSource, fluid);
              p.removedSensor = p.f.sensor;
              p.level.setBlock(p.f.sensorPos, Blocks.AIR.defaultBlockState(), 3);
              p.removedPanel = panel(p.removedSensor);
              p.removedRaw = p.removedSensor.sensorReading();
              p.level.setBlock(p.f.sensorPos,
                      block("machine/sensor/31018").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), 3);
              p.f.sensor = (MachineBlockEntity) p.level.getBlockEntity(p.f.sensorPos);
              require(p.f.sensor != null && p.f.sensor != p.removedSensor, "fresh sensor placed");
              p.f.configure(1);
          })
          .thenWaitUntil(() -> positive(p.f.sensor, p.rating))
          .thenExecute(() -> {
              assertFrozen(p.removedSensor, p.removedPanel, p.removedRaw);
              p.producerEnabled = false;
              p.clearInputs();
              p.removedSource = p.f.source;
              p.level.setBlock(p.f.sourcePos, Blocks.AIR.defaultBlockState(), 3);
              require(p.removedSource.isRemoved(), "removed source is removed");
          })
          .thenWaitUntil(() -> assertReading(p.f.sensor, 0, 0, "source absent"))
          .thenExecute(() -> {
              p.level.setBlock(p.f.sourcePos,
                      block(fluid ? "transport/fluid_pipe/26125" : "transport/item_pipe/25003"), 3);
              p.f.source = (CatalogTransportBlockEntity) p.level.getBlockEntity(p.f.sourcePos);
              require(p.f.source != null && p.f.source != p.removedSource, "fresh source placed");
              require(p.f.reading().value() == 0 && p.f.reading().max() == p.rating, "fresh source empty");
          })
          .thenWaitUntil(() -> assertReading(p.f.sensor, 0, p.rating, "new empty"))
          .thenExecute(() -> p.producerEnabled = true)
          .thenWaitUntil(() -> positive(p.f.sensor, p.rating))
          .thenExecute(() -> {
              assertFrozen(p.oldSensor, p.oldPanel, p.oldRaw);
              assertFrozen(p.removedSensor, p.removedPanel, p.removedRaw);
              assertInert(p.oldSource, fluid);
              assertInert(p.removedSource, fluid);
          })
          .thenSucceed();
    }

    private static void shellRoundTrip(PhysicalFixture p) {
        var source = p.f.source;
        require(p.f.reading().value() > 0, "real route");
        CompoundTag tag = source.saveWithFullMetadata(p.level.registryAccess());
        CatalogTransportBlockEntity shell = (CatalogTransportBlockEntity) ((EntityBlock) source.getBlockState().getBlock())
                .newBlockEntity(p.f.sourcePos, source.getBlockState());
        require(shell != null, "shell block entity created");
        shell.loadWithComponents(tag, p.level.registryAccess());
        if (p.fluid) {
            require(shell.fluidPipeProgressReading().equals(source.fluidPipeProgressReading()), "fluid progress reading survives shell round trip");
        } else {
            var snapshot = source.itemPipeRuntime().state().snapshot();
            require(shell.itemPipeRuntime().state().snapshot().equals(snapshot), "item runtime snapshot survives shell round trip");
        }
        if (!p.fluid) {
            long now = p.level.getGameTime();
            require(shell.itemPipeProgressReading(now).equals(source.itemPipeProgressReading(now)), "progress reading at now survives shell round trip");
            require(shell.itemPipeProgressReading(now + 20).orElseThrow().value() == 0, "detached shell does not tick");
        }
        if (!p.fluid) {
            var snapshot = source.itemPipeRuntime().state().snapshot();
            require(shell.itemPipeRuntime().state().snapshot().equals(snapshot), "item runtime snapshot untouched after reads");
        }

        MachineBlockEntity shellSensor = (MachineBlockEntity) ((EntityBlock) p.f.sensor.getBlockState().getBlock())
                .newBlockEntity(p.f.sensorPos, p.f.sensor.getBlockState());
        require(shellSensor != null, "shell sensor block entity created");
        shellSensor.loadWithComponents(p.f.sensor.saveWithFullMetadata(p.level.registryAccess()), p.level.registryAccess());
        require(panel(shellSensor).equals(panel(p.f.sensor)), "sensor panel survives shell round trip");
        require(shellSensor.sensorReading().isEmpty(), "detached shell sensor does not tick");
    }

    private static void assertInert(CatalogTransportBlockEntity source, boolean fluid) {
        require(source.isRemoved(), "inert source is removed");
        if (fluid) {
            require(source.fluidHandler(null).fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE) == 0, "inert fluid handler rejects executed fill");
        } else {
            require(source.itemHandler(null).insertItem(0, new ItemStack(Items.STONE, 1), false).getCount() == 1, "inert item handler rejects executed insert");
        }
    }

    private static void positive(MachineBlockEntity sensor, long rating) {
        Optional<SensorReading> r = sensor.sensorReading();
        require(r.isPresent(), "sensor reading present");
        require(r.get().value() > 0, "sensor reading positive");
        require(r.get().max() == rating, "sensor reading at rating");
    }

    private static void removalFlush(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos sourcePos = helper.absolutePos(new BlockPos(2, 2, 2));
        BlockPos targetPos = sourcePos.east();
        boolean[] placed = {false};
        boolean[] closed = {false};
        Runnable cleanup = () -> {
            if (closed[0]) return;
            closed[0] = true;
            if (placed[0]) {
                level.setBlock(sourcePos, Blocks.AIR.defaultBlockState(), 3);
                level.setBlock(targetPos, Blocks.AIR.defaultBlockState(), 3);
            }
        };
        registerCleanup(helper, cleanup);
        try {
            require(level.getBlockState(sourcePos).isAir(), "removal flush assertion");
            require(level.getBlockState(targetPos).isAir(), "removal flush assertion");
            placed[0] = true;
            level.setBlock(sourcePos, block("transport/fluid_pipe/26120"), 3);
            level.setBlock(targetPos, block("transport/fluid_pipe/26120"), 3);
            var source = (CatalogTransportBlockEntity) level.getBlockEntity(sourcePos);
            var target = (CatalogTransportBlockEntity) level.getBlockEntity(targetPos);
            long capacity = source.fluidPipeRuntime().definition().capacity();
            require(capacity > 100 && capacity <= Integer.MAX_VALUE, "removal flush assertion");
            int amount = (int) Math.min(1000L, capacity);
            require(source.fluidHandler(null).fill(new FluidStack(Fluids.WATER, amount), FluidAction.EXECUTE) == amount, "removal flush assertion");
            require(target.fluidHandler(null).fill(new FluidStack(Fluids.WATER, (int) capacity - 100), FluidAction.EXECUTE) == capacity - 100, "removal flush assertion");
            long before = source.fluidPipeRuntime().progressReading().value();
            long targetBefore = target.fluidPipeRuntime().storedAmount(0);
            level.setBlock(sourcePos, Blocks.AIR.defaultBlockState(), 3);
            require(source.isRemoved(), "removal flush assertion");
            require(source.fluidPipeRuntime().progressReading().value() - before == 100, "removal flush assertion");
            require(target.fluidPipeRuntime().storedAmount(0) - targetBefore == 100, "removal flush assertion");
            require(source.fluidPipeRuntime().storedAmount(0) == 0, "removal flush assertion");
            assertInert(source, true);
            helper.succeed();
        } catch (RuntimeException | Error e) {
            cleanup.run();
            throw e;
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

    private static void require(boolean condition, String message) {
            if (!condition) {
                throw new GameTestAssertException(message);
            }
        }

    private static net.minecraft.nbt.CompoundTag panel(MachineBlockEntity sensor) {
            return SensorPanelCodec.save(sensor.sensorState(), sensor.sensorFrontFacing(), sensor.sensorInputFacing());
        }

    private static void assertFrozen(MachineBlockEntity sensor,
                                         CompoundTag expectedPanel,
                                         Optional<SensorReading> expectedRaw) {
            require(sensor.isRemoved(), "frozen sensor should be removed");
            require(panel(sensor).equals(expectedPanel), "frozen sensor panel must not change");
            require(sensor.sensorReading().equals(expectedRaw), "frozen sensor reading must not change");
        }

    private static BlockState block(String path) {
            ResourceLocation id = ResourceLocation.parse("gt6modern:" + path);
            Block block = BuiltInRegistries.BLOCK.get(id);
            if (block == Blocks.AIR) {
                throw new GameTestAssertException("Missing block registered at " + id);
            }
            return block.defaultBlockState();
        }
}
