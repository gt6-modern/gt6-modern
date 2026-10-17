// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.recipe.FluidProcessingRecipe;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.recipe.FluidProcessingRecipeManager;

import java.util.ArrayList;
import java.util.List;

/** B04 barrel-clock progress-sensor natural Post sampling GameTests. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = "gt6modern")
public final class B04ClockProgressSensorGameTests {

    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_clock_progress";

    private static final SensorMeasurementKind PROGRESSMETER = SensorMeasurementKind.PROGRESSMETER;

    private static final ResourceLocation WOOD_32008 = ResourceLocation.parse("gt6modern:machine/fluid_tank/32008");
    private static final ResourceLocation PLASTIC_32715 = ResourceLocation.parse("gt6modern:machine/fluid_tank/32715");
    private static final ResourceLocation CATALOG_32070 = ResourceLocation.parse("gt6modern:machine/fluid_tank/32070");
    private static final ResourceLocation LOGISTICS_32072 = ResourceLocation.parse("gt6modern:machine/fluid_tank/32072");
    private static final ResourceLocation BRONZE_32102 = ResourceLocation.parse("gt6modern:machine/fluid_tank/32102");
    private static final ResourceLocation INVAR_32064 = ResourceLocation.parse("gt6modern:machine/fluid_tank/32064");
    private static final ResourceLocation STAINLESS_32716 = ResourceLocation.parse("gt6modern:machine/fluid_tank/32716");
    private static final ResourceLocation CELL_32600 = ResourceLocation.parse("gt6modern:machine/fluid_tank/32600");
    private static final ResourceLocation SENSOR_31018 = ResourceLocation.parse("gt6modern:machine/sensor/31018");

    private static final FluidId POTION_THICK = FluidId.gt6Modern("potion_thick");
    private static final FluidId POTION_WEAKNESS = FluidId.gt6Modern("potion_weakness");
    private static final FluidId MILK = FluidId.gt6Modern("milk");
    private static final FluidId SPOILED_MILK = FluidId.gt6Modern("spoiledmilk");
    private static final FluidId WATER = FluidId.gt6Modern("water");

    private static final List<Probe> PROBES = new ArrayList<>();

    // ==================================================================
    // Test 1: catalog 32070 natural fermentation potion_thick 2 -> 1
    // ==================================================================
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 160)
    public static void clockCatalogFermentationNaturalPost(GameTestHelper helper) {
        requireRecipe("gt6modern:fermenter/potion_thick_to_potion_weakness", POTION_THICK, POTION_WEAKNESS, 50, 25);
        FermentationProbe probe = setupFermentation(helper, CATALOG_32070, "2", POTION_THICK, POTION_WEAKNESS, 2, 1);
        startNaturalProbe(helper, probe);
    }

    // ==================================================================
    // Test 2: bronze 32102 natural fermentation milk 2 -> 2
    // ==================================================================
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 160)
    public static void clockBronzeFermentationNaturalPost(GameTestHelper helper) {
        requireRecipe("gt6modern:fermenter/f05_food_l605", MILK, SPOILED_MILK, 50, 50);
        FermentationProbe probe = setupFermentation(helper, BRONZE_32102, "2", MILK, SPOILED_MILK, 2, 2);
        startNaturalProbe(helper, probe);
    }

    // ==================================================================
    // Test 3: representative barrels + busy read purity + cell exclusion
    // ==================================================================
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 120)
    public static void clockBarrelRepresentativesAndBusyReadPurity(GameTestHelper helper) {
        checkRawProjection(helper, WOOD_32008, false);
        checkRawProjection(helper, PLASTIC_32715, false);
        checkRawProjection(helper, CATALOG_32070, false);
        checkRawProjection(helper, LOGISTICS_32072, false);
        checkRawProjection(helper, BRONZE_32102, true);
        checkRawProjection(helper, INVAR_32064, true);
        checkRawProjection(helper, STAINLESS_32716, true);

        checkBusyReadPurity(helper, CATALOG_32070);
        checkBusyReadPurity(helper, BRONZE_32102);

        checkCellExcluded(helper);
        helper.succeed();
    }

    private static void checkRawProjection(GameTestHelper helper, ResourceLocation blockId, boolean dedicated) {
        BlockPos local = new BlockPos(2, 2, 2);
        helper.setBlock(local, Blocks.AIR.defaultBlockState());
        helper.setBlock(local, requireBlock(blockId).defaultBlockState());
        BlockEntity be = requireBlockEntity(helper, local, blockId);
        requireClass(blockId, be, dedicated);

        var tank = tank(helper, helper.absolutePos(local));
        require(tank != null, "no fluid handler at " + blockId);
        require(tank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 1000,
            "failed WATER1000 fill for " + blockId);

        var registries = helper.getLevel().registryAccess();
        CompoundTag saved = be.saveWithFullMetadata(registries);
        CompoundTag barrel = saved.contains("gt6modern_barrel", CompoundTag.TAG_COMPOUND)
            ? saved.getCompound("gt6modern_barrel") : new CompoundTag();
        barrel.putInt("mode", 0);
        barrel.putLong("sealed_ticks", 7L);
        saved.put("gt6modern_barrel", barrel);
        be.loadWithComponents(saved, registries);

        CompoundTag before = be.saveWithFullMetadata(registries);
        for (int i = 0; i < 3; i++) {
            SensorReading direct = progress(be);
            require(direct.value() == 7L, "raw value for " + blockId + " expected7 got " + direct.value());
            require(direct.max() == 0L, "raw max for " + blockId + " expected0 got " + direct.max());
            SensorReading adapted = presentProgressReading(SensorProgressMeasurements.measureSource(PROGRESSMETER, be));
            require(direct.equals(adapted), "adapter disagreed for " + blockId);
        }
        CompoundTag after = be.saveWithFullMetadata(registries);
        require(before.equals(after), "reads mutated NBT for " + blockId);

        FluidStack fluid = tank.getFluidInTank(0);
        require(fluid.is(Fluids.WATER) && fluid.getAmount() == 1000,
            "reads mutated fluid for " + blockId + " -> " + fluid);
    }

    private static void checkBusyReadPurity(GameTestHelper helper, ResourceLocation blockId) {
        BlockPos local = new BlockPos(2, 2, 2);
        helper.setBlock(local, Blocks.AIR.defaultBlockState());
        helper.setBlock(local, requireBlock(blockId).defaultBlockState());
        BlockEntity be = requireBlockEntity(helper, local, blockId);
        require(be instanceof FluidTapHost, blockId + " is not a FluidTapHost");
        requireClass(blockId, be, blockId.equals(BRONZE_32102));

        var tank = tank(helper, helper.absolutePos(local));
        require(tank != null, "no fluid handler for " + blockId);
        require(tank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 1000,
            "failed WATER1000 fill for " + blockId);

        var registries = helper.getLevel().registryAccess();
        CompoundTag root = be.saveWithFullMetadata(registries);
        CompoundTag barrelTag = root.getCompound("gt6modern_barrel");
        barrelTag.putInt("mode", 0);
        barrelTag.putLong("sealed_ticks", 7L);
        root.put("gt6modern_barrel", barrelTag);
        be.loadWithComponents(root, registries);
        CompoundTag before = be.saveWithFullMetadata(registries);
        FluidStack fluidBefore = tank.getFluidInTank(0).copy();
        require(progress(be).equals(new SensorReading(7, 0)), "seeded raw state wrong for " + blockId);

        FluidTapHost host = (FluidTapHost) be;
        try (FluidTapTransactionalSource session = host.openFluidTapSource(Direction.NORTH)) {
            require(session != null, "tap session null for " + blockId);

            FluidTapTransactionalSource competing = host.openFluidTapSource(Direction.NORTH);
            if (competing != null) {
                competing.close();
                throw new GameTestAssertException("competing tap session allowed for " + blockId);
            }

            for (int i = 0; i < 3; i++) {
                require(session.drain(1, IFluidHandler.FluidAction.SIMULATE).getAmount() == 1,
                    "session simulate for " + blockId);
                require(progress(be).equals(new SensorReading(7, 0)), "session read mutated raw for " + blockId);
                require(presentProgressReading(SensorProgressMeasurements.measureSource(PROGRESSMETER, be)).equals(new SensorReading(7, 0)),
                    "adapter mutated during session for " + blockId);
            }

            FluidTapTransactionalSource afterReads = host.openFluidTapSource(Direction.NORTH);
            if (afterReads != null) {
                afterReads.close();
                throw new GameTestAssertException("concurrent tap session allowed after reads for " + blockId);
            }

            require(tank.drain(1, IFluidHandler.FluidAction.SIMULATE).isEmpty(),
                "external simulate drain succeeded during session for " + blockId);
            require(tank.drain(1, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
                "external execute drain succeeded during session for " + blockId);

            require(be.saveWithFullMetadata(registries).equals(before),
                "session mutated NBT for " + blockId);
            FluidStack inside = tank.getFluidInTank(0);
            require(FluidStack.isSameFluidSameComponents(inside, fluidBefore) && inside.getAmount() == fluidBefore.getAmount(),
                "session mutated fluid for " + blockId + " -> " + inside);

            FluidStack drained = session.drain(10, IFluidHandler.FluidAction.EXECUTE);
            require(drained.getAmount() == 10, "owning session drain10 wrong for " + blockId + " -> " + drained);
            require(drained.is(Fluids.WATER), "owning session drained non-water for " + blockId);
            session.restoreExactly(drained.copy());
            require(FluidStack.isSameFluidSameComponents(session.getFluidInTank(0), fluidBefore)
                && session.getFluidInTank(0).getAmount() == fluidBefore.getAmount(),
                "session restore wrong for " + blockId);
        }

        require(be.saveWithFullMetadata(registries).equals(before), "session close mutated NBT for " + blockId);
        FluidStack after = tank.getFluidInTank(0);
        require(FluidStack.isSameFluidSameComponents(after, fluidBefore) && after.getAmount() == fluidBefore.getAmount(),
            "session close mutated fluid for " + blockId);

        FluidStack simulate = tank.drain(1, IFluidHandler.FluidAction.SIMULATE);
        require(simulate.getAmount() == 1, "released handler failed simulate drain for " + blockId);
    }

    private static void checkCellExcluded(GameTestHelper helper) {
        BlockPos local = new BlockPos(2, 2, 2);
        helper.setBlock(local, Blocks.AIR.defaultBlockState());
        helper.setBlock(local, requireBlock(CELL_32600).defaultBlockState());
        BlockEntity be = requireBlockEntity(helper, local, CELL_32600);
        require(be instanceof CatalogFluidStorageBlockEntity, "cell is not catalog host");

        var registries = helper.getLevel().registryAccess();
        CompoundTag saved = be.saveWithFullMetadata(registries);
        CompoundTag barrel = new CompoundTag();
        barrel.putInt("mode", 0);
        barrel.putLong("sealed_ticks", 7L);
        saved.put("gt6modern_barrel", barrel);
        be.loadWithComponents(saved, registries);

        SensorReading direct = progress(be);
        require(direct.value() == 0L && direct.max() == 0L, "cell injected state not excluded direct -> " + direct);
        SensorReading adapted = presentProgressReading(SensorProgressMeasurements.measureSource(PROGRESSMETER, be));
        require(adapted.value() == 0L && adapted.max() == 0L, "cell injected state not excluded adapter -> " + adapted);
    }

    // ==================================================================
    // fermentation setup + start
    // ==================================================================
    private static FermentationProbe setupFermentation(GameTestHelper helper, ResourceLocation blockId,
            String fluidName, FluidId input, FluidId output, int inputAmount, int outputAmount) {
        BlockPos localSource = new BlockPos(2, 2, 2);
        BlockPos localSensor = localSource.south();
        helper.setBlock(localSource, Blocks.AIR.defaultBlockState());
        helper.setBlock(localSensor, Blocks.AIR.defaultBlockState());
        helper.setBlock(localSource, requireBlock(blockId).defaultBlockState());
        helper.setBlock(localSensor, requireBlock(SENSOR_31018).defaultBlockState()
            .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));

        BlockEntity source = helper.getBlockEntity(localSource);
        require(source != null, "no source block entity for " + blockId);
        requireClass(blockId, source, blockId.equals(BRONZE_32102));

        MachineBlockEntity sensorBe = requireMachine(helper, localSensor);
        sensorBe.setSensorFacings(Direction.SOUTH, Direction.NORTH);

        BlockPos absoluteSource = helper.absolutePos(localSource);
        BlockPos absoluteSensor = helper.absolutePos(localSensor);

        IFluidHandler sourceHandler = sourceAt(helper.getLevel(), absoluteSource);
        require(sourceHandler != null, "no source fluid handler for " + blockId);
        int stored = sourceHandler.fill(new FluidStack(Gt6Fluids.source(input).get(), inputAmount),
            IFluidHandler.FluidAction.EXECUTE);
        require(stored == inputAmount, "source fill failed for " + input + " -> " + stored);

        FermentationProbe probe = new FermentationProbe(PROGRESSMETER, helper.getLevel(),
            absoluteSource, absoluteSensor, input, output, inputAmount, outputAmount);
        registerCleanup(helper, probe);
        PROBES.add(probe);
        return probe;
    }

    private static void startNaturalProbe(GameTestHelper helper, FermentationProbe probe) {
        helper.startSequence()
            .thenWaitUntil(() -> {
                if (!probe.done) {
                    throw new GameTestAssertException("waiting for natural fermentation post");
                }
            })
            .thenExecute(() -> {
                if (probe.failure != null) {
                    throw new GameTestAssertException(probe.failure.getMessage());
                }
            })
            .thenSucceed();
    }

    // ==================================================================
    // shared cleanup registration (per-probe)
    // ==================================================================
    private static void registerCleanup(GameTestHelper helper, Probe probe) {
        helper.testInfo.addListener(new GameTestListener() {
            @Override public void testStructureLoaded(GameTestInfo info) { }
            @Override public void testPassed(GameTestInfo info, GameTestRunner runner) { probe.finish(); }
            @Override public void testFailed(GameTestInfo info, GameTestRunner runner) { probe.finish(); }
            @Override public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) {
                probe.finish();
            }
        });
    }

    // ==================================================================
    // small shared event probe base
    // ==================================================================
    abstract static class Probe {
        final SensorMeasurementKind measurement;
        final ServerLevel level;
        final BlockPos sourcePos;
        final BlockPos sensorPos;

        int step;
        boolean started;
        boolean pending;
        volatile boolean done;
        RuntimeException failure;
        SensorReading expected;
        int expectedDisplay;
        int expectedSignal;
        java.util.Optional<SensorReading> beforeReading;
        int beforeCurrentValue;

        Probe(SensorMeasurementKind measurement, ServerLevel level, BlockPos sourcePos, BlockPos sensorPos) {
            this.measurement = measurement;
            this.level = level;
            this.sourcePos = sourcePos;
            this.sensorPos = sensorPos;
        }

        abstract void initialize();
        abstract void prepareStep();
        abstract void observeSource();
        abstract int lastStep();

        void cleanupResources() { }

        final void finish() {
            done = true;
            PROBES.remove(this);
            try {
                cleanupResources();
            } catch (RuntimeException cleanupFailure) {
                if (failure != null) {
                    failure.addSuppressed(cleanupFailure);
                } else {
                    failure = cleanupFailure;
                }
            }
        }

        final void fail(RuntimeException cause) {
            if (failure == null) {
                failure = cause;
            } else {
                failure.addSuppressed(cause);
            }
            finish();
        }

        final void fail(String message) {
            fail(new GameTestAssertException(message));
        }

        final MachineBlockEntity sensor() {
            BlockEntity be = level.getBlockEntity(sensorPos);
            if (!(be instanceof MachineBlockEntity machine)) {
                throw new GameTestAssertException("sensor missing at " + sensorPos);
            }
            return machine;
        }

        final BlockEntity sourceEntity() {
            BlockEntity be = level.getBlockEntity(sourcePos);
            if (be == null || be.isRemoved()) {
                throw new GameTestAssertException("source missing at " + sourcePos);
            }
            return be;
        }

        final void verifyPanel() {
            MachineBlockEntity sensorBe = sensor();
            SensorReading raw = sensorBe.sensorReading()
                .orElseThrow(() -> new GameTestAssertException("sensor reading missing"));
            require(raw.value() == expected.value() && raw.max() == expected.max(),
                "panel raw mismatch expected " + expected + " got " + raw);
            long clampedMax = Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, expected.max()));
            require(sensorBe.sensorState().currentValue() == (int) expected.value(),
                "currentValue mismatch expected " + (int) expected.value() + " got " + sensorBe.sensorState().currentValue());
            require(sensorBe.sensorState().currentMax() == (int) clampedMax,
                "currentMax mismatch expected " + clampedMax + " got " + sensorBe.sensorState().currentMax());

            var visual = sensorBe.sensorPanelVisual();
            require(visual != null, "sensor panel visual missing");
            require(visual.mode() == (sensorBe.sensorState().mode().legacyByte() & 0xff),
                "visual mode drift");
            require(visual.displayed() == expectedDisplay, "visual display expected " + expectedDisplay
                + " got " + visual.displayed());
            require(visual.redstone() == expectedSignal, "visual redstone expected " + expectedSignal
                + " got " + visual.redstone());
            require(visual.front() == Direction.SOUTH, "visual front expected SOUTH got " + visual.front());
            require(visual.input() == Direction.NORTH, "visual input expected NORTH got " + visual.input());

            require(sensorBe.sensorRedstoneOn(Direction.SOUTH) == expectedSignal,
                "sensorRedstoneOn SOUTH expected " + expectedSignal);
            require(sensorBe.sensorRedstoneOn(Direction.NORTH) == 0, "sensorRedstoneOn NORTH expected off");
        }
    }

    // ==================================================================
    // fermentation natural post probe
    // ==================================================================
    static final class FermentationProbe extends Probe {
        private static final int LAST_STEP = 43;
        private static final int FULL_TICKS = 41;

        final FluidId input;
        final FluidId output;
        final int inputAmount;
        final int outputAmount;

        FermentationProbe(SensorMeasurementKind measurement, ServerLevel level, BlockPos sourcePos,
                BlockPos sensorPos, FluidId input, FluidId output, int inputAmount, int outputAmount) {
            super(measurement, level, sourcePos, sensorPos);
            this.input = input;
            this.output = output;
            this.inputAmount = inputAmount;
            this.outputAmount = outputAmount;
        }

        @Override
        int lastStep() {
            return LAST_STEP;
        }

        @Override
        void initialize() {
            BlockEntity be = sourceEntity();
            var registries = level.registryAccess();
            CompoundTag saved = be.saveWithFullMetadata(registries);
            CompoundTag barrel = saved.contains("gt6modern_barrel", CompoundTag.TAG_COMPOUND)
                ? saved.getCompound("gt6modern_barrel") : new CompoundTag();
            barrel.putInt("mode", 2);
            barrel.putLong("sealed_ticks", 0L);
            saved.put("gt6modern_barrel", barrel);
            be.loadWithComponents(saved, registries);

            SensorReading raw = progress(be);
            require(raw.value() == 0L && raw.max() == 0L, "immediate raw expected0/0 got " + raw);
        }

        @Override
        void prepareStep() {
            expected = new SensorReading(step <= FULL_TICKS ? step : 0L, step <= FULL_TICKS ? FULL_TICKS : 0L);

            MachineBlockEntity sensorBe = sensor();
            var state = sensorBe.sensorState();
            state.setSetPoint(0);
            if (step == 1) {
                mode(sensorBe, SensorMode.GREATER);
                expectedDisplay = 0;
                expectedSignal = 15;
            } else if (step == 20) {
                mode(sensorBe, SensorMode.PERCENT);
                expectedDisplay = 48;
                expectedSignal = 7;
            } else if (step == FULL_TICKS || step == 42) {
                mode(sensorBe, SensorMode.FULL);
                expectedDisplay = 0;
                expectedSignal = 15;
            } else {
                mode(sensorBe, SensorMode.DISPLAY);
                expectedDisplay = (int) expected.value() & 0xFFFF;
                expectedSignal = 0;
            }
        }

        @Override
        void observeSource() {
            BlockEntity sourceBe = sourceEntity();
            SensorReading direct = progress(sourceBe);
            SensorReading adapted = presentProgressReading(SensorProgressMeasurements.measureSource(measurement, sourceBe));
            require(direct.equals(expected), "source raw expected " + expected + " got " + direct);
            require(adapted.equals(expected), "source adapter expected " + expected + " got " + adapted);

            var registries = level.registryAccess();
            CompoundTag snapshot = sourceBe.saveWithFullMetadata(registries);
            IFluidHandler handler = sourceAt(level, sourcePos);
            require(handler != null, "source adapter missing");
            SensorReading firstRepeat = progress(sourceBe);
            FluidStack fluidFirst = handler.getFluidInTank(0).copy();
            SensorReading secondRepeat = progress(sourceBe);
            FluidStack fluidSecond = handler.getFluidInTank(0).copy();
            require(firstRepeat.equals(secondRepeat), "repeat read drift");
            require(FluidStack.isSameFluidSameComponents(fluidFirst, fluidSecond)
                && fluidFirst.getAmount() == fluidSecond.getAmount(), "repeat read fluid drift");
            require(sourceBe.saveWithFullMetadata(registries).equals(snapshot),
                "repeat reads mutated NBT in observeSource");

            FluidStack actual = fluidFirst;
            if (step <= FULL_TICKS) {
                require(actual.is(Gt6Fluids.source(input).get()), "expected input fluid at step " + step);
                require(actual.getAmount() == inputAmount, "expected input amount " + inputAmount + " got " + actual);
            } else {
                require(actual.is(Gt6Fluids.source(output).get()), "expected output fluid at step " + step);
                require(actual.getAmount() == outputAmount, "expected output amount " + outputAmount + " got " + actual);
                require(direct.value() == 0L && direct.max() == 0L,
                    "completion evidence must be raw0/0, got " + direct);
            }
        }
    }

    // ==================================================================
    // server tick listeners
    // ==================================================================
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onServerTickPre(ServerTickEvent.Pre event) {
        for (Probe probe : snapshot(event.getServer())) {
            try {
                if (!probe.started) {
                    probe.initialize();
                    probe.started = true;
                } else if (probe.pending) {
                    probe.verifyPanel();
                    probe.pending = false;
                    if (probe.step == probe.lastStep()) {
                        probe.finish();
                        continue;
                    }
                    probe.step++;
                }
                probe.prepareStep();
                MachineBlockEntity sensorBe = probe.sensor();
                probe.beforeReading = sensorBe.sensorReading();
                probe.beforeCurrentValue = sensorBe.sensorState().currentValue();
            } catch (RuntimeException failure) {
                probe.fail(failure);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onServerTickPost(ServerTickEvent.Post event) {
        for (Probe probe : snapshot(event.getServer())) {
            if (!probe.started) {
                continue;
            }
            try {
                probe.observeSource();
                MachineBlockEntity sensorBe = probe.sensor();
                require(sensorBe.sensorReading().equals(probe.beforeReading),
                    "sensor reading changed during normal phase");
                require(sensorBe.sensorState().currentValue() == probe.beforeCurrentValue,
                    "currentValue changed during normal phase");
                probe.pending = true;
            } catch (RuntimeException failure) {
                probe.fail(failure);
            }
        }
    }

    private static List<Probe> snapshot(net.minecraft.server.MinecraftServer server) {
        List<Probe> result = new ArrayList<>();
        for (Probe probe : PROBES) {
            if (probe.done) {
                continue;
            }
            if (probe.level.getServer() != server) {
                continue;
            }
            result.add(probe);
        }
        return result;
    }

    // ==================================================================
    // helpers
    // ==================================================================
    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static IFluidHandler sourceAt(ServerLevel level, BlockPos absolutePos) {
        return level.getCapability(Capabilities.FluidHandler.BLOCK, absolutePos, Direction.UP);
    }

    private static IFluidHandler tank(GameTestHelper helper, BlockPos absolutePos) {
        return helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, absolutePos, Direction.UP);
    }

    private static SensorReading progress(BlockEntity be) {
        if (be instanceof BronzeDrumBlockEntity bronze) {
            SensorReading reading = bronze.progressSensorReading();
            return requireNonNull(reading, "bronze progressSensorReading");
        }
        if (be instanceof CatalogFluidStorageBlockEntity catalog) {
            SensorReading reading = catalog.progressSensorReading();
            return requireNonNull(reading, "catalog progressSensorReading");
        }
        return requireNonNull(presentProgressReading(SensorProgressMeasurements.measureSource(PROGRESSMETER, be)), "measureSource");
    }

    private static SensorReading requireNonNull(SensorReading reading, String what) {
        if (reading == null) {
            throw new GameTestAssertException(what + " returned null");
        }
        return reading;
    }

    private static void mode(MachineBlockEntity sensor, SensorMode target) {
        var state = sensor.sensorState();
        int cycles = SensorMode.values().length;
        for (int i = 0; i < cycles; i++) {
            if (state.mode() == target) {
                return;
            }
            state.cycleMode();
        }
        if (state.mode() != target) {
            throw new GameTestAssertException("could not select sensor mode " + target);
        }
    }

    private static Block requireBlock(ResourceLocation id) {
        Block block = BuiltInRegistries.BLOCK.get(id);
        if (block == null || block == Blocks.AIR) {
            throw new GameTestAssertException("missing block " + id);
        }
        return block;
    }

    private static BlockEntity requireBlockEntity(GameTestHelper helper, BlockPos local, ResourceLocation id) {
        BlockEntity be = helper.getBlockEntity(local);
        if (be == null || be.isRemoved()) {
            throw new GameTestAssertException("missing block entity for " + id + " at " + local);
        }
        return be;
    }

    private static MachineBlockEntity requireMachine(GameTestHelper helper, BlockPos local) {
        BlockEntity be = helper.getBlockEntity(local);
        if (!(be instanceof MachineBlockEntity machine)) {
            throw new GameTestAssertException("expected machine block entity at " + local);
        }
        return machine;
    }

    private static void requireClass(ResourceLocation blockId, BlockEntity be, boolean dedicated) {
        boolean ok;
        if (blockId.equals(BRONZE_32102) || blockId.equals(INVAR_32064) || blockId.equals(STAINLESS_32716)) {
            ok = be instanceof BronzeDrumBlockEntity;
        } else {
            ok = be instanceof CatalogFluidStorageBlockEntity;
        }
        if (!ok) {
            throw new GameTestAssertException("unexpected host class " + be.getClass().getName() + " for " + blockId);
        }
    }

    private static void requireRecipe(String expectedId, FluidId input, FluidId output, int inAmount, int outAmount) {
        FluidProcessingRecipe recipe = FluidProcessingRecipeManager.instance().index().findIgnoringAmounts(
                org.gt6modern.core.recipe.RecipeMapId.gt6Modern("fermenter"), 0, List.of(input),
                org.gt6modern.core.energy.EnergyTypeId.gt6Modern("heat"), Long.MAX_VALUE)
            .orElseThrow(() -> new GameTestAssertException("no fermenter recipe for " + input));
        require(recipe.id().toString().equals(expectedId),
            "recipe id expected " + expectedId + " got " + recipe.id());
        require(recipe.fluidInputs().size() == 1 && recipe.fluidOutputs().size() == 1,
            "recipe fluid arity for " + expectedId);
        require(recipe.fluidInputs().getFirst().fluidId().equals(input)
                && recipe.fluidInputs().getFirst().amountMb() == inAmount,
            "recipe input mismatch for " + expectedId);
        require(recipe.fluidOutputs().getFirst().fluidId().equals(output)
                && recipe.fluidOutputs().getFirst().amountMb() == outAmount,
            "recipe output mismatch for " + expectedId);
        require(recipe.durationTicks() == 64, "recipe duration expected64 got " + recipe.durationTicks());
        require(recipe.requiredEnergy().unitsPerTick() == 16,
            "recipe rate expected16 got " + recipe.requiredEnergy().unitsPerTick());
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void clockSpawnerLiveIntValuesAndReadPurity(GameTestHelper helper) {
        BlockPos local = new BlockPos(2, 2, 2);
        helper.setBlock(local, Blocks.SPAWNER);
        BlockEntity be = helper.getBlockEntity(local);
        require(be instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity,
            "spawner block entity expected at " + local);
        net.minecraft.world.level.block.entity.SpawnerBlockEntity spawner =
            (net.minecraft.world.level.block.entity.SpawnerBlockEntity) be;

        // Direct AT access to the live int spawnDelay field (exact, not the narrowed NBT short).
        int[] values = {-1, 0, 20, 40000, Integer.MAX_VALUE};
        for (int expectedLive : values) {
            // Explicit synchronous fixture setup: write the live int directly.
            spawner.getSpawner().spawnDelay = expectedLive;

            CompoundTag before = spawner.saveWithFullMetadata(helper.getLevel().registryAccess());

            SensorReading first = presentProgressReading(SensorProgressMeasurements.measureSource(PROGRESSMETER, spawner));
            require(first.value() == expectedLive,
                "expected live int " + expectedLive + " got value " + first.value());
            require(first.max() == Long.MAX_VALUE,
                "expected max Long.MAX_VALUE got " + first.max());
            require(spawner.getSpawner().spawnDelay == expectedLive,
                "measureSource mutated live spawnDelay " + spawner.getSpawner().spawnDelay);

            SensorReading second = presentProgressReading(SensorProgressMeasurements.measureSource(PROGRESSMETER, spawner));
            require(second.value() == expectedLive,
                "second read expected " + expectedLive + " got " + second.value());
            require(second.max() == Long.MAX_VALUE,
                "second read expected max Long.MAX_VALUE got " + second.max());
            require(spawner.getSpawner().spawnDelay == expectedLive,
                "second read mutated live spawnDelay " + spawner.getSpawner().spawnDelay);

            CompoundTag after = spawner.saveWithFullMetadata(helper.getLevel().registryAccess());
            require(after.equals(before), "saveWithFullMetadata changed after reads for " + expectedLive);

            if (expectedLive > 32767) {
                // Serialization narrows to short; the bridge must not read this narrowed value.
                require(before.getShort("Delay") != expectedLive,
                    "expected narrowed short to differ from live int " + expectedLive
                        + " got " + before.getShort("Delay"));
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void clockSpawnerNaturalCountdownAndPause(GameTestHelper helper) {
        BlockPos localSource = new BlockPos(2, 2, 2);
        BlockPos localSensor = localSource.south();

        helper.setBlock(localSource, Blocks.SPAWNER);
        BlockEntity be = helper.getBlockEntity(localSource);
        require(be instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity,
            "spawner block entity expected at " + localSource);
        net.minecraft.world.level.block.entity.SpawnerBlockEntity spawner =
            (net.minecraft.world.level.block.entity.SpawnerBlockEntity) be;

        helper.setBlock(localSensor, requireBlock(SENSOR_31018).defaultBlockState()
            .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        requireMachine(helper, localSensor).setSensorFacings(Direction.SOUTH, Direction.NORTH);

        BlockPos sourceAbs = helper.absolutePos(localSource);
        BlockPos sensorAbs = helper.absolutePos(localSensor);
        ServerLevel level = helper.getLevel();

        // Actual SpawnerBlockEntity serializes the BaseSpawner fields at the TOP LEVEL.
        CompoundTag root = spawner.saveWithFullMetadata(level.registryAccess());
        root.putShort("RequiredPlayerRange", (short) 1);
        root.putShort("MaxNearbyEntities", (short) 6);
        spawner.loadWithComponents(root, level.registryAccess());

        // Initialize the live countdown ONCE; no further test-side mutation.
        spawner.getSpawner().spawnDelay = 40000;

        SpawnerProbe probe = new SpawnerProbe(level, sourceAbs, sensorAbs);
        registerCleanup(helper, probe);
        PROBES.add(probe);

        helper.startSequence()
            .thenWaitUntil(() -> {
                if (!probe.done) {
                    throw new GameTestAssertException("waiting for natural spawner post");
                }
            })
            .thenExecute(() -> {
                if (probe.failure != null) {
                    throw new GameTestAssertException("Spawner probe failed: " + probe.failure);
                }
            })
            .thenSucceed();
    }

    static final class SpawnerProbe extends Probe {
        private net.neoforged.neoforge.common.util.FakePlayer ownedPlayer;

        SpawnerProbe(ServerLevel level, BlockPos source, BlockPos sensor) {
            super(PROGRESSMETER, level, source, sensor);
        }

        private net.minecraft.world.level.block.entity.SpawnerBlockEntity spawner() {
            BlockEntity be = sourceEntity();
            require(be instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity,
                "actual SpawnerBlockEntity expected at " + sourcePos);
            return (net.minecraft.world.level.block.entity.SpawnerBlockEntity) be;
        }

        private boolean nearby() {
            return level.hasNearbyAlivePlayer(
                (double) sourcePos.getX() + 0.5,
                (double) sourcePos.getY() + 0.5,
                (double) sourcePos.getZ() + 0.5,
                1D);
        }

        private void setExpected(long expectedValue) {
            expected = new SensorReading(expectedValue, Long.MAX_VALUE);
        }

        @Override
        void initialize() {
            require(!nearby(), "no nearby player expected during initialize");
            require(spawner().getSpawner().spawnDelay == 40000,
                "live spawnDelay expected 40000 got " + spawner().getSpawner().spawnDelay);
        }

        @Override
        void prepareStep() {
            MachineBlockEntity sensorBe = sensor();
            sensorBe.sensorState().setSetPoint(1);

            switch (step) {
                case 0 -> {
                    mode(sensorBe, SensorMode.DISPLAY);
                    setExpected(40000L);
                    expectedDisplay = 40000;
                    expectedSignal = 0;
                }
                case 1 -> {
                    mode(sensorBe, SensorMode.GREATER);
                    setExpected(40000L);
                    expectedDisplay = 1;
                    expectedSignal = 15;
                }
                case 2 -> {
                    mode(sensorBe, SensorMode.PERCENT);
                    setExpected(40000L);
                    expectedDisplay = 0;
                    expectedSignal = 0;
                }
                case 3 -> {
                    mode(sensorBe, SensorMode.DISPLAY);
                    setExpected(39999L);
                    expectedDisplay = 39999;
                    expectedSignal = 0;
                    // Simulated player for spawner range acceptance. NOT human/multiplayer acceptance.
                    net.neoforged.neoforge.common.util.FakePlayer player =
                        new net.neoforged.neoforge.common.util.FakePlayer(level,
                            new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "b04-clock-player"));
                    // Store owned player BEFORE adding so failure cleanup removes it.
                    ownedPlayer = player;
                    player.moveTo(sourcePos.getX() + 0.5D, sourcePos.getY() + 0.5D, sourcePos.getZ() + 0.5D);
                    level.addNewPlayer(player);
                    require(level.players().contains(player), "owned player not in level.players");
                    require(player.isAlive(), "owned player not alive");
                    require(!player.isSpectator(), "owned player is spectator");
                    require(nearby(), "owned player not nearby factor");
                }
                case 4 -> {
                    mode(sensorBe, SensorMode.DISPLAY);
                    setExpected(39998L);
                    expectedDisplay = 39998;
                    expectedSignal = 0;
                }
                case 5 -> {
                    mode(sensorBe, SensorMode.FULL);
                    setExpected(39997L);
                    expectedDisplay = 1;
                    expectedSignal = 0;
                }
                case 6 -> {
                    mode(sensorBe, SensorMode.DISPLAY);
                    setExpected(39997L);
                    expectedDisplay = 39997;
                    expectedSignal = 0;
                    // Remove only the owned player BEFORE this natural level tick.
                    if (ownedPlayer != null) {
                        net.neoforged.neoforge.common.util.FakePlayer player = ownedPlayer;
                        level.removePlayerImmediately(player,
                            net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
                        require(!level.players().contains(player), "owned player still in level.players");
                        require(!nearby(), "owned player still nearby factor");
                        ownedPlayer = null;
                    }
                }
                case 7 -> {
                    mode(sensorBe, SensorMode.FULL);
                    setExpected(39997L);
                    expectedDisplay = 1;
                    expectedSignal = 0;
                }
                case 8 -> {
                    mode(sensorBe, SensorMode.NOT_FULL);
                    setExpected(39997L);
                    expectedDisplay = 1;
                    expectedSignal = 15;
                }
                default -> {
                    throw new GameTestAssertException("unexpected spawner probe step " + step);
                }
            }
        }

        @Override
        void observeSource() {
            net.minecraft.world.level.block.entity.SpawnerBlockEntity spawner = spawner();
            require(spawner.getSpawner().spawnDelay == expected.value(),
                "step " + step + " live spawnDelay expected " + expected.value()
                    + " got " + spawner.getSpawner().spawnDelay);

            SensorReading before = presentProgressReading(SensorProgressMeasurements.measureSource(PROGRESSMETER, spawner));
            require(before.value() == expected.value() && before.max() == expected.max(),
                "step " + step + " raw expected " + expected + " got " + before);
            SensorReading after = presentProgressReading(SensorProgressMeasurements.measureSource(PROGRESSMETER, spawner));
            require(after.value() == expected.value() && after.max() == expected.max(),
                "step " + step + " second raw expected " + expected + " got " + after);
            require(spawner.getSpawner().spawnDelay == expected.value(),
                "step " + step + " raw reads mutated live spawnDelay " + spawner.getSpawner().spawnDelay);

            boolean expectedNearby = step >= 3 && step <= 5;
            require(nearby() == expectedNearby,
                "step " + step + " nearby expected " + expectedNearby + " got " + nearby());
        }

        @Override
        int lastStep() {
            return 8;
        }

        @Override
        void cleanupResources() {
            if (ownedPlayer != null) {
                net.neoforged.neoforge.common.util.FakePlayer player = ownedPlayer;
                ownedPlayer = null;
                if (!player.isRemoved()) {
                    level.removePlayerImmediately(player,
                        net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
                }
            }
        }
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
