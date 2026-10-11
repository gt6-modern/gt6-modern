// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.machine.sensor.SensorState;
import org.gt6modern.core.transport.CompleteTransportCatalog;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.core.transport.TransportKind;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.gt6modern.neoforge.transport.CatalogTransportBlockEntity;
import org.junit.jupiter.api.Test;

/**
 * B04 fluid-pipe pressure measurement checks. Uses the real registered catalog
 * transport block entities and the real {@link SensorPressureMeasurements}
 * helper seam plus the real {@link SensorRuntime} and {@link MachineBlockEntity}
 * host seam. No mocks, no invented world fixture and no new production seams.
 */
class B04SensorPressureMeasurementsTest {

    private static final int QUAD_ID = 26125;
    private static final int HUGE_ID = 26604;

    private static TransportCatalogEntry entry(int legacyId) {
        return CompleteTransportCatalog.loadDefault().byLegacyId(legacyId)
                .orElseThrow(() -> new AssertionError("no transport entry " + legacyId));
    }

    private static CatalogTransportBlockEntity actualBlockEntity(int legacyId, BlockPos pos) {
        TransportCatalogEntry entry = entry(legacyId);
        Block block = Gt6Blocks.catalogTransportBlocks()
                .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()))
                .get();
        return new CatalogTransportBlockEntity(pos, block.defaultBlockState());
    }

    private static int firstItemPipeLegacyId() {
        return CompleteTransportCatalog.loadDefault().entries(TransportKind.ITEM_PIPE).stream()
                .findFirst().orElseThrow().legacyId();
    }

    private static IFluidHandler fluidHandler(CatalogTransportBlockEntity be) {
        IFluidHandler handler = be.fluidHandler(Direction.NORTH);
        if (handler == null) {
            throw new AssertionError("transport must expose a fluid handler");
        }
        return handler;
    }

    private static void fill(IFluidHandler handler, String name, int amount) {
        FluidStack stack = new FluidStack(Fluids.WATER, amount);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        assertEquals(amount, handler.fill(stack, IFluidHandler.FluidAction.EXECUTE),
                "expected " + amount + " mB accepted");
    }

    private static CompoundTag save(CatalogTransportBlockEntity be) {
        return be.saveWithoutMetadata(RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
    }

    // ------------------------------------------------------------------
    // Wrong-family / degenerate sources -> ZERO or throw.
    // ------------------------------------------------------------------

    @Test
    void measureSourceWrongFamilyThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> SensorPressureMeasurements.measureSource(SensorMeasurementKind.ITEMOMETER, null));
        assertThrows(IllegalArgumentException.class,
                () -> SensorPressureMeasurements.measureSource(SensorMeasurementKind.FLUIDOMETER, null));
    }

    @Test
    void measureWrongFamilyThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> SensorPressureMeasurements.measure(SensorMeasurementKind.ITEMOMETER, null,
                        BlockPos.ZERO, Direction.NORTH));
    }

    @Test
    void nullLevelReturnsZero() {
        assertEquals(SensorReading.ZERO,
                SensorPressureMeasurements.measure(SensorMeasurementKind.GIBBLOMETER, null,
                        BlockPos.ZERO, Direction.NORTH));
    }

    @Test
    void nullAndAbsentSourcesYieldZero() {
        assertEquals(SensorReading.ZERO,
                SensorPressureMeasurements.measureSource(SensorMeasurementKind.GIBBLOMETER, null));
        assertEquals(SensorReading.ZERO,
                SensorPressureMeasurements.measureSource(SensorMeasurementKind.KILO_GIBBLOMETER, null));
    }

    @Test
    void wrongBlockEntityAndRemovedSourceYieldZero() {
        SignBlockEntity sign = new SignBlockEntity(BlockPos.ZERO, Blocks.OAK_SIGN.defaultBlockState());
        assertEquals(SensorReading.ZERO,
                SensorPressureMeasurements.measureSource(SensorMeasurementKind.GIBBLOMETER, sign));
        assertEquals(SensorReading.ZERO,
                SensorPressureMeasurements.measureSource(SensorMeasurementKind.KILO_GIBBLOMETER, sign));

        CatalogTransportBlockEntity removed = actualBlockEntity(QUAD_ID, new BlockPos(0, 0, 0));
        removed.setRemoved();
        assertEquals(SensorReading.ZERO,
                SensorPressureMeasurements.measureSource(SensorMeasurementKind.GIBBLOMETER, removed));
        assertEquals(SensorReading.ZERO,
                SensorPressureMeasurements.measureSource(SensorMeasurementKind.KILO_GIBBLOMETER, removed));
    }

    @Test
    void nonFluidSourceYieldsZero() {
        CatalogTransportBlockEntity itemPipe = actualBlockEntity(firstItemPipeLegacyId(), new BlockPos(1, 1, 1));
        assertEquals(SensorReading.ZERO,
                SensorPressureMeasurements.measureSource(SensorMeasurementKind.GIBBLOMETER, itemPipe));
        assertEquals(SensorReading.ZERO,
                SensorPressureMeasurements.measureSource(SensorMeasurementKind.KILO_GIBBLOMETER, itemPipe));
    }

    // ------------------------------------------------------------------
    // Real positive transport source reads.
    // ------------------------------------------------------------------

    @Test
    void quadDoubleChannelAggregatesAndScales() {
        CatalogTransportBlockEntity be = actualBlockEntity(QUAD_ID, new BlockPos(1, 2, 3));
        IFluidHandler handler = fluidHandler(be);
        assertEquals(4, handler.getTanks(), "quad pipe exposes four tanks");
        fill(handler, "a", 600);
        fill(handler, "b", 600);

        SensorReading gibbl = SensorPressureMeasurements.measureSource(SensorMeasurementKind.GIBBLOMETER, be);
        assertEquals(1L, gibbl.value(), "1200 mB total -> 1 gibbl after /1000 divisor");
        assertEquals(3L, gibbl.max(), "4 * 900 mB capacity -> 3600 mB -> 3 gibbl");

        SensorReading kilo = SensorPressureMeasurements.measureSource(
                SensorMeasurementKind.KILO_GIBBLOMETER, be);
        assertEquals(0L, kilo.value(), "1200 mB truncates to 0 kilo-gibbl");
        assertEquals(0L, kilo.max(), "3600 mB -> 0 kilo-gibbl total");
    }

    @Test
    void hugeCapacityKeepsLongQuotientBeforeIntClamp() {
        CatalogTransportBlockEntity be = actualBlockEntity(HUGE_ID, new BlockPos(4, 5, 6));
        IFluidHandler handler = fluidHandler(be);
        assertEquals(1, handler.getTanks(), "huge pipe exposes a single tank");
        fill(handler, "huge-a", Integer.MAX_VALUE);
        fill(handler, "huge-a", Integer.MAX_VALUE);
        fill(handler, "huge-a", Integer.MAX_VALUE);

        SensorReading gibbl = SensorPressureMeasurements.measureSource(SensorMeasurementKind.GIBBLOMETER, be);
        assertEquals((3L * Integer.MAX_VALUE) / 1000L, gibbl.value(),
                "huge total must stay long before int clamp");
        assertEquals(24_000_000L, gibbl.max(), "24000000000 mB capacity -> 24000000 gibbl");

        SensorReading kilo = SensorPressureMeasurements.measureSource(
                SensorMeasurementKind.KILO_GIBBLOMETER, be);
        assertEquals((3L * Integer.MAX_VALUE) / 1_000_000L, kilo.value(),
                "huge total must stay long before int clamp for kilo");
        assertEquals(24_000L, kilo.max(), "24000000000 mB -> 24000 kilo-gibbl");
    }

    @Test
    void repeatedMeasureSourceKeepsProviderNbtEqual() {
        CatalogTransportBlockEntity be = actualBlockEntity(QUAD_ID, new BlockPos(7, 8, 9));
        IFluidHandler handler = fluidHandler(be);
        fill(handler, "x", 600);

        CompoundTag before = save(be);
        for (int i = 0; i < 4; i++) {
            SensorPressureMeasurements.measureSource(SensorMeasurementKind.GIBBLOMETER, be);
            SensorPressureMeasurements.measureSource(SensorMeasurementKind.KILO_GIBBLOMETER, be);
        }
        CompoundTag after = save(be);
        assertEquals(before, after, "pressure measurement must be read-only");
    }

    // ------------------------------------------------------------------
    // Runtime integration: post-only pressure families.
    // ------------------------------------------------------------------

    private static void assertSnapshotUnchanged(SensorState.Snapshot before, SensorState.Snapshot after) {
        assertEquals(before.mode(), after.mode());
        assertEquals(before.hexadecimal(), after.hexadecimal());
        assertEquals(before.setPoint(), after.setPoint());
        assertEquals(before.redstone(), after.redstone());
        assertEquals(before.displayed(), after.displayed());
        assertEquals(before.currentValue(), after.currentValue());
        assertEquals(before.currentMax(), after.currentMax());
        assertEquals(before.averagingIndex(), after.averagingIndex());
        assertArrayEquals(before.averagingValues(), after.averagingValues());
    }

    @Test
    void runtimeNormalTickLeavesPressureStateUnchanged() {
        for (String legacy : new String[] {"MultiTileEntityGibblometer", "MultiTileEntityKiloGibblometer"}) {
            SensorRuntime runtime = new SensorRuntime(legacy);
            assertTrue(runtime.supportsMeasurement(), legacy);
            assertTrue(runtime.isPostTickMeasurement(), legacy);
            assertTrue(runtime.isPressureMeter(), legacy);
            assertFalse(runtime.isTpsMeter(), legacy);
            assertFalse(runtime.isTransportFlowMeter(), legacy);

            SensorState.Snapshot before = runtime.state().snapshot();
            assertFalse(runtime.tick(null, BlockPos.ZERO, Direction.NORTH), legacy);
            assertFalse(runtime.sampledThisTick(), legacy);
            assertTrue(runtime.lastReading().isEmpty(), legacy);
            assertSnapshotUnchanged(before, runtime.state().snapshot());
        }
    }

    @Test
    void commitPressurePostNullClearsPositiveGreaterRedstone() {
        SensorRuntime runtime = new SensorRuntime("MultiTileEntityGibblometer");
        runtime.load(SensorMode.GREATER, 1);
        assertEquals(1, runtime.state().averagingLength());
        runtime.state().tick(9, 12);
        assertEquals(15, runtime.state().redstone(), "GREATER with 9 > setPoint must emit 15");

        runtime.commitPressurePost(null, BlockPos.ZERO, Direction.NORTH);
        assertEquals(SensorReading.ZERO, runtime.lastReading().orElseThrow());
        assertEquals(0, runtime.state().redstone(), "GREATER with measured ZERO must clear redstone");
        assertEquals(0, runtime.state().currentMax(), "null-level read supplies max 0");
        assertFalse(runtime.sampledThisTick(), "post commit does not touch the ordinary-tick flag");
    }

    @Test
    void commitPressurePostAdvancesRingAndLatestMax() {
        SensorRuntime runtime = new SensorRuntime("MultiTileEntityGibblometer");
        runtime.state().setAveragingLength(3);
        runtime.state().tick(5, 9);
        int indexBefore = runtime.state().averagingIndex();

        runtime.commitPressurePost(null, BlockPos.ZERO, Direction.NORTH);
        assertEquals(SensorReading.ZERO, runtime.lastReading().orElseThrow());
        assertEquals(0, runtime.state().currentMax(), "latest max is the post sample max");
        assertEquals((indexBefore + 1) % 3, runtime.state().averagingIndex(),
                "post commit advances the averaging ring");
        assertEquals((5 + 0 + 0) / 3, runtime.state().currentValue(),
                "averaged value over the ring includes the zero sample");
    }

    @Test
    void commitPressurePostWrongKindIsNoop() {
        SensorRuntime text = new SensorRuntime("MultiTileEntityItemometer");
        assertFalse(text.commitPressurePost(null, BlockPos.ZERO, Direction.NORTH));
        assertTrue(text.lastReading().isEmpty());
    }

    // ------------------------------------------------------------------
    // Real host dirty seam.
    // ------------------------------------------------------------------

    private static java.lang.reflect.Method tickServerMethod() throws NoSuchMethodException {
        java.lang.reflect.Method method =
                MachineBlockEntity.class.getDeclaredMethod("tickServer", net.minecraft.world.level.Level.class);
        method.setAccessible(true);
        return method;
    }

    private static void tickServer(MachineBlockEntity be, net.minecraft.world.level.Level level) {
        try {
            tickServerMethod().invoke(be, level);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("failed to invoke tickServer", exception);
        }
    }

    private static MachineBlockEntity sensorHost(String legacyClass) {
        MachineCatalogEntry entry = org.gt6modern.core.machine.MachineCatalog.loadDefault()
                .ofFamily(MachineFamily.SENSOR).stream()
                .filter(candidate -> legacyClass.equals(candidate.legacyClass()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no sensor entry for " + legacyClass));
        MachineBlock block = (MachineBlock) Gt6Blocks.machineBlocks()
                .get(ResourceLocation.fromNamespaceAndPath(entry.id().namespace(), entry.id().path()))
                .get();
        net.minecraft.world.level.block.state.BlockState state = block.defaultBlockState()
                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.NORTH);
        return new MachineBlockEntity(
                org.gt6modern.neoforge.registration.Gt6BlockEntities.familyType(MachineFamily.SENSOR),
                new BlockPos(3, 70, 5), state, entry);
    }

    @Test
    void pressureMetersOrdinaryTickDoesNotDirty() throws Exception {
        for (String legacy : new String[] {"MultiTileEntityGibblometer", "MultiTileEntityKiloGibblometer"}) {
            MachineBlockEntity host = sensorHost(legacy);
            java.util.concurrent.atomic.AtomicInteger changed = new java.util.concurrent.atomic.AtomicInteger();
            host.observeChangedForTest(changed::incrementAndGet);
            for (int i = 0; i < 5; i++) {
                tickServer(host, null);
            }
            assertEquals(0, changed.get(), legacy + " ordinary tick must not dirty");
        }
    }

    @Test
    void pressureMetersPostCommitDirtyUnchangedZeroReading() throws Exception {
        for (String legacy : new String[] {"MultiTileEntityGibblometer", "MultiTileEntityKiloGibblometer"}) {
            MachineBlockEntity host = sensorHost(legacy);
            host.sensorState().setAveragingLength(4);
            java.util.concurrent.atomic.AtomicInteger changed = new java.util.concurrent.atomic.AtomicInteger();
            host.observeChangedForTest(changed::incrementAndGet);

            int indexBefore = host.sensorState().averagingIndex();
            int redstoneBefore = host.sensorState().redstone();
            int displayedBefore = host.sensorState().displayed();
            int length = host.sensorState().averagingLength();

            for (int i = 0; i < 3; i++) {
                host.commitSensorPressurePost();
            }

            assertEquals(3, changed.get(), legacy + " post commit must dirty every time");
            assertEquals((indexBefore + 3) % length, host.sensorState().averagingIndex(),
                    legacy + " ring index must advance");
            assertEquals(redstoneBefore, host.sensorState().redstone(),
                    legacy + " redstone must remain unchanged for zero input");
            assertEquals(displayedBefore, host.sensorState().displayed(),
                    legacy + " displayed must remain unchanged for zero input");
        }
    }

    // ------------------------------------------------------------------
    // Regression: unrelated families classify unchanged.
    // ------------------------------------------------------------------

    @Test
    void regressionTpsAndTransportClassifyUnchanged() {
        SensorRuntime tps = new SensorRuntime("MultiTileEntityTPSmeter");
        assertTrue(tps.isTpsMeter());
        assertFalse(tps.isPressureMeter());
        assertTrue(tps.isPostTickMeasurement());

        SensorRuntime electro = new SensorRuntime("MultiTileEntityElectrometer");
        assertTrue(electro.isTransportFlowMeter());
        assertFalse(electro.isPressureMeter());
        assertTrue(electro.isPostTickMeasurement());

        SensorRuntime laser = new SensorRuntime("MultiTileEntityLaserometer");
        assertTrue(laser.isTransportFlowMeter());
        assertFalse(laser.isPressureMeter());
        assertTrue(laser.isPostTickMeasurement());
    }

    // ------------------------------------------------------------------
    // Regression: weightometer families classify and sample unchanged.
    // ------------------------------------------------------------------

    @Test
    void regressionWeightometerClassifyAndSampleUnchanged() {
        for (String legacy : new String[] {
                "MultiTileEntityWeightometerLight",
                "MultiTileEntityWeightometerMedium",
                "MultiTileEntityWeightometerHeavy",
                "MultiTileEntityWeightometerSuperHeavy"}) {
            SensorRuntime runtime = new SensorRuntime(legacy);
            assertTrue(runtime.supportsMeasurement(), legacy);
            assertFalse(runtime.isPostTickMeasurement(), legacy);
            assertFalse(runtime.isPressureMeter(), legacy);
            assertFalse(runtime.isTransportFlowMeter(), legacy);

            assertFalse(runtime.tick(null, BlockPos.ZERO, Direction.NORTH), legacy);
            assertTrue(runtime.sampledThisTick(), legacy);
            assertTrue(runtime.lastReading().isPresent(), legacy);
            assertEquals(0L, runtime.lastReading().orElseThrow().value(), legacy);
            assertEquals(65535L, runtime.lastReading().orElseThrow().max(), legacy);
        }
    }
}
