// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import org.gt6modern.neoforge.gametest.GameTestAssertions;
import static org.gt6modern.neoforge.machine.B04BasicProcessingProgressSensorGameTests.*;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.placeMachine;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.registerCleanup;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.require;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.multiblock.StarterMultiblockStructures;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;

/**
 * Opt-in physical world lifecycle and three dedicated JVMs sharing one disposable
 * world. No synthetic unload event, explicit machine tick or manual Post dispatch.
 * Restart A/B/C retain real blocks; B/C never recreate machines or load fixture NBT.
 */
@EventBusSubscriber(modid = "gt6modern", bus = EventBusSubscriber.Bus.MOD)
@PrefixGameTestTemplate(false)
public final class B04BasicProcessingProgressSensorLifecycleGameTests {
    private static final String PROCESS = UUID.randomUUID().toString();
    private static final String PROCESS_START = ProcessHandle.current().pid() + ":"
        + ProcessHandle.current().info().startInstant().orElseThrow();
    private static final TicketType<ChunkPos> FULL = TicketType.create(
        "b04_processing_progress_lifecycle", Comparator.comparingLong(ChunkPos::toLong));
    private static final BlockPos CANNER_BASE = new BlockPos(573444, 190, 573444);
    private static final BlockPos COKE_BASE = new BlockPos(573775, 190, 573768);
    private static final BlockPos RESTART_BASE = new BlockPos(586752, 190, 586752);
    private static final BlockPos BLOCKED = RESTART_BASE.offset(3, 0, 3);
    private static final BlockPos COMPLETED = RESTART_BASE.offset(10, 0, 3);
    private static final BlockPos COKE = RESTART_BASE.offset(4, 0, 10);
    private static final BlockPos MARKER = RESTART_BASE.offset(10, 0, 10);
    private static final ChunkPos RESTART_CHUNK = new ChunkPos(RESTART_BASE);
    private static final List<BlockPos> RESTART_SENSORS = List.of(
        BLOCKED.west(), BLOCKED.east(2), COMPLETED.north(), COKE.north(), COKE.east(2));

