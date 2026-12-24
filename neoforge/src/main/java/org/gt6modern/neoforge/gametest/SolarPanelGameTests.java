// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.neoforge.energy.Gt6EnergyCapabilities;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.gt6modern.neoforge.machine.BatteryBoxBlockEntity;
import org.gt6modern.neoforge.machine.BatteryItemEnergy;
import org.gt6modern.neoforge.machine.MachineBlockEntity;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.gt6modern.neoforge.network.ToggleSolarPanelPayload;
import org.gt6modern.neoforge.registration.Gt6Blocks;

/** Real-level/ticker regression coverage for electric solar panel receiver dispatch and sky invalidation. */
@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class SolarPanelGameTests {
    private static final String TEMPLATE = "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String SOLAR_BATCH = "solar_panel_weather";
    /** The solar tests pin clear weather and day time, both level-wide; restore them after the batch. */
    private static GameTestWeather.Snapshot savedWeather;
    private static final ResourceLocation SOLAR = ResourceLocation.parse("gt6modern:machine/burning_box_generator/10050");
    // Dedicated battery boxes are the only stable EU sink fixture: a real packet
    // converter's admission gate changes its storage every tick, so it cannot serve
    // as a fixed-capacity probe. The battery box buffer rises by exactly the amount
    // the panel dispatches.
    private static final ResourceLocation RECEIVER = ResourceLocation.parse("gt6modern:machine/battery_box/10080939");

    @BeforeBatch(batch = SOLAR_BATCH)
    public static void isolateWeatherBeforeBatch(ServerLevel level) {
        savedWeather = GameTestWeather.capture(level);
    }

    @AfterBatch(batch = SOLAR_BATCH)
    public static void restoreWeatherAfterBatch(ServerLevel level) {
        GameTestWeather.restore(level, savedWeather);
        savedWeather = null;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, skyAccess = true, batch = SOLAR_BATCH)
    public void frontReceiverConsumesAndRoofNeighbourImmediatelyBlocksThenRestores(GameTestHelper helper) {
        BlockPos solarPos = new BlockPos(3, 1, 3);
        BlockPos front = solarPos.north();
        BlockPos rear = solarPos.south();
        helper.getLevel().setDayTime(6_000);
        // The generated amount divides by eight in rain, and the shared test world's
        // weather is nondeterministic. setWeatherParameters alone flips the flag but
        // leaves the rain level to fade out over hundreds of ticks, while isRaining
        // reads the live level — pin both, exactly like the fluid rain tests do.
        helper.getLevel().setWeatherParameters(1200, 0, false, false);
        helper.getLevel().setRainLevel(0.0F);
        // Block entity tickers run in placement order: place the sinks first so
        // their per-tick budget reset is live before the panel's first dispatch.
        helper.setBlock(front, Gt6Blocks.machineBlocks().get(RECEIVER).get().defaultBlockState());
        helper.setBlock(rear, Gt6Blocks.machineBlocks().get(RECEIVER).get().defaultBlockState());
        helper.setBlock(solarPos, Gt6Blocks.machineBlocks().get(SOLAR).get().defaultBlockState());
        MachineBlockEntity solar = MachineBlockEntities.machine(helper, solarPos);
        // One empty battery per sink opens the doInject budget (mChargeableCount *
        // mInput * 2 = 16 EU/tick). The sink buffers are only read back here; their
        // output faces have no accepting neighbor, so any emission stays in the buffer
        // and the buffers rise exactly by the amounts the panel dispatches.
        BatteryBoxBlockEntity frontSink = (BatteryBoxBlockEntity) helper.getBlockEntity(front);
        BatteryBoxBlockEntity rearSink = (BatteryBoxBlockEntity) helper.getBlockEntity(rear);
        frontSink.itemHandler(null).insertItem(0, battery(0, 32_000), false);
        rearSink.itemHandler(null).insertItem(0, battery(0, 32_000), false);
        // Observe the existing natural ticks without advancing the server or resampling the panel.
        // Neighbor updates and skylight propagation need not become visible in the same tick.
        var timeline = new java.util.ArrayList<String>();
        java.util.function.Consumer<String> observe = phase -> {
            var level = helper.getLevel();
            var pos = helper.absolutePos(solarPos);
            var state = solar.solarState();
            timeline.add(phase + " gameTime=" + level.getGameTime()
                + " observed=" + solar.observedServerTicks()
                + " liveSky=" + level.canSeeSky(pos.above())
                + " skyKnown=" + state.skyKnown() + " cachedSky=" + state.skyVisible()
                + " roof=" + level.getBlockState(pos.above())
                + " lastEmit=" + solar.lastEmittedUnits() + " frontStored=" + frontSink.energyStored()
                + " rearStored=" + rearSink.energyStored());
        };
        observe.accept("placed");
        for (int tick = 1; tick <= 6; tick++) {
            final int scheduled = tick;
            helper.runAtTickTime(tick, () -> observe.accept("scheduled-" + scheduled));
        }
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            if (frontSink.energyStored() != 16) throw new GameTestAssertException(
                "front receiver did not receive solar EU: stored " + frontSink.energyStored()
                + " lastEmit " + solar.lastEmittedUnits() + " offer " + solar.solarState().storedEnergy()
                + " boxInput " + frontSink.inputPerPacket() + " boxMax " + frontSink.bufferMax()
                + " day " + helper.getLevel().isDay() + " rain " + helper.getLevel().isRaining()
                + " block " + helper.getLevel().getBlockState(helper.absolutePos(front)).getBlock()
                + " timeline=" + timeline);
            if (rearSink.energyStored() != 0) throw new GameTestAssertException("roof neighbour absorbed solar EU" + " timeline=" + timeline);
            if (solar.lastEmittedUnits() != 8) throw new GameTestAssertException("ticker did not record one 8 EU front dispatch" + " timeline=" + timeline);
            if (solar.solarState().storedEnergy() != 0) throw new GameTestAssertException("successful front dispatch did not clear offer" + " timeline=" + timeline);
            observe.accept("before-roof");
            helper.setBlock(solarPos.above(), Blocks.STONE);
            observe.accept("after-roof");
        }).thenIdle(2).thenExecute(() -> {
            if (solar.solarState().storedEnergy() != 0) throw new GameTestAssertException("roof neighbour update did not immediately force zero output" + " timeline=" + timeline);
            if (frontSink.energyStored() != 16) throw new GameTestAssertException("roofed panel leaked to front receiver" + " timeline=" + timeline);
            if (rearSink.energyStored() != 0) throw new GameTestAssertException("roofed panel leaked to rear neighbour" + " timeline=" + timeline);
            if (solar.lastEmittedUnits() != 0) throw new GameTestAssertException("roofed panel recorded an emit" + " timeline=" + timeline);
            observe.accept("before-unroof");
            helper.setBlock(solarPos.above(), Blocks.AIR);
            observe.accept("after-unroof");
        }).thenIdle(2).thenExecute(() -> {
            observe.accept("restore-assertion");
            if (frontSink.energyStored() != 32) {
                var level = helper.getLevel();
                var pos = helper.absolutePos(solarPos);
                var frontPos = helper.absolutePos(front);
                var state = solar.solarState();
                boolean liveSky = level.canSeeSky(pos.above());
                boolean wetBiome = level.getBiome(pos).value().getModifiedClimateSettings().downfall() > 0;
                var environment = new org.gt6modern.core.machine.SolarPanelEnvironment(
                    liveSky, level.isThundering(), level.dimension().location().getNamespace().equals("twilightforest"),
                    level.isDay(), level.isRaining(), wetBiome);
                long computedNow = org.gt6modern.core.machine.SolarPanelState.generated(
                    environment, state.skyVisible(), state.outputPerTick());
                throw new GameTestAssertException("removing roof did not immediately restore sky generation: stored "
                    + frontSink.energyStored() + " receivedSinceRoof=" + (frontSink.energyStored() - 16)
                    + " rearStored=" + rearSink.energyStored() + " ticks=" + solar.observedServerTicks()
                    + " daytime=" + level.getDayTime() + " isDay=" + level.isDay()
                    + " raining=" + level.isRaining() + " rainLevel=" + level.getRainLevel(1.0F)
                    + " thundering=" + level.isThundering() + " thunderLevel=" + level.getThunderLevel(1.0F)
                    + " wetBiome=" + wetBiome + " liveSky=" + liveSky
                    + " skyKnown=" + state.skyKnown() + " cachedSky=" + state.skyVisible()
                    + " computedGenerationNow=" + computedNow + " lastEmit=" + solar.lastEmittedUnits()
                    + " bufferedOffer=" + state.storedEnergy() + " active=" + state.active()
                    + " frontInput=" + frontSink.inputPerPacket() + " frontMax=" + frontSink.bufferMax()
                    + " solarBlock=" + level.getBlockState(pos) + " roofBlock=" + level.getBlockState(pos.above())
                    + " frontBlock=" + level.getBlockState(frontPos) + " solarCurrent=" + (level.getBlockEntity(pos) == solar)
                    + " frontCurrent=" + (level.getBlockEntity(frontPos) == frontSink)
                    + " ticking=" + level.isPositionEntityTicking(pos) + " timeline=" + timeline);
            }
            if (rearSink.energyStored() != 0) throw new GameTestAssertException("unroofed panel leaked to rear neighbour" + " timeline=" + timeline);
            if (solar.lastEmittedUnits() != 8) throw new GameTestAssertException("unroofed panel did not record an emit" + " timeline=" + timeline);
        }).thenSucceed();
    }

