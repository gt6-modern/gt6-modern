// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.gt6modern.neoforge.machine.ToolThermalEnvironment;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorState;
import org.gt6modern.neoforge.machine.MachineBlockEntity;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import java.util.UUID;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.gt6modern.core.attachment.AttachmentSide;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.neoforge.registration.Gt6Items;

@GameTestHolder("gt6modern")
@PrefixGameTestTemplate(false)
public final class B04FluidPipeThermalGameTests {

    private static final String TEMPLATE =
            "transportconnectiongametests.itempipeconnectstoexistingneighbouronplace";
    private static final String BATCH = "b04_fluid_pipe_thermal";

    private static final long INITIAL_TEMPERATURE_KELVIN = 293L;

    private static final long[][] FROZEN_BASE_TABLE = {
            {26000, 1, 340},
            {26020, 1, 340},
            {26040, 1, 1250},
            {26060, 1, 370},
            {26080, 1, 1250},
            {26100, 1, 1696},
            {26120, 1, 1696},
            {26140, 1, 2557},
            {26160, 1, 1250},
            {26180, 1, 2426},
            {26200, 1, 4618},
            {26220, 1, 1250},
            {26240, 1, 3837},
            {26260, 1, 1250},
            {26280, 1, 2725},
            {26300, 1, 6531},
            {26320, 1, 5000},
            {26340, 1, 1166},
            {26360, 1, 2341},
            {26380, 1, 5625},
            {26400, 1, 1250},
            {26420, 1, 6875},
            {26440, 1, 3398},
            {26460, 1, 2888},
            {26480, 1, 3750},
            {26500, 1, 4750},
            {26520, 1, 350},
            {26540, 1, 2888},
            {26560, 1, 4931},
            {26580, 1, 3201},
            {26600, 1, 125000},
            {26620, 1, 1250},
            {26640, 1, 5328},
            {26660, 1, 2807},
            {26680, 1, 1671},
            {26700, 1, 1250},
            {26720, 1, 2807},
            {26740, 1, 1250},
            {26760, 1, 1250},
            {26780, 1, 2285},
    };

    private static final int[] VARIANT_CHANNELS = {1, 1, 1, 1, 1, 4, 9};

    private static final int EXPECTED_FLUID_PIPE_COUNT = 280;
    private static final int EXPECTED_ONE_CHANNEL = 200;
    private static final int EXPECTED_FOUR_CHANNEL = 40;
    private static final int EXPECTED_NINE_CHANNEL = 40;

    private B04FluidPipeThermalGameTests() {
    }

