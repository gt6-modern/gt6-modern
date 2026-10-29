// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.fluids.FluidType;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.transport.CatalogFluidPipeThermalState;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.core.fluid.FluidCatalogEntry;
import org.gt6modern.neoforge.attachment.Gt6Attachments;
import org.gt6modern.neoforge.attachment.SideAttachmentComponent;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Real-catalog thermal runtime tests for {@link CatalogFluidPipeRuntime}.
 *
 * <p>The only reflective preparation is a UNIT FIXTURE: seeding the private
 * ephemeral {@code thermalState} with a completed observation so that a
 * retained temperature can be exercised without fabricating a level or
 * pretending a real tick occurred. The observation algorithm itself is not
 * reproduced here.</p>
 */
class B04FluidPipeThermalRuntimeTest {

    @Test
    void contactOnDetachedHostIsReadOnlyForAllCatalogDefinitions() {
        int contact = 0;
        int quiet = 0;
        for (var definition : CompleteTransportCatalog.loadDefault().entries()) {
            if (definition.kind() != TransportKind.FLUID_PIPE) continue;
            var host = hostEntity(definition.legacyId());
            var runtime = host.fluidPipeRuntime();
            var before = runtime.save(REGISTRIES);
            runtime.entityInside(host, null);
            assertEquals(before, runtime.save(REGISTRIES));
            assertEquals(293, runtime.temperatureReading().value());
            if (definition.hasFlag("CONTACT_DAMAGE")) contact++; else quiet++;
        }
        assertEquals(168, contact);
        assertEquals(112, quiet);
    }

    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    // Independent fixed 40-family oracle: base ids 26000,26020,...,26780 and offsets 0..6.
    private static final int[] BASE_IDS = new int[40];
    private static final long[] FAMILY_MAX = {
            340, 340, 1250, 370, 1250, 1696, 1696, 2557, 1250, 2426,
            4618, 1250, 3837, 1250, 2725, 6531, 5000, 1166, 2341, 5625,
            1250, 6875, 3398, 2888, 3750, 4750, 350, 2888, 4931, 3201,
            125000, 1250, 5328, 2807, 1671, 1250, 2807, 1250, 1250, 2285
    };
    private static final Set<String> SAVED_KEYS = Set.of(
            "schema", "legacy_id", "last_flow_game_time", "transferred_amount", "channels");

    static {
        for (int i = 0; i < BASE_IDS.length; i++) {
            BASE_IDS[i] = 26000 + 20 * i;
        }
    }

    private static TransportCatalogEntry def(int legacyId) {
        return CompleteTransportCatalog.loadDefault().byLegacyId(legacyId)
                .orElseThrow(() -> new AssertionError("no transport entry " + legacyId));
    }

    private static CatalogFluidPipeRuntime runtime(int legacyId) {
        return runtime(legacyId, () -> {}, () -> false);
    }

    private static CatalogFluidPipeRuntime runtime(int legacyId, Runnable changed,
                                                   java.util.function.BooleanSupplier unavailable) {
        return new CatalogFluidPipeRuntime(
                def(legacyId),
                new SideAttachmentComponent(Gt6Attachments.REGISTRY, () -> {}),
                changed,
                unavailable);
    }

