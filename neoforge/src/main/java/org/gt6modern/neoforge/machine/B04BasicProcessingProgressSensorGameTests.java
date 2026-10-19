// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.placeMachine;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.registerCleanup;
import static org.gt6modern.neoforge.machine.B04ForwardedProgressSensorLifecycleGameTests.require;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.machine.BasicProcessingSnapshot;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.multiblock.MultiblockPartBinding;
import org.gt6modern.core.multiblock.MultiblockPartSpec;
import org.gt6modern.core.multiblock.StarterMultiblockStructures;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.neoforge.fluid.FluidStackAdapter;
import org.gt6modern.neoforge.recipe.ItemStackRecipeAdapter;
import org.gt6modern.neoforge.recipe.UniversalProcessingRecipeManager;

/** Actual registered recipes, ordinary world tickers and the production Post queue. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04BasicProcessingProgressSensorGameTests {
    static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    static final String BATCH = "b04_basic_processing_progress";
    static final SensorMeasurementKind KIND = SensorMeasurementKind.PROGRESSMETER;
    static final SensorReading IDLE = new SensorReading(0, 1);
    static final SensorReading COMPLETE = new SensorReading(1, 1);

    private B04BasicProcessingProgressSensorGameTests() { }

    /**
     * This is the existing per-BE dirty observer, not a server listener. Only the
     * production Post path commits these sensors. Capturing here observes the
     * completion pulse before the next world tick, independently of test-ticker order.
     */
    static final class PostProbe {
        final MachineBlockEntity sensor;
        final MachineBlockEntity source;
        int commits;
        long completionTime = Long.MIN_VALUE;
        CompoundTag completionSave;
        Runnable afterCompletion;

        PostProbe(GameTestHelper helper, MachineBlockEntity sensor, MachineBlockEntity source) {
            this.sensor = sensor;
            this.source = source;
            sensor.observeChangedForTest(this::changed);
            registerCleanup(helper, () -> sensor.observeChangedForTest(null));
        }

        private void changed() {
            commits++;
            if (completionTime == Long.MIN_VALUE
                    && sensor.sensorReading().equals(Optional.of(COMPLETE))
                    && source.processingProgressReading().equals(Optional.of(COMPLETE))
                    && source.basicProcessing().state().phase() == ProcessingPhase.IDLE) {
                completionTime = source.getLevel().getGameTime();
                completionSave = source.saveWithoutMetadata(source.getLevel().registryAccess());
                if (afterCompletion != null) afterCompletion.run();
            }
        }
    }

    static MachineBlockEntity sensor(ServerLevel level, BlockPos pos, Direction input, int averaging) {
        MachineBlockEntity sensor = placeMachine(level, pos, 31018);
        sensor.setSensorFacings(Direction.UP, input);
        while (sensor.sensorState().mode() != SensorMode.FULL) sensor.sensorState().cycleMode();
        sensor.sensorState().setAveragingLength(averaging);
        sensor.sensorState().setSetPoint(37);
        sensor.sensorState().toggleHexadecimal();
        sensor.sensorPanelChanged(false);
        return sensor;
    }

    static MachineBlockEntity relay(ServerLevel level, BlockPos pos, Direction target) {
        MachineBlockEntity relay = placeMachine(level, pos, 30255);
        relay.extender().setFront(target);
        relay.extender().setSecond(Direction.DOWN);
        return relay;
    }

    static SensorReading reading(MachineBlockEntity source) {
        return SensorProgressMeasurements.measureSource(KIND, source).orElseThrow();
    }

    static void expect(MachineBlockEntity sensor, SensorReading expected) {
        require(sensor.sensorReading().equals(Optional.of(expected)),
            "waiting for natural Post " + expected + "; got " + sensor.sensorReading());
    }

    static void insertCannerInputs(MachineBlockEntity source) {
        ResourceLocation can = ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_998");
        require(BuiltInRegistries.ITEM.containsKey(can), "canonical empty can must be registered");
        var input = source.itemHandler(Direction.UP);
        require(input != null && input.insertItem(0, new ItemStack(Items.ROTTEN_FLESH), false).isEmpty()
                && input.insertItem(1, new ItemStack(BuiltInRegistries.ITEM.get(can)), false).isEmpty(),
            "real Canner must admit exactly one rotten flesh and one canonical empty can");
    }

    static void supplyCanner(MachineBlockEntity source, int packets) {
        var energy = source.getLevel().getCapability(org.gt6modern.neoforge.energy.Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, source.getBlockPos(), source.facing().getOpposite());
        require(energy != null, "source Canner rear energy capability missing");
        var accepted = energy.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, packets), false);
        require(accepted.acceptedPackets() == packets, "real native EU input must accept the supply");
    }

    static void obstructOutputs(MachineBlockEntity source) {
        // Capacity obstruction after genuine recipe admission; never a fabricated recipe result.
        for (int slot = BasicProcessingInventory.OUTPUT_START;
                slot < BasicProcessingInventory.SLOT_COUNT; slot++) {
            source.basicProcessing().inventory().setStackInSlot(slot, new ItemStack(Items.STONE, 64));
        }
    }

    static void clearObstruction(MachineBlockEntity source) {
        var output = source.itemHandler(Direction.DOWN);
        require(output != null, "formed/live output must be accessible");
        for (int slot = 0; slot < output.getSlots(); slot++) {
            ItemStack stack = output.extractItem(slot, 64, false);
            require(stack.is(Items.STONE) && stack.getCount() == 64,
                "only the deliberate capacity obstruction may be removed");
        }
    }

    static UniversalProcessingRecipe selectedRecipe(MachineBlockEntity source) {
        // The manager index includes live source domains as well as generated recipes.
        // Resolve the canonical real inputs again and require the active task's exact ID.
        var adapter = new ItemStackRecipeAdapter();
        List<ItemStack> inputs = source.entry().legacyId() == 17000
            ? List.of(new ItemStack(Items.COAL))
            : List.of(new ItemStack(Items.ROTTEN_FLESH), new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.parse("gt6modern:standalone_multi_item_random_tools_998"))));
        var semantic = inputs.stream().map(input -> adapter.toRecipeInput(input,
            source.getLevel().registryAccess()).orElseThrow()).toList();
        var config = source.basicProcessing().config();
        var recipe = UniversalProcessingRecipeManager.instance().index(source.getLevel().registryAccess())
            .findMachineDriven(config.recipeMapId(), 0, semantic, List.of(),
                config.timeUnit() ? Long.MAX_VALUE : config.maximumInputUnits()).orElseThrow().recipe();
        require(source.basicProcessing().state().selectedRecipeId().orElseThrow().equals(recipe.id()),
            "active task must be the actual published recipe for its canonical inputs");
        return recipe;
    }

    static void verifyOutputs(MachineBlockEntity source, UniversalProcessingRecipe recipe) {
        var inventory = source.basicProcessing().inventory();
        for (int slot = 0; slot < BasicProcessingInventory.INPUT_SLOTS; slot++) {
            require(inventory.getStackInSlot(slot).isEmpty(), "recipe inputs must be consumed exactly once");
        }
        var adapter = new ItemStackRecipeAdapter();
        var expected = recipe.itemOutputs().stream()
            .map(output -> adapter.toMinecraftOutput(output, source.getLevel().registryAccess())).toList();
        int actualCount = 0;
        for (int slot = BasicProcessingInventory.OUTPUT_START;
                slot < BasicProcessingInventory.SLOT_COUNT; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            require(expected.stream().anyMatch(item -> ItemStack.isSameItemSameComponents(item, stack)),
                "recipe output identity/components changed");
            actualCount += stack.getCount();
        }
        require(actualCount == expected.stream().mapToInt(ItemStack::getCount).sum(),
            "natural completion must publish the exact item count once");
        var fluids = source.basicProcessing().fluids().outputView();
        var actualFluids = new ArrayList<org.gt6modern.core.fluid.FluidVolume>();
        for (int tank = 0; tank < fluids.getTanks(); tank++) {
            new FluidStackAdapter().toCore(fluids.getFluidInTank(tank)).ifPresent(actualFluids::add);
        }
        require(actualFluids.equals(recipe.fluidOutputs()), "natural fluid outputs must remain exact");
    }

    static CompoundTag retainedPanel(MachineBlockEntity sensor) {
        CompoundTag panel = SensorPanelCodec.save(sensor.sensorState(),
            sensor.sensorFrontFacing(), sensor.sensorInputFacing());
        panel.remove("redstone");
        return panel;
    }

    static void verifyReadPurity(MachineBlockEntity source, List<MachineBlockEntity> sensors,
            SensorReading expected) {
        CompoundTag before = source.saveWithFullMetadata(source.getLevel().registryAccess());
        for (int repeat = 0; repeat < 3; repeat++) {
            require(reading(source).equals(expected), "direct terminal projection changed");
            for (MachineBlockEntity sensor : sensors) {
                require(SensorProgressMeasurements.measure(KIND, sensor.getLevel(),
                    sensor.getBlockPos(), sensor.sensorInputFacing()).equals(Optional.of(expected)),
                    "direct/Universal read must preserve the authoritative projection");
            }
        }
        require(before.equals(source.saveWithFullMetadata(source.getLevel().registryAccess())),
            "read-only measurements changed task, inventory, energy or persistence");
    }

    /** A genuine Canner run surrounds the explicitly constructed arithmetic-only overflow interval. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 250)
    public static void cannerPauseBlockedOverflowAndCompletionUseNaturalPost(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        MachineBlockEntity source = placeMachine(level, pos, 20161);
        MachineBlockEntity direct = sensor(level, pos.west(), Direction.EAST, 3);
        relay(level, pos.east(), Direction.WEST);
        MachineBlockEntity forwarded = sensor(level, pos.east(2), Direction.WEST, 3);
        List<MachineBlockEntity> sensors = List.of(direct, forwarded);
        var probes = sensors.stream().map(sensor -> new PostProbe(helper, sensor, source)).toList();
        List<BlockPos> lamps = sensors.stream().map(sensor -> sensor.getBlockPos().above()).toList();
        lamps.forEach(lamp -> level.setBlockAndUpdate(lamp, Blocks.REDSTONE_LAMP.defaultBlockState()));
        BasicProcessingSnapshot[] paused = {null};
        CompoundTag[] naturalBlocked = {null};
        CompoundTag[] retained = new CompoundTag[2];
        UniversalProcessingRecipe[] recipe = {null};
        int[] commits = new int[2];

        helper.startSequence()
            .thenWaitUntil(() -> sensors.forEach(sensor -> expect(sensor, IDLE)))
            .thenExecute(() -> insertCannerInputs(source))
            .thenWaitUntil(() -> {
                var state = source.basicProcessing().state();
                require(state.phase() == ProcessingPhase.PROCESSING && state.progressTicks() == 0,
                    "unpowered real recipe must start and pause at zero");
                sensors.forEach(sensor -> expect(sensor, new SensorReading(0, state.durationTicks())));
            })
            .thenExecute(() -> {
                recipe[0] = selectedRecipe(source);
                require(recipe[0].id().toString().contains("f05_food_l41"), "must execute the registered Food L41 recipe");
                supplyCanner(source, 1);
            })
            .thenWaitUntil(() -> {
                var state = source.basicProcessing().state();
                require(state.phase() == ProcessingPhase.PROCESSING && state.progressTicks() > 0
                        && source.basicProcessing().energyBuffer().storedUnits() < state.energyUnitsPerTick(),
                    "waiting for real energy shortage after some work");
            })
            .thenExecute(() -> paused[0] = source.basicProcessing().state())
            .thenIdle(3)
            .thenExecute(() -> {
                require(source.basicProcessing().state().equals(paused[0]), "energy-shortage pause changed retained task");
                SensorReading expected = new SensorReading(paused[0].progressTicks(), paused[0].durationTicks());
                sensors.forEach(sensor -> expect(sensor, expected));
                verifyReadPurity(source, sensors, expected);
                obstructOutputs(source);
                supplyCanner(source, 16);
            })
            .thenWaitUntil(() -> {
                var state = source.basicProcessing().state();
                require(state.phase() == ProcessingPhase.OUTPUT_BLOCKED, "waiting for naturally blocked output");
                long work = Math.multiplyExact(state.durationTicks(), state.energyUnitsPerTick());
                sensors.forEach(sensor -> {
                    expect(sensor, new SensorReading(work, work));
                    require(sensor.sensorState().redstone() == 15, "valid FULL samples must fill the real averaging ring");
                });
                lamps.forEach(lamp -> require(level.getBlockState(lamp).getValue(RedstoneLampBlock.LIT), "real FULL consumer must light"));
            })
            .thenExecute(() -> {
                naturalBlocked[0] = source.basicProcessing().save(level.registryAccess());
                var state = source.basicProcessing().state();
                verifyReadPurity(source, sensors,
                    new SensorReading(state.durationTicks() * state.energyUnitsPerTick(), state.durationTicks() * state.energyUnitsPerTick()));
                for (int i = 0; i < sensors.size(); i++) {
                    retained[i] = retainedPanel(sensors.get(i));
                    commits[i] = probes.get(i).commits;
                }
                // Valid domain fixture for a magnitude not produced by this natural recipe.
                // Keep the actual buffered can, output obstruction and all runtime schema fields.
                var oversized = new BasicProcessingSnapshot(ProcessingPhase.OUTPUT_BLOCKED,
                    state.selectedRecipeId(), state.batchCount(), state.pendingItemOutputs(),
                    state.pendingFluidOutputs(), 2, 2, Long.MAX_VALUE / 2 + 1);
                var tag = naturalBlocked[0].copy();
                tag.put("processing", BasicProcessingSnapshotNbt.write(oversized));
                source.basicProcessing().load(tag, level.registryAccess());
                require(SensorProgressMeasurements.measureSource(KIND, source).isEmpty(), "overflow is no sample, not ZERO");
                sensors.forEach(sensor -> require(SensorProgressMeasurements.measure(KIND, level,
                    sensor.getBlockPos(), sensor.sensorInputFacing()).isEmpty(), "Universal must retain empty Optional"));
            })
            .thenWaitUntil(() -> {
                for (int i = 0; i < sensors.size(); i++) {
                    var sensor = sensors.get(i);
                    require(probes.get(i).commits >= commits[i] + 3, "waiting for three real no-sample Posts");
                    require(sensor.sensorReading().isEmpty(), "no-sample Post must clear lastReading");
                    require(sensor.sensorState().redstone() == 0, "no stale FULL signal may survive overflow");
                    require(retainedPanel(sensor).equals(retained[i]), "no-sample Post altered ring/index/display/configuration");
                }
                lamps.forEach(lamp -> require(!level.getBlockState(lamp).getValue(RedstoneLampBlock.LIT), "overflow must turn off real neighbor consumers"));
            })
            .thenExecute(() -> source.basicProcessing().load(naturalBlocked[0], level.registryAccess()))
            .thenWaitUntil(() -> {
                var state = source.basicProcessing().state();
                long work = state.durationTicks() * state.energyUnitsPerTick();
                sensors.forEach(sensor -> {
                    expect(sensor, new SensorReading(work, work));
                    require(sensor.sensorState().redstone() == 15, "representable samples must recover normally");
                });
                lamps.forEach(lamp -> require(level.getBlockState(lamp).getValue(RedstoneLampBlock.LIT), "recovery must notify real consumers"));
            })
            .thenExecute(() -> clearObstruction(source))
            .thenWaitUntil(() -> probes.forEach(probe -> require(probe.completionTime != Long.MIN_VALUE,
                "waiting for same-gameTime 1/1 through actual direct and Universal Post")))
            .thenWaitUntil(() -> {
                require(level.getGameTime() > probes.get(0).completionTime, "waiting for next natural world time");
                sensors.forEach(sensor -> expect(sensor, IDLE));
                require(reading(source).equals(IDLE), "later idle must not reuse completion");
            })
            .thenExecute(() -> verifyOutputs(source, recipe[0]))
            .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 120)
    public static void realCompletionSurvivesRejectedLoadsButNotSuccessfulLoads(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<MachineBlockEntity> sources = new ArrayList<>();
        List<PostProbe> probes = new ArrayList<>();
        boolean[] checked = new boolean[2];
        Throwable[] failure = {null};
        for (int i = 0; i < 2; i++) {
            int index = i;
            BlockPos pos = helper.absolutePos(new BlockPos(2 + i * 3, 3, 3));
            MachineBlockEntity source = placeMachine(level, pos, 20161);
            sources.add(source);
            var probe = new PostProbe(helper, sensor(level, pos.north(), Direction.SOUTH, 1), source);
            probes.add(probe);
            probe.afterCompletion = () -> {
                try {
                    CompoundTag valid = probe.completionSave.copy();
                    List<CompoundTag> rejected = new ArrayList<>();
                    rejected.add(new CompoundTag()); // Missing envelope is the existing no-op.
                    var unknown = valid.copy();
                    unknown.getCompound("gt6modern_machine").putInt("schema_version", 999);
                    rejected.add(unknown);
                    var missing = valid.copy();
                    missing.getCompound("gt6modern_machine").remove("basic_processing");
                    rejected.add(missing);
                    var corrupt = valid.copy();
                    corrupt.getCompound("gt6modern_machine").getCompound("basic_processing")
                        .getCompound("processing").putString("phase", "INVALID");
                    rejected.add(corrupt);
                    var badLegacyType = valid.copy();
                    badLegacyType.getCompound("gt6modern_machine").putInt("schema_version", 1);
                    badLegacyType.getCompound("gt6modern_machine").putString("energy", "invalid");
                    rejected.add(badLegacyType);
                    var badLegacyValue = valid.copy();
                    badLegacyValue.getCompound("gt6modern_machine").putInt("schema_version", 1);
                    badLegacyValue.getCompound("gt6modern_machine").put("energy", new CompoundTag());
                    rejected.add(badLegacyValue);
                    for (CompoundTag tag : rejected) {
                        source.loadWithComponents(tag, level.registryAccess());
                        require(reading(source).equals(COMPLETE), "rejected/no-op load erased a real same-gameTime completion");
                    }
                    if (index == 0) {
                        valid.getCompound("gt6modern_machine").putInt("schema_version", 1);
                        valid.getCompound("gt6modern_machine").remove("basic_processing");
                    }
                    source.loadWithComponents(valid, level.registryAccess());
                    require(level.getGameTime() == probe.completionTime && reading(source).equals(IDLE),
                        "successful schema " + (index == 0 ? 1 : 2) + " load must clear completion in the same gameTime");
                    checked[index] = true;
                } catch (Throwable problem) {
                    failure[0] = problem;
                }
            };
        }
        helper.startSequence()
            .thenWaitUntil(() -> sources.forEach(source -> require(source.observedServerTicks() > 0,
                "waiting for normal Canner admission binding")))
            .thenExecute(() -> sources.forEach(source -> { insertCannerInputs(source); supplyCanner(source, 16); }))
            .thenWaitUntil(() -> {
                require(failure[0] == null, "completion load assertion: " + failure[0]);
                require(checked[0] && checked[1], "waiting for both genuine completion/load checks");
            })
            .thenSucceed();
    }

    static List<BlockPos> buildCokeOven(ServerLevel level, BlockPos controllerPos) {
        List<BlockPos> parts = new ArrayList<>();
        for (var spec : StarterMultiblockStructures.cokeOven().parts()) {
            BlockPos pos = MultiblockStructureRuntime.offset(controllerPos, Direction.SOUTH,
                spec.dx(), spec.dy(), spec.dz());
            require(level.isEmptyBlock(pos), "Coke Oven fixture must begin in air: " + pos);
            if (spec.kind() == MultiblockPartSpec.Kind.MACHINE_PART) {
                placeMachine(level, pos, StarterMultiblockStructures.FIRE_BRICK_LEGACY_ID);
                parts.add(pos);
            }
        }
        placeMachine(level, controllerPos, 17000);
        require(parts.size() == 25, "real Coke Oven requires 25 Fire Bricks plus its controller and one air cell");
        return List.copyOf(parts);
    }

    static MachineBlockEntity reconstructPart(ServerLevel level, BlockPos pos) {
        MachineBlockEntity old = (MachineBlockEntity) level.getBlockEntity(pos);
        var state = level.getBlockState(pos);
        level.removeBlockEntity(pos);
        var fresh = ((EntityBlock) state.getBlock()).newBlockEntity(pos, state);
        require(fresh instanceof MachineBlockEntity, "registered casing must construct a real new part");
        level.setBlockEntity(fresh);
        require(old.isRemoved() && fresh != old, "part reconstruction must replace the old instance");
        return (MachineBlockEntity) fresh;
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 4600)
    public static void cokeOvenRealShapeAuthorityRebindingAndCompletionExpiry(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 2));
        buildCokeOven(level, pos);
        MachineBlockEntity source = (MachineBlockEntity) level.getBlockEntity(pos);
        BlockPos partPos = pos.east();
        MachineBlockEntity[] part = {(MachineBlockEntity) level.getBlockEntity(partPos)};
        MachineBlockEntity controllerSensor = sensor(level, pos.north(), Direction.SOUTH, 1);
        MachineBlockEntity partSensor = sensor(level, partPos.east(), Direction.WEST, 1);
        relay(level, partPos.north(), Direction.SOUTH);
        MachineBlockEntity forwarded = sensor(level, partPos.north(2), Direction.SOUTH, 1);
        List<MachineBlockEntity> sensors = List.of(controllerSensor, partSensor, forwarded);
        var probes = sensors.stream().map(sensor -> new PostProbe(helper, sensor, source)).toList();
        UniversalProcessingRecipe[] recipe = {null};
        long[] rebuiltAt = {0};
        BasicProcessingSnapshot[] unformedTask = {null};
        int[] completions = {0};
        for (PostProbe probe : probes) {
            probe.afterCompletion = () -> {
                if (++completions[0] == probes.size()) {
                    // Real neighbor invalidation after every local Post consumer saw the pulse.
                    // The now-unformed controller will not execute another processing tick.
                    level.setBlockAndUpdate(pos.west(), Blocks.AIR.defaultBlockState());
                }
            };
        }

        helper.startSequence()
            .thenWaitUntil(() -> require(source.multiblockFormedState().formed()
                    && part[0].multiblockPartRuntime().isBound() && source.observedServerTicks() > 6,
                "waiting for real shape check and authoritative bindings"))
            .thenExecute(() -> {
                require(source.itemHandler(Direction.UP).insertItem(0, new ItemStack(Items.COAL), false).isEmpty(),
                    "formed Coke Oven must admit real registered coal input");
            })
            .thenWaitUntil(() -> require(source.basicProcessing().state().progressTicks() > 0,
                "waiting for the natural zero-network-rate coal recipe"))
            .thenExecute(() -> {
                recipe[0] = selectedRecipe(source);
                require(recipe[0].id().toString().equals("gt6modern:f04/other/coke_oven/source_0775")
                        && source.basicProcessing().state().durationTicks() == 3600
                        && source.basicProcessing().state().energyUnitsPerTick() == 0,
                    "must use actual 3600-tick coal recipe, not a shortened fixture");
                var expected = reading(source);
                require(reading(part[0]).equals(expected), "formed authoritative part must delegate");
                var binding = part[0].multiblockPartRuntime().binding();
                part[0].multiblockPartRuntime().bind(MultiblockPartBinding.of("wrong_structure", pos.asLong(), 0, 0));
                require(reading(part[0]).equals(SensorReading.ZERO), "wrong structure cannot borrow controller progress");
                part[0].multiblockPartRuntime().bind(MultiblockPartBinding.of("coke_oven", controllerSensor.getBlockPos().asLong(), 0, 0));
                require(reading(part[0]).equals(SensorReading.ZERO), "wrong owner must be absent");
                part[0].multiblockPartRuntime().bind(MultiblockPartBinding.of(binding.structureId(),
                    binding.controllerPos(), binding.design(), Integer.MAX_VALUE));
                require(reading(part[0]).equals(expected), "progress delegation must not invent item/fluid mode-bit restrictions");
                part[0].multiblockPartRuntime().bind(binding);
                MachineBlockEntity forged = placeMachine(level, pos.offset(-2, 0, -1), 18000);
                forged.multiblockPartRuntime().bind(binding);
                require(reading(forged).equals(SensorReading.ZERO), "coordinates and forged binding are not reverse membership");
                level.setBlockAndUpdate(forged.getBlockPos(), Blocks.AIR.defaultBlockState());
                verifyReadPurity(source, sensors, expected);
                part[0] = reconstructPart(level, partPos);
                rebuiltAt[0] = source.observedServerTicks();
                for (int repeat = 0; repeat < 3; repeat++) require(reading(part[0]).equals(SensorReading.ZERO),
                    "unbound reconstructed part must stay absent until a normal recheck");
                require(!part[0].multiblockPartRuntime().isBound(), "measurement must never repair binding");
            })
            .thenWaitUntil(() -> {
                require(part[0].multiblockPartRuntime().isBound(), "waiting for scheduled normal structure recheck to rebind the new part");
                require(source.observedServerTicks() > rebuiltAt[0], "rebind must be driven by subsequent world ticks");
                require(reading(part[0]).equals(reading(source)), "rebuilt authorized part did not recover");
            })
            .thenExecute(() -> {
                level.setBlockAndUpdate(pos.west(), Blocks.AIR.defaultBlockState());
                require(!source.multiblockFormedState().formed(), "real missing casing must invalidate the active controller");
                unformedTask[0] = source.basicProcessing().state();
            })
            .thenIdle(3)
            .thenExecute(() -> {
                require(source.basicProcessing().state().equals(unformedTask[0]), "unformed controller advanced its retained task");
                require(reading(source).equals(new SensorReading(unformedTask[0].progressTicks(), unformedTask[0].durationTicks())),
                    "direct unformed controller must still expose its retained task");
                require(reading(part[0]).equals(SensorReading.ZERO), "an unformed part must lose delegation");
                expect(partSensor, SensorReading.ZERO);
                expect(forwarded, SensorReading.ZERO);
                placeMachine(level, pos.west(), 18000);
            })
            .thenWaitUntil(() -> require(source.multiblockFormedState().formed()
                    && reading(part[0]).equals(reading(source)), "waiting for normal successful formation after casing restoration"))
            .thenExecute(() -> obstructOutputs(source))
            .thenWaitUntil(() -> {
                var state = source.basicProcessing().state();
                require(state.phase() == ProcessingPhase.OUTPUT_BLOCKED, "waiting for real 3600-tick Coke Oven completion to block");
                sensors.forEach(sensor -> expect(sensor, new SensorReading(3600, 3600)));
                require(reading(source).equals(new SensorReading(3600, 3600)), "zero-rate blocked work uses advancement units");
            })
            .thenExecute(() -> clearObstruction(source))
            .thenWaitUntil(() -> require(completions[0] == probes.size(), "waiting for all real Post completion pulses"))
            .thenWaitUntil(() -> {
                require(!source.multiblockFormedState().formed(), "physical casing removal must unform the controller");
                require(level.getGameTime() > probes.get(0).completionTime, "completion must expire on natural source-world time");
                expect(controllerSensor, IDLE);
                expect(partSensor, SensorReading.ZERO);
                expect(forwarded, SensorReading.ZERO);
                require(reading(source).equals(IDLE), "unformed direct controller must not retain completion pulse");
                require(reading(part[0]).equals(SensorReading.ZERO), "unformed part has no authority");
            })
            .thenExecute(() -> verifyOutputs(source, recipe[0]))
            .thenSucceed();
    }
}