    // Group 1: provider coverage with frozen max oracle

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void allFluidPipesExposeFrozenMaximumAndInitialTemperature(GameTestHelper helper) {
        List<TransportCatalogEntry> entries = new ArrayList<>();
        for (TransportCatalogEntry entry : catalog().entries()) {
            if (entry.kind() == TransportKind.FLUID_PIPE) {
                entries.add(entry);
            }
        }
        require(entries.size() == EXPECTED_FLUID_PIPE_COUNT,
                "expected " + EXPECTED_FLUID_PIPE_COUNT + " fluid pipes but catalog has "
                        + entries.size());

        int oneChannel = 0;
        int fourChannel = 0;
        int nineChannel = 0;

        for (TransportCatalogEntry entry : entries) {
            int legacyId = entry.legacyId();
            int baseId = legacyId - (legacyId % 10);
            int offset = legacyId % 10;
            require(offset >= 0 && offset < VARIANT_CHANNELS.length,
                    "unexpected variant offset " + offset + " for legacy id " + legacyId);

            int expectedChannels = VARIANT_CHANNELS[offset];
            Long frozenMax = frozenMaxForBase(baseId);
            require(frozenMax != null,
                    "no frozen base row for legacy id " + legacyId + " (base " + baseId + ")");

            BlockState state = catalogBlockForLegacyId(legacyId).defaultBlockState();
            CatalogTransportBlockEntity be =
                    new CatalogTransportBlockEntity(BlockPos.ZERO, state);

            require(be.definition().legacyId() == legacyId,
                    "detached entity legacy id mismatch: " + be.definition().legacyId()
                            + " vs " + legacyId);
            require(be.fluidPipeRuntime() != null,
                    "legacy id " + legacyId + " is not a fluid pipe runtime");

            IFluidHandler handler = be.fluidHandler(null);
            require(handler != null, "handler missing for legacy id " + legacyId);
            require(handler.getTanks() == expectedChannels,
                    "handler tank count for " + legacyId + " was " + handler.getTanks()
                            + " expected " + expectedChannels);

            Optional<SensorReading> reading = be.fluidPipeTemperatureReading();
            require(reading.isPresent(), "provider empty for legacy id " + legacyId);
            SensorReading r = reading.get();
            require(r.max() == frozenMax,
                    "frozen max for " + legacyId + " was " + r.max()
                            + " expected " + frozenMax);
            require(r.value() == INITIAL_TEMPERATURE_KELVIN,
                    "initial temperature for " + legacyId + " was " + r.value()
                            + " expected " + INITIAL_TEMPERATURE_KELVIN);

            switch (expectedChannels) {
                case 1 -> oneChannel++;
                case 4 -> fourChannel++;
                case 9 -> nineChannel++;
                default -> throw new GameTestAssertException(
                        "illegal channel count " + expectedChannels + " for " + legacyId);
            }
        }

        require(oneChannel == EXPECTED_ONE_CHANNEL,
                "1-channel count " + oneChannel + " expected " + EXPECTED_ONE_CHANNEL);
        require(fourChannel == EXPECTED_FOUR_CHANNEL,
                "4-channel count " + fourChannel + " expected " + EXPECTED_FOUR_CHANNEL);
        require(nineChannel == EXPECTED_NINE_CHANNEL,
                "9-channel count " + nineChannel + " expected " + EXPECTED_NINE_CHANNEL);

        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 800)
    public static void nativePlacementProvidesFrozenMaximumForEveryFluidPipe(
            GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<TransportCatalogEntry> entries = new ArrayList<>();
        for (TransportCatalogEntry entry : catalog().entries()) {
            if (entry.kind() == TransportKind.FLUID_PIPE) {
                entries.add(entry);
            }
        }
        require(entries.size() == EXPECTED_FLUID_PIPE_COUNT,
                "native placement expected " + EXPECTED_FLUID_PIPE_COUNT
                        + " fluid pipes but catalog has " + entries.size());

        BlockPos rel = new BlockPos(2, 2, 3);
        BlockPos abs = helper.absolutePos(rel);

        int placed = 0;
        for (TransportCatalogEntry entry : entries) {
            int legacyId = entry.legacyId();
            int baseId = legacyId - (legacyId % 10);
            int offset = legacyId % 10;
            require(offset >= 0 && offset < VARIANT_CHANNELS.length,
                    "unexpected variant offset " + offset + " for legacy id " + legacyId);
            int expectedChannels = VARIANT_CHANNELS[offset];
            Long frozenMax = frozenMaxForBase(baseId);
            require(frozenMax != null,
                    "no frozen base row for legacy id " + legacyId + " (base " + baseId + ")");

            BlockState state = catalogBlockForLegacyId(legacyId).defaultBlockState();
            level.setBlock(abs, state, Block.UPDATE_ALL);
            try {
                net.minecraft.world.level.block.entity.BlockEntity plain = level.getBlockEntity(abs);
                require(plain instanceof CatalogTransportBlockEntity,
                        "placed " + legacyId + " did not create a CatalogTransportBlockEntity (was "
                                + (plain == null ? "null" : plain.getClass().getName()) + ")");
                CatalogTransportBlockEntity be = (CatalogTransportBlockEntity) plain;
                require(be.fluidPipeRuntime() != null,
                        "placed " + legacyId + " is not a fluid pipe");

                IFluidHandler handler = be.fluidHandler(null);
                require(handler != null, "placed " + legacyId + " has no handler");
                require(handler.getTanks() == expectedChannels,
                        "placed " + legacyId + " tanks " + handler.getTanks()
                                + " expected " + expectedChannels);

                Optional<SensorReading> reading = be.fluidPipeTemperatureReading();
                require(reading.isPresent(),
                        "placed " + legacyId + " exposed an empty provider");
                SensorReading r = reading.get();
                require(r.max() == frozenMax,
                        "placed " + legacyId + " max " + r.max()
                                + " expected " + frozenMax);
                require(r.value() == INITIAL_TEMPERATURE_KELVIN,
                        "placed " + legacyId + " temperature " + r.value()
                                + " expected " + INITIAL_TEMPERATURE_KELVIN);
                placed++;
            } finally {
                level.setBlock(abs, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                require(level.getBlockEntity(abs) == null,
                        "block entity for " + legacyId + " was not cleared");
            }
        }

        require(placed == EXPECTED_FLUID_PIPE_COUNT,
                "native placement placed " + placed + " / " + EXPECTED_FLUID_PIPE_COUNT);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void nonFluidKindsDoNotExposeTemperatureProvider(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos rel = new BlockPos(2, 2, 3);
        BlockPos abs = helper.absolutePos(rel);

        int checked = 0;
        for (TransportKind kind : TransportKind.values()) {
            if (kind == TransportKind.FLUID_PIPE) {
                continue;
            }
            TransportCatalogEntry entry = firstEntryOfKind(kind);
            require(entry != null,
                    "catalog has no representative entry for kind " + kind);
            BlockState state = catalogBlockForLegacyId(entry.legacyId()).defaultBlockState();
            level.setBlock(abs, state, Block.UPDATE_ALL);
            try {
                net.minecraft.world.level.block.entity.BlockEntity plain = level.getBlockEntity(abs);
                require(plain instanceof CatalogTransportBlockEntity,
                        "kind " + kind + " did not create a CatalogTransportBlockEntity (was "
                                + (plain == null ? "null" : plain.getClass().getName()) + ")");
                CatalogTransportBlockEntity be = (CatalogTransportBlockEntity) plain;
                require(be.fluidPipeTemperatureReading().isEmpty(),
                        "kind " + kind + " unexpectedly exposed the fluid temperature provider");
                checked++;
            } finally {
                level.setBlock(abs, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                require(level.getBlockEntity(abs) == null,
                        "kind " + kind + " block entity was not cleared");
            }
        }
        require(checked > 0, "no non-fluid kinds were checked");
        helper.succeed();
    }

    // Group 2: purity of read / SIMULATE / duplicate

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void readAndSimulateArePure(GameTestHelper helper) {
        TransportCatalogEntry definition = requireEntry(26126);
        HolderLookup.Provider registries = helper.getLevel().registryAccess();

        int[] changedCount = new int[1];
        CatalogFluidPipeRuntime runtime = new CatalogFluidPipeRuntime(
                definition,
                new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> changedCount[0]++),
                () -> changedCount[0]++,
                () -> false);

        IFluidHandler handler = runtime.fluidHandler(null);
        require(handler != null, "runtime handler missing");
        require(handler.getTanks() == 9,
                "26126 runtime tank count " + handler.getTanks() + " expected 9");

        require(runtime.temperatureReading().value() == INITIAL_TEMPERATURE_KELVIN,
                "26126 runtime not cold at start: " + runtime.temperatureReading().value());

        Component nameA = Component.literal("thermal-water-a");
        Component nameB = Component.literal("thermal-water-b");

        FluidStack waterA = new FluidStack(Fluids.WATER, 100);
        waterA.set(DataComponents.CUSTOM_NAME, nameA);
        FluidStack waterB = new FluidStack(Fluids.WATER, 100);
        waterB.set(DataComponents.CUSTOM_NAME, nameB);

        IFluidHandler up = runtime.fluidHandler(Direction.UP);
        require(up != null, "UP handler missing");

        int filledA = up.fill(waterA.copy(), IFluidHandler.FluidAction.EXECUTE);
        require(filledA == 100, "channel 0 expected exact 100 water-a but got " + filledA);

        int filledB = up.fill(waterB.copy(), IFluidHandler.FluidAction.EXECUTE);
        require(filledB == 100, "channel 1 expected exact 100 water-b but got " + filledB);

        FluidStack steam = steamStack(200);
        int filledSteam = up.fill(steam.copy(), IFluidHandler.FluidAction.EXECUTE);
        require(filledSteam == 200, "channel 2 expected exact 200 steam but got " + filledSteam);

        // Verify per-channel identity and amount for the first three channels.
        FluidStack c0 = handler.getFluidInTank(0);
        require(c0.getAmount() == 100, "ch0 amount " + c0.getAmount() + " expected 100");
        require(FluidStack.isSameFluidSameComponents(c0, waterA),
                "ch0 must match water-a: " + c0.get(DataComponents.CUSTOM_NAME));

        FluidStack c1 = handler.getFluidInTank(1);
        require(c1.getAmount() == 100, "ch1 amount " + c1.getAmount() + " expected 100");
        require(FluidStack.isSameFluidSameComponents(c1, waterB),
                "ch1 must match water-b: " + c1.get(DataComponents.CUSTOM_NAME));
        require(!FluidStack.isSameFluidSameComponents(c0, c1),
                "ch0/ch1 must remain distinct named components");

        FluidStack c2 = handler.getFluidInTank(2);
        require(c2.getAmount() == 200, "ch2 amount " + c2.getAmount() + " expected 200");
        require(c2.getFluid() == Gt6Fluids.STEAM.get(),
                "ch2 expected GT steam but got " + c2.getFluid());

        CompoundTag before = runtime.save(registries);
        require(!before.isEmpty(), "baseline NBT empty");
        int receivedFrom = before.getList("channels", net.minecraft.nbt.Tag.TAG_COMPOUND)
                .getCompound(0).getInt("received_from");
        require(receivedFrom == (1 << Direction.UP.get3DDataValue()),
                "received_from for UP fill was " + receivedFrom
                        + " expected " + (1 << Direction.UP.get3DDataValue()));
        int beforeChanged = changedCount[0];
        SensorReading beforeReading = runtime.temperatureReading();
        require(beforeReading.value() == INITIAL_TEMPERATURE_KELVIN,
                "temperature after fills " + beforeReading.value()
                        + " expected " + INITIAL_TEMPERATURE_KELVIN);

        for (int i = 0; i < 100; i++) {
            runtime.pressureReading();
            runtime.progressReading();
            runtime.temperatureReading();

            int tanks = handler.getTanks();
            for (int tank = 0; tank < tanks; tank++) {
                handler.getTankCapacity(tank);
                handler.isFluidValid(tank, new FluidStack(Fluids.WATER, 1));
                FluidStack copy = handler.getFluidInTank(tank);
                if (!copy.isEmpty()) {
                    Component renamed = Component.literal("mutated-" + i + "-" + tank);
                    copy.set(DataComponents.CUSTOM_NAME, renamed);
                    copy.setAmount(copy.getAmount() + 10_000);
                    copy.setAmount(Math.max(0, copy.getAmount() - 10_000));
                }
            }

            handler.fill(new FluidStack(Fluids.WATER, 25), IFluidHandler.FluidAction.SIMULATE);
            handler.drain(25, IFluidHandler.FluidAction.SIMULATE);
            handler.drain(steamStack(25), IFluidHandler.FluidAction.SIMULATE);
            handler.fill(steamStack(25), IFluidHandler.FluidAction.SIMULATE);
        }

        CompoundTag after = runtime.save(registries);
        require(before.equals(after),
                "runtime NBT mutated by read/simulate paths");
        require(changedCount[0] == beforeChanged,
                "changed callback fired " + (changedCount[0] - beforeChanged)
                        + " times during pure reads");
        require(runtime.temperatureReading().equals(beforeReading),
                "full SensorReading changed during pure reads: "
                        + runtime.temperatureReading() + " vs " + beforeReading);

        long tempBeforeValid = runtime.temperatureReading().value();
        int changedBeforeValid = changedCount[0];

        FluidStack drained = handler.drain(10, IFluidHandler.FluidAction.EXECUTE);
        require(drained.getAmount() == 10,
                "valid EXECUTE drain expected exact 10 but got " + drained.getAmount());
        require(FluidStack.isSameFluidSameComponents(drained, waterA),
                "valid EXECUTE drain did not match water-a");
        require(changedCount[0] > changedBeforeValid,
                "dirty counter must increase on valid drain");
        require(runtime.temperatureReading().value() == tempBeforeValid,
                "valid EXECUTE drain advanced temperature");

        int changedBeforeFill = changedCount[0];
        int refilled = handler.fill(waterA.copyWithAmount(10), IFluidHandler.FluidAction.EXECUTE);
        require(refilled == 10, "valid EXECUTE refill expected exact 10 but got " + refilled);
        require(changedCount[0] > changedBeforeFill,
                "dirty counter must increase on valid refill");
        require(runtime.temperatureReading().value() == tempBeforeValid,
                "valid EXECUTE refill advanced temperature");

        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void duplicateTickAtSameGameTimeIsNoOp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos rel = new BlockPos(4, 3, 4);
        BlockPos abs = helper.absolutePos(rel);

        TransportCatalogEntry definition = requireEntry(26123);
        for (Direction side : Direction.values()) {
            helper.setBlock(rel.relative(side), Blocks.AIR.defaultBlockState());
        }
        FluidStack fixtureSteam = steamStack(300);
        fixtureSteam.set(DataComponents.CUSTOM_NAME, Component.literal("duplicate tick " + UUID.randomUUID()));
        var pool = org.gt6modern.neoforge.machine.EnderGarbageFluidPool.get(level);
        int poolBefore = pool.drain(fixtureSteam.copyWithAmount(Integer.MAX_VALUE),
                IFluidHandler.FluidAction.SIMULATE).getAmount();
        CatalogTransportBlockEntity owner = placeFluidPipe(helper, abs, definition);
        try {
            require(owner != null, "26123 entity was not placed");
            HolderLookup.Provider registries = level.registryAccess();

            int[] foreignChanged = new int[1];
            CatalogFluidPipeRuntime foreign = new CatalogFluidPipeRuntime(
                    definition,
                    new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> foreignChanged[0]++),
                    () -> foreignChanged[0]++, () -> false);
            IFluidHandler foreignHandler = foreign.fluidHandler(null);
            require(foreignHandler.fill(fixtureSteam, IFluidHandler.FluidAction.EXECUTE) == 300,
                    "foreign fixture fill failed");
            CompoundTag foreignBefore = foreign.save(registries);
            int foreignChangesBefore = foreignChanged[0];
            require(foreign.tickServer(level, owner) == 0, "foreign runtime moved fluid");
            require(foreignBefore.equals(foreign.save(registries)) && foreignChanged[0] == foreignChangesBefore,
                    "foreign runtime changed state or notified on mismatched owner");

            CatalogFluidPipeRuntime runtime = owner.fluidPipeRuntime();
            IFluidHandler handler = runtime.fluidHandler(null);
            require(handler.fill(fixtureSteam, IFluidHandler.FluidAction.EXECUTE) == 300,
                    "owner runtime steam fill failed");
            require(runtime.temperatureReading().value() == INITIAL_TEMPERATURE_KELVIN,
                    "owner runtime did not start cold");
            var chunk = level.getChunkAt(abs);
            chunk.setUnsaved(false);
            long firstMoved = runtime.tickServer(level, owner);
            require(firstMoved == 0L, "isolated first tick moved " + firstMoved);
            require(runtime.temperatureReading().value() == 373L,
                    "owner temperature after first tick was " + runtime.temperatureReading().value());
            require(runtime.save(registries).getLong("last_flow_game_time") == level.getGameTime(),
                    "first tick did not record game time");
            require(chunk.isUnsaved(), "first admitted tick did not dirty owner chunk");

            CompoundTag afterFirst = runtime.save(registries);
            SensorReading readingAfterFirst = runtime.temperatureReading();
            chunk.setUnsaved(false);
            long secondMoved = runtime.tickServer(level, owner);
            require(secondMoved == 0L, "duplicate tick moved " + secondMoved);
            require(afterFirst.equals(runtime.save(registries)), "duplicate tick mutated NBT");
            require(runtime.temperatureReading().equals(readingAfterFirst),
                    "duplicate tick changed temperature reading");
            require(!chunk.isUnsaved(), "duplicate tick dirtied owner chunk");
            FluidStack cleaned = handler.drain(fixtureSteam.copyWithAmount(300), IFluidHandler.FluidAction.EXECUTE);
            require(cleaned.getAmount() == 300 && FluidStack.isSameFluidSameComponents(cleaned, fixtureSteam),
                    "fixture cleanup did not drain its exact steam");
        } finally {
            // Drain only this fixture before removal, so removal cannot flush it into the save-global pool.
            if (owner != null && level.getBlockEntity(abs) == owner) {
                owner.fluidPipeRuntime().fluidHandler(null).drain(
                        fixtureSteam.copyWithAmount(Integer.MAX_VALUE), IFluidHandler.FluidAction.EXECUTE);
            }
            level.setBlock(abs, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            // The dirty-bit probe temporarily cleared this chunk; preserve the need to save its changes.
            level.getChunkAt(abs).setUnsaved(true);
            require(pool.drain(fixtureSteam.copyWithAmount(Integer.MAX_VALUE),
                    IFluidHandler.FluidAction.SIMULATE).getAmount() == poolBefore,
                    "fixture cleanup polluted the shared pool");
        }
        helper.succeed();
    }

    // Helpers / oracle

    private static CompleteTransportCatalog catalog() {
        return CompleteTransportCatalog.loadDefault();
    }

    private static Long frozenMaxForBase(int baseId) {
        for (long[] row : FROZEN_BASE_TABLE) {
            if ((int) row[0] == baseId) {
                return row[2];
            }
        }
        return null;
    }

    private static TransportCatalogEntry requireEntry(int legacyId) {
        return catalog().byLegacyId(legacyId)
                .orElseThrow(() -> new GameTestAssertException(
                        "no catalog entry for legacy id " + legacyId));
    }

    private static TransportCatalogEntry firstEntryOfKind(TransportKind kind) {
        for (TransportCatalogEntry entry : catalog().entries()) {
            if (entry.kind() == kind) {
                return entry;
            }
        }
        return null;
    }

    private static CatalogTransportBlock catalogBlockForLegacyId(int legacyId) {
        TransportCatalogEntry entry = requireEntry(legacyId);
        return catalogBlockFor(entry);
    }

    private static CatalogTransportBlock catalogBlockFor(TransportCatalogEntry entry) {
        ResourceLocation key = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path());
        var supplier = Gt6Blocks.catalogTransportBlocks().get(key);
        require(supplier != null, "no registered block supplier for " + key);
        var block = supplier.get();
        require(block instanceof CatalogTransportBlock,
                "registered block for " + key + " is not a CatalogTransportBlock");
        return (CatalogTransportBlock) block;
    }

    private static CatalogTransportBlockEntity placeFluidPipe(
            GameTestHelper helper, BlockPos abs, TransportCatalogEntry entry) {
        CatalogTransportBlock block = catalogBlockFor(entry);
        helper.getLevel().setBlock(abs, block.defaultBlockState(), Block.UPDATE_ALL);
        net.minecraft.world.level.block.entity.BlockEntity plain = helper.getLevel().getBlockEntity(abs);
        return plain instanceof CatalogTransportBlockEntity ? (CatalogTransportBlockEntity) plain : null;
    }

    private static FluidStack steamStack(int amount) {
        return new FluidStack(Gt6Fluids.STEAM.get(), amount);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }
    // Group 3: natural block-tick thermal/flow behavior

    private static class NaturalTickProbe {
        final ServerLevel level;
        final int[] observedTicks = new int[1];
        final Consumer<ServerTickEvent.Post> listener;
        volatile boolean done;
        Runnable cleanup = () -> {};
        Runnable onPostTick;
        GameTestHelper helper;
        RuntimeException failure;
        long lastObservedGameTime = Long.MIN_VALUE;

        NaturalTickProbe(ServerLevel level) {
            this.level = level;
            this.listener = event -> {
                if (done) {
                    return;
                }
                if (event.getServer() != level.getServer()) {
                    return;
                }
                long now = level.getGameTime();
                if (now <= lastObservedGameTime) {
                    return;
                }
                lastObservedGameTime = now;
                observedTicks[0]++;
                try {
                    Runnable body = onPostTick;
                    if (body != null) {
                        body.run();
                    }
                } catch (RuntimeException | Error problem) {
                    this.failure = problem instanceof RuntimeException
                            ? (RuntimeException) problem
                            : new GameTestAssertException(problem.toString());
                    finished();
                }
            };
        }

        void register() {
            NeoForge.EVENT_BUS.addListener(
                    net.neoforged.bus.api.EventPriority.LOWEST,
                    false,
                    ServerTickEvent.Post.class,
                    listener);
        }

        void unregister() {
            NeoForge.EVENT_BUS.unregister(listener);
        }

        synchronized void finished() {
            if (done) {
                return;
            }
            done = true;
            try {
                cleanup.run();
            } finally {
                unregister();
            }
        }
    }

    private static boolean requireTickAdmitted(ServerLevel level, CatalogTransportBlockEntity be, int legacyId) {
        CompoundTag tag = be.fluidPipeRuntime().save(level.registryAccess());
        long lastFlowGameTime = tag.getLong("last_flow_game_time");
        if (lastFlowGameTime == Long.MIN_VALUE) {
            return false;
        }
        require(lastFlowGameTime == level.getGameTime(),
                "legacy " + legacyId + " last_flow_game_time " + lastFlowGameTime
                        + " expected " + level.getGameTime());
        return true;
    }

    private static long ownerAmbientKelvin(ServerLevel level, CatalogTransportBlockEntity be) {
        return ToolThermalEnvironment.ambientKelvin(level, be.getBlockPos());
    }

    private static long towardAmbient(long previous, long ambient) {
        if (previous < ambient) {
            return previous + 1L;
        }
        if (previous > ambient) {
            return previous - 1L;
        }
        return previous;
    }

    private static FluidStack distilledWater(int amount) {
        return new FluidStack(Gt6Fluids.DISTILLED_WATER.get(), amount);
    }

    private static FluidStack namedFluid(net.neoforged.neoforge.fluids.FluidStack fluid, String name, int amount) {
        FluidStack stack = new FluidStack(fluid.getFluid(), amount);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static void addProbeCleanup(GameTestHelper helper, NaturalTickProbe probe, Runnable extra) {
        probe.helper = helper;
        probe.cleanup = () -> {
            try {
                extra.run();
            } finally {
                probe.unregister();
            }
        };
        helper.testInfo.addListener(new net.minecraft.gametest.framework.GameTestListener() {
            @Override
            public void testStructureLoaded(net.minecraft.gametest.framework.GameTestInfo info) {
            }

            @Override
            public void testPassed(net.minecraft.gametest.framework.GameTestInfo info, net.minecraft.gametest.framework.GameTestRunner runner) {
                probe.finished();
            }

            @Override
            public void testFailed(net.minecraft.gametest.framework.GameTestInfo info, net.minecraft.gametest.framework.GameTestRunner runner) {
                probe.finished();
            }

            @Override
            public void testAddedForRerun(net.minecraft.gametest.framework.GameTestInfo info,
                                          net.minecraft.gametest.framework.GameTestInfo newInfo, net.minecraft.gametest.framework.GameTestRunner runner) {
                probe.finished();
            }
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 800)
    public static void nativeSteamHotThenCold(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos rel = new BlockPos(3, 2, 3);
        BlockPos abs = helper.absolutePos(rel);
        for (Direction side : Direction.values()) {
            helper.setBlock(rel.relative(side), Blocks.AIR.defaultBlockState());
        }
        CatalogTransportBlockEntity be = placeFluidPipe(helper, abs, requireEntry(26123));
        require(be != null, "26123 nativeSteamHotThenCold not placed");

        IFluidHandler publicUp = be.fluidHandler(Direction.UP);
        require(publicUp != null, "26123 public UP handler missing");
        int filledSteam = publicUp.fill(steamStack(100), IFluidHandler.FluidAction.EXECUTE);
        require(filledSteam == 100, "steam fill expected 100 got " + filledSteam);
        require(be.fluidPipeTemperatureReading().orElseThrow().value() == INITIAL_TEMPERATURE_KELVIN,
                "initial read must still be cold 293 but was "
                        + be.fluidPipeTemperatureReading().orElseThrow().value());
        require(be.fluidPipeTemperatureReading().orElseThrow().value() == 293L,
                "initial read must equal 293");

        int[] phase = new int[1];
        NaturalTickProbe probe = new NaturalTickProbe(level);
        addProbeCleanup(helper, probe, () -> {
            level.setBlock(abs, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        });
        probe.onPostTick = () -> {
            if (!requireTickAdmitted(level, be, 26123)) return;
            long temp = be.fluidPipeTemperatureReading().orElseThrow().value();
            switch (phase[0]) {
                case 0 -> {
                    require(temp == 373L, "after hot steam tick temp expected 373 got " + temp);
                    FluidStack drained = publicUp.drain(100, IFluidHandler.FluidAction.EXECUTE);
                    require(drained.getAmount() == 100, "drain steam expected 100 got " + drained.getAmount());
                    require(drained.getFluid() == Gt6Fluids.STEAM.get(), "drain must be steam");
                    require(be.fluidPipeTemperatureReading().orElseThrow().value() == 373L,
                            "public drain must not change temperature");
                    int filledDistilled = publicUp.fill(distilledWater(100), IFluidHandler.FluidAction.EXECUTE);
                    require(filledDistilled == 100,
                            "distilled fill expected 100 got " + filledDistilled);
                    require(be.fluidPipeTemperatureReading().orElseThrow().value() == 373L,
                            "public distilled fill must not change temperature");
                    phase[0] = 1;
                }
                case 1 -> {
                    require(temp == 300L,
                            "next legal natural tick with occupied distilled expected 300 got " + temp);
                    FluidStack drained = publicUp.drain(100, IFluidHandler.FluidAction.EXECUTE);
                    require(drained.getAmount() == 100, "distilled drain expected 100 got " + drained.getAmount());
                    require(drained.getFluid() == Gt6Fluids.DISTILLED_WATER.get(),
                            "drain must be distilled water");
                    require(be.fluidPipeTemperatureReading().orElseThrow().value() == 300L,
                            "public drain must not change temperature after distilled");
                    phase[0] = 2;
                }
                case 2 -> {
                    long ambient = ownerAmbientKelvin(level, be);
                    require(temp == towardAmbient(300L, ambient),
                            "next empty after distilled expected " + towardAmbient(300L, ambient)
                                    + " got " + temp);
                    probe.finished();
                }
                default -> throw new GameTestAssertException("unexpected phase " + phase[0]);
            }
        };
        probe.register();
        helper.startSequence()
                .thenWaitUntil(() -> require(probe.done, "waiting for natural probe"))
                .thenExecute(() -> {
                    if (probe.failure != null) {
                        throw probe.failure;
                    }
                })
                .thenSucceed();
    }

    private static final class HotColdOrdinaryDrumProbe extends NaturalTickProbe {
        final CatalogTransportBlockEntity source;
        final net.minecraft.world.level.block.entity.BlockEntity drum;
        final IFluidHandler sourceHandler;
        final IFluidHandler drumHandler;
        final IFluidHandler publicUp;

        int phase = 0;

        HotColdOrdinaryDrumProbe(ServerLevel level,
                                 CatalogTransportBlockEntity source,
                                 net.minecraft.world.level.block.entity.BlockEntity drum,
                                 IFluidHandler sourceHandler,
                                 IFluidHandler drumHandler,
                                 IFluidHandler publicUp) {
            super(level);
            this.source = source;
            this.drum = drum;
            this.sourceHandler = sourceHandler;
            this.drumHandler = drumHandler;
            this.publicUp = publicUp;
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 1200)
    public static void nativeHotColdOrdinaryDrum(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos sourceRel = new BlockPos(3, 2, 3);
        BlockPos drumRel = sourceRel.east();
        BlockPos sourceAbs = helper.absolutePos(sourceRel);
        BlockPos drumAbs = helper.absolutePos(drumRel);

        for (Direction side : Direction.values()) {
            helper.setBlock(sourceRel.relative(side), Blocks.AIR.defaultBlockState());
        }
        helper.setBlock(drumRel, Blocks.AIR.defaultBlockState());

        CatalogTransportBlockEntity source = placeFluidPipe(helper, sourceAbs, requireEntry(26123));
        require(source != null, "26123 source not placed");

        ResourceLocation drumId = ResourceLocation.parse("gt6modern:machine/fluid_tank/32102");
        var drumSupplier = Gt6Blocks.machineBlocks().get(drumId);
        require(drumSupplier != null, "no machine block supplier for " + drumId);
        Block drumBlock = drumSupplier.get();
        level.setBlock(drumAbs, drumBlock.defaultBlockState(), Block.UPDATE_ALL);
        net.minecraft.world.level.block.entity.BlockEntity drumPlain = level.getBlockEntity(drumAbs);
        require(drumPlain != null, "bronze drum 32102 block entity missing");
        IFluidHandler drumHandler = level.getCapability(
                net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                drumAbs, Direction.WEST);
        require(drumHandler != null, "bronze drum 32102 fluid capability missing");

        IFluidHandler publicUp = source.fluidHandler(Direction.UP);
        require(publicUp != null, "source public UP handler missing");

        FluidStack moltenTin = new FluidStack(Gt6Fluids.MOLTEN_TIN.get(), 900);
        int filledHot = publicUp.fill(moltenTin.copy(), IFluidHandler.FluidAction.EXECUTE);
        require(filledHot == 900, "molten tin fill expected 900 got " + filledHot);
        require(source.fluidPipeTemperatureReading().orElseThrow().value() == INITIAL_TEMPERATURE_KELVIN,
                "source must read cold before first tick");

        HotColdOrdinaryDrumProbe probe = new HotColdOrdinaryDrumProbe(
                level, source, drumPlain, source.fluidHandler(null), drumHandler, publicUp);
        addProbeCleanup(helper, probe, () -> {
            level.setBlock(sourceAbs, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(drumAbs, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        });
        probe.onPostTick = () -> {
            if (!requireTickAdmitted(level, source, 26123)) return;
            long sourceTemp = source.fluidPipeTemperatureReading().orElseThrow().value();
            FluidStack sourceStack = probe.sourceHandler.getFluidInTank(0);
            FluidStack drumStack = probe.drumHandler.getFluidInTank(0);
            long total = sourceStack.getAmount() + drumStack.getAmount();
            switch (probe.phase) {
                case 0 -> {
                    require(total == 900L,
                            "flow phase source+drum expected 900 got " + total);
                    require(sourceStack.isEmpty() || FluidStack.isSameFluidSameComponents(sourceStack, moltenTin),
                            "source identity must remain molten tin");
                    require(!drumStack.isEmpty() && FluidStack.isSameFluidSameComponents(drumStack, moltenTin),
                            "drum identity must remain molten tin");
                    require(sourceTemp == 505L,
                            "flowing phase source temp expected 505 got " + sourceTemp);
                    if (sourceStack.isEmpty()) {
                        require(drumStack.getAmount() == 900L,
                                "drum must hold 900 after source empty but had " + drumStack.getAmount());
                        probe.phase = 1;
                    }
                }
                case 1 -> {
                    require(sourceStack.isEmpty(), "source must be empty in phase 1");
                    require(drumStack.getAmount() == 900L,
                            "drum must hold 900 after source empty but had " + drumStack.getAmount());
                    long ambient = ownerAmbientKelvin(level, source);
                    require(sourceTemp == towardAmbient(505L, ambient),
                            "first empty tick expected " + towardAmbient(505L, ambient)
                                    + " got " + sourceTemp);
                    int drained = probe.drumHandler.drain(900, IFluidHandler.FluidAction.EXECUTE).getAmount();
                    require(drained == 900, "clear drum expected 900 got " + drained);
                    int filledDistilled = probe.publicUp.fill(distilledWater(900), IFluidHandler.FluidAction.EXECUTE);
                    require(filledDistilled == 900,
                            "distilled refill expected 900 got " + filledDistilled);
                    require(source.fluidPipeTemperatureReading().orElseThrow().value() == sourceTemp,
                            "fill itself must not change temperature");
                    probe.phase = 2;
                }
                case 2 -> {
                    require(total == 900L,
                            "flow phase source+drum expected 900 got " + total);
                    require(sourceStack.isEmpty() || FluidStack.isSameFluidSameComponents(sourceStack, distilledWater(900)),
                            "source identity must be distilled water");
                    require(!drumStack.isEmpty() && FluidStack.isSameFluidSameComponents(drumStack, distilledWater(900)),
                            "drum identity must be distilled water");
                    require(sourceTemp == 300L,
                            "first occupied tick with distilled expected 300 got " + sourceTemp);
                    if (sourceStack.isEmpty()) {
                        require(drumStack.getAmount() == 900L,
                                "drum must hold 900 after source empty but had " + drumStack.getAmount());
                        probe.phase = 3;
                    }
                }
                case 3 -> {
                    require(sourceStack.isEmpty(), "source must be empty in phase 3");
                    require(drumStack.getAmount() == 900L,
                            "drum must hold 900 in phase 3 but had " + drumStack.getAmount());
                    long ambient = ownerAmbientKelvin(level, source);
                    require(sourceTemp == towardAmbient(300L, ambient),
                            "next empty after last drain expected " + towardAmbient(300L, ambient)
                                    + " got " + sourceTemp);
                    probe.finished();
                }
                default -> throw new GameTestAssertException("unexpected phase " + probe.phase);
            }
        };
        probe.register();
        helper.startSequence()
                .thenWaitUntil(() -> require(probe.done, "waiting for natural probe"))
                .thenExecute(() -> {
                    if (probe.failure != null) {
                        throw probe.failure;
                    }
                })
                .thenSucceed();
    }

    private static final class CauldronLastDrainProbe extends NaturalTickProbe {
        final CatalogTransportBlockEntity source;
        final net.minecraft.core.BlockPos cauldronAbs;
        final IFluidHandler sourceHandler;
        final IFluidHandler publicUp;
        final long preWaterTemp;

        int phase = 0;

        CauldronLastDrainProbe(ServerLevel level,
                               CatalogTransportBlockEntity source,
                               net.minecraft.core.BlockPos cauldronAbs,
                               IFluidHandler sourceHandler,
                               IFluidHandler publicUp,
                               long preWaterTemp) {
            super(level);
            this.source = source;
            this.cauldronAbs = cauldronAbs;
            this.sourceHandler = sourceHandler;
            this.publicUp = publicUp;
            this.preWaterTemp = preWaterTemp;
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 1000)
    public static void nativeCauldronLastDrain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos sourceRel = new BlockPos(3, 2, 3);
        BlockPos cauldronRel = sourceRel.east();
        BlockPos sourceAbs = helper.absolutePos(sourceRel);
        BlockPos cauldronAbs = helper.absolutePos(cauldronRel);

        for (Direction side : Direction.values()) {
            helper.setBlock(sourceRel.relative(side), Blocks.AIR.defaultBlockState());
        }
        helper.setBlock(cauldronRel, Blocks.AIR.defaultBlockState());

        CatalogTransportBlockEntity source = placeFluidPipe(helper, sourceAbs, requireEntry(26123));
        require(source != null, "26123 source not placed");
        helper.setBlock(cauldronRel, Blocks.CAULDRON.defaultBlockState());

        IFluidHandler publicUp = source.fluidHandler(Direction.UP);
        require(publicUp != null, "source public UP handler missing");

        FluidStack water = new FluidStack(Fluids.WATER, 1000);
        long preWaterTemp = water.getFluid().getFluidType().getTemperature(water);
        int filled = publicUp.fill(water.copy(), IFluidHandler.FluidAction.EXECUTE);
        require(filled == 1000, "water fill expected 1000 got " + filled);

        CauldronLastDrainProbe probe = new CauldronLastDrainProbe(
                level, source, cauldronAbs, source.fluidHandler(null), publicUp, preWaterTemp);
        addProbeCleanup(helper, probe, () -> {
            level.setBlock(sourceAbs, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(cauldronAbs, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        });
        probe.onPostTick = () -> {
            if (!requireTickAdmitted(level, source, 26123)) return;
            BlockState cauldronState = level.getBlockState(cauldronAbs);
            long sourceAmount = probe.sourceHandler.getFluidInTank(0).getAmount();
            long progress = source.fluidPipeProgressReading().orElseThrow().value();
            switch (probe.phase) {
                case 0 -> {
                    require(cauldronState.is(Blocks.WATER_CAULDRON),
                            "cauldron must become water cauldron but was " + cauldronState);
                    require(cauldronState.getValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL) == 3,
                            "water cauldron level expected 3 but was "
                                    + cauldronState.getValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL));
                    require(sourceAmount == 0L, "source expected 0 after cauldron fill got " + sourceAmount);
                    require(source.fluidPipeTemperatureReading().orElseThrow().value() == probe.preWaterTemp,
                            "pre-drain water temp expected " + probe.preWaterTemp + " got "
                                    + source.fluidPipeTemperatureReading().orElseThrow().value());
                    require(progress == 0L, "progress must exclude cauldron but was " + progress);
                    probe.phase = 1;
                }
                case 1 -> {
                    long ambient = ownerAmbientKelvin(level, source);
                    long actual = source.fluidPipeTemperatureReading().orElseThrow().value();
                    require(actual == towardAmbient(probe.preWaterTemp, ambient),
                            "next empty expected " + towardAmbient(probe.preWaterTemp, ambient)
                                    + " but was " + actual);
                    probe.finished();
                }
                default -> throw new GameTestAssertException("unexpected phase " + probe.phase);
            }
        };
        probe.register();
        helper.startSequence()
                .thenWaitUntil(() -> require(probe.done, "waiting for natural probe"))
                .thenExecute(() -> {
                    if (probe.failure != null) {
                        throw probe.failure;
                    }
                })
                .thenSucceed();
    }

    private static final class MixedCauldronOrdinaryProbe extends NaturalTickProbe {
        final CatalogTransportBlockEntity source;
        final BlockPos cauldronAbs;
        final BlockPos drumAbs;
        final IFluidHandler sourceHandler;
        final IFluidHandler drumHandler;
        final long preWaterTemp;

        int phase = 0;

        MixedCauldronOrdinaryProbe(ServerLevel level,
                                   CatalogTransportBlockEntity source,
                                   BlockPos cauldronAbs,
                                   BlockPos drumAbs,
                                   IFluidHandler sourceHandler,
                                   IFluidHandler drumHandler,
                                   long preWaterTemp) {
            super(level);
            this.source = source;
            this.cauldronAbs = cauldronAbs;
            this.drumAbs = drumAbs;
            this.sourceHandler = sourceHandler;
            this.drumHandler = drumHandler;
            this.preWaterTemp = preWaterTemp;
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 1000)
    public static void nativeMixedCauldronOrdinary(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos sourceRel = new BlockPos(3, 2, 3);
        BlockPos cauldronRel = sourceRel.east();
        BlockPos drumRel = sourceRel.south();
        BlockPos sourceAbs = helper.absolutePos(sourceRel);
        BlockPos cauldronAbs = helper.absolutePos(cauldronRel);
        BlockPos drumAbs = helper.absolutePos(drumRel);

        for (Direction side : Direction.values()) {
            helper.setBlock(sourceRel.relative(side), Blocks.AIR.defaultBlockState());
        }
        helper.setBlock(cauldronRel, Blocks.AIR.defaultBlockState());
        helper.setBlock(drumRel, Blocks.AIR.defaultBlockState());

        CatalogTransportBlockEntity source = placeFluidPipe(helper, sourceAbs, requireEntry(26123));
        require(source != null, "26123 source not placed");
        helper.setBlock(cauldronRel, Blocks.CAULDRON.defaultBlockState());

        ResourceLocation drumId = ResourceLocation.parse("gt6modern:machine/fluid_tank/32102");
        var drumSupplier = Gt6Blocks.machineBlocks().get(drumId);
        require(drumSupplier != null, "no machine block supplier for " + drumId);
        level.setBlock(drumAbs, drumSupplier.get().defaultBlockState(), Block.UPDATE_ALL);
        IFluidHandler drumHandler = level.getCapability(
                net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                drumAbs, Direction.NORTH);
        require(drumHandler != null, "bronze drum 32102 fluid capability missing");

        IFluidHandler publicUp = source.fluidHandler(Direction.UP);
        require(publicUp != null, "source public UP handler missing");

        FluidStack water = new FluidStack(Fluids.WATER, 1001);
        long preWaterTemp = water.getFluid().getFluidType().getTemperature(water);
        int filled = publicUp.fill(water.copy(), IFluidHandler.FluidAction.EXECUTE);
        require(filled == 1001, "water fill expected 1001 got " + filled);

        MixedCauldronOrdinaryProbe probe = new MixedCauldronOrdinaryProbe(
                level, source, cauldronAbs, drumAbs, source.fluidHandler(null), drumHandler, preWaterTemp);
        addProbeCleanup(helper, probe, () -> {
            level.setBlock(sourceAbs, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(cauldronAbs, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(drumAbs, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        });
        probe.onPostTick = () -> {
            if (!requireTickAdmitted(level, source, 26123)) return;
            BlockState cauldronState = level.getBlockState(cauldronAbs);
            long sourceAmount = probe.sourceHandler.getFluidInTank(0).getAmount();
            long drumAmount = probe.drumHandler.getFluidInTank(0).getAmount();
            long progress = source.fluidPipeProgressReading().orElseThrow().value();
            switch (probe.phase) {
                case 0 -> {
                    require(cauldronState.is(Blocks.WATER_CAULDRON),
                            "cauldron must become water cauldron but was " + cauldronState);
                    require(cauldronState.getValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL) == 3,
                            "water cauldron level expected 3 but was "
                                    + cauldronState.getValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL));
                    require(sourceAmount == 0L, "source expected 0 got " + sourceAmount);
                    require(drumAmount == 1L, "ordinary drum expected 1 got " + drumAmount);
                    require(sourceAmount + drumAmount + 1000L == 1001L,
                            "total must conserve 1001 but was " + (sourceAmount + drumAmount + 1000L));
                    require(source.fluidPipeTemperatureReading().orElseThrow().value() == probe.preWaterTemp,
                            "pre-drain water temp expected " + probe.preWaterTemp + " got "
                                    + source.fluidPipeTemperatureReading().orElseThrow().value());
                    require(progress == 1L, "progress expected 1 got " + progress);
                    probe.phase = 1;
                }
                case 1 -> {
                    long ambient = ownerAmbientKelvin(level, source);
                    long actual = source.fluidPipeTemperatureReading().orElseThrow().value();
                    require(actual == towardAmbient(probe.preWaterTemp, ambient),
                            "next empty expected " + towardAmbient(probe.preWaterTemp, ambient)
                                    + " but was " + actual);
                    probe.finished();
                }
                default -> throw new GameTestAssertException("unexpected phase " + probe.phase);
            }
        };
        probe.register();
        helper.startSequence()
                .thenWaitUntil(() -> require(probe.done, "waiting for natural probe"))
                .thenExecute(() -> {
                    if (probe.failure != null) {
                        throw probe.failure;
                    }
                })
                .thenSucceed();
    }

    private static final class FourChannelHotFirstProbe extends NaturalTickProbe {
        final CatalogTransportBlockEntity source;
        final IFluidHandler publicUp;
        final IFluidHandler handler;
        final FluidStack[] identities;

        int phase = 0;

        FourChannelHotFirstProbe(ServerLevel level,
                                 CatalogTransportBlockEntity source,
                                 IFluidHandler publicUp,
                                 IFluidHandler handler,
                                 FluidStack[] identities) {
            super(level);
            this.source = source;
            this.publicUp = publicUp;
            this.handler = handler;
            this.identities = identities;
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 800)
    public static void nativeFourChannelsHotFirst(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos rel = new BlockPos(3, 2, 3);
        BlockPos abs = helper.absolutePos(rel);
        for (Direction side : Direction.values()) {
            helper.setBlock(rel.relative(side), Blocks.AIR.defaultBlockState());
        }
        CatalogTransportBlockEntity owner = placeFluidPipe(helper, abs, requireEntry(26125));
        require(owner != null, "26125 four channel pipe not placed");
        IFluidHandler handler = owner.fluidHandler(null);
        require(handler != null, "26125 handler missing");
        require(handler.getTanks() == 4, "26125 tanks expected 4 got " + handler.getTanks());

        IFluidHandler publicUp = owner.fluidHandler(Direction.UP);
        require(publicUp != null, "26125 public UP handler missing");

        FluidStack steamIdentity = steamStack(100);
        int filledSteam = publicUp.fill(steamIdentity.copy(), IFluidHandler.FluidAction.EXECUTE);
        require(filledSteam == 100, "steam fill expected 100 got " + filledSteam);
        FluidStack[] identities = new FluidStack[4];
        identities[0] = steamIdentity;
        for (int i = 1; i < 4; i++) {
            FluidStack named = namedFluid(distilledWater(1), "distilled_" + i, 100);
            int filled = publicUp.fill(named.copy(), IFluidHandler.FluidAction.EXECUTE);
            require(filled == 100, "named distilled " + i + " fill expected 100 got " + filled);
            identities[i] = named;
        }
        require(owner.fluidPipeTemperatureReading().orElseThrow().value() == INITIAL_TEMPERATURE_KELVIN,
                "four channel pipe must read cold before tick");

        for (int i = 0; i < 4; i++) {
            FluidStack slot = handler.getFluidInTank(i);
            require(slot.getAmount() == 100, "ch" + i + " amount expected 100 got " + slot.getAmount());
            require(FluidStack.isSameFluidSameComponents(slot, identities[i]),
                    "ch" + i + " identity mismatch: " + slot.get(DataComponents.CUSTOM_NAME));
        }

        FourChannelHotFirstProbe probe = new FourChannelHotFirstProbe(
                level, owner, publicUp, handler, identities);
        addProbeCleanup(helper, probe, () -> {
            level.setBlock(abs, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        });
        probe.onPostTick = () -> {
            if (!requireTickAdmitted(level, owner, 26125)) return;
            long temp = owner.fluidPipeTemperatureReading().orElseThrow().value();
            switch (probe.phase) {
                case 0 -> {
                    require(temp == 373L, "four channel hot tick expected 373 got " + temp);
                    FluidStack drained = probe.publicUp.drain(probe.identities[0].copyWithAmount(100),
                            IFluidHandler.FluidAction.EXECUTE);
                    require(drained.getAmount() == 100, "steam drain expected 100 got " + drained.getAmount());
                    require(FluidStack.isSameFluidSameComponents(drained, probe.identities[0]),
                            "drain must be steam identity");
                    require(owner.fluidPipeTemperatureReading().orElseThrow().value() == 373L,
                            "drain must not change temperature");
                    probe.phase = 1;
                }
                case 1 -> {
                    require(temp == 300L, "next natural tick with three distilled expected 300 got " + temp);
                    for (int i = 1; i < 4; i++) {
                        FluidStack slot = probe.handler.getFluidInTank(i);
                        require(slot.getAmount() == 100, "ch" + i + " amount after drain expected 100 got " + slot.getAmount());
                        require(FluidStack.isSameFluidSameComponents(slot, probe.identities[i]),
                                "ch" + i + " identity after drain mismatch");
                    }
                    probe.finished();
                }
                default -> throw new GameTestAssertException("unexpected phase " + probe.phase);
            }
        };
        probe.register();
        helper.startSequence()
                .thenWaitUntil(() -> require(probe.done, "waiting for natural probe"))
                .thenExecute(() -> {
                    if (probe.failure != null) {
                        throw probe.failure;
                    }
                })
                .thenSucceed();
    }

    private static final class NineChannelHotLastProbe extends NaturalTickProbe {
        final CatalogTransportBlockEntity source;
        final IFluidHandler publicUp;
        final IFluidHandler handler;
        final FluidStack steamIdentity;

        int phase = 0;

        NineChannelHotLastProbe(ServerLevel level,
                                CatalogTransportBlockEntity source,
                                IFluidHandler publicUp,
                                IFluidHandler handler,
                                FluidStack steamIdentity) {
            super(level);
            this.source = source;
            this.publicUp = publicUp;
            this.handler = handler;
            this.steamIdentity = steamIdentity;
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 800)
    public static void nativeNineChannelsHotLast(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos rel = new BlockPos(3, 2, 3);
        BlockPos abs = helper.absolutePos(rel);
        for (Direction side : Direction.values()) {
            helper.setBlock(rel.relative(side), Blocks.AIR.defaultBlockState());
        }
        CatalogTransportBlockEntity owner = placeFluidPipe(helper, abs, requireEntry(26126));
        require(owner != null, "26126 nine channel pipe not placed");
        IFluidHandler handler = owner.fluidHandler(null);
        require(handler != null, "26126 handler missing");
        require(handler.getTanks() == 9, "26126 tanks expected 9 got " + handler.getTanks());

        IFluidHandler publicUp = owner.fluidHandler(Direction.UP);
        require(publicUp != null, "26126 public UP handler missing");

        FluidStack[] identities = new FluidStack[9];
        for (int i = 0; i < 8; i++) {
            FluidStack named = namedFluid(distilledWater(1), "distilled_" + i, 100);
            int filled = publicUp.fill(named.copy(), IFluidHandler.FluidAction.EXECUTE);
            require(filled == 100, "named distilled " + i + " fill expected 100 got " + filled);
            identities[i] = named;
        }
        FluidStack steamIdentity = steamStack(100);
        int filledSteam = publicUp.fill(steamIdentity.copy(), IFluidHandler.FluidAction.EXECUTE);
        require(filledSteam == 100, "steam last channel fill expected 100 got " + filledSteam);
        identities[8] = steamIdentity;

        for (int i = 0; i < 9; i++) {
            FluidStack slot = handler.getFluidInTank(i);
            require(slot.getAmount() == 100, "ch" + i + " amount expected 100 got " + slot.getAmount());
            require(FluidStack.isSameFluidSameComponents(slot, identities[i]),
                    "ch" + i + " identity mismatch: " + slot.get(DataComponents.CUSTOM_NAME));
        }
        require(owner.fluidPipeTemperatureReading().orElseThrow().value() == INITIAL_TEMPERATURE_KELVIN,
                "nine channel pipe must read cold before tick");

        NineChannelHotLastProbe probe = new NineChannelHotLastProbe(
                level, owner, publicUp, handler, steamIdentity);
        addProbeCleanup(helper, probe, () -> {
            level.setBlock(abs, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        });
        probe.onPostTick = () -> {
            if (!requireTickAdmitted(level, owner, 26126)) return;
            long temp = owner.fluidPipeTemperatureReading().orElseThrow().value();
            switch (probe.phase) {
                case 0 -> {
                    require(temp == 373L, "nine channel hot tick expected 373 got " + temp);
                    FluidStack drained = probe.publicUp.drain(probe.steamIdentity.copyWithAmount(100),
                            IFluidHandler.FluidAction.EXECUTE);
                    require(drained.getAmount() == 100, "steam drain expected 100 got " + drained.getAmount());
                    require(FluidStack.isSameFluidSameComponents(drained, probe.steamIdentity),
                            "drain must be steam identity");
                    require(owner.fluidPipeTemperatureReading().orElseThrow().value() == 373L,
                            "drain must not change temperature");
                    probe.phase = 1;
                }
                case 1 -> {
                    require(temp == 300L, "next natural tick with eight distilled expected 300 got " + temp);
                    for (int i = 0; i < 8; i++) {
                        FluidStack slot = probe.handler.getFluidInTank(i);
                        require(slot.getAmount() == 100, "ch" + i + " amount after drain expected 100 got " + slot.getAmount());
                        require(FluidStack.isSameFluidSameComponents(slot, identities[i]),
                                "ch" + i + " must remain distilled water identity");
                    }
                    FluidStack last = probe.handler.getFluidInTank(8);
                    require(last.isEmpty(), "ch8 must be empty after steam drain but was " + last.getAmount());
                    probe.finished();
                }
                default -> throw new GameTestAssertException("unexpected phase " + probe.phase);
            }
        };
        probe.register();
        helper.startSequence()
                .thenWaitUntil(() -> require(probe.done, "waiting for natural probe"))
                .thenExecute(() -> {
                    if (probe.failure != null) {
                        throw probe.failure;
                    }
                })
                .thenSucceed();
    }

    private static void requireIdentityAmount(FluidStack stack, FluidStack expected, String what) {
        require(stack.getAmount() == expected.getAmount(),
                what + " amount " + stack.getAmount() + " expected " + expected.getAmount());
        require(FluidStack.isSameFluidSameComponents(stack, expected),
                what + " identity mismatch");
    }

    private static void requireConservation(long expected, String what, long... amounts) {
        long total = 0L;
        for (long amount : amounts) {
            total += amount;
        }
        require(total == expected, what + " total " + total + " expected " + expected);
    }

    // removed empty assertNoResidualListener shell


private static final int SENSOR_ID = 31000;
private static final int BRONZE_PIPE_ID = 26123;
private static final int WOOD_PIPE_ID = 26003;
private static final int THERMOMETER_UNIVERSAL = 30255;
private static final int THERMOMETER_BRIDGE = 30755;
private static Block thermalCatalogBlock(int legacyId) {
    var entry = MachineCatalog.loadDefault().getByLegacyId(legacyId).stream().findFirst().orElseThrow();
    Block b = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()));
    if (b == Blocks.AIR) throw new IllegalStateException("missing catalog block " + entry.id());
    return b;
}
private static MachineBlockEntity thermalMachine(GameTestHelper helper, BlockPos rel, int catalogId, Direction front, Direction input) {
    helper.setBlock(rel, Blocks.AIR);
    Block b = thermalCatalogBlock(catalogId);
    BlockState state = b.defaultBlockState();
    if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
        state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
    }
    helper.setBlock(rel, state);
    var beo = helper.getBlockEntity(rel);
    if (!(beo instanceof MachineBlockEntity be)) throw new IllegalStateException("not MachineBlockEntity " + catalogId);
    be.setSensorFacings(front, input);
    return be;
}
private static MachineBlockEntity thermalRelay(GameTestHelper helper, BlockPos rel, int catalogId, Direction front, Direction second) {
    MachineBlockEntity relay = thermalMachine(helper, rel, catalogId, front, second);
    if (relay.extender() == null) throw new IllegalStateException("relay extender missing " + catalogId);
    relay.extender().setFront(front);
    relay.extender().setSecond(second);
    return relay;
}
private static SensorReading thermalSample(GameTestHelper helper, BlockPos rel) {
    var level = helper.getLevel();
    var abs = helper.absolutePos(rel);
    BlockState state = level.getBlockState(abs);
    var beo = helper.getBlockEntity(rel);
    if (!(beo instanceof MachineBlockEntity be)) throw new IllegalStateException("not MachineBlockEntity at " + rel);
    MachineBlockEntity.serverTick(level, abs, state, be);
    return be.sensorReading().orElseThrow(() -> new IllegalStateException("sensor reading missing"));
}
private static SensorState thermalMode(MachineBlockEntity be, SensorMode mode, int setPoint) {
    SensorState st = be.sensorState();
    if (st == null) throw new IllegalStateException("sensor state missing");
    int guard = 0;
    while (st.mode() != mode) {
        st.cycleMode();
        if (++guard > 16) throw new IllegalStateException("cannot cycle to " + mode);
    }
    st.setSetPoint(setPoint);
    return st;
}
private static CatalogTransportBlockEntity thermalSource(GameTestHelper helper, BlockPos rel, int catalogId, FluidStack stack, int amount) {
    helper.setBlock(rel, Blocks.AIR);
    CatalogTransportBlockEntity pipe = placeFluidPipe(helper, helper.absolutePos(rel), requireEntry(catalogId));
    int filled = pipe.fluidHandler(Direction.UP).fill(stack.copyWithAmount(amount), IFluidHandler.FluidAction.EXECUTE);
    if (filled != amount) throw new IllegalStateException("fill expected " + amount + " got " + filled);
    pipe.fluidPipeRuntime().tickServer(helper.getLevel(), pipe);
    return pipe;
}
private static CompoundTag sourceNbt(CatalogTransportBlockEntity source, GameTestHelper helper) {
    return source.saveWithoutMetadata(helper.getLevel().registryAccess());
}
@GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
public static void thermometerSixInputsProviderBeforeLava(GameTestHelper helper) {
    BlockPos source = new BlockPos(3, 3, 3);
    FluidStack identity = steamStack(100);
    long[] expectedValue = {373L};
    long[] expectedMax = {1696L};
    try {
        for (Direction input : Direction.values()) {
            helper.setBlock(source, Blocks.AIR);
            CatalogTransportBlockEntity pipe = placeFluidPipe(helper, helper.absolutePos(source), requireEntry(BRONZE_PIPE_ID));
            int filled = pipe.fluidHandler(Direction.UP).fill(identity.copy(), IFluidHandler.FluidAction.EXECUTE);
            if (filled != 100) throw new IllegalStateException("fill " + filled);
            pipe.fluidPipeRuntime().tickServer(helper.getLevel(), pipe);
            BlockPos sensorPos = source.relative(input.getOpposite());
            helper.setBlock(sensorPos, Blocks.AIR);
            MachineBlockEntity sensor = thermalMachine(helper, sensorPos, SENSOR_ID, input.getOpposite(), input);
            if (sensor.sensorState() == null) throw new IllegalStateException("sensor state missing");
            BlockPos lavaPos = source.relative(Direction.UP);
            if (sensorPos.equals(lavaPos) || sensorPos.getY() != source.getY()) {
                lavaPos = source.relative(Direction.EAST);
            }
            helper.setBlock(lavaPos, Blocks.AIR);
            helper.setBlock(lavaPos, Blocks.LAVA);
            if (!helper.getBlockState(lavaPos).is(Blocks.LAVA)) throw new IllegalStateException("lava missing at " + lavaPos);
            CompoundTag before = sourceNbt(pipe, helper);
            SensorReading r = thermalSample(helper, sensorPos);
            if (r.value() != expectedValue[0]) throw new IllegalStateException("input=" + input + " expected " + expectedValue[0] + " got " + r.value());
            if (r.max() != expectedMax[0]) throw new IllegalStateException("input=" + input + " expected max " + expectedMax[0] + " got " + r.max());
            CompoundTag after = sourceNbt(pipe, helper);
            if (!before.equals(after)) throw new IllegalStateException("source NBT changed input=" + input);
            helper.setBlock(sensorPos, Blocks.AIR);
            helper.setBlock(lavaPos, Blocks.AIR);
            helper.setBlock(source, Blocks.AIR);
        }
        helper.succeed();
    } finally {
        helper.setBlock(source, Blocks.AIR);
        for (Direction side : Direction.values()) {
            helper.setBlock(source.relative(side), Blocks.AIR);
        }
    }
}
@GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
public static void thermometerAllRelayProfiles(GameTestHelper helper) {
    BlockPos relay = new BlockPos(2, 3, 2);
    BlockPos source = relay.north();
    BlockPos lavaPos = source.north();
    BlockPos sensorPos = relay.south();
    try {
        helper.setBlock(lavaPos, Blocks.LAVA);
        if (!helper.getBlockState(lavaPos).is(Blocks.LAVA)) throw new IllegalStateException("lava missing");
        long ambient = ToolThermalEnvironment.ambientKelvin(helper.getLevel(), helper.absolutePos(relay));
        int[] ids = {30000, 30001, 30002, 30255, 30500, 30501, 30502, 30755};
        for (int id : ids) {
            helper.setBlock(relay, Blocks.AIR);
            MachineBlockEntity relayBe = thermalRelay(helper, relay, id, Direction.NORTH, Direction.EAST);
            helper.setBlock(source, Blocks.AIR);
            CatalogTransportBlockEntity pipe = placeFluidPipe(helper, helper.absolutePos(source), requireEntry(BRONZE_PIPE_ID));
            int filled = pipe.fluidHandler(Direction.UP).fill(steamStack(100), IFluidHandler.FluidAction.EXECUTE);
            if (filled != 100) throw new IllegalStateException("fill " + filled);
            pipe.fluidPipeRuntime().tickServer(helper.getLevel(), pipe);
            helper.setBlock(sensorPos, Blocks.AIR);
            MachineBlockEntity sensor = thermalMachine(helper, sensorPos, SENSOR_ID, Direction.SOUTH, Direction.NORTH);
            if (sensor.sensorState() == null) throw new IllegalStateException("sensor state missing");
            CompoundTag before = sourceNbt(pipe, helper);
            boolean universal = (id == THERMOMETER_UNIVERSAL || id == THERMOMETER_BRIDGE);
            long expectedValue = universal ? 373L : ambient;
            long expectedMax = universal ? 1696L : 0L;
            for (int s = 0; s < 3; s++) {
                SensorReading r = thermalSample(helper, sensorPos);
                if (r.value() != expectedValue) throw new IllegalStateException("id=" + id + " sample=" + s + " expected " + expectedValue + " got " + r.value());
                if (r.max() != expectedMax) throw new IllegalStateException("id=" + id + " sample=" + s + " expected max " + expectedMax + " got " + r.max());
            }
            CompoundTag after = sourceNbt(pipe, helper);
            if (!before.equals(after)) throw new IllegalStateException("source NBT changed id=" + id);
        }
        helper.succeed();
    } finally {
        helper.setBlock(relay, Blocks.AIR);
        helper.setBlock(source, Blocks.AIR);
        helper.setBlock(sensorPos, Blocks.AIR);
        helper.setBlock(lavaPos, Blocks.AIR);
    }
}
@GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
public static void thermometerUniversalLiveRouting(GameTestHelper helper) {
    BlockPos relay = new BlockPos(2, 3, 2);
    BlockPos north = relay.north();
    BlockPos east = relay.east();
    BlockPos sensorPos = relay.south();
    try {
        helper.setBlock(relay, Blocks.AIR);
        MachineBlockEntity relayBe = thermalRelay(helper, relay, THERMOMETER_UNIVERSAL, Direction.NORTH, Direction.EAST);
        CatalogTransportBlockEntity hot = thermalSource(helper, north, BRONZE_PIPE_ID, steamStack(100), 100);
        CatalogTransportBlockEntity cold = thermalSource(helper, east, WOOD_PIPE_ID, distilledWater(100), 100);
        helper.setBlock(sensorPos, Blocks.AIR);
        MachineBlockEntity sensor = thermalMachine(helper, sensorPos, SENSOR_ID, Direction.SOUTH, Direction.NORTH);
        if (sensor.sensorState() == null) throw new IllegalStateException("sensor state missing");
        CompoundTag hotBefore = sourceNbt(hot, helper);
        CompoundTag coldBefore = sourceNbt(cold, helper);
        SensorReading hotSample = thermalSample(helper, sensorPos);
        if (hotSample.value() != 373L) throw new IllegalStateException("hot expected 373 got " + hotSample.value());
        if (hotSample.max() != 1696L) throw new IllegalStateException("hot max expected 1696 got " + hotSample.max());
        relayBe.extender().setFront(Direction.EAST);
        SensorReading coldSample = thermalSample(helper, sensorPos);
        if (coldSample.value() != 300L) throw new IllegalStateException("cold expected 300 got " + coldSample.value());
        if (coldSample.max() != 340L) throw new IllegalStateException("cold max expected 340 got " + coldSample.max());
        relayBe.extender().setFront(Direction.SOUTH);
        relayBe.extender().setSecond(Direction.NORTH);
        SensorReading hotAgain = thermalSample(helper, sensorPos);
        if (hotAgain.value() != 373L) throw new IllegalStateException("hot-again expected 373 got " + hotAgain.value());
        if (hotAgain.max() != 1696L) throw new IllegalStateException("hot-again max expected 1696 got " + hotAgain.max());
        if (!sourceNbt(hot, helper).equals(hotBefore)) throw new IllegalStateException("hot source mutated");
        if (!sourceNbt(cold, helper).equals(coldBefore)) throw new IllegalStateException("cold source mutated");
        MachineBlockEntity bridge = thermalRelay(helper, relay, THERMOMETER_BRIDGE, Direction.NORTH, Direction.EAST);
        SensorReading beforeSample = thermalSample(helper, sensorPos);
        if (beforeSample.value() != 373L) throw new IllegalStateException("before expected 373 got " + beforeSample.value());
        if (beforeSample.max() != 1696L) throw new IllegalStateException("before max expected 1696 got " + beforeSample.max());
        bridge.extender().setFront(Direction.EAST);
        SensorReading afterSample = thermalSample(helper, sensorPos);
        if (afterSample.value() != 373L) throw new IllegalStateException("after expected 373 got " + afterSample.value());
        if (afterSample.max() != 1696L) throw new IllegalStateException("after max expected 1696 got " + afterSample.max());
        helper.setBlock(sensorPos, Blocks.AIR);
        BlockPos west = relay.west();
        MachineBlockEntity movedSensor = thermalMachine(helper, west, SENSOR_ID, Direction.WEST, Direction.EAST);
        if (movedSensor.sensorState() == null) throw new IllegalStateException("moved sensor state missing");
        SensorReading movedSample = thermalSample(helper, west);
        if (movedSample.value() != 300L) throw new IllegalStateException("moved expected 300 got " + movedSample.value());
        if (movedSample.max() != 340L) throw new IllegalStateException("moved max expected 340 got " + movedSample.max());
        require(sourceNbt(hot, helper).equals(hotBefore), "hot source nbt changed");
        require(sourceNbt(cold, helper).equals(coldBefore), "cold source nbt changed");
        helper.succeed();
    } finally {
        helper.setBlock(relay, Blocks.AIR);
        helper.setBlock(north, Blocks.AIR);
        helper.setBlock(east, Blocks.AIR);
        helper.setBlock(sensorPos, Blocks.AIR);
        helper.setBlock(relay.west(), Blocks.AIR);
    }
}
@GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 100)
public static void thermometerAveragingModesLatestMaximum(GameTestHelper helper) {
    BlockPos relay = new BlockPos(2, 3, 2);
    BlockPos north = relay.north();
    BlockPos east = relay.east();
    BlockPos sensorPos = relay.south();
    try {
        helper.setBlock(relay, Blocks.AIR);
        MachineBlockEntity relayBe = thermalRelay(helper, relay, THERMOMETER_UNIVERSAL, Direction.NORTH, Direction.EAST);
        CatalogTransportBlockEntity hot = thermalSource(helper, north, BRONZE_PIPE_ID, steamStack(100), 100);
        CatalogTransportBlockEntity cold = thermalSource(helper, east, WOOD_PIPE_ID, distilledWater(100), 100);
        helper.setBlock(sensorPos, Blocks.AIR);
        MachineBlockEntity sensor = thermalMachine(helper, sensorPos, SENSOR_ID, Direction.SOUTH, Direction.NORTH);
        SensorState state = sensor.sensorState();
        if (state == null) throw new IllegalStateException("sensor state missing");
        state.setAveragingLength(3);
        relayBe.extender().setFront(Direction.NORTH);
        relayBe.extender().setSecond(Direction.EAST);
        SensorReading r1 = thermalSample(helper, sensorPos);
        if (r1.value() != 373L) throw new IllegalStateException("avg1 expected 373 got " + r1.value());
        if (state.currentValue() != 124L) throw new IllegalStateException("avg1 currentValue expected 124 got " + state.currentValue());
        relayBe.extender().setFront(Direction.EAST);
        SensorReading r2 = thermalSample(helper, sensorPos);
        if (r2.value() != 300L) throw new IllegalStateException("avg2 expected 300 got " + r2.value());
        if (state.currentValue() != 224L) throw new IllegalStateException("avg2 currentValue expected 224 got " + state.currentValue());
        relayBe.extender().setFront(Direction.NORTH);
        SensorReading r3 = thermalSample(helper, sensorPos);
        if (r3.value() != 373L) throw new IllegalStateException("avg3 raw expected 373 got " + r3.value());
        if (r3.max() != 1696L) throw new IllegalStateException("avg3 raw max expected 1696 got " + r3.max());
        if (state.currentValue() != 348L) throw new IllegalStateException("avg3 currentValue expected 348 got " + state.currentValue());
        if (state.currentMax() != 1696L) throw new IllegalStateException("avg3 currentMax expected 1696 got " + state.currentMax());
        if (state.displayed() != 348) throw new IllegalStateException("avg3 displayed expected 348 got " + state.displayed());
        relayBe.extender().setFront(Direction.EAST);
        SensorReading r4 = thermalSample(helper, sensorPos);
        if (r4.value() != 300L) throw new IllegalStateException("avg4 raw expected 300 got " + r4.value());
        if (r4.max() != 340L) throw new IllegalStateException("avg4 raw max expected 340 got " + r4.max());
        if (state.currentValue() != 324L) throw new IllegalStateException("avg4 currentValue expected 324 got " + state.currentValue());
        if (state.currentMax() != 340L) throw new IllegalStateException("avg4 currentMax expected 340 got " + state.currentMax());
        if (state.displayed() != 324) throw new IllegalStateException("avg4 displayed expected 324 got " + state.displayed());
        state.setAveragingLength(1);
        SensorMode[] modes = {SensorMode.DISPLAY, SensorMode.PERCENT, SensorMode.GREATER, SensorMode.EQUAL, SensorMode.SMALLER, SensorMode.SCALE, SensorMode.FULL, SensorMode.NOT_FULL};
        long[] expectedDisplay = {300L, 88L, 300L, 300L, 300L, 300L, 300L, 300L};
        int[] expectedRedstone = {0, 13, 0, 15, 0, 15, 0, 15};
        for (int i = 0; i < modes.length; i++) {
            SensorMode mode = modes[i];
            state = thermalMode(sensor, mode, 300);
            SensorReading r = thermalSample(helper, sensorPos);
            if (r.value() != 300L) throw new IllegalStateException("mode=" + mode + " raw value expected 300 got " + r.value());
            if (r.max() != 340L) throw new IllegalStateException("mode=" + mode + " raw max expected 340 got " + r.max());
            if (state.displayed() != expectedDisplay[i]) throw new IllegalStateException("mode=" + mode + " displayed expected " + expectedDisplay[i] + " got " + state.displayed());
            if (state.redstone() != expectedRedstone[i]) throw new IllegalStateException("mode=" + mode + " redstone expected " + expectedRedstone[i] + " got " + state.redstone());
        }
        state.cycleMode();
        state.setSetPoint(300);
        long displayBefore = state.displayed();
        SensorMode modeBefore = state.mode();
        state.toggleHexadecimal();
        if (state.mode() != modeBefore) throw new IllegalStateException("hex toggle changed mode");
        if (state.displayed() != displayBefore) throw new IllegalStateException("hex toggle changed display");
        if (org.gt6modern.neoforge.machine.SensorPanelCodec.visual(state, sensor.sensorFrontFacing(), sensor.sensorInputFacing()) == null) throw new IllegalStateException("visual null");
        helper.succeed();
    } finally {
        helper.setBlock(relay, Blocks.AIR);
        helper.setBlock(north, Blocks.AIR);
        helper.setBlock(east, Blocks.AIR);
        helper.setBlock(sensorPos, Blocks.AIR);
    }
}


private static final class ThermalControlFixture implements AutoCloseable {
    private final GameTestHelper helper;
    private final net.minecraft.server.level.ServerLevel level;
    private final BlockPos sourceRel = new BlockPos(2, 2, 2);
    private final BlockPos sensorRel = new BlockPos(2, 2, 3);
    private final BlockPos routeRel = new BlockPos(3, 2, 3);
    private final BlockPos drumRel = new BlockPos(4, 2, 3);

    private final CatalogTransportBlockEntity source;
    private final CatalogTransportBlockEntity route;
    private final MachineBlockEntity sensor;

    private final IFluidHandler sourceHandler;
    private final IFluidHandler routeHandler;
    private final IFluidHandler drumHandler;

    private boolean closed = false;

    private ThermalControlFixture(GameTestHelper helper,
            CatalogTransportBlockEntity source,
            CatalogTransportBlockEntity route,
            MachineBlockEntity sensor,
            IFluidHandler sourceHandler,
            IFluidHandler routeHandler,
            IFluidHandler drumHandler) {
        this.helper = helper;
        this.level = helper.getLevel();
        this.source = source;
        this.route = route;
        this.sensor = sensor;
        this.sourceHandler = sourceHandler;
        this.routeHandler = routeHandler;
        this.drumHandler = drumHandler;
    }

static ThermalControlFixture create(GameTestHelper helper) {
    BlockPos sourceRelative = new BlockPos(2, 2, 2);
    BlockPos routeRelative = new BlockPos(3, 2, 3);
    BlockPos sensorRelative = new BlockPos(2, 2, 3);
    BlockPos drumRelative = new BlockPos(4, 2, 3);
    BlockPos sourceAbsolute = helper.absolutePos(sourceRelative);
    BlockPos routeAbsolute = helper.absolutePos(routeRelative);
    BlockPos sensorAbsolute = helper.absolutePos(sensorRelative);
    BlockPos drumAbsolute = helper.absolutePos(drumRelative);

    clearAll(helper, sourceAbsolute, routeAbsolute, sensorAbsolute, drumAbsolute);

    try {
        CatalogTransportBlockEntity source =
                placeFluidPipe(helper, sourceAbsolute, requireEntry(26123));
        CatalogTransportBlockEntity route =
                placeFluidPipe(helper, routeAbsolute, requireEntry(26123));
        IFluidHandler sourceHandler = source.fluidHandler(Direction.UP);
        IFluidHandler routeHandler = route.fluidHandler(Direction.UP);

        MachineBlockEntity sensor =
                thermalMachine(helper, sensorRelative, 31000, Direction.SOUTH, Direction.NORTH);
        thermalMode(sensor, SensorMode.GREATER, 330);
        sensor.sensorState().setAveragingLength(1);

        ThermalControlFixture temp = new ThermalControlFixture(
                helper, source, route, sensor, sourceHandler, routeHandler, null);
        temp.fillExact(sourceHandler, distilledWater(100));
        temp.fillExact(routeHandler, new FluidStack(Fluids.WATER, 1000));

        ServerPlayer player = temp.newFakePlayer(routeAbsolute);

        temp.installThermalCover(
                player,
                routeRelative,
                Direction.WEST,
                new ItemStack(
                        BuiltInRegistries.ITEM.get(ResourceLocation.parse(
                                "gt6modern:standalone_multi_item_technological_1025")),
                        2));
        temp.installThermalCover(
                player,
                routeRelative,
                Direction.EAST,
                new ItemStack(Gt6Items.SHUTTER_COVER.get(), 2));

        require(route.attachments().attachment(AttachmentSide.WEST).orElseThrow().id()
                        .equals(Gt6Attachments.CATALOG.byItem(NamespacedId.parse(
                                "gt6modern:standalone_multi_item_technological_1025")).orElseThrow().id()),
                "west attachment must be catalog 1025");
        require(route.attachments().attachment(AttachmentSide.EAST).orElseThrow().id()
                        .equals(Gt6Attachments.SHUTTER.id()),
                "east attachment must be shutter");

        helper.setBlock(
                drumRelative,
                Gt6Blocks.machineBlocks()
                        .get(ResourceLocation.parse("gt6modern:machine/fluid_tank/32102"))
                        .get()
                        .defaultBlockState());
        IFluidHandler drumHandler = helper.getLevel().getCapability(
                Capabilities.FluidHandler.BLOCK, drumAbsolute, Direction.WEST);
        require(drumHandler != null, "missing drum fluid handler");

        return new ThermalControlFixture(
                helper, source, route, sensor, sourceHandler, routeHandler, drumHandler);
    } catch (RuntimeException | Error e) {
        clearAll(helper, sourceAbsolute, routeAbsolute, sensorAbsolute, drumAbsolute);
        throw e;
    }
}


    private static void clearAll(GameTestHelper helper, BlockPos sourceAbs, BlockPos routeAbs, BlockPos sensorAbs, BlockPos drumAbs) {
        BlockState air = Blocks.AIR.defaultBlockState();
        helper.getLevel().setBlock(sourceAbs, air, 3);
        helper.getLevel().setBlock(routeAbs, air, 3);
        for (Direction d : Direction.values()) {
            helper.getLevel().setBlock(routeAbs.relative(d), air, 3);
        }
        helper.getLevel().setBlock(sensorAbs, air, 3);
        helper.getLevel().setBlock(drumAbs, air, 3);
    }

    private void fillExact(IFluidHandler handler, FluidStack stack) {
        int filled = handler.fill(stack.copy(), IFluidHandler.FluidAction.EXECUTE);
        if (filled != stack.getAmount()) {
            throw new GameTestAssertException("fill expected " + stack.getAmount() + " but got " + filled);
        }
    }

    private void installThermalCover(ServerPlayer player, BlockPos rel, Direction face, ItemStack stack) {
        if (stack.getCount() != 2) {
            throw new GameTestAssertException("expected stack count 2 before install");
        }
        int before = stack.getCount();
        BlockPos abs = this.helper.absolutePos(rel);
        net.minecraft.world.phys.BlockHitResult hit = new net.minecraft.world.phys.BlockHitResult(
        net.minecraft.world.phys.Vec3.atCenterOf(abs).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5),
        face, abs, false);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        if (player.gameMode.useItemOn(player, this.level, stack, net.minecraft.world.InteractionHand.MAIN_HAND, hit) == net.minecraft.world.InteractionResult.FAIL) {
            throw new GameTestAssertException("useItemOn failed for cover " + stack);
        }
        if (stack.getCount() != before - 1) {
            throw new GameTestAssertException("expected stack count " + (before - 1) + " but got " + stack.getCount());
        }
    }

    private ServerPlayer newFakePlayer(BlockPos near) {
        FakePlayer fake = new FakePlayer(this.level, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "b04-thermal-test"));
        fake.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        if (fake.isCreative() || fake.isSpectator()) {
            throw new GameTestAssertException("fake player must be survival non-spectator");
        }
        fake.setPos(near.getX() + 0.5, near.getY() + 0.5, near.getZ() + 0.5);
        return fake;
    }

    private void swapThermalFluid(FluidStack expectedOld, FluidStack replacement) {
        if (expectedOld.getAmount() != 100 || replacement.getAmount() != 100) {
            throw new GameTestAssertException("swap amounts must be 100");
        }
        SensorReading beforeReading = this.source.fluidPipeTemperatureReading().orElseThrow();
        FluidStack before = this.sourceHandler.getFluidInTank(0).copy();
        if (!FluidStack.isSameFluidSameComponents(before, expectedOld) || before.getAmount() != expectedOld.getAmount()) {
            throw new GameTestAssertException("source contents do not match expected old fluid");
        }
        FluidStack drained = this.sourceHandler.drain(expectedOld.copy(), IFluidHandler.FluidAction.EXECUTE);
        if (!FluidStack.isSameFluidSameComponents(drained, expectedOld) || drained.getAmount() != expectedOld.getAmount()) {
            throw new GameTestAssertException("drain did not return full expected old fluid");
        }
        fillExact(this.sourceHandler, replacement.copy());
        FluidStack after = this.sourceHandler.getFluidInTank(0).copy();
        if (!FluidStack.isSameFluidSameComponents(after, replacement) || after.getAmount() != replacement.getAmount()) {
            throw new GameTestAssertException("source replacement did not match");
        }
        SensorReading afterReading = this.source.fluidPipeTemperatureReading().orElseThrow();
        if (!beforeReading.equals(afterReading)) {
            throw new GameTestAssertException("temperature reading changed after swap");
        }
    }

    private static int controlAmount(IFluidHandler handler) {
        int total = 0;
        for (int i = 0; i < handler.getTanks(); i++) {
            total += handler.getFluidInTank(i).getAmount();
        }
        return total;
    }

    @Override
    public void close() {
        if (this.closed) {
            return;
        }
        this.closed = true;
        for (BlockPos rel : new BlockPos[] { this.sourceRel, this.sensorRel, this.routeRel, this.drumRel }) {
            this.helper.setBlock(rel, Blocks.AIR);
        }
    }
}

@GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 500)
public static void naturalThermometerPlayerInstalledCoverStopsAndResumesFlow(GameTestHelper helper) {
    ThermalControlFixture f = ThermalControlFixture.create(helper);
    NaturalTickProbe probe = new NaturalTickProbe(helper.getLevel());

    int[] phase = { 0 };
    int[] held = { 0 };
    long[] previousSource = { 293 };

    probe.onPostTick = () -> {
        if (!requireTickAdmitted(helper.getLevel(), f.source, 26123)
                || !requireTickAdmitted(helper.getLevel(), f.route, 26123)) {
            return;
        }

        SensorReading sourceReading = f.source.fluidPipeTemperatureReading().orElseThrow();
        long sourceRaw = sourceReading.value();

        SensorReading sensorReading = f.sensor.sensorReading().orElse(null);
        long sensorRaw = sensorReading != null ? sensorReading.value() : Long.MIN_VALUE;
        int output = f.sensor.sensorState().redstone();
        require(helper.getLevel().getSignal(helper.absolutePos(f.sensorRel), Direction.WEST) == output,
                "world redstone signal on WEST must equal output " + output + " but was "
                        + helper.getLevel().getSignal(helper.absolutePos(f.sensorRel), Direction.WEST));
        boolean stopped = f.route.attachments().hostState().stopped();
        boolean eastOpen = f.route.attachments().accessPolicy(AttachmentSide.EAST).allowsConnection();
        int routeAmount = ThermalControlFixture.controlAmount(f.routeHandler);
        int drumAmount = ThermalControlFixture.controlAmount(f.drumHandler);

        require(sourceReading.max() == 1696, "source reading max must be 1696 but was " + sourceReading.max());
        if (sensorRaw != Long.MIN_VALUE) {
            require(sensorReading.max() == 1696, "sensor reading max must be 1696 but was " + sensorReading.max());
            require(sensorRaw == sourceRaw || sensorRaw == previousSource[0],
                    "sensor reading " + sensorRaw + " must track latest completed source " + sourceRaw
                            + " or previous source " + previousSource[0]);
        }
        previousSource[0] = sourceRaw;

        switch (phase[0]) {
            case 0 -> {
                require(routeAmount == 1000, "phase0 route must be 1000 but was " + routeAmount);
                require(drumAmount == 0, "phase0 drum must be 0 but was " + drumAmount);
                if (sensorRaw == 300 && output == 0 && stopped && !eastOpen) {
                    held[0]++;
                    if (held[0] >= 3) {
                        f.swapThermalFluid(distilledWater(100), steamStack(100));
                        held[0] = 0;
                        phase[0] = 1;
                    }
                } else {
                    held[0] = 0;
                }
            }
            case 1 -> {
                if (routeAmount + drumAmount != 1000) {
                    require(routeAmount >= 0 && drumAmount >= 0, "phase1 amounts must be non-negative");
                    require(routeAmount + drumAmount == 1000,
                            "phase1 route+drum must total 1000 but was " + (routeAmount + drumAmount));
                }
                requirePlainWaterIfPresent(f.routeHandler, "route");
                requirePlainWaterIfPresent(f.drumHandler, "drum");
                if (sensorRaw == 373 && output == 15 && !stopped && eastOpen) {
                    require(sourceRaw == 373, "phase1 source must be 373 but was " + sourceRaw);
                    if (drumAmount == 1000 && routeAmount == 0) {
                        f.swapThermalFluid(steamStack(100), distilledWater(100));
                        phase[0] = 2;
                    }
                }
            }
            case 2 -> {
                require(routeAmount == 0, "phase2 route must be empty but was " + routeAmount);
                require(drumAmount == 1000, "phase2 drum must be 1000 but was " + drumAmount);
                if (sensorRaw == 300 && output == 0 && stopped) {
                    require(sourceRaw == 300, "phase2 source must be 300 but was " + sourceRaw);
                    require(!eastOpen, "phase2 EAST must be blocked");
                    f.fillExact(f.routeHandler, new FluidStack(Fluids.WATER, 1000));
                    held[0] = 0;
                    phase[0] = 3;
                }
            }
            case 3 -> {
                require(routeAmount == 1000, "phase3 route must be 1000 but was " + routeAmount);
                require(drumAmount == 1000, "phase3 drum must be 1000 but was " + drumAmount);
                if (sensorRaw == 300 && output == 0 && stopped && !eastOpen) {
                    require(sourceRaw == 300, "phase3 source must be 300 but was " + sourceRaw);
                    held[0]++;
                    if (held[0] >= 5) {
                        f.swapThermalFluid(distilledWater(100), steamStack(100));
                        held[0] = 0;
                        phase[0] = 4;
                    }
                } else {
                    held[0] = 0;
                }
            }
            case 4 -> {
                require(routeAmount + drumAmount == 2000,
                        "phase4 route+drum must total 2000 but was " + (routeAmount + drumAmount));
                requirePlainWaterIfPresent(f.routeHandler, "route");
                requirePlainWaterIfPresent(f.drumHandler, "drum");
                if (sensorRaw == 373 && output == 15 && !stopped && eastOpen) {
                    require(sourceRaw == 373, "phase4 source must be 373 but was " + sourceRaw);
                    if (routeAmount == 0 && drumAmount == 2000) {
                        require(f.sensor.observedServerTicks() > 0, "observed server ticks must be positive");
                        require(!thermalIsPostMeasurement(f.sensor),
                                "sensor must not be measured post-tick");
                        probe.finished();
                    }
                }
            }
            default -> throw new GameTestAssertException("unexpected phase " + phase[0]);
        }
    };

    addProbeCleanup(helper, probe, f::close);
    probe.register();

    helper.startSequence()
            .thenWaitUntil(() -> require(probe.done, "waiting for control chain"))
            .thenExecute(() -> {
                if (probe.failure != null) {
                    throw probe.failure;
                }
            })
            .thenSucceed();
}

private static void requirePlainWaterIfPresent(IFluidHandler handler, String label) {
    for (int i = 0; i < handler.getTanks(); i++) {
        FluidStack stack = handler.getFluidInTank(i);
        if (!stack.isEmpty()) {
            require(FluidStack.isSameFluidSameComponents(stack, new FluidStack(Fluids.WATER, 1)),
                    label + " tank " + i + " must be plain water but was " + stack);
        }
    }
}

    private static boolean thermalIsPostMeasurement(MachineBlockEntity sensor) {
        try {
            java.lang.reflect.Method m = MachineBlockEntity.class.getDeclaredMethod("sensorIsPostTickMeasurement");
            m.setAccessible(true);
            return ((Boolean) m.invoke(sensor)).booleanValue();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