    private B04BasicProcessingProgressSensorLifecycleGameTests() { }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        if (Boolean.getBoolean("gt6modern.basicProcessingProgressLifecycleTests")) {
            event.register(B04BasicProcessingProgressSensorLifecycleGameTests.class);
        }
    }

    /** Same ticket mechanism as existing B04 physical/restart fixtures, bounded to owned chunks. */
    private static final class Fixture {
        final ServerLevel level;
        final BlockPos pos;
        final boolean coke;
        final Set<ChunkPos> chunks = new LinkedHashSet<>();
        final List<BlockPos> positions = new ArrayList<>();
        final List<LevelChunk> oldChunks = new ArrayList<>();
        MachineBlockEntity source;
        MachineBlockEntity part;
        List<MachineBlockEntity> sensors;
        MachineBlockEntity forwarding;
        boolean closed;

        Fixture(GameTestHelper helper, BlockPos pos, boolean coke) {
            this.level = helper.getLevel();
            this.pos = pos;
            this.coke = coke;
            positions.add(pos);
            if (coke) {
                for (var spec : StarterMultiblockStructures.cokeOven().parts()) {
                    positions.add(MultiblockStructureRuntime.offset(pos, Direction.SOUTH,
                        spec.dx(), spec.dy(), spec.dz()));
                }
                positions.add(pos.north());
                positions.add(pos.east(2));
                positions.add(pos.east().north());
                positions.add(pos.east().north(2));
            } else {
                positions.addAll(List.of(pos.west(), pos.east(), pos.east(2)));
            }
            positions.forEach(position -> chunks.add(new ChunkPos(position)));
            for (ChunkPos chunk : chunks) require(!level.getForcedChunks().contains(chunk.toLong()),
                "physical fixture must own its force tickets");
            registerCleanup(helper, this::close);
            force();
            for (BlockPos position : positions) require(level.isEmptyBlock(position), "physical fixture occupied " + position);
            chunks.forEach(chunk -> oldChunks.add(level.getChunk(chunk.x, chunk.z)));
            if (coke) {
                buildCokeOven(level, pos);
                source = machine(level, pos);
                part = machine(level, pos.east());
                forwarding = relay(level, pos.east().north(), Direction.SOUTH);
                sensors = List.of(sensor(level, pos.north(), Direction.SOUTH, 1),
                    sensor(level, pos.east(2), Direction.WEST, 1),
                    sensor(level, pos.east().north(2), Direction.SOUTH, 1));
            } else {
                source = placeMachine(level, pos, 20161);
                forwarding = relay(level, pos.east(), Direction.WEST);
                sensors = List.of(sensor(level, pos.west(), Direction.EAST, 3),
                    sensor(level, pos.east(2), Direction.WEST, 3));
            }
        }

        void force() {
            for (ChunkPos chunk : chunks) {
                level.setChunkForced(chunk.x, chunk.z, true);
                level.getChunk(chunk.x, chunk.z);
                level.getChunkSource().removeRegionTicket(FULL, chunk, 0, chunk);
            }
        }

        void holdWithoutBlockTicks() {
            for (ChunkPos chunk : chunks) {
                level.getChunkSource().addRegionTicket(FULL, chunk, 0, chunk);
                level.setChunkForced(chunk.x, chunk.z, false);
            }
        }

        void drop() {
            for (ChunkPos chunk : chunks) {
                level.setChunkForced(chunk.x, chunk.z, false);
                level.getChunkSource().removeRegionTicket(FULL, chunk, 0, chunk);
            }
        }

        void loadWithoutBlockTicks() {
            for (ChunkPos chunk : chunks) {
                level.getChunkSource().addRegionTicket(FULL, chunk, 0, chunk);
                LevelChunk loaded = level.getChunk(chunk.x, chunk.z);
                require(!oldChunks.contains(loaded), "reload must return a physically new chunk");
            }
            source = machine(level, pos);
            if (coke) {
                part = machine(level, pos.east());
                forwarding = machine(level, pos.east().north());
                sensors = List.of(machine(level, pos.north()), machine(level, pos.east(2)),
                    machine(level, pos.east().north(2)));
            } else {
                forwarding = machine(level, pos.east());
                sensors = List.of(machine(level, pos.west()), machine(level, pos.east(2)));
            }
        }

        void assertUnticked() {
            for (ChunkPos chunk : chunks) {
                var loaded = level.getChunkSource().getChunkNow(chunk.x, chunk.z);
                require(loaded != null && loaded.getFullStatus() == FullChunkStatus.FULL,
                    "waiting for accessible FULL data without block ticking");
            }
            require(!level.isPositionEntityTicking(pos), "source must not be ticking");
        }

        void assertUnloaded() {
            for (ChunkPos chunk : chunks) require(level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null,
                "waiting for actual physical chunk unload " + chunk);
        }

        void close() {
            if (closed) return;
            closed = true;
            if (sensors != null) sensors.forEach(sensor -> sensor.observeChangedForTest(null));
            try {
                chunks.forEach(chunk -> level.getChunk(chunk.x, chunk.z));
                for (BlockPos position : positions) level.setBlock(position, Blocks.AIR.defaultBlockState(), 3);
            } finally {
                drop();
            }
        }
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 800)
    public static void blockedCannerSurvivesPhysicalUnloadAndResumesNaturalPost(GameTestHelper helper) {
        Fixture f = new Fixture(helper, CANNER_BASE, false);
        MachineBlockEntity old = f.source;
        MachineBlockEntity oldRelay = f.forwarding;
        List<MachineBlockEntity> oldSensors = f.sensors;
        var oldProbes = oldSensors.stream().map(sensor -> new PostProbe(helper, sensor, old)).toList();
        CompoundTag[] basic = {null};
        CompoundTag[] panels = new CompoundTag[2];
        int[] frozenCommits = new int[2];
        SensorReading[] blocked = {null};
        UniversalProcessingRecipe[] recipe = {null};
        List<PostProbe> resumed = new ArrayList<>();

        helper.startSequence()
            .thenWaitUntil(() -> require(old.observedServerTicks() > 0, "waiting for ordinary admission binding"))
            .thenExecute(() -> insertCannerInputs(old))
            .thenWaitUntil(() -> require(old.basicProcessing().state().phase() == ProcessingPhase.PROCESSING,
                "waiting for actual registered Canner plan"))
            .thenExecute(() -> { recipe[0] = selectedRecipe(old); obstructOutputs(old); supplyCanner(old, 16); })
            .thenWaitUntil(() -> {
                var state = old.basicProcessing().state();
                require(state.phase() == ProcessingPhase.OUTPUT_BLOCKED, "waiting for genuinely blocked work");
                blocked[0] = new SensorReading(state.durationTicks() * state.energyUnitsPerTick(),
                    state.durationTicks() * state.energyUnitsPerTick());
                oldSensors.forEach(sensor -> { expect(sensor, blocked[0]); require(sensor.sensorState().redstone() == 15, "FULL before unload"); });
            })
            .thenExecute(() -> {
                basic[0] = old.basicProcessing().save(f.level.registryAccess());
                f.level.getChunkSource().save(true);
                f.drop();
            })
            .thenWaitUntil(() -> {
                f.assertUnloaded();
                require(old.isRemoved() && oldRelay.isRemoved() && oldSensors.stream().allMatch(MachineBlockEntity::isRemoved),
                    "physical unload must remove every old world owner");
            })
            .thenExecute(() -> {
                for (int i = 0; i < oldSensors.size(); i++) {
                    panels[i] = fullPanel(oldSensors.get(i));
                    frozenCommits[i] = oldProbes.get(i).commits;
                }
            })
            .thenExecuteFor(5, () -> {
                f.assertUnloaded();
                require(reading(old).equals(SensorReading.ZERO), "stale processor must lose source authority");
                require(SensorProgressMeasurements.measure(KIND, f.level, f.pos.west(), Direction.EAST)
                        .equals(java.util.Optional.of(SensorReading.ZERO)), "unloaded terminal must remain absent");
                require(basic[0].equals(old.basicProcessing().save(f.level.registryAccess())), "unload changed buffered task/output");
                for (int i = 0; i < oldSensors.size(); i++) require(oldProbes.get(i).commits == frozenCommits[i]
                        && panels[i].equals(fullPanel(oldSensors.get(i))), "old sensor continued sampling after unload");
                f.assertUnloaded(); // The reads above must not load anything.
            })
            .thenExecute(() -> {
                f.loadWithoutBlockTicks();
                require(f.source != old && f.forwarding != oldRelay, "processor and relay must be new live instances");
                require(basic[0].equals(f.source.basicProcessing().save(f.level.registryAccess())), "blocked work or buffered items lost on physical reload");
                require(reading(f.source).equals(blocked[0]), "fresh processor must expose the persisted blocked work before ticking");
                for (int i = 0; i < f.sensors.size(); i++) {
                    require(f.sensors.get(i) != oldSensors.get(i) && f.sensors.get(i).sensorReading().isEmpty(), "fresh sensor must not inherit a transient raw sample");
                    require(panels[i].equals(fullPanel(f.sensors.get(i))), "persisted sensor panel/ring changed");
                    resumed.add(new PostProbe(helper, f.sensors.get(i), f.source));
                }
                f.force();
            })
            .thenWaitUntil(() -> f.sensors.forEach(sensor -> expect(sensor, blocked[0])))
            .thenExecute(() -> clearObstruction(f.source))
            .thenWaitUntil(() -> resumed.forEach(probe -> require(probe.completionTime != Long.MIN_VALUE,
                "restored task must complete through its real ticker and Post")))
            .thenWaitUntil(() -> f.sensors.forEach(sensor -> expect(sensor, IDLE)))
            .thenExecute(() -> verifyOutputs(f.source, recipe[0]))
            .thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 900)
    public static void realCokeOvenControllerAndPartsReconstructAfterPhysicalUnload(GameTestHelper helper) {
        Fixture f = new Fixture(helper, COKE_BASE, true);
        MachineBlockEntity old = f.source;
        MachineBlockEntity oldPart = f.part;
        List<MachineBlockEntity> oldSensors = f.sensors;
        CompoundTag[] basic = {null};
        SensorReading[] progress = {null};

        helper.startSequence()
            .thenWaitUntil(() -> require(old.multiblockFormedState().formed() && oldPart.multiblockPartRuntime().isBound(),
                "waiting for the real 25-casing formation"))
            .thenExecute(() -> require(old.itemHandler(Direction.UP).insertItem(0, new ItemStack(Items.COAL), false).isEmpty(),
                "formed real Coke Oven must accept coal"))
            .thenWaitUntil(() -> require(old.basicProcessing().state().progressTicks() >= 8, "waiting for genuine coal work"))
            .thenExecute(f::holdWithoutBlockTicks)
            .thenWaitUntil(f::assertUnticked)
            .thenExecute(() -> {
                progress[0] = reading(old);
                require(progress[0].value() > 0 && progress[0].max() == 3600, "natural recipe progress before physical save");
                basic[0] = old.basicProcessing().save(f.level.registryAccess());
                f.level.getChunkSource().save(true);
                f.drop();
            })
            .thenWaitUntil(() -> {
                f.assertUnloaded();
                require(old.isRemoved() && oldPart.isRemoved() && oldSensors.stream().allMatch(MachineBlockEntity::isRemoved),
                    "actual controller, part and sensor instances must all unload");
            })
            .thenExecuteFor(5, () -> {
                require(reading(old).equals(SensorReading.ZERO) && reading(oldPart).equals(SensorReading.ZERO),
                    "removed controller/part may not expose retained work");
                require(SensorProgressMeasurements.measure(KIND, f.level, f.pos.east().north(2), Direction.SOUTH)
                        .equals(java.util.Optional.of(SensorReading.ZERO)), "missing Universal route must remain absent");
                f.assertUnloaded();
            })
            .thenExecute(() -> {
                f.loadWithoutBlockTicks();
                require(f.source != old && f.part != oldPart, "physical controller and part identities must be fresh");
                require(basic[0].equals(f.source.basicProcessing().save(f.level.registryAccess())), "physical reload changed task/buffered outputs");
                require(reading(f.source).equals(progress[0]), "direct controller must retain its work before ticking");
                // Formed persistence is not an authoritative reverse-membership set.
                for (int repeat = 0; repeat < 3; repeat++) require(reading(f.part).equals(SensorReading.ZERO),
                    "fresh controller cannot delegate to a part before its normal recheck");
                require(f.source.observedServerTicks() == 0, "read must not tick or recheck the fresh controller");
                f.force();
            })
            .thenWaitUntil(() -> {
                require(f.source.observedServerTicks() > 0 && f.source.multiblockFormedState().formed(),
                    "waiting for reconstructed controller's ordinary first check");
                require(reading(f.part).equals(reading(f.source)), "normal check must restore real part ownership");
                require(f.source.basicProcessing().state().progressTicks() > progress[0].value(), "real recipe must continue from saved work");
                f.sensors.forEach(sensor -> require(sensor.sensorReading().isPresent()
                    && GameTestAssertions.present(sensor.sensorReading(), "B04BasicProcessingProgressSensorLifecycleGameTests.java:321: sensor.sensorReading()").value() >= progress[0].value()
                    && GameTestAssertions.present(sensor.sensorReading(), "B04BasicProcessingProgressSensorLifecycleGameTests.java:322: sensor.sensorReading()").max() == 3600,
                    "all reconstructed direct/part/Universal consumers must resume natural Post"));
            })
            .thenSucceed();
    }

    private static MachineBlockEntity machine(ServerLevel level, BlockPos pos) {
        require(level.getBlockEntity(pos) instanceof MachineBlockEntity, "saved machine missing " + pos);
        return (MachineBlockEntity) level.getBlockEntity(pos);
    }

    private static CompoundTag fullPanel(MachineBlockEntity sensor) {
        return SensorPanelCodec.save(sensor.sensorState(), sensor.sensorFrontFacing(), sensor.sensorInputFacing());
    }

    private static void retainRestart(ServerLevel level) {
        require(!level.getForcedChunks().contains(RESTART_CHUNK.toLong()), "restart fixture must begin non-ticking");
        level.getChunkSource().addRegionTicket(FULL, RESTART_CHUNK, 0, RESTART_CHUNK);
        level.getChunk(RESTART_CHUNK.x, RESTART_CHUNK.z);
    }

    private static void tickRestart(ServerLevel level) {
        level.setChunkForced(RESTART_CHUNK.x, RESTART_CHUNK.z, true);
        level.getChunkSource().removeRegionTicket(FULL, RESTART_CHUNK, 0, RESTART_CHUNK);
    }

    private static void freezeRestart(ServerLevel level) {
        level.getChunkSource().addRegionTicket(FULL, RESTART_CHUNK, 0, RESTART_CHUNK);
        level.setChunkForced(RESTART_CHUNK.x, RESTART_CHUNK.z, false);
    }

    private static void restartUnticked(ServerLevel level) {
        var chunk = level.getChunkSource().getChunkNow(RESTART_CHUNK.x, RESTART_CHUNK.z);
        require(chunk != null && chunk.getFullStatus() == FullChunkStatus.FULL
                && !level.isPositionEntityTicking(COKE), "waiting for stable non-ticking restart fixture");
    }

    private static Container markerContainer(ServerLevel level) {
        require(level.getBlockEntity(MARKER) instanceof Container, "restart marker chest missing; reuse the same world");
        return (Container) level.getBlockEntity(MARKER);
    }

    private static CompoundTag marker(ServerLevel level) {
        CustomData data = markerContainer(level).getItem(0).get(DataComponents.CUSTOM_DATA);
        require(data != null, "restart marker missing");
        return data.copyTag();
    }

    private static void marker(ServerLevel level, CompoundTag tag) {
        ItemStack paper = new ItemStack(Items.PAPER);
        paper.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        markerContainer(level).setItem(0, paper);
    }

    private static void remember(ServerLevel level, CompoundTag tag) {
        tag.put("blocked", machine(level, BLOCKED).basicProcessing().save(level.registryAccess()));
        tag.put("completed", machine(level, COMPLETED).basicProcessing().save(level.registryAccess()));
        tag.put("coke", machine(level, COKE).basicProcessing().save(level.registryAccess()));
        for (int i = 0; i < RESTART_SENSORS.size(); i++) tag.put("sensor_" + i, fullPanel(machine(level, RESTART_SENSORS.get(i))));
    }

    private static void verifyPersisted(ServerLevel level, CompoundTag tag) {
        for (var pair : List.of(java.util.Map.entry("blocked", BLOCKED), java.util.Map.entry("completed", COMPLETED),
                java.util.Map.entry("coke", COKE))) {
            MachineBlockEntity machine = machine(level, pair.getValue());
            require(machine.observedServerTicks() == 0, "restart verification must precede fresh machine ticks");
            require(machine.basicProcessing().save(level.registryAccess()).equals(tag.getCompound(pair.getKey())),
                "disk restart changed exact task/output state: " + pair.getKey());
        }
        for (int i = 0; i < RESTART_SENSORS.size(); i++) {
            MachineBlockEntity sensor = machine(level, RESTART_SENSORS.get(i));
            require(fullPanel(sensor).equals(tag.getCompound("sensor_" + i)), "disk restart changed sensor panel/ring " + i);
            require(sensor.sensorReading().isEmpty(), "raw Post sample must not persist across JVMs");
        }
        require(reading(machine(level, COMPLETED)).equals(IDLE), "previous process completion must not revive");
        require(reading(machine(level, COKE.east())).equals(SensorReading.ZERO),
            "persisted part binding alone cannot create fresh controller reverse authority");
    }

    private static void requireNewProcess(CompoundTag tag, String phase) {
        require(tag.getString("phase").equals(phase) && !tag.getString("run").isEmpty(), "incorrect restart stage; expected " + phase);
        require(!PROCESS.equals(tag.getString("process")) && !PROCESS_START.equals(tag.getString("process_start")),
            "restart gate requires a distinct JVM, not a command rerun or save/load");
    }

    private static void stage(ServerLevel level, CompoundTag tag, String phase) {
        tag.putString("phase", phase);
        tag.putString("process", PROCESS);
        tag.putString("process_start", PROCESS_START);
        remember(level, tag);
        marker(level, tag);
        com.mojang.logging.LogUtils.getLogger().info(
            "B04_PROCESSING_PROGRESS_RESTART phase={} process={} processStart={} run={} world={} save-all flush and stop required",
            phase, PROCESS, PROCESS_START, tag.getString("run"), level.dimension().location());
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 300)
    public static void restartAPrepareRealBlockedCompletedAndFormedTasks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        retainRestart(level);
        require(level.isEmptyBlock(MARKER), "restart A requires a fresh disposable world");
        require(level.isEmptyBlock(BLOCKED) && level.isEmptyBlock(COMPLETED), "restart source cells occupied");
        MachineBlockEntity blocked = placeMachine(level, BLOCKED, 20161);
        MachineBlockEntity completed = placeMachine(level, COMPLETED, 20161);
        buildCokeOven(level, COKE);
        MachineBlockEntity coke = machine(level, COKE);
        sensor(level, BLOCKED.west(), Direction.EAST, 1);
        relay(level, BLOCKED.east(), Direction.WEST);
        sensor(level, BLOCKED.east(2), Direction.WEST, 1);
        MachineBlockEntity completionSensor = sensor(level, COMPLETED.north(), Direction.SOUTH, 1);
        sensor(level, COKE.north(), Direction.SOUTH, 1);
        sensor(level, COKE.east(2), Direction.WEST, 1);
        level.setBlockAndUpdate(MARKER, Blocks.CHEST.defaultBlockState());
        var completedProbe = new PostProbe(helper, completionSensor, completed);
        CompoundTag tag = new CompoundTag();
        tag.putString("run", UUID.randomUUID().toString());
        tag.putString("prepare_process", PROCESS);
        tickRestart(level);
        registerCleanup(helper, () -> freezeRestart(level));

        helper.startSequence()
            .thenWaitUntil(() -> require(blocked.observedServerTicks() > 0 && completed.observedServerTicks() > 0
                && coke.multiblockFormedState().formed(), "waiting for normal tick/admission/real shape"))
            .thenExecute(() -> {
                insertCannerInputs(blocked);
                insertCannerInputs(completed);
                supplyCanner(completed, 16);
                require(coke.itemHandler(Direction.UP).insertItem(0, new ItemStack(Items.COAL), false).isEmpty(), "real coal input for persisted controller");
            })
            .thenWaitUntil(() -> require(blocked.basicProcessing().state().phase() == ProcessingPhase.PROCESSING, "waiting for genuine blocked candidate plan"))
            .thenExecute(() -> { obstructOutputs(blocked); supplyCanner(blocked, 16); })
            .thenWaitUntil(() -> {
                require(blocked.basicProcessing().state().phase() == ProcessingPhase.OUTPUT_BLOCKED, "waiting for genuine blocked task");
                require(completedProbe.completionTime != Long.MIN_VALUE, "waiting for actual same-gameTime completion Post");
                require(coke.basicProcessing().state().progressTicks() > 0 && reading(machine(level, COKE.east())).value() > 0,
                    "real formed part must have sampled advancing coal work");
                expect(machine(level, COMPLETED.north()), IDLE);
            })
            .thenExecute(() -> freezeRestart(level))
            .thenWaitUntil(() -> restartUnticked(level))
            .thenIdle(3)
            .thenExecute(() -> {
                tag.putLong("completion_game_time", completedProbe.completionTime);
                tag.put("completion_save", completedProbe.completionSave);
                stage(level, tag, "A_PREPARED");
            })
            .thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 300)
    public static void restartBVerifyDiskStateThenCompleteExactlyOnce(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        retainRestart(level);
        CompoundTag tag = marker(level);
        requireNewProcess(tag, "A_PREPARED");
        verifyPersisted(level, tag);
        MachineBlockEntity blocked = machine(level, BLOCKED);
        MachineBlockEntity completed = machine(level, COMPLETED);
        MachineBlockEntity coke = machine(level, COKE);
        UniversalProcessingRecipe recipe = selectedRecipe(blocked);
        long savedCokeProgress = coke.basicProcessing().state().progressTicks();
        SensorReading work = reading(blocked);
        var completionProbe = new PostProbe(helper, machine(level, BLOCKED.west()), blocked);
        CompoundTag completedBefore = completed.basicProcessing().save(level.registryAccess());
        tickRestart(level);
        registerCleanup(helper, () -> freezeRestart(level));

        helper.startSequence()
            .thenWaitUntil(() -> {
                expect(machine(level, BLOCKED.west()), work);
                expect(machine(level, BLOCKED.east(2)), work);
                require(coke.basicProcessing().state().progressTicks() > savedCokeProgress
                        && reading(machine(level, COKE.east())).equals(reading(coke)),
                    "fresh controller must normally recheck/rebind and resume actual coal processing");
            })
            .thenExecute(() -> clearObstruction(blocked))
            .thenWaitUntil(() -> require(completionProbe.completionTime != Long.MIN_VALUE, "waiting for restored blocked task to complete through actual Post"))
            .thenWaitUntil(() -> expect(machine(level, BLOCKED.west()), IDLE))
            .thenExecute(() -> {
                verifyOutputs(blocked, recipe);
                require(completedBefore.equals(completed.basicProcessing().save(level.registryAccess())), "already-completed output replayed in JVM B");
                freezeRestart(level);
            })
            .thenWaitUntil(() -> restartUnticked(level))
            .thenIdle(3)
            .thenExecute(() -> {
                tag.putString("complete_process", PROCESS);
                stage(level, tag, "B_COMPLETED");
            })
            .thenSucceed();
    }

    @GameTest(template = TEMPLATE, templateNamespace = "gt6modern", manualOnly = true, timeoutTicks = 180)
    public static void restartCVerifyNoCompletionOrOutputReplay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        retainRestart(level);
        CompoundTag tag = marker(level);
        requireNewProcess(tag, "B_COMPLETED");
        require(!PROCESS.equals(tag.getString("prepare_process")), "restart C needs a third distinct JVM");
        verifyPersisted(level, tag);
        require(reading(machine(level, BLOCKED)).equals(IDLE), "restored completed blocked task must be idle, never 1/1");
        CompoundTag blocked = machine(level, BLOCKED).basicProcessing().save(level.registryAccess());
        CompoundTag completed = machine(level, COMPLETED).basicProcessing().save(level.registryAccess());
        tickRestart(level);
        registerCleanup(helper, () -> freezeRestart(level));
        helper.startSequence()
            .thenWaitUntil(() -> {
                expect(machine(level, BLOCKED.west()), IDLE);
                expect(machine(level, BLOCKED.east(2)), IDLE);
                expect(machine(level, COMPLETED.north()), IDLE);
                require(reading(machine(level, COKE.east())).equals(reading(machine(level, COKE))), "third JVM must restore real part authority normally");
            })
            .thenExecuteFor(20, () -> {
                require(blocked.equals(machine(level, BLOCKED).basicProcessing().save(level.registryAccess()))
                        && completed.equals(machine(level, COMPLETED).basicProcessing().save(level.registryAccess())),
                    "third JVM replayed completed task, consumed extra inputs or duplicated outputs");
            })
            .thenExecute(() -> freezeRestart(level))
            .thenWaitUntil(() -> restartUnticked(level))
            .thenIdle(3)
            .thenExecute(() -> stage(level, tag, "C_VERIFIED_NO_REPLAY"))
            .thenSucceed();
    }
}