@GameTest(template = TEMPLATE, timeoutTicks = 80, skyAccess = true, batch = SOLAR_BATCH)
    public void nonFrontReceiverNeverConsumesAndRejectedOfferStaysBuffered(GameTestHelper helper) {
        BlockPos solarPos = new BlockPos(3, 1, 3);
        BlockPos wrongSide = solarPos.south();
        helper.getLevel().setDayTime(6_000);
        // The generated amount divides by eight in rain, and the shared test world's
        // weather is nondeterministic. setWeatherParameters alone flips the flag but
        // leaves the rain level to fade out over hundreds of ticks, while isRaining
        // reads the live level — pin both, exactly like the fluid rain tests do.
        helper.getLevel().setWeatherParameters(1200, 0, false, false);
        helper.getLevel().setRainLevel(0.0F);
        helper.setBlock(solarPos, Gt6Blocks.machineBlocks().get(SOLAR).get().defaultBlockState());
        helper.setBlock(wrongSide, Gt6Blocks.machineBlocks().get(RECEIVER).get().defaultBlockState());
        MachineBlockEntity solar = MachineBlockEntities.machine(helper, solarPos);
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            if (solar.solarState().storedEnergy() != 8) throw new GameTestAssertException("rejected offer was cleared");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, skyAccess = true, batch = SOLAR_BATCH)
    public void actualGlassAndOpaqueRoofChangesUseSynchronousSkyColumn(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos solarPos = new BlockPos(3, 1, 3);
        BlockPos front = solarPos.north();
        BlockPos roof = solarPos.above();
        level.setDayTime(6_000);
        level.setWeatherParameters(1200, 0, false, false);
        level.setRainLevel(0.0F);
        helper.setBlock(front, Gt6Blocks.machineBlocks().get(RECEIVER).get().defaultBlockState());
        helper.setBlock(solarPos, Gt6Blocks.machineBlocks().get(SOLAR).get().defaultBlockState());
        var solar = MachineBlockEntities.machine(helper, solarPos);
        var sink = (BatteryBoxBlockEntity) helper.getBlockEntity(front);
        sink.itemHandler(null).insertItem(0, battery(0, 32_000), false);
        var roofPos = helper.absolutePos(roof);
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            assertSolarTransfer(solar, sink, 16, true, "uncovered");
            helper.setBlock(roof, Blocks.GLASS);
            assertColumnSource(level, roofPos, solar, true, "glass placed");
        }).thenIdle(2).thenExecute(() -> {
            assertSolarTransfer(solar, sink, 32, true, "glass");
            helper.setBlock(roof, Blocks.STONE);
            assertColumnSource(level, roofPos, solar, false, "stone placed");
        }).thenIdle(2).thenExecute(() -> {
            assertSolarTransfer(solar, sink, 32, false, "stone");
            helper.setBlock(roof, Blocks.GLASS);
            assertColumnSource(level, roofPos, solar, true, "stone replaced with glass");
        }).thenIdle(2).thenExecute(() -> {
            assertSolarTransfer(solar, sink, 48, true, "restored glass");
            helper.setBlock(roof, Blocks.AIR);
            assertColumnSource(level, roofPos, solar, true, "glass removed");
        }).thenIdle(2).thenExecute(() -> {
            assertSolarTransfer(solar, sink, 64, true, "restored air");
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, manualOnly = true)
    public void noSkyDimensionNeverOffersSolar(GameTestHelper helper) {
        if (helper.getLevel().dimensionType().hasSkyLight())
            throw new GameTestAssertException("run this manual control in a dimension without skylight");
        BlockPos solarPos = new BlockPos(3, 1, 3);
        BlockPos front = solarPos.north();
        helper.setBlock(front, Gt6Blocks.machineBlocks().get(RECEIVER).get().defaultBlockState());
        helper.setBlock(solarPos, Gt6Blocks.machineBlocks().get(SOLAR).get().defaultBlockState());
        var solar = MachineBlockEntities.machine(helper, solarPos);
        var sink = (BatteryBoxBlockEntity) helper.getBlockEntity(front);
        sink.itemHandler(null).insertItem(0, battery(0, 32_000), false);
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            assertSolarTransfer(solar, sink, 0, false, "no skylight dimension");
        }).thenSucceed();
    }

    private static void assertColumnSource(ServerLevel level, BlockPos roof, MachineBlockEntity solar,
            boolean expectedVisible, String phase) {
        int lowest = level.getChunkAt(roof).getSkyLightSources().getLowestSourceY(roof.getX() & 15, roof.getZ() & 15);
        boolean visible = roof.getY() >= lowest;
        System.out.println("B03_SOLAR_COLUMN phase=" + phase + " y=" + roof.getY() + " lowest=" + lowest
            + " directSky=" + visible + " liveSky=" + level.canSeeSky(roof)
            + " skyKnown=" + solar.solarState().skyKnown());
        if (visible != expectedVisible || solar.solarState().skyKnown())
            throw new GameTestAssertException("immediate column/invalidation mismatch at " + phase);
    }

    private static void assertSolarTransfer(MachineBlockEntity solar, BatteryBoxBlockEntity sink,
            long stored, boolean visible, String phase) {
        var snapshot = solar.solarState();
        if (!snapshot.skyKnown() || snapshot.skyVisible() != visible || sink.energyStored() != stored
            || solar.lastEmittedUnits() != (visible ? 8 : 0) || snapshot.storedEnergy() != 0)
            throw new GameTestAssertException("solar transfer mismatch at " + phase + ": " + snapshot
                + ", sink=" + sink.energyStored() + ", emitted=" + solar.lastEmittedUnits());
        System.out.println("B03_SOLAR_TRANSFER phase=" + phase + " observed=" + solar.observedServerTicks()
            + " visible=" + visible + " sink=" + sink.energyStored() + " emitted=" + solar.lastEmittedUnits());
    }

    @GameTest(template = TEMPLATE)
    public void registeredSolarBlockExposesNoReceiveCapabilityOnAnyLookupPath(GameTestHelper helper) {
        BlockPos solarPos = new BlockPos(3, 1, 3);
        helper.setBlock(solarPos, Gt6Blocks.machineBlocks().get(SOLAR).get().defaultBlockState());
        BlockPos absolute = helper.absolutePos(solarPos);
        for (Direction side : Direction.values()) {
            if (helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, absolute, side) != null) {
                throw new GameTestAssertException("solar exposed receive capability on " + side);
            }
        }
        if (helper.getLevel().getCapability(Gt6EnergyCapabilities.NATIVE_PACKET_ENERGY, absolute, null) != null) {
            throw new GameTestAssertException("solar exposed unsided receive capability");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public void emptyHandInteractionUsesValidatedServerToggleAndRejectsHeldItems(GameTestHelper helper) {
        BlockPos solarPos = new BlockPos(3, 1, 3);
        helper.setBlock(solarPos, Gt6Blocks.machineBlocks().get(SOLAR).get().defaultBlockState());
        MachineBlockEntity solar = MachineBlockEntities.machine(helper, solarPos);
        Player mock = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos absolute = helper.absolutePos(solarPos);
        mock.setPos(Vec3.atCenterOf(absolute));
        helper.useBlock(solarPos, mock); // production MachineBlock empty-hand interaction path
        if (!ToggleSolarPanelPayload.handleServer(helper.getLevel(), mock, absolute) || !solar.solarState().stopped()) {
            throw new GameTestAssertException("empty-hand validated payload did not stop solar panel");
        }
        mock.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        if (ToggleSolarPanelPayload.handleServer(helper.getLevel(), mock, absolute) || !solar.solarState().stopped()) {
            throw new GameTestAssertException("held main-hand item bypassed solar empty-hand gate");
        }
        mock.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        BlockPos nonSolarPos = solarPos.east();
        helper.setBlock(nonSolarPos, Gt6Blocks.machineBlocks().get(RECEIVER).get().defaultBlockState());
        if (ToggleSolarPanelPayload.handleServer(helper.getLevel(), mock, helper.absolutePos(nonSolarPos))) {
            throw new GameTestAssertException("non-solar machine accepted a solar toggle payload");
        }
        helper.succeed();
    }

    private static ItemStack battery(long stored, long capacity) {
        ItemStack stack = new ItemStack(Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse("gt6modern:machine/battery_box/14010"))
            .get());
        stack.set(Gt6DataComponents.BATTERY_ENERGY.get(), new BatteryItemEnergy(stored, capacity));
        return stack;
    }
}