    private static CatalogTransportBlockEntity hostEntity(int legacyId) {
        TransportCatalogEntry entry = def(legacyId);
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path());
        Block block = Gt6Blocks.catalogTransportBlocks().get(id).get();
        assertTrue(block instanceof CatalogTransportBlock,
                "registered block must be a CatalogTransportBlock for " + id);
        return new CatalogTransportBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }

    private static FluidStack named(Fluid fluid, String name, int amount) {
        FluidStack stack = new FluidStack(fluid, amount);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    /**
     * Unit fixture: seed a completed thermal observation into the private
     * ephemeral state. This does not reproduce the observation algorithm and
     * must not be treated as a tick.
     */
    private static void seedRetainedTemperature(CatalogFluidPipeRuntime rt, long amount, long kelvin,
                                                long ambient) throws Exception {
        Field field = CatalogFluidPipeRuntime.class.getDeclaredField("thermalState");
        field.setAccessible(true);
        CatalogFluidPipeThermalState state = (CatalogFluidPipeThermalState) field.get(rt);
        state.beginObservation();
        state.observeChannel(amount, kelvin);
        state.endObservation(ambient);
    }

    // ------------------------------------------------------------------
    // Catalog coverage and exact temperature max
    // ------------------------------------------------------------------

    @Test
    void everyActualFluidDefinitionInitializesAt293WithExactMaximumTemperature() {
        List<TransportCatalogEntry> defs =
                CompleteTransportCatalog.loadDefault().entries(TransportKind.FLUID_PIPE);
        assertEquals(280, defs.size(), "catalog must expose 280 FLUID_PIPE entries");
        int single = 0;
        int quad = 0;
        int nonuple = 0;
        int seen = 0;
        for (int family = 0; family < BASE_IDS.length; family++) {
            long expectedMax = FAMILY_MAX[family];
            for (int offset = 0; offset <= 6; offset++) {
                int id = BASE_IDS[family] + offset;
                TransportCatalogEntry entry = def(id);
                assertEquals(TransportKind.FLUID_PIPE, entry.kind(), "kind for " + id);
                assertEquals(expectedMax, entry.maximumTemperature(),
                        "maximumTemperature for legacy " + id);
                // Channel count is independent of returned runtime count: offsets 0..4 = 1, 5 = 4, 6 = 9.
                int expectedChannels = offset <= 4 ? 1 : (offset == 5 ? 4 : 9);
                assertEquals(expectedChannels, entry.channelCount(), "channel count for " + id);
                if (expectedChannels == 1) {
                    single++;
                } else if (expectedChannels == 4) {
                    quad++;
                } else {
                    nonuple++;
                }
                CatalogFluidPipeRuntime rt = runtime(id);
                assertEquals(293L, rt.temperatureReading().value(),
                        "retained temperature at init for legacy " + id);
                assertEquals(expectedMax, rt.temperatureReading().max(),
                        "temperature max for legacy " + id);
                seen++;
            }
        }
        assertEquals(280, seen, "covered 40 families x 7 offsets");
        assertEquals(200, single, "200 single-channel fluid pipes");
        assertEquals(40, quad, "40 quad-channel fluid pipes");
        assertEquals(40, nonuple, "40 nonuple-channel fluid pipes");
    }

    @Test
    void temperatureMaxIsIndependentOfCapacityForRepresentativeSizes() {
        int single = 26604;   // 1 channel, huge 24-billion capacity
        int quad = 26605;     // 4 channels
        int nonuple = 26606;  // 9 channels
        assertEquals(1, def(single).channelCount());
        assertEquals(4, def(quad).channelCount());
        assertEquals(9, def(nonuple).channelCount());
        for (int id : new int[] {single, quad, nonuple}) {
            TransportCatalogEntry entry = def(id);
            CatalogFluidPipeRuntime rt = runtime(id);
            assertEquals(entry.maximumTemperature(), rt.temperatureReading().max(),
                    "temperature max must not depend on capacity for legacy " + id);
            assertEquals(293L, rt.temperatureReading().value());
        }
    }

    @Test
    void allRegisteredCatalogBlocksInstantiateHostWithExactKindProvider() {
        EnumSet<TransportKind> fluidKinds = EnumSet.noneOf(TransportKind.class);
        EnumSet<TransportKind> nonfluidKinds = EnumSet.noneOf(TransportKind.class);
        int fluidPipes = 0;
        int total = 0;
        for (var holder : Gt6Blocks.catalogTransportBlocks().values()) {
            Block block = holder.get();
            assertTrue(block instanceof CatalogTransportBlock, "catalog block must be transport block");
            CatalogTransportBlock transport = (CatalogTransportBlock) block;
            CatalogTransportBlockEntity be =
                    new CatalogTransportBlockEntity(BlockPos.ZERO, block.defaultBlockState());
            if (transport.definition().kind() == TransportKind.FLUID_PIPE) {
                fluidKinds.add(transport.definition().kind());
                assertTrue(be.fluidPipeTemperatureReading().isPresent(),
                        "every fluid pipe exposes a retained reading");
                assertEquals(293L, be.fluidPipeTemperatureReading().get().value(),
                        "fresh fluid pipe reports 293");
                assertEquals(FAMILY_MAX[(transport.definition().legacyId() - 26000) / 20],
                        be.fluidPipeTemperatureReading().get().max(),
                        "fresh fluid pipe reports catalog max");
                fluidPipes++;
            } else {
                nonfluidKinds.add(transport.definition().kind());
                assertFalse(be.fluidPipeTemperatureReading().isPresent(),
                        "non-fluid transport must not expose temperature");
            }
            total++;
        }
        assertTrue(total > 280, "catalog has more than fluid pipes");
        assertEquals(280, fluidPipes, "exactly 280 fluid pipe blocks registered");
        assertEquals(EnumSet.of(TransportKind.FLUID_PIPE), fluidKinds,
                "only FLUID_PIPE kinds expose a retained reading");
        EnumSet<TransportKind> expectedNonfluid = EnumSet.allOf(TransportKind.class);
        expectedNonfluid.remove(TransportKind.FLUID_PIPE);
        assertEquals(expectedNonfluid, nonfluidKinds,
                "all seven non-fluid kinds must be empty");
    }

    // ------------------------------------------------------------------
    // Executed fill/drain never advances thermal; retained fixture preserved
    // ------------------------------------------------------------------

    @Test
    void executedFillsAndDrainsDoNotAdvanceThermalButKeepProgressIntact() throws Exception {
        for (int id : new int[] {26122, 26125, 26126}) {
            TransportCatalogEntry entry = def(id);
            int channels = entry.channelCount();
            assertEquals(id == 26122 ? 1 : (id == 26125 ? 4 : 9), channels,
                    "representative channel count for " + id);
            AtomicInteger changed = new AtomicInteger();
            CatalogFluidPipeRuntime rt = runtime(id, changed::incrementAndGet, () -> false);
            IFluidHandler handler = rt.fluidHandler(Direction.NORTH);

            for (int c = 0; c < channels; c++) {
                int before = changed.get();
                int accepted = handler.fill(named(Fluids.WATER, "w" + c, 100),
                        IFluidHandler.FluidAction.EXECUTE);
                assertEquals(100, accepted, "channel " + c + " accepts 100 for legacy " + id);
                assertEquals(before + 1, changed.get(),
                        "one successful tank mutation means one dirty callback");
                assertEquals(293L, rt.temperatureReading().value(),
                        "executed fill must not advance thermal for legacy " + id);
            }

            // Seed retained 450 and fold in counter/time via same-instance load.
            seedRetainedTemperature(rt, 1L, 450L, 300L);
            assertEquals(450L, rt.temperatureReading().value(), "seeded retained value projected");
            CompoundTag fixture = rt.save(REGISTRIES);
            fixture.putLong("transferred_amount", 4_000_000_000L);
            fixture.putLong("last_flow_game_time", 777L);
            rt.load(fixture.copy(), REGISTRIES);
            assertEquals(450L, rt.temperatureReading().value(),
                    "same-instance load retains current retained value");
            assertEquals(4_000_000_000L, rt.progressReading().value());
            assertEquals(777L, rt.save(REGISTRIES).getLong("last_flow_game_time"));

            changed.set(0);
            CompoundTag baseline = rt.save(REGISTRIES);
            long baselinePressure = rt.pressureReading().value();
            long baselineProgress = rt.progressReading().value();

            for (int i = 0; i < 5; i++) {
                assertEquals(450L, rt.temperatureReading().value(), "repeated temp read stable");
                assertEquals(baselinePressure, rt.pressureReading().value(), "repeated pressure stable");
                assertEquals(baselineProgress, rt.progressReading().value(), "repeated progress stable");
            }

            IFluidHandler h = rt.fluidHandler(null);
            h.fill(named(Fluids.WATER, "w0", 50), IFluidHandler.FluidAction.SIMULATE);
            h.drain(named(Fluids.WATER, "w0", 20), IFluidHandler.FluidAction.SIMULATE);
            h.drain(10, IFluidHandler.FluidAction.SIMULATE);
            assertEquals(baseline, rt.save(REGISTRIES), "simulations must not mutate NBT for legacy " + id);
            assertEquals(baselinePressure, rt.pressureReading().value(), "sim pressure stable");
            assertEquals(baselineProgress, rt.progressReading().value(), "sim progress stable");
            assertEquals(0, changed.get(), "simulations must not dirty for legacy " + id);
            assertEquals(450L, rt.temperatureReading().value(), "sim must not advance thermal");

            // Executed fill 50 matching w0 and both drains keep retained/counter/clock/masks.
            int fillAccepted = h.fill(named(Fluids.WATER, "w0", 50), IFluidHandler.FluidAction.EXECUTE);
            assertEquals(50, fillAccepted, "executed fill accepted for legacy " + id);
            assertEquals(1, changed.get(), "one executed fill dirty for legacy " + id);
            assertEquals(baselinePressure + fillAccepted, rt.pressureReading().value(),
                    "pressure reflects executed fill for legacy " + id);
            assertEquals(450L, rt.temperatureReading().value(), "fill must not advance thermal");

            int stackDrain = h.drain(named(Fluids.WATER, "w0", 20),
                    IFluidHandler.FluidAction.EXECUTE).getAmount();
            assertEquals(20, stackDrain, "executed stack drain for legacy " + id);
            assertEquals(2, changed.get(), "one executed stack drain dirty for legacy " + id);
            int amountDrain = h.drain(10, IFluidHandler.FluidAction.EXECUTE).getAmount();
            assertEquals(10, amountDrain, "executed amount drain for legacy " + id);
            assertEquals(3, changed.get(), "one executed amount drain dirty for legacy " + id);

            assertEquals(450L, rt.temperatureReading().value(),
                    "executed drains must not advance thermal for legacy " + id);
            assertEquals(baselinePressure + 20, rt.pressureReading().value(),
                    "pressure reflects executed fill and drains for legacy " + id);
            assertEquals(120L,
                    ((FluidStack) rt.fluidHandler(Direction.NORTH).getFluidInTank(0)).getAmount(),
                    "channel 0 amount after executed ops for legacy " + id);
            for (int c = 1; c < channels; c++) {
                assertEquals(100L,
                        ((FluidStack) rt.fluidHandler(Direction.NORTH).getFluidInTank(c)).getAmount(),
                        "channel " + c + " amount preserved for legacy " + id);
            }
            CompoundTag after = rt.save(REGISTRIES);
            assertEquals(4_000_000_000L, after.getLong("transferred_amount"), "counter untouched");
            assertEquals(777L, after.getLong("last_flow_game_time"), "clock untouched");
            ListTag beforeChannels = baseline.getList("channels", Tag.TAG_COMPOUND);
            ListTag afterChannels = after.getList("channels", Tag.TAG_COMPOUND);
            for (int c = 0; c < channels; c++) {
                assertEquals(beforeChannels.getCompound(c).getInt("received_from"),
                        afterChannels.getCompound(c).getInt("received_from"),
                        "mask preserved for channel " + c + " legacy " + id);
            }
            assertEquals(4_000_000_000L, rt.progressReading().value(),
                    "progress counter identity for legacy " + id);
        }
    }

    // ------------------------------------------------------------------
    // Seeded retained observation and schema fixtures
    // ------------------------------------------------------------------

    @Test
    void seededRetainedTemperatureSurvivesReadsAndIsNotPersisted() throws Exception {
        CatalogFluidPipeRuntime rt = runtime(26125);
        seedRetainedTemperature(rt, 450L, 1000L, 300L);
        assertEquals(1000L, rt.temperatureReading().value(), "seeded retained temp is projected");
        CompoundTag saved = rt.save(REGISTRIES);
        assertEquals(SAVED_KEYS, saved.getAllKeys(), "saved keys must be exactly the persistence envelope");

        for (int i = 0; i < 5; i++) {
            assertEquals(1000L, rt.temperatureReading().value(), "repeated reads stable");
        }
        assertEquals(saved, rt.save(REGISTRIES), "reads must not mutate saved state");

        // Same-instance load keeps the current retained value (not physical reconstruction).
        rt.load(saved.copy(), REGISTRIES);
        assertEquals(1000L, rt.temperatureReading().value(),
                "same-instance load must not physically reconstruct thermal");
    }

    @Test
    void loadingHotSavedSchema2AndSchema1IntoFreshRuntimesRetains293() throws Exception {
        // SOURCE runtime holds named actual GT steam and a seeded retained 1000.
        CatalogFluidPipeRuntime source = runtime(26125);
        int steamFilled = source.fluidHandler(Direction.NORTH)
                .fill(named(Gt6Fluids.STEAM.get(), "hot", 100), IFluidHandler.FluidAction.EXECUTE);
        assertEquals(100, steamFilled, "hot GT steam accepted via NORTH");
        seedRetainedTemperature(source, 100L, 1000L, 300L);
        assertEquals(1000L, source.temperatureReading().value(), "source retained hot");

        CompoundTag schema2 = source.save(REGISTRIES);
        schema2.putLong("last_flow_game_time", 777L);
        schema2.putLong("transferred_amount", 4_000_000_000L);

        // NEW schema2 runtime must stay 293; it is not seeded.
        CatalogFluidPipeRuntime fresh2 = runtime(26125);
        fresh2.load(schema2.copy(), REGISTRIES);
        assertEquals(293L, fresh2.temperatureReading().value(), "new runtime schema2 load retains 293");
        assertEquals(4_000_000_000L, fresh2.progressReading().value());
        assertEquals(777L, fresh2.save(REGISTRIES).getLong("last_flow_game_time"));

        // Schema1 upgrade from the SAME hot source content.
        CompoundTag v1 = schema2.copy();
        v1.putInt("schema", 1);
        v1.remove("transferred_amount");
        CompoundTag expected = v1.copy();
        expected.putInt("schema", 2);
        expected.putLong("transferred_amount", 0L);
        CatalogFluidPipeRuntime fresh1 = runtime(26125);
        fresh1.load(v1.copy(), REGISTRIES);
        assertEquals(293L, fresh1.temperatureReading().value(), "new runtime schema1 load retains 293");
        CompoundTag upgraded = fresh1.save(REGISTRIES);
        assertEquals(2, upgraded.getInt("schema"));
        assertEquals(0L, upgraded.getLong("transferred_amount"));
        assertEquals(expected, upgraded, "schema1 upgrade equals expected schema2 tag");

        // Schema2 entire saved tag equality after load (components/amounts/masks/time preserved).
        assertEquals(schema2, fresh2.save(REGISTRIES), "schema2 full tag roundtrip equality");
        ListTag v1Channels = v1.getList("channels", Tag.TAG_COMPOUND);
        ListTag upChannels = upgraded.getList("channels", Tag.TAG_COMPOUND);
        assertEquals(v1Channels.size(), upChannels.size(), "schema1 preserves channel count");
        for (int c = 0; c < v1Channels.size(); c++) {
            assertEquals(v1Channels.getCompound(c).getCompound("tank"),
                    upChannels.getCompound(c).getCompound("tank"),
                    "schema1 upgrade preserves tank components for channel " + c);
            assertEquals(v1Channels.getCompound(c).getInt("received_from"),
                    upChannels.getCompound(c).getInt("received_from"),
                    "schema1 upgrade preserves masks for channel " + c);
        }
        assertEquals(777L, upgraded.getLong("last_flow_game_time"), "schema1 preserves clock");
    }

    @Test
    void restoredRuntimePreservesComponentsMasksProgressAndClockExactly() {
        CatalogFluidPipeRuntime seed = runtime(26125);
        seed.fluidHandler(Direction.NORTH).fill(named(Fluids.WATER, "n", 300),
                IFluidHandler.FluidAction.EXECUTE);
        CompoundTag tag = seed.save(REGISTRIES);
        tag.putLong("last_flow_game_time", 12345L);
        tag.putLong("transferred_amount", 9_000_000_000L);

        CatalogFluidPipeRuntime restored = runtime(26125);
        restored.load(tag, REGISTRIES);
        assertEquals(293L, restored.temperatureReading().value());
        assertEquals(tag, restored.save(REGISTRIES), "exact roundtrip after restore");
        assertEquals(2, restored.save(REGISTRIES).getInt("schema"));
        ListTag channels = restored.save(REGISTRIES).getList("channels", Tag.TAG_COMPOUND);
        assertEquals(1 << Direction.NORTH.get3DDataValue(),
                channels.getCompound(0).getInt("received_from"), "mask preserved");
        assertEquals(9_000_000_000L, restored.progressReading().value());
        assertEquals(12345L, restored.save(REGISTRIES).getLong("last_flow_game_time"));
    }

    @Test
    void repeatedTemperatureReadsDoNotInvokeAvailabilityCallback() {
        AtomicInteger availability = new AtomicInteger();
        CatalogFluidPipeRuntime rt = runtime(26125, () -> {}, () -> {
            availability.incrementAndGet();
            return false;
        });
        CompoundTag before = rt.save(REGISTRIES);
        for (int i = 0; i < 20; i++) {
            rt.temperatureReading();
        }
        assertEquals(0, availability.get(), "reads must not call availability");
        assertEquals(before, rt.save(REGISTRIES));
    }

    @Test
    void retainedLongMaxValueIsNotClampedAgainstCatalogLimit() throws Exception {
        CatalogFluidPipeRuntime rt = runtime(26125);
        seedRetainedTemperature(rt, 1L, Long.MAX_VALUE, 300L);
        SensorReading reading = rt.temperatureReading();
        assertEquals(Long.MAX_VALUE, reading.value(), "retained value is not clamped");
        assertTrue(reading.value() > reading.max(), "value may exceed catalog max");
        assertEquals(def(26125).maximumTemperature(), reading.max());
    }

    // ------------------------------------------------------------------
    // Fluid temperature projection helper via reflection
    // ------------------------------------------------------------------

    @Test
    void fluidTemperatureHelperUsesCatalogEntryOrFluidType() throws Exception {
        Method helper = CatalogFluidPipeRuntime.class.getDeclaredMethod(
                "fluidTemperatureKelvin", FluidStack.class);
        helper.setAccessible(true);

        assertEquals(373L, helper.invoke(null, named(Gt6Fluids.STEAM.get(), "s", 100)));
        assertEquals(300L, helper.invoke(null, named(Gt6Fluids.DISTILLED_WATER.get(), "d", 100)));
        assertEquals(373L, helper.invoke(null, named(Gt6Fluids.FLOWING_STEAM.get(), "fs", 100)));

        // Vanilla fluids delegate to FluidType.getTemperature(stack) (vanilla delegation,
        // not proof of any component-dependent override).
        FluidStack water = named(Fluids.WATER, "vw", 100);
        FluidStack lava = named(Fluids.LAVA, "vl", 100);
        assertEquals((long) Fluids.WATER.getFluidType().getTemperature(water),
                helper.invoke(null, water));
        assertEquals((long) Fluids.LAVA.getFluidType().getTemperature(lava),
                helper.invoke(null, lava));

        // Input stack unchanged (full components/amount).
        FluidStack input = named(Gt6Fluids.STEAM.get(), "keep", 64);
        helper.invoke(null, input);
        assertEquals(64, input.getAmount());
        assertEquals(Component.literal("keep"), input.get(DataComponents.CUSTOM_NAME));
    }

    @Test
    void fluidTemperatureHelperResolvesEveryCatalogEntryAndFlowingVariant() throws Exception {
        Method helper = CatalogFluidPipeRuntime.class.getDeclaredMethod(
                "fluidTemperatureKelvin", FluidStack.class);
        helper.setAccessible(true);

        var entries = Gt6Fluids.catalog().entries();
        assertEquals(681, entries.size(), "catalog must expose 681 fluid entries");
        for (FluidCatalogEntry entry : entries) {
            Fluid source = Gt6Fluids.source(entry.id()).get();
            assertEquals(java.util.Optional.of(entry.id()), Gt6Fluids.idOf(source),
                    "idOf source for " + entry.id());
            assertEquals(entry.temperatureKelvin(),
                    helper.invoke(null, new FluidStack(source, 1)),
                    "helper source temperature for " + entry.id());

            assertTrue(source instanceof FlowingFluid,
                    "catalog fluid must be a FlowingFluid: " + entry.id());
            Fluid flowing = ((FlowingFluid) source).getFlowing();
            assertEquals(java.util.Optional.of(entry.id()), Gt6Fluids.idOf(flowing),
                    "idOf flowing for " + entry.id());
            assertEquals(entry.temperatureKelvin(),
                    helper.invoke(null, new FluidStack(flowing, 1)),
                    "helper flowing temperature for " + entry.id());
        }
    }

    @Test
    void fluidTemperatureHelperUsesDynamicStackTemperatureForRealFlowingWater() throws Exception {
        Method helper = CatalogFluidPipeRuntime.class.getDeclaredMethod(
                "fluidTemperatureKelvin", FluidStack.class);
        helper.setAccessible(true);

        // Fixture prerequisite: vanilla flowing water is not a GT6 catalog fluid.
        assertTrue(Gt6Fluids.idOf(Fluids.FLOWING_WATER).isEmpty(),
                "vanilla flowing water must not resolve to a GT6 fluid id");
        // Fixture: temporarily replace the real Fluids.FLOWING_WATER fluid-type field with a
        // scoped recording FluidType, then restore the exact prior raw nullable value in finally.
        // No fluid/registry identity is changed, only this instance's FluidType field.
        Field typeField = Fluid.class.getDeclaredField("forgeFluidType");
        typeField.setAccessible(true);
        Object prior = typeField.get(Fluids.FLOWING_WATER);

        List<FluidStack> calls = new ArrayList<>();
        FluidType recorder = new FluidType(FluidType.Properties.create()) {
            @Override
            public int getTemperature(FluidStack stack) {
                calls.add(stack);
                return Integer.parseInt(stack.get(DataComponents.CUSTOM_NAME).getString());
            }

            @Override
            public int getTemperature() {
                throw new AssertionError("noarg getTemperature must not be used");
            }
        };

        try {
            typeField.set(Fluids.FLOWING_WATER, recorder);

            FluidStack first = named(Fluids.FLOWING_WATER, "401", 8);
            FluidStack second = named(Fluids.FLOWING_WATER, "602", 16);

            assertEquals(401L, helper.invoke(null, first));
            assertEquals(602L, helper.invoke(null, second));
            first.set(DataComponents.CUSTOM_NAME, Component.literal("703"));
            assertEquals(703L, helper.invoke(null, first));

            assertEquals(3, calls.size(), "exactly three full-stack fallback calls");
            assertSame(first, calls.get(0));
            assertSame(second, calls.get(1));
            assertSame(first, calls.get(2));
            assertEquals(8, first.getAmount());
            assertEquals(Component.literal("703"), first.get(DataComponents.CUSTOM_NAME));
            assertEquals(16, second.getAmount());
            assertEquals(Component.literal("602"), second.get(DataComponents.CUSTOM_NAME));
        } finally {
            typeField.set(Fluids.FLOWING_WATER, prior);
        }

        // Prior raw nullable value restored exactly without forcing lazy initialization.
        assertSame(prior, typeField.get(Fluids.FLOWING_WATER));
    }

    // ------------------------------------------------------------------
    // Host-level optional reading via real BE
    // ------------------------------------------------------------------

    @Test
    void hostBlockEntityExposesRetainedTemperatureWhenSeeded() throws Exception {
        CatalogTransportBlockEntity be = hostEntity(26125);
        CatalogFluidPipeRuntime rt = be.fluidPipeRuntime();
        seedRetainedTemperature(rt, 100L, 1000L, 300L);
        assertTrue(be.fluidPipeTemperatureReading().isPresent());
        assertEquals(1000L, be.fluidPipeTemperatureReading().get().value());
        assertEquals(def(26125).maximumTemperature(), be.fluidPipeTemperatureReading().get().max());
    }
}
