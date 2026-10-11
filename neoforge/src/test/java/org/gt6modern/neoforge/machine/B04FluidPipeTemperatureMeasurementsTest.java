// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.machine.tool.ToolThermalCatalog;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.transport.CatalogFluidPipeThermalState;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.CatalogTransportBlock;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Measurement-oriented thermal tests: {@link SensorEnvironmentMeasurements}
 * short-circuits to a provider reading before any environment fallback, using
 * real registered catalog block entities and no world fixture.
 *
 * <p>Only FLUID_PIPE leaves are passed with a null level, because the
 * environment fallback requires a real level. Reflection on the host BE is
 * used only to reach the container runtime for seeding the ephemeral thermal
 * UNIT FIXTURE; the observation algorithm is not reproduced.</p>
 */
class B04FluidPipeTemperatureMeasurementsTest {

    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static final int WOOD_ID = 26000;      // family base, expected max 340
    private static final int PALLADIUM_ID = 26780; // family base 39, expected max 2285

    private static TransportCatalogEntry def(int legacyId) {
        return CompleteTransportCatalog.loadDefault().byLegacyId(legacyId)
                .orElseThrow(() -> new AssertionError("no transport entry " + legacyId));
    }

    private static CatalogTransportBlockEntity hostEntity(TransportCatalogEntry entry) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                entry.id().namespace(), entry.id().path());
        Block block = Gt6Blocks.catalogTransportBlocks().get(id).get();
        assertTrue(block instanceof CatalogTransportBlock, "registered block must be transport block");
        return new CatalogTransportBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }

    private static FluidStack named(FluidStack stack, String name) {
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    /**
     * Reflectively reach the container runtime's private ephemeral thermal state
     * and seed a completed observation. This is a fixture, not a tick.
     */
    private static void seedRetainedTemperature(CatalogTransportBlockEntity be, long amount,
                                                long kelvin, long ambient) throws Exception {
        Field runtimeField = CatalogTransportBlockEntity.class.getDeclaredField("fluidPipe");
        runtimeField.setAccessible(true);
        Object runtime = runtimeField.get(be);
        Field thermalField = runtime.getClass().getDeclaredField("thermalState");
        thermalField.setAccessible(true);
        CatalogFluidPipeThermalState state =
                (CatalogFluidPipeThermalState) thermalField.get(runtime);
        state.beginObservation();
        state.observeChannel(amount, kelvin);
        state.endObservation(ambient);
    }

    // ------------------------------------------------------------------
    // All real registered fluid pipe leaves measure with no world fixture
    // ------------------------------------------------------------------

    @Test
    void everyRegisteredFluidPipeLeafMeasures293AndExactMaxWithNoWorld() {
        List<TransportCatalogEntry> pipes =
                CompleteTransportCatalog.loadDefault().entries(TransportKind.FLUID_PIPE);
        assertEquals(280, pipes.size(), "all 280 FLUID_PIPE entries");
        int measured = 0;
        for (TransportCatalogEntry entry : pipes) {
            CatalogTransportBlockEntity be = hostEntity(entry);
            assertTrue(be.fluidPipeTemperatureReading().isPresent(),
                    "fresh fluid pipe exposes a reading for legacy " + entry.legacyId());
            assertEquals(293L, be.fluidPipeTemperatureReading().get().value(),
                    "fresh reading is 293 for legacy " + entry.legacyId());
            SensorReading reading = SensorEnvironmentMeasurements.temperature(
                    null, BlockPos.ZERO, be.getBlockState(), be);
            assertEquals(293L, reading.value(),
                    "provider short-circuits to 293 for legacy " + entry.legacyId());
            assertEquals(entry.maximumTemperature(), reading.max(),
                    "exact catalog max for legacy " + entry.legacyId());
            assertEquals(be.fluidPipeTemperatureReading().get(), reading,
                    "provider reading returned as-is for legacy " + entry.legacyId());
            measured++;
        }
        assertEquals(280, measured, "measured every fluid pipe");
    }

    // ------------------------------------------------------------------
    // Retained priority over explicit lava target state, null level
    // ------------------------------------------------------------------

    @Test
    void retained450WinsOverExplicitLavaTargetStateWithNullLevel() throws Exception {
        CatalogTransportBlockEntity be = hostEntity(def(26125));
        seedRetainedTemperature(be, 1L, 450L, 300L);

        // Branch-priority fixture: retained value must win before environment fallback.
        // This is NOT evidence about real neighbours.
        SensorReading reading = SensorEnvironmentMeasurements.temperature(
                null, BlockPos.ZERO, Blocks.LAVA.defaultBlockState(), be);
        assertTrue(be.fluidPipeTemperatureReading().isPresent());
        assertEquals(450L, reading.value(),
                "retained value must win before environment fallback");
        assertEquals(be.fluidPipeTemperatureReading().get(), reading);
        assertEquals(be.fluidPipeTemperatureReading().get().max(), reading.max(),
                "retained reading max is the catalog max");
    }

    @Test
    void seededValuesAreIndependentOfCatalogMaximumForWoodAndPalladium() throws Exception {
        CatalogTransportBlockEntity wood = hostEntity(def(WOOD_ID));
        assertEquals(340L, def(WOOD_ID).maximumTemperature(), "independent wood max oracle");
        seedRetainedTemperature(wood, 50L, 1000L, 300L);
        SensorReading woodReading = SensorEnvironmentMeasurements.temperature(
                null, BlockPos.ZERO, wood.getBlockState(), wood);
        assertEquals(1000L, woodReading.value(), "seeded value independent of wood max");
        assertEquals(340L, woodReading.max(), "wood catalog max is 340");

        CatalogTransportBlockEntity palladium = hostEntity(def(PALLADIUM_ID));
        assertEquals(2285L, def(PALLADIUM_ID).maximumTemperature(), "independent palladium max oracle");
        seedRetainedTemperature(palladium, 50L, 1000L, 300L);
        SensorReading palladiumReading = SensorEnvironmentMeasurements.temperature(
                null, BlockPos.ZERO, palladium.getBlockState(), palladium);
        assertEquals(1000L, palladiumReading.value(), "seeded value independent of palladium max");
        assertEquals(2285L, palladiumReading.max(), "palladium catalog max is 2285");
    }

    // ------------------------------------------------------------------
    // Purity across measurements, provider reads, simulation
    // ------------------------------------------------------------------

    @Test
    void repeatedMeasurementsAndSimulationArePure() throws Exception {
        CatalogTransportBlockEntity be = hostEntity(def(26125));
        IFluidHandler handler = be.fluidHandler(null);
        assertNotNull(handler, "transport must expose a fluid handler");
        assertTrue(handler.fill(named(new FluidStack(Fluids.WATER, 100), "w0"),
                IFluidHandler.FluidAction.EXECUTE) > 0, "legal executed fill accepted");
        seedRetainedTemperature(be, 1L, 450L, 300L);

        net.minecraft.nbt.CompoundTag before = be.saveWithoutMetadata(REGISTRIES);
        long pressureBefore = be.pressureReading().orElseThrow().value();
        long progressBefore = be.fluidPipeProgressReading().orElseThrow().value();
        long thermalBefore = be.fluidPipeTemperatureReading().get().value();
        FluidStack channel0 = handler.getFluidInTank(0);
        assertEquals(100, channel0.getAmount(), "channel 0 amount before purity checks");
        assertEquals(Component.literal("w0"), channel0.get(DataComponents.CUSTOM_NAME),
                "channel 0 component before purity checks");

        for (int i = 0; i < 20; i++) {
            SensorEnvironmentMeasurements.temperature(
                    null, BlockPos.ZERO, be.getBlockState(), be);
            be.fluidPipeTemperatureReading();
        }
        handler.fill(named(new FluidStack(Fluids.WATER, 50), "w0"),
                IFluidHandler.FluidAction.SIMULATE);
        handler.drain(named(new FluidStack(Fluids.WATER, 20), "w0"),
                IFluidHandler.FluidAction.SIMULATE);
        handler.drain(10, IFluidHandler.FluidAction.SIMULATE);

        assertEquals(before, be.saveWithoutMetadata(REGISTRIES),
                "measurement and simulation must not mutate saved state");
        assertEquals(pressureBefore, be.pressureReading().orElseThrow().value(), "pressure stable");
        assertEquals(progressBefore, be.fluidPipeProgressReading().orElseThrow().value(), "progress stable");
        assertEquals(thermalBefore, be.fluidPipeTemperatureReading().get().value(),
                "retained thermal stable");
        assertEquals(450L, be.fluidPipeTemperatureReading().get().value(),
                "seeded 450 retained after purity checks");
    }

    @Test
    void legalExecutedFillAndBothDrainsDoNotAdvanceThermal() throws Exception {
        CatalogTransportBlockEntity be = hostEntity(def(26125));
        IFluidHandler handler = be.fluidHandler(null);
        assertNotNull(handler, "transport must expose a fluid handler");

        assertEquals(293L, be.fluidPipeTemperatureReading().get().value(),
                "fresh pipe reads 293");
        assertTrue(handler.fill(named(new FluidStack(Fluids.WATER, 100), "w0"),
                IFluidHandler.FluidAction.EXECUTE) > 0, "legal fill accepted");
        assertEquals(293L, be.fluidPipeTemperatureReading().get().value(),
                "executed fill does not advance thermal");

        seedRetainedTemperature(be, 1L, 450L, 300L);
        assertEquals(450L, be.fluidPipeTemperatureReading().get().value(),
                "seeded retained value projected");

        int stackDrain = handler.drain(named(new FluidStack(Fluids.WATER, 20), "w0"),
                IFluidHandler.FluidAction.EXECUTE).getAmount();
        assertEquals(20, stackDrain, "executed stack drain");
        int amountDrain = handler.drain(10, IFluidHandler.FluidAction.EXECUTE).getAmount();
        assertEquals(10, amountDrain, "executed amount drain");
        assertEquals(450L, be.fluidPipeTemperatureReading().get().value(),
                "executed drains do not advance thermal");

        SensorReading reading = SensorEnvironmentMeasurements.temperature(
                null, BlockPos.ZERO, be.getBlockState(), be);
        assertEquals(450L, reading.value(), "provider still returns retained value");
        assertEquals(def(26125).maximumTemperature(), reading.max());
    }

    @Test
    void fillDrainMeasurementsArePureWhereSimulateOnly() {
        CatalogTransportBlockEntity be = hostEntity(def(26125));
        IFluidHandler handler = be.fluidHandler(null);
        assertNotNull(handler, "transport must expose a fluid handler");
        assertTrue(handler.fill(named(new FluidStack(Fluids.WATER, 100), "w0"),
                IFluidHandler.FluidAction.EXECUTE) > 0, "legal fill accepted");

        net.minecraft.nbt.CompoundTag afterFill = be.saveWithoutMetadata(REGISTRIES);
        handler.fill(named(new FluidStack(Fluids.WATER, 50), "sim"),
                IFluidHandler.FluidAction.SIMULATE);
        handler.drain(named(new FluidStack(Fluids.WATER, 20), "w0"),
                IFluidHandler.FluidAction.SIMULATE);
        handler.drain(10, IFluidHandler.FluidAction.SIMULATE);
        assertEquals(afterFill, be.saveWithoutMetadata(REGISTRIES),
                "simulate-only operations must not mutate saved state");
        assertEquals(293L, be.fluidPipeTemperatureReading().get().value());

        SensorReading reading = SensorEnvironmentMeasurements.temperature(
                null, BlockPos.ZERO, be.getBlockState(), be);
        assertEquals(293L, reading.value());
        assertEquals(def(26125).maximumTemperature(), reading.max());
    }

    // ------------------------------------------------------------------
    // Existing smeltery / mold provider leaves with null level
    // ------------------------------------------------------------------

    @Test
    void smelteryAndMoldProviderLeavesResolve293AndCatalogMaxWithNullLevel() {
        Block smelteryBlock = Gt6Blocks.machineBlocks()
                .get(ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/tool_machine/1022"))
                .get();
        Block moldBlock = Gt6Blocks.machineBlocks()
                .get(ResourceLocation.fromNamespaceAndPath("gt6modern", "machine/tool_machine/1072"))
                .get();
        assertNotNull(smelteryBlock, "registered smeltery block");
        assertNotNull(moldBlock, "registered mold block");

        BlockEntity smeltery = new ToolSmelteryBlockEntity(
                BlockPos.ZERO, smelteryBlock.defaultBlockState());
        BlockEntity mold = new ToolMoldBlockEntity(
                BlockPos.ZERO, moldBlock.defaultBlockState());

        long smelteryMax = profileMax(smelteryBlock);
        long moldMax = profileMax(moldBlock);

        SensorReading smelteryReading = SensorEnvironmentMeasurements.temperature(
                null, BlockPos.ZERO, smeltery.getBlockState(), smeltery);
        assertEquals(293L, smelteryReading.value(), "smeltery fresh 293");
        assertEquals(smelteryMax, smelteryReading.max(), "smeltery catalog max");

        SensorReading moldReading = SensorEnvironmentMeasurements.temperature(
                null, BlockPos.ZERO, mold.getBlockState(), mold);
        assertEquals(293L, moldReading.value(), "mold fresh 293");
        assertEquals(moldMax, moldReading.max(), "mold catalog max");
    }

    private static long profileMax(Block block) {
        NamespacedId id = NamespacedId.parse(
                BuiltInRegistries.BLOCK.getKey(block).toString());
        var profile = ToolThermalCatalog.all().get(id);
        assertNotNull(profile, "ToolThermalCatalog profile must exist for " + id);
        return profile.maximumTemperatureKelvin();
    }
}
