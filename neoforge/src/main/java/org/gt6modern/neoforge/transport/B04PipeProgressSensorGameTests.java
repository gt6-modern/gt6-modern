// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = "gt6modern")
public final class B04PipeProgressSensorGameTests {

    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_pipe_progress";

    private static final ResourceLocation SENSOR_31018 = ResourceLocation.parse("gt6modern:machine/sensor/31018");

    private static final List<Probe> PROBES = new ArrayList<>();

    // ------------------------------------------------------------------
    // item async: source ticker before middle/outlet ticker
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void itemProgressSourceTickerFirst(GameTestHelper helper) {
        ItemProbe probe = setupItemAsync(helper, true);
        startItem(helper, probe);
    }

    // ------------------------------------------------------------------
    // item async: middle/outlet ticker before source ticker
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void itemProgressOutletTickerFirst(GameTestHelper helper) {
        ItemProbe probe = setupItemAsync(helper, false);
        startItem(helper, probe);
    }

    private static ItemProbe setupItemAsync(GameTestHelper helper, boolean sourceTickerFirst) {
        BlockPos sourceRel = new BlockPos(2, 2, 3);
        BlockPos middleRel = new BlockPos(3, 2, 3);
        BlockPos outletRel = new BlockPos(4, 2, 3);
        BlockPos chestRel = new BlockPos(5, 2, 3);
        BlockPos sensorRel = middleRel.south();
        BlockPos lampRel = sensorRel.south();

        helper.setBlock(sourceRel, pipe(25003));
        helper.setBlock(middleRel, pipe(25003));
        helper.setBlock(outletRel, pipe(25003));
        helper.setBlock(chestRel, Blocks.CHEST.defaultBlockState());
        helper.setBlock(sensorRel, requireBlock(SENSOR_31018).defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        helper.setBlock(lampRel, Blocks.REDSTONE_LAMP.defaultBlockState()
                .setValue(BlockStateProperties.LIT, false));

        MachineBlockEntity sensorBe = requireMachine(helper, sensorRel);
        sensorBe.setSensorFacings(Direction.SOUTH, Direction.NORTH);
        cycleTo(requireMachine(helper, sensorRel), SensorMode.GREATER);
        sensorBe.sensorState().setSetPoint(0);

        CatalogTransportBlockEntity source = node(helper, sourceRel);
        require(source.definition().channelCount() >= 1, "source channel count");
        require(source.definition().capacity() > 0L, "source capacity");

        ItemProbe probe = new ItemProbe(helper.getLevel(),
                helper.absolutePos(sourceRel), helper.absolutePos(middleRel),
                helper.absolutePos(outletRel), helper.absolutePos(chestRel),
                helper.absolutePos(sensorRel), helper.absolutePos(lampRel),
                sourceTickerFirst);
        PROBES.add(probe);
        registerCleanup(helper, probe);
        helper.runAfterDelay(199L, () -> PROBES.remove(probe));
        return probe;
    }

    private static void startItem(GameTestHelper helper, ItemProbe probe) {
        helper.startSequence().thenWaitUntil(() -> {
            if (!probe.done) {
                throw new GameTestAssertException("waiting for item progress post");
            }
        }).thenExecute(() -> {
            if (probe.failure != null) {
                throw new GameTestAssertException("Item progress probe failed: " + probe.failure);
            }
        }).thenSucceed();
    }

    // ------------------------------------------------------------------
    // fluid async: 26123 source -> bronze pipe sink
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void fluidProgressFlowAndIdle(GameTestHelper helper) {
        BlockPos sourceRel = new BlockPos(2, 2, 3);
        BlockPos sinkRel = new BlockPos(3, 2, 3);
        BlockPos sensorRel = sourceRel.south();
        BlockPos lampRel = sensorRel.south();

        helper.setBlock(sourceRel, pipe(26123));
        helper.setBlock(sinkRel, Gt6Blocks.BRONZE_FLUID_PIPE.get().defaultBlockState());
        helper.setBlock(sensorRel, requireBlock(SENSOR_31018).defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        helper.setBlock(lampRel, Blocks.REDSTONE_LAMP.defaultBlockState()
                .setValue(BlockStateProperties.LIT, false));

        MachineBlockEntity sensorBe = requireMachine(helper, sensorRel);
        sensorBe.setSensorFacings(Direction.SOUTH, Direction.NORTH);
        cycleTo(sensorBe, SensorMode.GREATER);
        sensorBe.sensorState().setSetPoint(0);

        node(helper, sourceRel);
        require(helper.getBlockEntity(sinkRel) instanceof BronzeFluidPipeBlockEntity,
                "expected bronze fluid pipe at " + sinkRel + " got " + helper.getBlockEntity(sinkRel));

        FluidProbe probe = new FluidProbe(helper.getLevel(),
                helper.absolutePos(sourceRel), helper.absolutePos(sinkRel),
                helper.absolutePos(sensorRel), helper.absolutePos(lampRel));
        PROBES.add(probe);
        registerCleanup(helper, probe);
        helper.runAfterDelay(199L, () -> PROBES.remove(probe));
        helper.startSequence().thenWaitUntil(() -> {
            if (!probe.done) {
                throw new GameTestAssertException("waiting for fluid progress post");
            }
        }).thenExecute(() -> {
            if (probe.failure != null) {
                throw new GameTestAssertException("Fluid progress probe failed: " + probe.failure);
            }
        }).thenSucceed();
    }

    // ------------------------------------------------------------------
    // synchronous fluid: long int-slice exact
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void fluidProgressLongSlices(GameTestHelper helper) {
        BlockPos sourceRel = new BlockPos(3, 2, 3);
        BlockPos receiverRel = new BlockPos(4, 2, 3);
        BlockPos tinyRel = new BlockPos(3, 2, 4);

        helper.setBlock(sourceRel, pipe(26604));
        helper.setBlock(receiverRel, pipe(26604));
        helper.setBlock(tinyRel, pipe(26120));

        BlockPos sourceAbs = helper.absolutePos(sourceRel);
        BlockState sourceState = helper.getBlockState(sourceRel);

        CatalogTransportBlockEntity sourceBe = node(helper, sourceRel);
        CatalogTransportBlockEntity receiverBe = node(helper, receiverRel);
        CatalogTransportBlockEntity tinyBe = node(helper, tinyRel);

        require(sourceBe.definition().capacity() == 24_000_000_000L,
                "source capacity " + sourceBe.definition().capacity());
        require(receiverBe.definition().capacity() == 24_000_000_000L,
                "receiver capacity " + receiverBe.definition().capacity());
        require(tinyBe.definition().capacity() == 150L,
                "tiny capacity " + tinyBe.definition().capacity());

        FluidStack identity = plainWater(1);
        IFluidHandler sourceHandler = fluidHandler(helper, sourceRel, Direction.UP);
        IFluidHandler receiverHandler = fluidHandler(helper, receiverRel, Direction.UP);
        IFluidHandler tinyHandler = fluidHandler(helper, tinyRel, Direction.UP);

        fillLong(sourceHandler, identity, 24_000_000_000L);
        fillLong(receiverHandler, identity, 21_000_000_000L);

        require(tinyHandler.getFluidInTank(0).getAmount() == 0, "tiny must start empty");

        CatalogTransportBlockEntity.serverTick(helper.getLevel(), sourceAbs, sourceState, sourceBe);

        require(sourceBe.fluidPipeRuntime().storedAmount(0) == 20_999_999_850L,
                "source amount " + sourceBe.fluidPipeRuntime().storedAmount(0));
        require(receiverBe.fluidPipeRuntime().storedAmount(0) == 24_000_000_000L,
                "receiver amount " + receiverBe.fluidPipeRuntime().storedAmount(0));
        require(tinyBe.fluidPipeRuntime().storedAmount(0) == 150L,
                "tiny amount " + tinyBe.fluidPipeRuntime().storedAmount(0));

        long expected = 3_000_000_150L;
        Optional<SensorReading> sourceRead = sourceBe.fluidPipeProgressReading();
        require(sourceRead.isPresent(), "source progress reading missing");
        require(sourceRead.get().value() == expected,
                "source progress " + sourceRead.get().value() + " expected " + expected);
        long maxWindow = sourceBe.definition().capacity() * sourceBe.definition().channelCount();
        require(sourceRead.get().max() == maxWindow,
                "source max " + sourceRead.get().max() + " expected " + maxWindow);

        require(receiverBe.fluidPipeProgressReading().orElseThrow().value() == 0L, "receiver progress");
        require(tinyBe.fluidPipeProgressReading().orElseThrow().value() == 0L, "tiny progress");

        CompoundTag savedSource = sourceBe.fluidPipeRuntime().save(helper.getLevel().registryAccess());
        CompoundTag savedReceiver = receiverBe.fluidPipeRuntime().save(helper.getLevel().registryAccess());
        CompoundTag savedTiny = tinyBe.fluidPipeRuntime().save(helper.getLevel().registryAccess());

        // repeated reads
        require(sourceBe.fluidPipeProgressReading().orElseThrow().value() == expected,
                "repeated read changed value");

        long amountBefore = sourceBe.fluidPipeRuntime().storedAmount(0);

        CatalogTransportBlockEntity.serverTick(helper.getLevel(), sourceAbs, sourceState, sourceBe);

        require(sourceBe.fluidPipeRuntime().storedAmount(0) == amountBefore,
                "duplicate ticker changed stored amount");
        require(sourceBe.fluidPipeProgressReading().orElseThrow().value() == expected,
                "duplicate ticker changed progress");

        require(savedSource.equals(sourceBe.fluidPipeRuntime().save(helper.getLevel().registryAccess())),
                "source NBT changed after repeated reads");
        require(savedReceiver.equals(receiverBe.fluidPipeRuntime().save(helper.getLevel().registryAccess())),
                "receiver NBT changed after repeated reads");
        require(savedTiny.equals(tinyBe.fluidPipeRuntime().save(helper.getLevel().registryAccess())),
                "tiny NBT changed after repeated reads");

        helper.succeed();
    }

    // ------------------------------------------------------------------
    // synchronous fluid: partial / limited room into prefilled tiny
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void fluidProgressPartialLimitedRoom(GameTestHelper helper) {
        BlockPos sourceRel = new BlockPos(2, 2, 3);
        BlockPos tinyRel = new BlockPos(3, 2, 3);

        helper.setBlock(sourceRel, pipe(26123));
        helper.setBlock(tinyRel, pipe(26120));

        BlockPos sourceAbs = helper.absolutePos(sourceRel);
        BlockState sourceState = helper.getBlockState(sourceRel);

        CatalogTransportBlockEntity sourceBe = node(helper, sourceRel);
        CatalogTransportBlockEntity tinyBe = node(helper, tinyRel);

        IFluidHandler sourceHandler = fluidHandler(helper, sourceRel, Direction.UP);
        IFluidHandler tinyHandler = fluidHandler(helper, tinyRel, Direction.UP);

        require(sourceHandler.getTankCapacity(0) == 1800, "source capacity " + sourceHandler.getTankCapacity(0));
        require(tinyHandler.getTankCapacity(0) == 150, "tiny capacity " + tinyHandler.getTankCapacity(0));

        applyFill(sourceHandler, plainWater(1800));
        applyFill(tinyHandler, plainWater(100));

        CatalogTransportBlockEntity.serverTick(helper.getLevel(), sourceAbs, sourceState, sourceBe);

        require(tinyBe.fluidPipeRuntime().storedAmount(0) == 150L,
                "tiny amount " + tinyBe.fluidPipeRuntime().storedAmount(0));
        require(sourceBe.fluidPipeRuntime().storedAmount(0) == 1750L,
                "source amount " + sourceBe.fluidPipeRuntime().storedAmount(0));
        require(sourceBe.fluidPipeProgressReading().orElseThrow().value() == 50L,
                "progress " + sourceBe.fluidPipeProgressReading().orElseThrow().value());

        helper.succeed();
    }

    // ------------------------------------------------------------------
    // synchronous fluid: mixed cauldron + tiny, accounting only real pipe slices
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void fluidProgressMixedCauldronAndTiny(GameTestHelper helper) {
        BlockPos sourceRel = new BlockPos(3, 2, 3);
        BlockPos cauldronRel = new BlockPos(4, 2, 3);
        BlockPos tinyRel = new BlockPos(3, 2, 4);

        helper.setBlock(sourceRel, pipe(26123));
        helper.setBlock(cauldronRel, Blocks.CAULDRON.defaultBlockState());
        helper.setBlock(tinyRel, pipe(26120));

        BlockPos sourceAbs = helper.absolutePos(sourceRel);
        BlockState sourceState = helper.getBlockState(sourceRel);

        CatalogTransportBlockEntity sourceBe = node(helper, sourceRel);
        CatalogTransportBlockEntity tinyBe = node(helper, tinyRel);

        IFluidHandler sourceHandler = fluidHandler(helper, sourceRel, Direction.UP);
        IFluidHandler tinyHandler = fluidHandler(helper, tinyRel, Direction.UP);

        applyFill(sourceHandler, plainWater(1800));

        require(tinyHandler.getFluidInTank(0).getAmount() == 0, "tiny must start empty");

        CatalogTransportBlockEntity.serverTick(helper.getLevel(), sourceAbs, sourceState, sourceBe);

        require(sourceBe.fluidPipeRuntime().storedAmount(0) == 650L,
                "source amount " + sourceBe.fluidPipeRuntime().storedAmount(0));
        require(tinyBe.fluidPipeRuntime().storedAmount(0) == 150L,
                "tiny amount " + tinyBe.fluidPipeRuntime().storedAmount(0));
        require(sourceBe.fluidPipeProgressReading().orElseThrow().value() == 150L,
                "progress " + sourceBe.fluidPipeProgressReading().orElseThrow().value()
                        + " must exclude cauldron contribution");
        BlockState cauldronState = helper.getBlockState(cauldronRel);
        require(cauldronState.is(Blocks.WATER_CAULDRON), "cauldron must be WATER_CAULDRON but was " + cauldronState);
        require(cauldronState.getValue(LayeredCauldronBlock.LEVEL) == 3,
                "cauldron level " + cauldronState.getValue(LayeredCauldronBlock.LEVEL));

        helper.succeed();
    }

    // ------------------------------------------------------------------
    // synchronous fluid: cauldron-only produces zero progress
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void fluidProgressCauldronOnlyZero(GameTestHelper helper) {
        BlockPos sourceRel = new BlockPos(2, 2, 3);
        BlockPos cauldronRel = new BlockPos(3, 2, 3);

        helper.setBlock(sourceRel, pipe(26123));
        helper.setBlock(cauldronRel, Blocks.CAULDRON.defaultBlockState());

        BlockPos sourceAbs = helper.absolutePos(sourceRel);
        BlockState sourceState = helper.getBlockState(sourceRel);
        CatalogTransportBlockEntity sourceBe = node(helper, sourceRel);

        IFluidHandler sourceHandler = fluidHandler(helper, sourceRel, Direction.UP);
        applyFill(sourceHandler, plainWater(1000));

        CatalogTransportBlockEntity.serverTick(helper.getLevel(), sourceAbs, sourceState, sourceBe);

        BlockState cauldronState = helper.getBlockState(cauldronRel);
        require(cauldronState.getBlock() instanceof LayeredCauldronBlock,
                "cauldron state " + cauldronState);
        require(cauldronState.is(Blocks.WATER_CAULDRON), "not water cauldron " + cauldronState);
        require(cauldronState.getValue(LayeredCauldronBlock.LEVEL) == 3,
                "cauldron level " + cauldronState.getValue(LayeredCauldronBlock.LEVEL));

        require(sourceHandler.getFluidInTank(0).getAmount() == 0,
                "source amount " + sourceHandler.getFluidInTank(0).getAmount());

        require(sourceBe.fluidPipeProgressReading().orElseThrow().value() == 0L,
                "cauldron-only progress " + sourceBe.fluidPipeProgressReading().orElseThrow().value());

        helper.succeed();
    }

    // ------------------------------------------------------------------
    // synchronous fluid: 26125 multi-channel alpha/beta
    // ------------------------------------------------------------------
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void fluidProgressMultiChannelPartial(GameTestHelper helper) {
        BlockPos sourceRel = new BlockPos(2, 2, 3);
        BlockPos sinkRel = new BlockPos(3, 2, 3);

        helper.setBlock(sourceRel, pipe(26125));
        helper.setBlock(sinkRel, Gt6Blocks.BRONZE_FLUID_PIPE.get().defaultBlockState());

        BlockPos sourceAbs = helper.absolutePos(sourceRel);
        BlockState sourceState = helper.getBlockState(sourceRel);

        CatalogTransportBlockEntity sourceBe = node(helper, sourceRel);
        require(helper.getBlockEntity(sinkRel) instanceof BronzeFluidPipeBlockEntity,
                "expected bronze fluid pipe at " + sinkRel + " got " + helper.getBlockEntity(sinkRel));

        require(sourceBe.definition().channelCount() == 4,
                "26125 must have exactly 4 channels but had " + sourceBe.definition().channelCount());

        IFluidHandler sourceHandler = fluidHandler(helper, sourceRel, Direction.UP);
        IFluidHandler sinkHandler = fluidHandler(helper, sinkRel, Direction.UP);

        require(sourceHandler.getTanks() >= 2, "source must expose 2 tanks, was " + sourceHandler.getTanks());

        FluidStack alpha = water("alpha", 100);
        FluidStack beta = water("beta", 900);

        int filledAlpha = sourceHandler.fill(alpha, IFluidHandler.FluidAction.EXECUTE);
        require(filledAlpha == 100, "alpha fill " + filledAlpha);
        int filledBeta = sourceHandler.fill(beta, IFluidHandler.FluidAction.EXECUTE);
        require(filledBeta == 900, "beta fill " + filledBeta);
        int sinkBeta = sinkHandler.fill(water("beta", 100), IFluidHandler.FluidAction.EXECUTE);
        require(sinkBeta == 100, "sink beta prefill " + sinkBeta);

        CatalogTransportBlockEntity.serverTick(helper.getLevel(), sourceAbs, sourceState, sourceBe);

        FluidStack[] expectedSource = {water("alpha", 100), water("beta", 450)};
        for (int i = 0; i < 2; i++) {
            FluidStack actual = sourceHandler.getFluidInTank(i);
            require(FluidStack.isSameFluidSameComponents(actual, expectedSource[i]),
                    "source tank " + i + " identity mismatch " + actual);
            require(actual.getAmount() == expectedSource[i].getAmount(),
                    "source tank " + i + " amount " + actual.getAmount()
                            + " expected " + expectedSource[i].getAmount());
        }
        require(sinkHandler.getFluidInTank(0).getAmount() == 550,
                "sink amount " + sinkHandler.getFluidInTank(0).getAmount());

        require(sourceBe.fluidPipeProgressReading().orElseThrow().value() == 450L,
                "progress " + sourceBe.fluidPipeProgressReading().orElseThrow().value());
        long maxWindow = sourceBe.definition().capacity() * sourceBe.definition().channelCount();
        require(sourceBe.fluidPipeProgressReading().orElseThrow().max() == maxWindow,
                "max " + sourceBe.fluidPipeProgressReading().orElseThrow().max()
                        + " expected " + maxWindow);

        helper.succeed();
    }

    // ------------------------------------------------------------------
    // event handling
    // ------------------------------------------------------------------
    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onPostNormal(ServerTickEvent.Post event) {
        List<Probe> copy = new ArrayList<>(PROBES);
        for (Probe probe : copy) {
            if (probe.level.getServer() != event.getServer() || probe.done) continue;
            try {
                if (probe instanceof ItemProbe item) {
                    stepItem(item, event);
                } else if (probe instanceof FluidProbe fluid) {
                    stepFluid(fluid, event);
                }
            } catch (RuntimeException ex) {
                failProbe(probe, ex);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPreHighest(ServerTickEvent.Pre event) {
        List<Probe> copy = new ArrayList<>(PROBES);
        for (Probe probe : copy) {
            if (probe.level.getServer() != event.getServer() || probe.done) continue;
            try {
                if (probe instanceof ItemProbe item) {
                    stepItemPre(item, event);
                } else if (probe instanceof FluidProbe fluid) {
                    stepFluidPre(fluid, event);
                }
            } catch (RuntimeException ex) {
                failProbe(probe, ex);
            }
        }
    }

    private static void stepItem(ItemProbe probe, ServerTickEvent.Post event) {
        ServerLevel level = probe.level;
        CatalogTransportBlockEntity source = nodeAt(level, probe.source);
        CatalogTransportBlockEntity middle = nodeAt(level, probe.middle);
        CatalogTransportBlockEntity outlet = nodeAt(level, probe.outlet);
        MachineBlockEntity sensorBe = requireMachine(level, probe.sensor);

        switch (probe.phase) {
            case 0 -> {
                int tick = event.getServer().getTickCount();
                if (tick % 20 == 18 || tick % 20 == 19 || tick % 20 == 0) return;
                if (Math.floorMod(level.getGameTime(), 20L) != 10L) return;

                probe.beforeReading = sensorBe.sensorReading();
                probe.beforeCurrentValue = sensorBe.sensorState().currentValue();

                IItemHandler sourceInv = itemHandler(level, probe.source, Direction.UP);
                require(sourceInv.getSlots() >= 2, "source slots " + sourceInv.getSlots());
                long cap = source.definition().capacity();
                require(cap > 0L, "source capacity " + cap);

                require(sourceInv.insertItem(0, new ItemStack(Items.IRON_INGOT, 1), false).isEmpty(),
                        "insert iron");
                require(sourceInv.insertItem(1, new ItemStack(Items.GOLD_INGOT, 64), false).isEmpty(),
                        "insert gold");

                require(middle.itemPipeRuntime().state().snapshot().transfers() == 0L, "middle initial transfers");
                require(outlet.itemPipeRuntime().state().snapshot().transfers() == 0L, "outlet initial transfers");

                if (probe.sourceTickerFirst) {
                    runTicker(level, probe.source, source);
                    runTicker(level, probe.source, source);
                    runTicker(level, probe.middle, middle);
                    runTicker(level, probe.outlet, outlet);
                } else {
                    runTicker(level, probe.middle, middle);
                    runTicker(level, probe.outlet, outlet);
                    runTicker(level, probe.source, source);
                    runTicker(level, probe.source, source);
                }

                int chest = count(itemHandler(level, probe.chest, Direction.UP));
                require(chest == 65, "chest count " + chest);

                long expectedRead = 128L;
                long expectedMax = cap * 64L;
                long expectedCounterWindow = Math.floorDiv(level.getGameTime(), 20L);
                for (CatalogTransportBlockEntity node : List.of(source, middle, outlet)) {
                    var snap = node.itemPipeRuntime().state().snapshot();
                    require(snap.transfers() == 2L,
                            "node " + node.getBlockPos() + " transfers " + snap.transfers());
                    require(snap.counterWindow() == expectedCounterWindow,
                            "node " + node.getBlockPos() + " counterWindow " + snap.counterWindow()
                                    + " expected " + expectedCounterWindow);
                    long nodeMax = node.definition().capacity() * 64L;
                    require(nodeMax == expectedMax,
                            "node " + node.getBlockPos() + " max " + nodeMax + " expected " + expectedMax);
                }

                probe.activeGameTime = level.getGameTime();
                long windowStart = Math.floorDiv(probe.activeGameTime, 20L) * 20L;

                probe.saveSource = source.itemPipeRuntime().save(level.registryAccess());
                probe.saveMiddle = middle.itemPipeRuntime().save(level.registryAccess());
                probe.saveOutlet = outlet.itemPipeRuntime().save(level.registryAccess());

                for (CatalogTransportBlockEntity node : List.of(source, middle, outlet)) {
                    Optional<SensorReading> read = node.itemPipeProgressReading(probe.activeGameTime);
                    require(read.isPresent(), "node " + node.getBlockPos() + " reading missing");
                    require(read.get().value() == 128L,
                            "node " + node.getBlockPos() + " value " + read.get().value());
                    require(read.get().max() == node.definition().capacity() * 64L,
                            "node " + node.getBlockPos() + " max " + read.get().max());
                }

                // future-window read: different window -> value 0, same max
                long futureTime = windowStart + 20L;
                for (CatalogTransportBlockEntity node : List.of(source, middle, outlet)) {
                    Optional<SensorReading> future = node.itemPipeProgressReading(futureTime);
                    require(future.isPresent(), "future read missing at " + node.getBlockPos());
                    require(future.get().value() == 0L,
                            "future value " + future.get().value() + " at " + node.getBlockPos());
                    require(future.get().max() == node.definition().capacity() * 64L,
                            "future max " + future.get().max() + " at " + node.getBlockPos());
                }

                require(probe.saveSource.equals(source.itemPipeRuntime().save(level.registryAccess())),
                        "source NBT changed across reads");
                require(probe.saveMiddle.equals(middle.itemPipeRuntime().save(level.registryAccess())),
                        "middle NBT changed across reads");
                require(probe.saveOutlet.equals(outlet.itemPipeRuntime().save(level.registryAccess())),
                        "outlet NBT changed across reads");

                MachineBlockEntity.serverTick(level, probe.sensor,
                        level.getBlockState(probe.sensor), sensorBe);
                SensorReading afterTick = sensorBe.sensorReading().orElse(null);
                require(Objects.equals(afterTick, probe.beforeReading.orElse(null)),
                        "normal sensor ticker changed reading: " + afterTick);
                require(sensorBe.sensorState().currentValue() == probe.beforeCurrentValue,
                        "normal sensor ticker changed currentValue: " + sensorBe.sensorState().currentValue());

                probe.phase = 1;
            }
            case 2 -> {
                long gameTime = level.getGameTime();
                if (Math.floorDiv(gameTime, 20L) == Math.floorDiv(probe.activeGameTime, 20L)) {
                    return; // wait until next window Post
                }

                for (CatalogTransportBlockEntity node : List.of(source, middle, outlet)) {
                    var snap = node.itemPipeRuntime().state().snapshot();
                    require(snap.transfers() == 2L,
                            "idle transfers changed " + snap.transfers() + " at " + node.getBlockPos());
                    long expectedIdleWindow = Math.floorDiv(probe.activeGameTime, 20L);
                    require(snap.counterWindow() == expectedIdleWindow,
                            "idle counterWindow changed " + snap.counterWindow() + " expected " + expectedIdleWindow
                                    + " at " + node.getBlockPos());

                    Optional<SensorReading> hostRead = node.itemPipeProgressReading(gameTime);
                    require(hostRead.isPresent(), "idle host read missing");
                    require(hostRead.get().value() == 0L,
                            "host projection not zero in idle window: " + hostRead.get().value());
                    require(hostRead.get().max() == node.definition().capacity() * 64L,
                            "idle host max " + hostRead.get().max());
                }

                SensorReading reading = sensorBe.sensorReading().orElseThrow();
                require(reading.value() == 128L,
                        "pre-LOWEST idle sensor value " + reading.value() + " should still be 128");

                require(probe.saveSource.equals(source.itemPipeRuntime().save(level.registryAccess())),
                        "source NBT changed across idle window");
                require(probe.saveMiddle.equals(middle.itemPipeRuntime().save(level.registryAccess())),
                        "middle NBT changed across idle window");
                require(probe.saveOutlet.equals(outlet.itemPipeRuntime().save(level.registryAccess())),
                        "outlet NBT changed across idle window");

                probe.phase = 3;
            }
            default -> {
            }
        }
    }

    private static void stepItemPre(ItemProbe probe, ServerTickEvent.Pre event) {
        CatalogTransportBlockEntity source = nodeAt(probe.level, probe.source);
        MachineBlockEntity sensorBe = requireMachine(probe.level, probe.sensor);
        switch (probe.phase) {
            case 1 -> {
                SensorReading reading = sensorBe.sensorReading().orElseThrow();
                require(reading.value() == 128L, "committed value " + reading.value());
                require(reading.max() == source.definition().capacity() * 64L,
                        "committed max " + reading.max());
                require(sensorBe.sensorState().currentValue() == 128,
                        "currentValue " + sensorBe.sensorState().currentValue());
                require(sensorBe.sensorState().currentMax() == source.definition().capacity() * 64L,
                        "currentMax " + sensorBe.sensorState().currentMax());
                require(sensorBe.sensorState().redstone() == 15,
                        "redstone " + sensorBe.sensorState().redstone());
                require(sensorBe.sensorRedstoneOn(Direction.SOUTH) == 15,
                        "sensor redstone power " + sensorBe.sensorRedstoneOn(Direction.SOUTH));
                BlockState lampState = probe.level.getBlockState(probe.lamp);
                require(lampState.getValue(BlockStateProperties.LIT), "lamp not lit");
                probe.phase = 2;
            }
            case 3 -> {
                SensorReading reading = sensorBe.sensorReading().orElseThrow();
                require(reading.value() == 0L, "idle committed value " + reading.value());
                require(reading.max() == source.definition().capacity() * 64L,
                        "idle committed max " + reading.max());
                require(sensorBe.sensorState().currentValue() == 0,
                        "idle currentValue " + sensorBe.sensorState().currentValue());
                require(sensorBe.sensorState().redstone() == 0,
                        "idle redstone " + sensorBe.sensorState().redstone());
                probe.phase = 4;
            }
            case 4 -> {
                BlockState lampState = probe.level.getBlockState(probe.lamp);
                if (!lampState.getValue(BlockStateProperties.LIT)) {
                    probe.done = true;
                    PROBES.remove(probe);
                }
            }
            default -> {
            }
        }
    }

    private static void stepFluid(FluidProbe probe, ServerTickEvent.Post event) {
        ServerLevel level = probe.level;
        CatalogTransportBlockEntity source = nodeAt(level, probe.source);
        MachineBlockEntity sensorBe = requireMachine(level, probe.sensor);

        switch (probe.phase) {
            case 0 -> {
                int tick = event.getServer().getTickCount();
                if (Math.floorMod(tick, 20) <= 0 || Math.floorMod(tick, 20) >= 17) return;

                // ensure duplicate guard sees actual current time before filling
                runTicker(level, probe.source, source);

                IFluidHandler sourceHandler = fluidHandler(level, probe.source, Direction.UP);
                applyFill(sourceHandler, plainWater(900));
                require(sourceHandler.getFluidInTank(0).getAmount() == 900,
                        "source stored " + sourceHandler.getFluidInTank(0).getAmount());

                Optional<SensorReading> progress = source.fluidPipeProgressReading();
                require(progress.isPresent(), "early progress missing");
                require(progress.get().value() == 0L, "pre-flow progress " + progress.get().value());

                probe.beforeReading = sensorBe.sensorReading();
                probe.beforeCurrentValue = sensorBe.sensorState().currentValue();

                MachineBlockEntity.serverTick(level, probe.sensor,
                        level.getBlockState(probe.sensor), sensorBe);
                SensorReading afterTick = sensorBe.sensorReading().orElse(null);
                require(Objects.equals(afterTick, probe.beforeReading.orElse(null)),
                        "normal fluid sensor ticker changed reading");
                require(sensorBe.sensorState().currentValue() == probe.beforeCurrentValue,
                        "normal fluid sensor ticker changed currentValue");

                probe.phase = 1;
            }
            case 1 -> {
                int tick = event.getServer().getTickCount();
                require(tick % 20 != 0, "phase1 must not observe excluded tick " + tick);

                runTicker(level, probe.source, source);

                IFluidHandler sourceHandler = fluidHandler(level, probe.source, Direction.UP);
                IFluidHandler sinkHandler = fluidHandler(level, probe.sink, Direction.UP);
                require(sinkHandler.getFluidInTank(0).getAmount() == 450,
                        "sink amount " + sinkHandler.getFluidInTank(0).getAmount());
                require(source.fluidPipeRuntime().storedAmount(0) == 450L,
                        "source stored " + source.fluidPipeRuntime().storedAmount(0));

                Optional<SensorReading> read = source.fluidPipeProgressReading();
                require(read.isPresent(), "flow reading missing");
                require(read.get().value() == 450L, "flow progress " + read.get().value());
                require(read.get().max() == 1800L, "source max " + read.get().max());

                CompoundTag saved = source.fluidPipeRuntime().save(level.registryAccess());

                runTicker(level, probe.source, source);
                require(source.fluidPipeProgressReading().orElseThrow().value() == 450L,
                        "duplicate ticker changed slices");

                Optional<SensorReading> beforeLowest = sensorBe.sensorReading();
                int beforeLowestCurrent = sensorBe.sensorState().currentValue();
                require(beforeLowest.isPresent() && beforeLowest.get().value() == 0L,
                        "pre-LOWEST fluid sensor should still read 0 but was " + beforeLowest.orElse(null));
                require(beforeLowest.get().max() == 1800L, "pre-LOWEST max " + beforeLowest.get().max());

                MachineBlockEntity.serverTick(level, probe.sensor,
                        level.getBlockState(probe.sensor), sensorBe);
                SensorReading afterLowest = sensorBe.sensorReading().orElse(null);
                require(Objects.equals(afterLowest, beforeLowest.orElse(null)),
                        "normal fluid sensor ticker changed reading: " + afterLowest);
                require(sensorBe.sensorState().currentValue() == beforeLowestCurrent,
                        "normal fluid sensor ticker changed currentValue: " + sensorBe.sensorState().currentValue());

                require(saved.equals(source.fluidPipeRuntime().save(level.registryAccess())),
                        "fluid NBT changed before post commit");

                probe.phase = 2;
            }
            case 3 -> {
                int tick = event.getServer().getTickCount();
                require(tick % 20 != 0, "phase3 must not observe excluded tick " + tick);

                Optional<SensorReading> read = source.fluidPipeProgressReading();
                require(read.isPresent(), "idle reading missing");
                require(read.get().value() == 0L, "idle progress " + read.get().value());
                require(read.get().max() == 1800L, "idle max " + read.get().max());

                SensorReading idleReading = sensorBe.sensorReading().orElseThrow();
                require(idleReading.value() == 450L,
                        "pre-LOWEST idle fluid sensor value " + idleReading.value() + " should still be 450");
                require(idleReading.max() == 1800L,
                        "pre-LOWEST idle fluid sensor max " + idleReading.max());
                probe.phase = 4;
            }
            default -> {
            }
        }
    }

    private static void stepFluidPre(FluidProbe probe, ServerTickEvent.Pre event) {
        CatalogTransportBlockEntity source = nodeAt(probe.level, probe.source);
        MachineBlockEntity sensorBe = requireMachine(probe.level, probe.sensor);
        switch (probe.phase) {
            case 2 -> {
                SensorReading reading = sensorBe.sensorReading().orElseThrow();
                require(reading.value() == 450L, "committed fluid value " + reading.value());
                require(reading.max() == 1800L, "committed fluid max " + reading.max());
                require(sensorBe.sensorState().currentValue() == 450,
                        "fluid currentValue " + sensorBe.sensorState().currentValue());
                require(sensorBe.sensorState().redstone() == 15,
                        "fluid redstone " + sensorBe.sensorState().redstone());
                BlockState lampState = probe.level.getBlockState(probe.lamp);
                require(lampState.getValue(BlockStateProperties.LIT), "fluid lamp not lit");

                IFluidHandler sourceHandler = fluidHandler(probe.level, probe.source, Direction.UP);
                IFluidHandler sinkHandler = fluidHandler(probe.level, probe.sink, Direction.UP);
                applyDrain(sourceHandler, 450);
                applyDrain(sinkHandler, 450);
                require(sourceHandler.getFluidInTank(0).getAmount() == 0, "source not drained");
                require(sinkHandler.getFluidInTank(0).getAmount() == 0, "sink not drained");

                // reading itself cannot clear the counter
                require(source.fluidPipeProgressReading().orElseThrow().value() == 450L,
                        "reading cleared counter early");

                probe.phase = 3;
            }
            case 4 -> {
                SensorReading reading = sensorBe.sensorReading().orElseThrow();
                require(reading.value() == 0L, "idle fluid committed value " + reading.value());
                require(sensorBe.sensorState().redstone() == 0,
                        "idle fluid redstone " + sensorBe.sensorState().redstone());
                probe.phase = 5;
            }
            case 5 -> {
                BlockState lampState = probe.level.getBlockState(probe.lamp);
                if (!lampState.getValue(BlockStateProperties.LIT)) {
                    probe.done = true;
                    PROBES.remove(probe);
                }
            }
            default -> {
            }
        }
    }

    @SubscribeEvent
    public static void serverStopped(ServerStoppedEvent event) {
        PROBES.clear();
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------
    private static void runTicker(ServerLevel level, BlockPos abs, CatalogTransportBlockEntity be) {
        if (be == null) {
            Object obj = level.getBlockEntity(abs);
            if (!(obj instanceof CatalogTransportBlockEntity catalog)) {
                throw new GameTestAssertException("no transport at " + abs + " got " + obj);
            }
            be = catalog;
        }
        CatalogTransportBlockEntity.serverTick(level, abs, level.getBlockState(abs), be);
    }

    private static CatalogTransportBlockEntity node(GameTestHelper helper, BlockPos rel) {
        return nodeAt(helper.getLevel(), helper.absolutePos(rel));
    }

    private static CatalogTransportBlockEntity nodeAt(ServerLevel level, BlockPos abs) {
        BlockEntity be = level.getBlockEntity(abs);
        if (!(be instanceof CatalogTransportBlockEntity catalog)) {
            throw new GameTestAssertException("expected transport at " + abs + " got " + be);
        }
        return catalog;
    }

    private static MachineBlockEntity requireMachine(GameTestHelper helper, BlockPos rel) {
        BlockEntity be = helper.getBlockEntity(rel);
        if (!(be instanceof MachineBlockEntity machine)) {
            throw new GameTestAssertException("expected machine at " + rel + " got " + be);
        }
        return machine;
    }

    private static MachineBlockEntity requireMachine(ServerLevel level, BlockPos abs) {
        BlockEntity be = level.getBlockEntity(abs);
        if (!(be instanceof MachineBlockEntity machine)) {
            throw new GameTestAssertException("expected machine at " + abs + " got " + be);
        }
        return machine;
    }

    private static void cycleTo(MachineBlockEntity be, SensorMode mode) {
        int guard = 0;
        while (be.sensorState().mode() != mode) {
            be.sensorState().cycleMode();
            if (++guard > 16) {
                throw new GameTestAssertException("could not cycle to mode " + mode);
            }
        }
    }

    private static IItemHandler itemHandler(ServerLevel level, BlockPos abs, Direction side) {
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, abs, side);
        if (handler == null) {
            throw new GameTestAssertException("no item handler at " + abs + " side " + side);
        }
        return handler;
    }

    private static IFluidHandler fluidHandler(GameTestHelper helper, BlockPos rel, Direction side) {
        return fluidHandler(helper.getLevel(), helper.absolutePos(rel), side);
    }

    private static IFluidHandler fluidHandler(ServerLevel level, BlockPos abs, Direction side) {
        IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, abs, side);
        if (handler == null) {
            throw new GameTestAssertException("no fluid handler at " + abs + " side " + side);
        }
        return handler;
    }

    private static int count(IItemHandler handler) {
        int total = 0;
        for (int i = 0; i < handler.getSlots(); i++) {
            total += handler.getStackInSlot(i).getCount();
        }
        return total;
    }

    private static BlockState pipe(int id) {
        var itemHolder = Gt6Blocks.catalogTransportBlocks()
                .get(ResourceLocation.parse("gt6modern:transport/item_pipe/" + id));
        if (itemHolder != null) {
            return itemHolder.get().defaultBlockState();
        }
        var fluidHolder = Gt6Blocks.catalogTransportBlocks()
                .get(ResourceLocation.parse("gt6modern:transport/fluid_pipe/" + id));
        if (fluidHolder != null) {
            return fluidHolder.get().defaultBlockState();
        }
        throw new GameTestAssertException("missing catalog transport block for " + id);
    }

    private static Block requireBlock(ResourceLocation id) {
        Block block = BuiltInRegistries.BLOCK.get(id);
        if (block == Blocks.AIR) {
            throw new GameTestAssertException("missing block " + id);
        }
        return block;
    }

    private static FluidStack plainWater(int amount) {
        return new FluidStack(Fluids.WATER, amount);
    }

    private static FluidStack water(String name, int amount) {
        FluidStack stack = new FluidStack(Fluids.WATER, amount);
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                net.minecraft.network.chat.Component.literal(name));
        return stack;
    }

    private static void applyFill(IFluidHandler handler, FluidStack stack) {
        int filled = handler.fill(stack, IFluidHandler.FluidAction.EXECUTE);
        if (filled != stack.getAmount()) {
            throw new GameTestAssertException("fill expected " + stack.getAmount() + " got " + filled);
        }
    }

    private static void applyDrain(IFluidHandler handler, int amount) {
        FluidStack drained = handler.drain(new FluidStack(Fluids.WATER, amount), IFluidHandler.FluidAction.EXECUTE);
        if (drained.getAmount() != amount) {
            throw new GameTestAssertException("drain expected " + amount + " got " + drained.getAmount());
        }
    }

    private static void fillLong(IFluidHandler handler, FluidStack identity, long amount) {
        long remaining = amount;
        while (remaining > 0) {
            int n = (int) Math.min((long) Integer.MAX_VALUE, remaining);
            int filled = handler.fill(identity.copyWithAmount(n), IFluidHandler.FluidAction.EXECUTE);
            if (filled != n) {
                throw new GameTestAssertException("fillLong expected " + n + " got " + filled);
            }
            remaining -= n;
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static void failProbe(Probe probe, RuntimeException ex) {
        if (probe.failure == null) {
            probe.failure = ex;
        }
        probe.done = true;
        PROBES.remove(probe);
    }

    private static void registerCleanup(GameTestHelper helper, Probe probe) {
        helper.testInfo.addListener(new GameTestListener() {
            @Override
            public void testStructureLoaded(GameTestInfo info) {
            }

            @Override
            public void testPassed(GameTestInfo info, GameTestRunner runner) {
                probe.done = true;
                PROBES.remove(probe);
            }

            @Override
            public void testFailed(GameTestInfo info, GameTestRunner runner) {
                probe.done = true;
                PROBES.remove(probe);
            }

            @Override
            public void testAddedForRerun(GameTestInfo oldInfo, GameTestInfo newInfo, GameTestRunner runner) {
                probe.done = true;
                PROBES.remove(probe);
            }
        });
    }

    // ------------------------------------------------------------------
    // data types
    // ------------------------------------------------------------------
    private abstract static class Probe {
        final ServerLevel level;
        final BlockPos sensor;
        final BlockPos lamp;
        boolean done;
        RuntimeException failure;

        Probe(ServerLevel level, BlockPos sensor, BlockPos lamp) {
            this.level = level;
            this.sensor = sensor;
            this.lamp = lamp;
        }
    }

    private static final class ItemProbe extends Probe {
        final BlockPos source;
        final BlockPos middle;
        final BlockPos outlet;
        final BlockPos chest;
        final boolean sourceTickerFirst;

        int phase = 0;
        long activeGameTime;
        Optional<SensorReading> beforeReading = Optional.empty();
        int beforeCurrentValue;
        CompoundTag saveSource;
        CompoundTag saveMiddle;
        CompoundTag saveOutlet;

        ItemProbe(ServerLevel level, BlockPos source, BlockPos middle, BlockPos outlet, BlockPos chest,
                  BlockPos sensor, BlockPos lamp, boolean sourceTickerFirst) {
            super(level, sensor, lamp);
            this.source = source;
            this.middle = middle;
            this.outlet = outlet;
            this.chest = chest;
            this.sourceTickerFirst = sourceTickerFirst;
        }
    }

    private static final class FluidProbe extends Probe {
        final BlockPos source;
        final BlockPos sink;

        int phase = 0;
        Optional<SensorReading> beforeReading = Optional.empty();
        int beforeCurrentValue;

        FluidProbe(ServerLevel level, BlockPos source, BlockPos sink, BlockPos sensor, BlockPos lamp) {
            super(level, sensor, lamp);
            this.source = source;
            this.sink = sink;
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
    public static void fluidProgressNineChannelLastChannel(GameTestHelper helper) {
        BlockPos sourceRel = new BlockPos(2, 2, 3);
        BlockPos sinkRel = new BlockPos(3, 2, 3);

        helper.setBlock(sourceRel, pipe(26126));
        helper.setBlock(sinkRel, Gt6Blocks.BRONZE_FLUID_PIPE.get().defaultBlockState());

        BlockPos sourceAbs = helper.absolutePos(sourceRel);
        BlockState sourceState = helper.getBlockState(sourceRel);

        CatalogTransportBlockEntity sourceBe = node(helper, sourceRel);
        require(helper.getBlockEntity(sinkRel) instanceof BronzeFluidPipeBlockEntity,
                "expected bronze fluid pipe at " + sinkRel + " got " + helper.getBlockEntity(sinkRel));

        require(sourceBe.definition().channelCount() == 9,
                "26126 must have exactly 9 channels but had " + sourceBe.definition().channelCount());
        require(sourceBe.definition().capacity() == 300,
                "26126 must have capacity 300 but had " + sourceBe.definition().capacity());

        IFluidHandler sourceHandler = fluidHandler(helper, sourceRel, Direction.UP);
        IFluidHandler sinkHandler = fluidHandler(helper, sinkRel, Direction.UP);

        require(sourceHandler.getTanks() == 9, "source must expose 9 tanks, was " + sourceHandler.getTanks());
        require(sinkHandler.getFluidInTank(0).getAmount() == 0,
                "initial sink amount " + sinkHandler.getFluidInTank(0).getAmount());

        require(sourceBe.fluidPipeProgressReading().orElseThrow().value() == 0L,
                "initial progress " + sourceBe.fluidPipeProgressReading().orElseThrow().value());

        for (int i = 0; i < 8; i++) {
            int filled = sourceHandler.fill(water("held_" + i, 100), IFluidHandler.FluidAction.EXECUTE);
            require(filled == 100, "held_" + i + " fill " + filled);
        }
        int filledFinal = sourceHandler.fill(water("routed", 300), IFluidHandler.FluidAction.EXECUTE);
        require(filledFinal == 300, "routed fill " + filledFinal);
        int sinkPrefill = sinkHandler.fill(water("routed", 100), IFluidHandler.FluidAction.EXECUTE);
        require(sinkPrefill == 100, "sink routed prefill " + sinkPrefill);

        CatalogTransportBlockEntity.serverTick(helper.getLevel(), sourceAbs, sourceState, sourceBe);

        for (int i = 0; i < 8; i++) {
            FluidStack actual = sourceHandler.getFluidInTank(i);
            require(FluidStack.isSameFluidSameComponents(actual, water("held_" + i, 100)),
                    "source tank " + i + " identity mismatch " + actual);
            require(actual.getAmount() == 100,
                    "source tank " + i + " amount " + actual.getAmount() + " expected 100");
        }
        FluidStack finalTank = sourceHandler.getFluidInTank(8);
        require(FluidStack.isSameFluidSameComponents(finalTank, water("routed", 150)),
                "source tank 8 identity mismatch " + finalTank);
        require(finalTank.getAmount() == 150,
                "source tank 8 amount " + finalTank.getAmount() + " expected 150");

        FluidStack sinkTank = sinkHandler.getFluidInTank(0);
        require(FluidStack.isSameFluidSameComponents(sinkTank, water("routed", 250)),
                "sink identity mismatch " + sinkTank);
        require(sinkTank.getAmount() == 250, "sink amount " + sinkTank.getAmount() + " expected 250");

        require(sourceBe.fluidPipeProgressReading().orElseThrow().value() == 150L,
                "progress " + sourceBe.fluidPipeProgressReading().orElseThrow().value());
        long maxWindow = sourceBe.definition().capacity() * 9;
        require(sourceBe.fluidPipeProgressReading().orElseThrow().max() == maxWindow,
                "max " + sourceBe.fluidPipeProgressReading().orElseThrow().max()
                        + " expected " + maxWindow);

        helper.succeed();
    }

}
