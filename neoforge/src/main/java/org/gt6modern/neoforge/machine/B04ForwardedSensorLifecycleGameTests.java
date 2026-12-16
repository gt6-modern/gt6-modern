// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import org.gt6modern.neoforge.gametest.GameTestAssertions;
import java.lang.reflect.Field;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.Container;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.portal.PortalEndpoint;
import org.gt6modern.core.machine.portal.PortalSide;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.rule.RuleMaterialProfiles;
import org.gt6modern.neoforge.item.MaterialFormStacks;

import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.require;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.placeMachine;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.blockFor;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.registerCleanup;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.assertNoUnknownTicket;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04ForwardedSensorLifecycleGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_forwarded_sensor_lifecycle";

    static final class Remote {
        final GameTestHelper helper;
        final ServerLevel level;
        final BlockPos sensorPos;
        final BlockPos relayPos;
        final BlockPos sourcePos;
        final ChunkPos ownerChunk;
        final ChunkPos relayChunk;
        final ChunkPos sourceChunk;
        final int sensorId;
        final int relayId;
        final boolean ticking;
        final TicketType<ChunkPos> ticket;
        final Set<ChunkPos> ownedChunks = new HashSet<>();
        final Set<BlockPos> ownedBlocks = new HashSet<>();
        MachineBlockEntity sensor;
        MachineBlockEntity relay;
        BlockEntity source;
        LevelChunk initialChunk;
        boolean closed;

        Remote(GameTestHelper helper, BlockPos sensorPos, BlockPos relayPos, BlockPos sourcePos,
        int sensorId, int relayId, boolean ticking) {
            this.helper = helper;
            this.level = helper.getLevel();
            this.sensorPos = sensorPos;
            this.relayPos = relayPos;
            this.sourcePos = sourcePos;
            this.ownerChunk = new ChunkPos(sensorPos);
            this.relayChunk = new ChunkPos(relayPos);
            this.sourceChunk = new ChunkPos(sourcePos);
            this.sensorId = sensorId;
            this.relayId = relayId;
            this.ticking = ticking;
            this.ticket = TicketType.create("b04_sensor_" + sensorPos.asLong(),
            Comparator.comparingLong(ChunkPos::toLong));
        }
        void add(ChunkPos chunk) { if (!ownedChunks.add(chunk)) return; if (ticking) { level.setChunkForced(chunk.x,chunk.z,true); } else { level.getChunkSource().addRegionTicket(ticket,chunk,0,chunk); } level.getChunk(chunk.x,chunk.z); }
        void drop(ChunkPos chunk) { if (!ownedChunks.remove(chunk)) return; if (ticking) { level.setChunkForced(chunk.x,chunk.z,false); } else { level.getChunkSource().removeRegionTicket(ticket,chunk,0,chunk); } }
        void put(BlockPos pos, BlockState state) {
            add(new ChunkPos(pos));
            if (!ownedBlocks.contains(pos)) {
                require(level.getBlockState(pos).isAir(), "expected air at " + pos);
                ownedBlocks.add(pos);
            }
            level.setBlock(pos, state, 3);
        }

        void putSource(BlockState state) {
            put(sourcePos, state);
            source = level.getBlockEntity(sourcePos);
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
                ownedBlocks.add(sensorPos);
                ownedBlocks.add(relayPos);
                sensor = placeMachine(level, sensorPos, sensorId);
                relay = placeMachine(level, relayPos, relayId);
                putSource(Blocks.BARREL.defaultBlockState());
                require(source instanceof BarrelBlockEntity, "source not barrel");
                ((Container) source).setItem(0, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 1));
                source.setChanged();
                relay.extender().setFront(Direction.EAST);
                relay.extender().setSecond(Direction.DOWN);
                while (sensor.sensorState().mode() != SensorMode.FULL) {
                    sensor.sensorState().cycleMode();
                }
                sensor.sensorState().setSetPoint(17);
                sensor.sensorState().setAveragingLength(3);
                if (!sensor.sensorState().hexadecimal()) {
                    sensor.sensorState().toggleHexadecimal();
                }
                sensor.setSensorFacings(Direction.SOUTH, Direction.EAST);
                sensor.sensorPanelChanged(false);
            } catch (RuntimeException | Error e) {
                close();
                throw e;
            }
        }
        public void close() {
            if (closed) return;
            closed = true;
            try {
                if (sensor != null) {
                    sensor.observeChangedForTest(null);
                }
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
    private static SensorRuntime runtime(MachineBlockEntity sensor) {
        try {
            Field f = MachineBlockEntity.class.getDeclaredField("sensor");
            f.setAccessible(true);
            return (SensorRuntime) f.get(sensor);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static CompoundTag panel(MachineBlockEntity sensor) {
        return SensorPanelCodec.save(sensor.sensorState(), sensor.sensorFrontFacing(), sensor.sensorInputFacing());
    }

    private static void expect(MachineBlockEntity sensor, long value, long max) {
        SensorReading r = sensor.sensorReading().orElseThrow(
        () -> new GameTestAssertException("awaiting sensor"));
        require(r.value() == value, "sensor value " + r.value() + " != " + value);
        require(r.max() == max, "sensor max " + r.max() + " != " + max);
    }

    private static void setMode(MachineBlockEntity sensor, SensorMode mode) {
        var state = sensor.sensorState();
        for (int i = 0; i < SensorMode.values().length && state.mode() != mode; i++) {
            state.cycleMode();
        }
        require(state.mode() == mode, "mode did not reach " + mode);
    }

    private static long copperWeight(int count) {
        return (long) (RuleMaterialProfiles.require(MaterialId.gt6Modern("copper"))
        .weight(new MaterialAmount(MaterialAmount.UNITS_PER_WHOLE)) * count);
    }
    // Controlled call on the actual host runtime, not a natural MachineBlockEntity tick.
    // Attachment queries are outside this measurement-layer no-load evidence.
    private static boolean controlledTick(MachineBlockEntity sensor) {
        SensorRuntime r = runtime(sensor);
        r.tick(sensor.getLevel(), sensor.getBlockPos(), sensor.sensorInputFacing());
        return r.sampledThisTick();
    }
    private record FrozenSensor(MachineBlockEntity sensor, CompoundTag savedPanel, Optional<SensorReading> raw, int[] counter, int count) {

        static FrozenSensor capture(MachineBlockEntity sensor, int[] counter) {
            return new FrozenSensor(sensor, panel(sensor), sensor.sensorReading(), counter, counter[0]);
        }

        void check() {
            require(sensor.isRemoved(), "sensor must be removed");
            require(savedPanel.equals(panel(sensor)), "panel changed");
            require(raw.equals(sensor.sensorReading()), "raw changed");
            require(counter[0] == count, "removed sensor sampled");
        }
    }
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public void forwardedRelayAndFilterMaskKeepEnvironmentCoordinates(GameTestHelper helper) {
        int[] ids = {30255, 30755, 30256};
        for (int i = 0; i < ids.length; i++) {
            BlockPos sensorPos = new BlockPos(484004, 200, 484004 + i * 160);
            BlockPos relayPos = sensorPos.east(1);
            BlockPos sourcePos = sensorPos.east(2);

            Remote f = new Remote(helper, sensorPos, relayPos, sourcePos,
            31000, 30255, false);
            f.setup();

            // Replace source with the fixture blocker
            f.putSource(blockFor(ids[i]));
            MachineBlockEntity blocker = (MachineBlockEntity) f.source;

            if (blocker.extender() != null) {
                blocker.extender().setFront(Direction.EAST);
                blocker.extender().setSecond(Direction.DOWN);
            }

            // Third cell (source.east): real ToolMold
            BlockPos thirdPos = sourcePos.east(1);
            f.put(thirdPos, blockFor(1755));
            ToolMoldBlockEntity mold = (ToolMoldBlockEntity) f.level
            .getBlockEntity(thirdPos);
            require(mold != null, "ToolMold BE missing at " + thirdPos);

            // Read actual temp via temperature helper directly at third cell
            SensorReading realThirdTemp = SensorEnvironmentMeasurements.temperature(
            f.level, thirdPos,
            f.level.getBlockState(thirdPos),
            mold);
            require(realThirdTemp.max() > 0 && realThirdTemp.value() != 773,
            "ToolMold temperature unexpected: " + realThirdTemp);

            SensorReading maskedProvider = SensorEnvironmentMeasurements.temperature(f.level, thirdPos, mold.getBlockState(), null);
            require(maskedProvider.max() == 0, "explicit null BE must not re-fetch live temperature provider");

            // Source.north: LAVA in same chunk → second cell ambient 773,
            // third provider retains its own temperature.
            BlockPos lavaPos = sourcePos.north(1);
            f.put(lavaPos, Blocks.LAVA.defaultBlockState());

            // --- Resolve target through the real MultiBlockExtender path ---
            ExtenderTargetResolver.Target target = ExtenderTargetResolver.sensorTarget(
            f.relay, Direction.WEST);
            require(target != null, "sensorTarget null");
            require(target.pos().equals(sourcePos),
            "target.pos " + target.pos() + " != sourcePos " + sourcePos);
            require(target.state() == blocker.getBlockState(),
            "target.state mismatch");
            require(target.blockEntity() == null,
            "target.BE should be null, was " + target.blockEntity());
            require(target.face() == Direction.WEST,
            "target.face " + target.face());
            require(target.level() == f.level, "target.level mismatch");

            // Context temperature: five-field read yields 773 / 0
            SensorReading ctxTemp = SensorEnvironmentMeasurements.temperature(
            target.level(), target.pos(), target.state(),
            target.blockEntity() == null ? null : target.blockEntity());
            require(ctxTemp.equals(new SensorReading(773L, 0L)),
            "ctxTemp != (773,0), was " + ctxTemp);

            // Controlled tick with the real thermometer
            boolean sampled = controlledTick(f.sensor);
            expect(f.sensor, 773L, 0L);

            // progressTarget must be null and progress measure ZERO
            ExtenderTargetResolver.Target progressTarget = ExtenderTargetResolver.progressTarget(
            f.relay, Direction.WEST);
            require(progressTarget == null, "progressTarget should be null");
            SensorReading progress = presentProgressReading(SensorProgressMeasurements.measure(
            SensorMeasurementKind.PROGRESSMETER, f.level, sensorPos, Direction.EAST));
            require(progress.equals(SensorReading.ZERO), "progress not ZERO");

            // --- Replace third cell with BARREL filled with copper 7 ---
            f.put(thirdPos, Blocks.BARREL.defaultBlockState());
            // Fill container
            Container container = (Container) f.level.getBlockEntity(thirdPos);
            require(container != null, "container BE missing at " + thirdPos);
            container.setItem(0, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 7));
            require(container.getItem(0).getCount() == 7,
            "container slot 0 count != 7");

            // Re-resolve: BE still null (opaque, non-provider)
            ExtenderTargetResolver.Target target2 = ExtenderTargetResolver.sensorTarget(
            f.relay, Direction.WEST);
            require(target2 != null, "second sensorTarget null");
            require(target2.blockEntity() == null,
            "second target.BE should be null");
            require(target2.pos().equals(sourcePos), "second target.pos mismatch");

            // items/fluids not reachable through this opaque target
            require(ExtenderTargetResolver.items(target2) == null,
            "items(target) should be null");
            require(ExtenderTargetResolver.fluids(target2) == null,
            "fluids(target) should be null");

            // Weight measure: 0 count / 65535 cap
            SensorReading weight = SensorWeightMeasurements.measure(
            SensorMeasurementKind.WEIGHTOMETER_MEDIUM, f.level, sensorPos, Direction.EAST);
            require(weight.equals(new SensorReading(0, 65535)),
            "weight != (0,65535), was " + weight);

            // Flow / pressure ZERO
            SensorReading flow = SensorTransportMeasurements.measure(
            SensorMeasurementKind.ELECTROMETER, f.level, sensorPos, Direction.EAST);
            require(flow.equals(SensorReading.ZERO), "flow not ZERO");

            SensorReading pressure = SensorPressureMeasurements.measure(
            SensorMeasurementKind.GIBBLOMETER, f.level, sensorPos, Direction.EAST);
            require(pressure.equals(SensorReading.ZERO), "pressure not ZERO");

            // --- Prove itemometer does not revive: replace sensor with 31004 ---
            f.sensor = placeMachine(f.level, sensorPos, 31004);
            f.sensor.setSensorFacings(Direction.SOUTH, Direction.EAST);

            controlledTick(f.sensor);
            expect(f.sensor, 0L, 0L);

            // Fixture-owned cleanup
            f.close();
        }

        helper.succeed();
    }
    private static Remote unavailableFixture(GameTestHelper helper, int sensorId, int row, boolean relayMissing) {
        BlockPos sensorPos = relayMissing ? new BlockPos(488335, 200, 488336 + row * 160) : new BlockPos(488008, 200, 488016 + row * 160);
        BlockPos relayPos = sensorPos.east();
        BlockPos sourcePos = relayPos.north();
        Remote f = new Remote(helper, sensorPos, relayPos, sourcePos, sensorId, 30255, false);
        f.setup();
        f.relay.extender().setFront(Direction.NORTH);
        if (relayMissing) {
            require(!f.ownerChunk.equals(f.relayChunk) && !f.ownerChunk.equals(f.sourceChunk) && !f.relayChunk.equals(f.sourceChunk), "three chunks");
        } else {
            require(f.ownerChunk.equals(f.relayChunk) && !f.ownerChunk.equals(f.sourceChunk), "corner source-only chunks");
        }
        switch (sensorId) {
            case 31002 -> f.putSource(Blocks.GLOWSTONE.defaultBlockState());
            case 31000 -> f.putSource(blockFor(1755));
            case 31015 -> f.putSource(BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:transport/electric_cable/28066")).defaultBlockState());
            case 31001 -> {
                f.putSource(BuiltInRegistries.BLOCK.get(ResourceLocation.parse("gt6modern:transport/fluid_pipe/26604")).defaultBlockState());
                IFluidHandler h = f.level.getCapability(Capabilities.FluidHandler.BLOCK, f.sourcePos, Direction.UP);
                require(h != null, "fluid handler");
                require(h.fill(new FluidStack(Fluids.WATER, 24000), IFluidHandler.FluidAction.EXECUTE) == 24000, "fill");
            }
            case 31011 -> {}
            default -> throw new AssertionError("sensor " + sensorId);
        }
        return f;
    }
    private static void seed(Remote f) {
        if (f.sensorId == 31001) f.sensor.commitSensorPressurePost();
        else if (f.sensorId == 31015) f.sensor.commitSensorTransportPost();
        else require(controlledTick(f.sensor), "seed must sample");
        if (f.sensorId == 31011) expect(f.sensor, copperWeight(1), 65535);
        else if (f.sensorId == 31001) expect(f.sensor, 24, 24000000);
        else if (f.sensorId == 31015) require(f.sensor.sensorReading().orElseThrow().max() > 0 && f.sensor.sensorReading().orElseThrow().value() == 0, "idle EU with nonzero capacity");
        else if (f.sensorId == 31002) expect(f.sensor, f.level.getMaxLocalRawBrightness(f.sourcePos), 15);
        else if (f.sensorId == 31000) { SensorReading expected = SensorEnvironmentMeasurements.temperature(f.level, f.sourcePos, f.source.getBlockState(), f.source); expect(f.sensor, expected.value(), expected.max()); }
    }
    private static void assertAbsent(Remote f, ChunkPos missing, boolean relayMissing) {
        require(f.level.getChunkSource().getChunkNow(missing.x, missing.z) == null, "missing still non-FULL");
        assertNoUnknownTicket(f.level, missing);
        LevelChunk owner = f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z);
        require(owner != null && owner.getBlockEntities().get(f.sensorPos) == f.sensor, "live owner");
        require(!f.sensor.isRemoved() && !f.relay.isRemoved(), "retained hosts");
        if (f.source != null) require(!f.source.isRemoved(), "retained source");
        require(ExtenderTargetResolver.sensorTarget(f.level, f.relayPos, Direction.WEST) == null, "unavailable context");
        if (relayMissing) {
            require(ExtenderTargetResolver.sensorTarget(f.relay, Direction.WEST) == null, "held relay unavailable");
        } else {
            LevelChunk relay = f.level.getChunkSource().getChunkNow(f.relayChunk.x, f.relayChunk.z);
            require(relay != null && relay.getBlockEntities().get(f.relayPos) == f.relay, "live relay");
        }
    }
    // Forty-five natural server observation steps call the real runtime for normal-tick kinds.
    // Flow/pressure are committed by natural Post events after the one explicit registration.
    private static void observeUnavailable(Remote f, SensorReading raw, CompoundTag savedPanel) {
        int id = f.sensorId;
        if (id == 31000 || id == 31002) {
            require(!controlledTick(f.sensor), "unavailable environment skipped");
            require(f.sensor.sensorReading().orElseThrow().equals(raw), "raw frozen");
            require(panel(f.sensor).equals(savedPanel), "panel/ring/output frozen");
        } else if (id == 31011) {
            require(controlledTick(f.sensor), "missing weight samples");
            expect(f.sensor, 0, 65535);
            require(f.sensor.sensorState().redstone() == 0, "weight FULL stays off");
        } else if (id == 31015 || id == 31001) {
            expect(f.sensor, 0, 0);
            require(f.sensor.sensorState().redstone() == 15, "flow/pressure FULL zero over zero remains on");
        }
    }
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 1000)
    public void forwardedSourceNonFullPolicies(GameTestHelper helper) {
        runUnavailable(helper, false);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 1000)
    public void forwardedRelayNonFullPolicies(GameTestHelper helper) {
        runUnavailable(helper, true);
    }

    private static void runUnavailable(GameTestHelper helper, boolean relayMissing) {
        int[] ids = {31015, 31001, 31011, 31000, 31002};
        Remote[] fs = new Remote[5];
        ChunkPos[] missing = new ChunkPos[5];
        CompoundTag[] frozenPanel = new CompoundTag[5];
        SensorReading[] frozenRaw = new SensorReading[5];
        int[][] dirty = new int[5][1];
        int[] observations = {0};
        long[] lastTick = {-1};
        int[] lastDirty = new int[5];
        int[] lastIndex = new int[5];
        for (int i = 0; i < ids.length; i++) {
            fs[i] = unavailableFixture(helper, ids[i], i, relayMissing);
            missing[i] = relayMissing ? fs[i].relayChunk : fs[i].sourceChunk;
        }

        helper.startSequence()
        .thenIdle(5)
        .thenWaitUntil(() -> {
            for (Remote f : fs) {
                seed(f);
                if (f.sensorId == 31002) {
                    expect(f.sensor, 15, 15);
                    require(f.sensor.sensorState().currentValue() == 15,
                    "full bright ring before missing target");
                }
            }
        })
        .thenExecute(() -> {
            for (int i = 0; i < fs.length; i++) {
                frozenPanel[i] = panel(fs[i].sensor);
                frozenRaw[i] = GameTestAssertions.present(fs[i].sensor.sensorReading(), "B04ForwardedSensorLifecycleGameTests.java:456: fs[i].sensor.sensorReading()");
                fs[i].drop(missing[i]);
            }
        })
        .thenWaitUntil(() -> {
            for (int i = 0; i < fs.length; i++) {
                assertAbsent(fs[i], missing[i], relayMissing);
            }
        })
        .thenExecute(() -> {
            for (int i=0;i<fs.length;i++) {
                if(i<2){
                    final int n=i;
                    require(fs[i].sensor.sensorPostStillValid(fs[i].level.getServer()), "post registration host invalid id=" + fs[i].sensorId);
                    fs[i].sensor.observeChangedForTest(()->dirty[n][0]++);
                    // FULL-only host: explicit fixture registration once; subsequent Post events are natural.
                    SensorPostTickEvents.register(fs[i].sensor);
                }
            }
        })
        .thenWaitUntil(() -> {
            for(int i=0;i<2;i++){
                assertAbsent(fs[i],missing[i],relayMissing);
                require(fs[i].sensor.sensorPostStillValid(fs[i].level.getServer()), "post host invalid while awaiting first commit id="+fs[i].sensorId);
                require(dirty[i][0]>0, "awaiting first natural Post id="+fs[i].sensorId+" raw="+fs[i].sensor.sensorReading());
                expect(fs[i].sensor,0,0);
            }
        })
        .thenExecuteFor(45, () -> {
            long now = helper.getLevel().getServer().getTickCount();
            if (lastTick[0] >= 0) {
                require(now > lastTick[0], "lifecycle invariant");
            }
            for (int i = 0; i < fs.length; i++) {
                assertAbsent(fs[i], missing[i], relayMissing);
                int before = fs[i].sensor.sensorState().averagingIndex();
                observeUnavailable(fs[i], frozenRaw[i], frozenPanel[i]);
                if (i == 2) {
                    require(fs[i].sensor.sensorState().averagingIndex() == (before + 1) % 3, "lifecycle invariant");
                }
                if (i < 2 && lastTick[0] >= 0) {
                    require(dirty[i][0] - lastDirty[i] == now - lastTick[0], "lifecycle invariant");
                    require(fs[i].sensor.sensorState().averagingIndex()
                    == Math.floorMod(lastIndex[i] + (int) (now - lastTick[0]), 3), "lifecycle invariant");
                }
                lastDirty[i] = dirty[i][0];
                lastIndex[i] = fs[i].sensor.sensorState().averagingIndex();
                assertAbsent(fs[i], missing[i], relayMissing);
            }
            lastTick[0] = now;
            observations[0]++;
        })
        .thenExecute(() -> require(observations[0] >= 45, "45 natural server observations"))
        .thenExecute(() -> {
            require(observations[0] >= 45, "...");
            for (int i = 0; i < fs.length; i++) {
                Remote f = fs[i];
                f.add(missing[i]);
                enableNaturalTicks(f);
                final int n = i;
                f.sensor.observeChangedForTest(() -> dirty[n][0]++);
            }
            lastTick[0] = -1;
        })
        .thenWaitUntil(() -> {
            for (Remote f : fs) {
                require(f.sensor.observedServerTicks() > 0, "natural block tick after recovery");

                SensorReading expected;
                switch (f.sensorId) {
                    case 31001 -> expected = SensorPressureMeasurements.measure(
                    SensorMeasurementKind.GIBBLOMETER, f.level, f.sensorPos, Direction.EAST);
                    case 31015 -> expected = SensorTransportMeasurements.measure(
                    SensorMeasurementKind.ELECTROMETER, f.level, f.sensorPos, Direction.EAST);
                    case 31011 -> expected = SensorWeightMeasurements.measure(
                    SensorMeasurementKind.WEIGHTOMETER_MEDIUM, f.level, f.sensorPos, Direction.EAST);
                    case 31000 -> expected = SensorEnvironmentMeasurements.temperature(
                    f.level, f.sourcePos, f.source.getBlockState(), f.source);
                    case 31002 -> expected = new SensorReading(
                    f.level.getMaxLocalRawBrightness(f.sourcePos), 15);
                    default -> throw new AssertionError("unknown sensorId: " + f.sensorId);
                }

                require(expected.max() > 0, "restored valid source");
                expect(f.sensor, expected.value(), expected.max());
            }
        })
        .thenExecuteFor(8, () -> {
            long now = helper.getLevel().getServer().getTickCount();
            for (int i = 0; i < fs.length; i++) {
                if (lastTick[0] >= 0) {
                    long delta = now - lastTick[0];
                    require(delta > 0, "lifecycle invariant");
                    require(dirty[i][0] - lastDirty[i] == delta, "one natural sample per tick");
                    require(fs[i].sensor.sensorState().averagingIndex()
                    == Math.floorMod(lastIndex[i] + (int) delta, 3), "one ring advance");
                }
                lastDirty[i] = dirty[i][0];
                lastIndex[i] = fs[i].sensor.sensorState().averagingIndex();
            }
            lastTick[0] = now;
        })
        .thenSucceed();
    }
    private static void enableNaturalTicks(Remote f) {
        registerCleanup(f.helper, () -> f.level.setChunkForced(f.ownerChunk.x, f.ownerChunk.z, false));
        f.level.setChunkForced(f.ownerChunk.x, f.ownerChunk.z, true);
    }
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 1000)
    public void forwardedExtenderWeightPhysicalReload(GameTestHelper helper) {
        runPhysical(helper, 30255, 484644);
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 1000)
    public void forwardedBridgeWeightPhysicalReload(GameTestHelper helper) {
        runPhysical(helper, 30755, 484804);
    }

    private static void runPhysical(GameTestHelper helper, int relayId, int x) {
        Remote f = new Remote(helper, new BlockPos(x, 200, 484644), new BlockPos(x + 1, 200, 484644), new BlockPos(x + 2, 200, 484644), 31011, relayId, true);
        f.setup();
        setMode(f.sensor, SensorMode.GREATER);
        f.sensor.sensorState().setSetPoint(0);
        f.sensor.sensorPanelChanged(false);
        require(f.ownerChunk.equals(f.relayChunk) && f.ownerChunk.equals(f.sourceChunk),
        "positions must share a chunk");
        MachineBlockEntity oldSensor = f.sensor, oldRelay = f.relay;
        BlockEntity oldSource = f.source;
        LevelChunk oldChunk = f.initialChunk;
        int[] oldDirty = {0}, liveDirty = {0};
        oldSensor.observeChangedForTest(() -> oldDirty[0]++);
        registerCleanup(helper, () -> oldSensor.observeChangedForTest(null));
        FrozenSensor[] frozen = {null};
        CompoundTag[] sourceNbt = {null}, relayNbt = {null};
        long[] lastTick = {-1};
        int[] lastDirty = {0}, lastIndex = {0};
        helper.startSequence().thenWaitUntil(() -> {
            expect(f.sensor, copperWeight(1), 65535);
            require(f.sensor.sensorState().redstone() == 15, "positive weight redstone");
            require(oldDirty[0]>=3,"three natural positive samples before save");require(f.sensor.sensorState().currentValue()==copperWeight(1),"positive full averaging ring before unload");

        })
        .thenExecute(() -> {
            f.level.getChunkSource().save(true);
            f.drop(f.ownerChunk);
        })
        .thenWaitUntil(() -> {
            require(
            f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z) == null,
            "owner non-FULL"
            );
            require(
            oldSensor.isRemoved() && oldRelay.isRemoved() && oldSource.isRemoved(),
            "all three physically removed"
            );
        })
        .thenExecute(() -> {
            frozen[0] = FrozenSensor.capture(oldSensor, oldDirty);
            sourceNbt[0] = oldSource.saveWithFullMetadata(f.level.registryAccess());
            relayNbt[0] = oldRelay.extender().save();
            require(
            ExtenderTargetResolver.sensorTarget(oldRelay, Direction.WEST) == null,
            "removed relay"
            );
        })
        .thenExecuteFor(30, () -> {
            frozen[0].check();
            require(
            oldSource.isRemoved() && oldRelay.isRemoved(),
            "still removed"
            );
            require(
            f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z) == null,
            "no early load"
            );
            assertNoUnknownTicket(f.level, f.ownerChunk);
            require(
            sourceNbt[0].equals(oldSource.saveWithFullMetadata(f.level.registryAccess())),
            "source frozen"
            );
            require(
            relayNbt[0].equals(oldRelay.extender().save()),
            "relay frozen"
            );
        })
        .thenExecute(() -> {
            f.add(f.ownerChunk);
            LevelChunk chunk = f.level.getChunkSource().getChunkNow(f.ownerChunk.x, f.ownerChunk.z);
            require(chunk != null && chunk != oldChunk, "fresh chunk");
            f.sensor = (MachineBlockEntity) chunk.getBlockEntities().get(f.sensorPos);
            f.relay = (MachineBlockEntity) chunk.getBlockEntities().get(f.relayPos);
            f.source = chunk.getBlockEntities().get(f.sourcePos);
            require(f.sensor != oldSensor && f.relay != oldRelay && f.source != oldSource, "three new identities");
            require(!f.sensor.isRemoved() && !f.relay.isRemoved() && !f.source.isRemoved(), "fresh hosts");
            require(panel(f.sensor).equals(frozen[0].savedPanel()), "persisted last panel/ring");
            require(f.relay.extender().save().equals(relayNbt[0]), "persisted relay");
            require(f.relay.extender().front() == Direction.EAST && f.relay.extender().second() == Direction.DOWN, "persisted two facings");
            require(f.source.saveWithFullMetadata(f.level.registryAccess()).equals(sourceNbt[0]), "persisted inventory");
            require(f.sensor.sensorReading().isEmpty(), "ephemeral raw before natural sample");
            f.sensor.observeChangedForTest(() -> liveDirty[0]++);
        })
        .thenWaitUntil(() -> {
            expect(f.sensor, copperWeight(1), 65535);
            require(f.sensor.sensorState().redstone() == 15, "recovered weight output");
        })
        .thenExecuteFor(8, () -> {
            long now = f.level.getServer().getTickCount();
            if (lastTick[0] >= 0) {
                long delta = now - lastTick[0];
                require(delta > 0, "tick advances");
                require(liveDirty[0] - lastDirty[0] == delta, "one natural sample after reconstruction");
                require(f.sensor.sensorState().averagingIndex() == Math.floorMod(lastIndex[0] + (int) delta, 3), "one ring advance after reconstruction");
            }
            lastTick[0] = now;
            lastDirty[0] = liveDirty[0];
            lastIndex[0] = f.sensor.sensorState().averagingIndex();
            frozen[0].check();
            require(ExtenderTargetResolver.sensorTarget(oldRelay, Direction.WEST) == null, "old relay inert");
            require(SensorWeightMeasurements.measure(SensorMeasurementKind.WEIGHTOMETER_MEDIUM, f.level, f.sensorPos, Direction.EAST).equals(new SensorReading(copperWeight(1), 65535)), "new identity measurement");
        }).thenSucceed();
    }
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 1000)
    public void directEnvironmentNonFullSkipsAndNaturallyResumes(GameTestHelper helper) {
        int[] ids = {31002, 31000};
        Remote[] fs = new Remote[2];
        CompoundTag[] saved = new CompoundTag[2];
        SensorReading[] raw = new SensorReading[2];
        int[] observations = {0};
        int[][] dirty = new int[2][1];
        long[] lastTick = {-1};
        int[] lastDirty = new int[2], lastIndex = new int[2];
        for (int i = 0; i < 2; i++) {
            BlockPos p = new BlockPos(488655, 200, 488640 + i * 160);
            Remote f = new Remote(helper, p, p.east(), p.east(2), ids[i], 30255, false);
            fs[i] = f;
            f.setup();
            f.put(f.relayPos, i == 0 ? Blocks.GLOWSTONE.defaultBlockState() : blockFor(1755));
            setMode(f.sensor, SensorMode.GREATER);
            f.sensor.sensorState().setSetPoint(0);
            require(!f.ownerChunk.equals(f.relayChunk), "direct neighbour crosses chunk");
        }
        helper.startSequence().thenIdle(5).thenWaitUntil(() -> {
            for (int i = 0; i < 2; i++) require(controlledTick(fs[i].sensor), "loaded direct samples");
            expect(fs[0].sensor, 15, 15);
            require(GameTestAssertions.present(fs[1].sensor.sensorReading(), "B04ForwardedSensorLifecycleGameTests.java:700: fs[1].sensor.sensorReading()").value() > 0, "direct thermometer nonzero");
        })
        .thenExecute(() -> {
            for (int i = 0; i < 2; i++) {
                Remote f = fs[i];
                for (int n = 0; n < 3; n++) {
                    controlledTick(f.sensor);
                }
                saved[i] = panel(f.sensor);
                raw[i] = GameTestAssertions.present(f.sensor.sensorReading(), "B04ForwardedSensorLifecycleGameTests.java:709: f.sensor.sensorReading()");
                require(f.sensor.sensorState().redstone() == 15, "nonzero preserved signal");
                f.drop(f.relayChunk);
            }
        }).thenWaitUntil(() -> {
            for (Remote f : fs) {
                require(f.level.getChunkSource().getChunkNow(f.relayChunk.x, f.relayChunk.z) == null, "direct neighbour non-FULL");
            }
        }).thenExecuteFor(45, () -> {
            for (int i = 0; i < 2; i++) {
                Remote f = fs[i];
                require(f.level.getChunkSource().getChunkNow(f.relayChunk.x, f.relayChunk.z) == null, "stays absent before sample");
                assertNoUnknownTicket(f.level, f.relayChunk);
                require(!controlledTick(f.sensor), "direct unavailable skip");
                require(raw[i].equals(f.sensor.sensorReading().orElseThrow()), "raw frozen");
                require(saved[i].equals(panel(f.sensor)), "ring/panel/output frozen");
                require(f.level.getChunkSource().getChunkNow(f.relayChunk.x, f.relayChunk.z) == null, "still absent after runtime");
            }
            observations[0]++;
        })
        .thenExecute(() -> {
            require(observations[0] >= 45, "45 observations");
            for (int i = 0; i < 2; i++) {
                Remote f = fs[i];
                f.add(f.relayChunk);
                final int n = i;
                f.sensor.observeChangedForTest(() -> dirty[n][0]++);
                enableNaturalTicks(f);
            }
        })
        .thenWaitUntil(() -> {
            for (int i = 0; i < 2; i++) {
                require(dirty[i][0] > 0, "natural host resumed");
                require(fs[i].sensor.observedServerTicks() > 0, "real block ticks");
                require(raw[i].equals(GameTestAssertions.present(fs[i].sensor.sensorReading(), "B04ForwardedSensorLifecycleGameTests.java:743: fs[i].sensor.sensorReading()")), "live direct source read");
            }
        })
        .thenExecuteFor(8, () -> {
            long now = helper.getLevel().getServer().getTickCount();
            for (int i = 0; i < 2; i++) {
                if (lastTick[0] >= 0) {
                    long delta = now - lastTick[0];
                    require(delta > 0, "tick advance");
                    require(dirty[i][0] - lastDirty[i] == delta, "one natural sample");
                    require(fs[i].sensor.sensorState().averagingIndex() == Math.floorMod(lastIndex[i] + (int) delta, 3), "one ring advance");
                }
                lastDirty[i] = dirty[i][0];
                lastIndex[i] = fs[i].sensor.sensorState().averagingIndex();
            }
            lastTick[0] = now;
        })
        .thenSucceed();
    }
    @GameTest(template=TEMPLATE, batch=BATCH, timeoutTicks=100)
    public void forwardedReplacementAndSelfLoopUseLiveIdentity(GameTestHelper helper){
        BlockPos p = new BlockPos(484324, 200, 484644);
        Remote f = new Remote(helper, p, p.east(), p.east(2), 31011, 30255, false);
        f.setup();
        require(controlledTick(f.sensor), "initial sample");
        expect(f.sensor, copperWeight(1), 65535);
        BlockEntity oldSource = f.source;
        MachineBlockEntity oldRelay = f.relay;
        f.putSource(Blocks.AIR.defaultBlockState());
        require(oldSource.isRemoved(), "source removed");
        require(controlledTick(f.sensor), "missing weight sampled");
        expect(f.sensor, 0, 65535);
        f.putSource(Blocks.BARREL.defaultBlockState());
        ((Container) f.source).setItem(0, MaterialFormStacks.create(MaterialId.gt6Modern("copper"), "ingot", 3));
        require(f.source != oldSource, "new source identity");
        require(controlledTick(f.sensor), "replacement sample");
        expect(f.sensor, copperWeight(3), 65535);
        oldSource.clearRemoved();
        try {
            ExtenderTargetResolver.Target live = ExtenderTargetResolver.sensorTarget(f.relay, Direction.WEST);
            require(live != null && live.blockEntity() == f.source && live.blockEntity() != oldSource, "stale source reference not selected");
            require(controlledTick(f.sensor), "live source still samples");
            expect(f.sensor, copperWeight(3), 65535);
        } finally {
            oldSource.setRemoved();
        }
        f.put(f.relayPos, Blocks.AIR.defaultBlockState());
        require(oldRelay.isRemoved(), "relay removed");
        require(ExtenderTargetResolver.sensorTarget(oldRelay, Direction.WEST) == null, "removed relay null");
        f.relay = placeMachine(f.level, f.relayPos, 30255);
        f.relay.extender().setFront(Direction.EAST);
        f.relay.extender().setSecond(Direction.UP);
        require(f.relay != oldRelay, "new relay identity");
        ExtenderTargetResolver.Target target = ExtenderTargetResolver.sensorTarget(f.relay, Direction.WEST);
        require(target != null && target.blockEntity() == f.source, "new current source identity");
        oldRelay.clearRemoved();
        try {
            require(ExtenderTargetResolver.sensorTarget(oldRelay, Direction.WEST) == null, "stale relay stays rejected");
        } finally {
            oldRelay.setRemoved();
        }
        f.relay.extender().setFront(Direction.WEST);
        f.relay.extender().setSecond(Direction.WEST);
        target = ExtenderTargetResolver.sensorTarget(f.relay, Direction.WEST);
        require(target != null && target.blockEntity() == f.sensor
        && target.pos().equals(f.sensorPos), "one finite hop back to sensor");
        for (int i = 0; i < 20; i++) {
            controlledTick(f.sensor);
            expect(f.sensor, 0, 65535);
            require(presentProgressReading(SensorProgressMeasurements.measure(
            SensorMeasurementKind.PROGRESSMETER,
            f.level, f.sensorPos, Direction.EAST)).equals(SensorReading.ZERO),
            "progress self target no provider");
        }
        require(oldSource.isRemoved() && oldRelay.isRemoved(),
        "old identities remain removed");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public void forwardedPortalPairingMasksOnlyPairedTarget(GameTestHelper helper) {
        BlockPos p = new BlockPos(484964, 200, 484004);
        Remote f = new Remote(helper, p, p.east(), p.east(2), 31000, 30255, false);
        f.setup();
        f.putSource(blockFor(32001));
        MachineBlockEntity portalHost = (MachineBlockEntity) f.source;
        var portal = portalHost.portal();
        require(portal != null && portal.targetNodeId() == -1, "unpaired portal");
        var unpaired = ExtenderTargetResolver.sensorTarget(f.relay, Direction.WEST);
        require(unpaired != null && unpaired.blockEntity() == portalHost && unpaired.pos().equals(f.sourcePos), "unpaired normal endpoint");
        CompoundTag before = portalHost.saveWithoutMetadata(f.level.registryAccess());
        for (int i = 0; i < 10; i++) controlledTick(f.sensor);
        require(portal.targetNodeId() == -1, "sensor never paired portal");
        require(before.equals(portalHost.saveWithoutMetadata(f.level.registryAccess())), "unpaired runtime unchanged");
        var pairing = PortalChannels.pairingFor(portal.channel());
        final long localId = 9_500_040_001L, targetId = 9_500_040_002L;
        registerCleanup(helper, () -> {
            pairing.unregister(localId);
            pairing.unregister(targetId);
            PortalRedstoneChannels.unregister(localId);
            PortalRedstoneChannels.unregister(targetId);
            portal.unregister();
        });
        require(portalHost.activatePortalByPlayer(true), "activate portal");
        portal.registerForTest(localId);
        // One real portal BE plus same-level A/B endpoints, not cross-dimensional discovery.
        // east(256) keeps pairing within the 512-block horizontal range while landing in a separate, unloaded chunk.
        BlockPos remotePortalPos = f.sourcePos.east(256);
        pairing.register(new PortalEndpoint(localId, portal.channel(), PortalSide.A, f.level.dimension().location().toString(), f.sourcePos.getX(), f.sourcePos.getY(), f.sourcePos.getZ(), true));
        pairing.register(new PortalEndpoint(targetId, portal.channel(), PortalSide.B, f.level.dimension().location().toString(), remotePortalPos.getX(), remotePortalPos.getY(), remotePortalPos.getZ(), true));
        require(portal.targetNodeId() == targetId, "explicit same-level paired endpoint");
        f.put(f.sourcePos.north(), Blocks.LAVA.defaultBlockState());
        ExtenderTargetResolver.Target target = ExtenderTargetResolver.sensorTarget(f.relay, Direction.WEST);
        require(target != null && target.pos().equals(f.sourcePos) && target.blockEntity() == null && target.face() == Direction.WEST, "paired portal masked coordinate");
        require(ExtenderTargetResolver.items(target) == null && ExtenderTargetResolver.fluids(target) == null, "masked portal no capability resurrection");
        require(controlledTick(f.sensor), "valid masked environment samples");
        expect(f.sensor, 773, 0);
        require(ExtenderTargetResolver.progressTarget(f.relay, Direction.WEST) == null, "progress still rejects portal");
        require(presentProgressReading(SensorProgressMeasurements.measure(SensorMeasurementKind.PROGRESSMETER, f.level, f.sensorPos, Direction.EAST)).equals(SensorReading.ZERO), "progress ZERO");
        require(portal.targetNodeId() == targetId, "pair unchanged");
        ChunkPos remoteChunk = new ChunkPos(remotePortalPos);
        require(f.level.getChunkSource().getChunkNow(remoteChunk.x, remoteChunk.z) == null, "downstream remains non-FULL");
        assertNoUnknownTicket(f.level, remoteChunk);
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
