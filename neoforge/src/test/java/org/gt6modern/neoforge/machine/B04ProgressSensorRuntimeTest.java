// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.gt6modern.core.machine.sensor.SensorMode;
import org.junit.jupiter.api.Test;

/**
 * B04 progress-meter isolated runtime checks. Construction, classification and
 * the normal tick path must not sample, dirty or read a source; this is
 * exercised with a null level so a regression that reaches any measurement
 * helper would fail immediately. Post-commit tests drive the pure
 * {@link org.gt6modern.core.machine.sensor.SensorState} seam through the runtime
 * where a null Level keeps the measurement at ZERO, so ring/mode/persistence
 * behaviour is covered without claiming world dispatch coverage.
 */
class B04ProgressSensorRuntimeTest {

    @Test
    void progressClassificationAndNoNormalSamplingWithNullLevel() {
        SensorRuntime runtime = new SensorRuntime("MultiTileEntityProgressmeter");
        assertTrue(runtime.supportsMeasurement());
        assertTrue(runtime.isPostTickMeasurement());
        assertTrue(runtime.isProgressMeter());
        assertFalse(runtime.isTpsMeter());
        assertFalse(runtime.isTransportFlowMeter());
        assertFalse(runtime.isPressureMeter());
        assertFalse(runtime.tick(null, BlockPos.ZERO, Direction.NORTH));
        assertFalse(runtime.sampledThisTick());
        assertTrue(runtime.lastReading().isEmpty());
    }

    @Test
    void normalTickNeverReadsOrAdvancesRingEvenWithState() {
        SensorRuntime runtime = new SensorRuntime("MultiTileEntityProgressmeter");
        runtime.state().setAveragingLength(4);
        int indexBefore = runtime.state().averagingIndex();
        assertFalse(runtime.tick(null, BlockPos.ZERO, Direction.NORTH));
        assertFalse(runtime.sampledThisTick());
        assertEquals(indexBefore, runtime.state().averagingIndex());
        assertTrue(runtime.lastReading().isEmpty());
    }

    @Test
    void commitProgressPostWithNullLevelYieldsZeroAndAdvancesRing() {
        SensorRuntime runtime = new SensorRuntime("MultiTileEntityProgressmeter");
        runtime.state().setAveragingLength(3);
        int indexBefore = runtime.state().averagingIndex();
        runtime.commitProgressPost(null, BlockPos.ZERO, Direction.NORTH);
        assertEquals((indexBefore + 1) % 3, runtime.state().averagingIndex());
        assertEquals(0, runtime.state().currentValue());
        assertEquals(0, runtime.state().currentMax());
        assertTrue(runtime.lastReading().isPresent());
        assertEquals(0L, runtime.lastReading().get().value());
        assertEquals(0L, runtime.lastReading().get().max());
    }

    @Test
    void consecutiveMissingProviderCommitsAdvanceRingFromZero() {
        SensorRuntime runtime = new SensorRuntime("MultiTileEntityProgressmeter");
        runtime.state().setAveragingLength(3);
        int indexBefore = runtime.state().averagingIndex();
        for (int i = 0; i < 3; i++) {
            runtime.commitProgressPost(null, BlockPos.ZERO, Direction.NORTH);
        }
        assertEquals((indexBefore + 3) % 3, runtime.state().averagingIndex());
        assertEquals(0, runtime.state().currentValue());
        assertEquals(0, runtime.state().currentMax());
        assertTrue(runtime.lastReading().isPresent());
        assertEquals(0L, runtime.lastReading().get().value());
    }

    @Test
    void missingProviderCommitClearsPreseededLatestMaxToZero() {
        SensorRuntime runtime = new SensorRuntime("MultiTileEntityProgressmeter");
        runtime.state().setAveragingLength(2);
        runtime.state().tick(100L, 16000L);
        assertEquals(16000, runtime.state().currentMax());
        runtime.commitProgressPost(null, BlockPos.ZERO, Direction.NORTH);
        assertEquals(0, runtime.state().currentMax());
        assertEquals(50, runtime.state().currentValue());
        assertTrue(runtime.lastReading().isPresent());
        assertEquals(0L, runtime.lastReading().get().value());
    }

    @Test
    void wrongFamilyCommitRejection() {
        SensorRuntime progress = new SensorRuntime("MultiTileEntityProgressmeter");
        assertFalse(progress.commitTpsPost());
        assertFalse(progress.commitPressurePost(null, BlockPos.ZERO, Direction.NORTH));
        assertFalse(progress.commitTransportPost(null, BlockPos.ZERO, Direction.NORTH));

        SensorRuntime pressure = new SensorRuntime("MultiTileEntityGibblometer");
        assertFalse(pressure.commitProgressPost(null, BlockPos.ZERO, Direction.NORTH));

        SensorRuntime transport = new SensorRuntime("MultiTileEntityElectrometer");
        assertFalse(transport.commitProgressPost(null, BlockPos.ZERO, Direction.NORTH));
    }

    @Test
    void pressureClassificationAndNormalTickPreserved() {
        SensorRuntime pressure = new SensorRuntime("MultiTileEntityGibblometer");
        assertTrue(pressure.supportsMeasurement());
        assertTrue(pressure.isPostTickMeasurement());
        assertTrue(pressure.isPressureMeter());
        assertFalse(pressure.isProgressMeter());
        assertFalse(pressure.tick(null, BlockPos.ZERO, Direction.NORTH));
        assertFalse(pressure.sampledThisTick());
        assertTrue(pressure.lastReading().isEmpty());
    }

    @Test
    void readingAccessorsAreStableAcrossRepeatedLookups() {
        SensorRuntime runtime = new SensorRuntime("MultiTileEntityProgressmeter");
        runtime.state().setAveragingLength(3);
        int indexBefore = runtime.state().averagingIndex();
        int redstoneBefore = runtime.state().redstone();
        int displayedBefore = runtime.state().displayed();
        int currentValueBefore = runtime.state().currentValue();
        int currentMaxBefore = runtime.state().currentMax();
        int lengthBefore = runtime.state().averagingLength();
        assertTrue(runtime.lastReading().isEmpty());
        assertTrue(runtime.lastReading().isEmpty());
        assertTrue(runtime.lastReading().isEmpty());
        assertEquals(indexBefore, runtime.state().averagingIndex());
        assertEquals(redstoneBefore, runtime.state().redstone());
        assertEquals(displayedBefore, runtime.state().displayed());
        assertEquals(currentValueBefore, runtime.state().currentValue());
        assertEquals(currentMaxBefore, runtime.state().currentMax());
        assertEquals(lengthBefore, runtime.state().averagingLength());
        assertFalse(runtime.sampledThisTick());
    }

    @Test
    void modeAndSetPointPersistAcrossRealPostCommits() {
        SensorRuntime runtime = new SensorRuntime("MultiTileEntityProgressmeter");
        runtime.load(SensorMode.PERCENT, 0);
        runtime.state().setAveragingLength(3);
        runtime.commitProgressPost(null, BlockPos.ZERO, Direction.NORTH);
        runtime.commitProgressPost(null, BlockPos.ZERO, Direction.NORTH);
        assertEquals(SensorMode.PERCENT, runtime.state().mode());
        assertEquals(0, runtime.state().setPoint());
        assertFalse(runtime.state().hexadecimal());
        assertEquals(2, runtime.state().averagingIndex());
    }

    @Test
    void pureStateKnownProgressExamplesAcrossModes() {
        org.gt6modern.core.machine.sensor.SensorState percent =
                new org.gt6modern.core.machine.sensor.SensorState(SensorMode.PERCENT, 0);
        percent.tick(16000L, 16000L);
        assertEquals(15, percent.redstone());

        org.gt6modern.core.machine.sensor.SensorState full =
                new org.gt6modern.core.machine.sensor.SensorState(SensorMode.FULL, 0);
        full.tick(16000L, 16000L);
        assertEquals(15, full.redstone());

        org.gt6modern.core.machine.sensor.SensorState notFull =
                new org.gt6modern.core.machine.sensor.SensorState(SensorMode.NOT_FULL, 0);
        notFull.tick(8000L, 16000L);
        assertEquals(15, notFull.redstone());

        org.gt6modern.core.machine.sensor.SensorState greater =
                new org.gt6modern.core.machine.sensor.SensorState(SensorMode.GREATER, 100);
        greater.tick(16000L, 16000L);
        assertEquals(15, greater.redstone());
    }

    // ------------------------------------------------------------------
    // Dirty-marking checks for the progress host via the real host seam.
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

    private static org.gt6modern.core.machine.MachineCatalogEntry sensorEntryByLegacyClass(String legacyClass) {
        return org.gt6modern.core.machine.MachineCatalog.loadDefault()
                .ofFamily(org.gt6modern.core.machine.MachineFamily.SENSOR).stream()
                .filter(entry -> legacyClass.equals(entry.legacyClass()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no sensor entry for " + legacyClass));
    }

    private static MachineBlockEntity sensorHost(String legacyClass) {
        org.gt6modern.core.machine.MachineCatalogEntry entry = sensorEntryByLegacyClass(legacyClass);
        MachineBlock block = (MachineBlock) org.gt6modern.neoforge.registration.Gt6Blocks.machineBlocks()
                .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        entry.id().namespace(), entry.id().path()))
                .get();
        net.minecraft.world.level.block.state.BlockState state = block.defaultBlockState()
                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.NORTH);
        return new MachineBlockEntity(
                org.gt6modern.neoforge.registration.Gt6BlockEntities.familyType(org.gt6modern.core.machine.MachineFamily.SENSOR),
                new BlockPos(3, 70, 5), state, entry);
    }

    @Test
    void progressMeterOrdinaryTickDoesNotDirty() throws Exception {
        MachineBlockEntity host = sensorHost("MultiTileEntityProgressmeter");
        java.util.concurrent.atomic.AtomicInteger changed = new java.util.concurrent.atomic.AtomicInteger();
        host.observeChangedForTest(changed::incrementAndGet);
        for (int i = 0; i < 5; i++) {
            tickServer(host, null);
        }
        assertEquals(0, changed.get(), "progress ordinary tick must not dirty");
    }

    @Test
    void progressMeterPostCommitDirtyUnchangedZeroReading() throws Exception {
        MachineBlockEntity host = sensorHost("MultiTileEntityProgressmeter");
        host.sensorState().setAveragingLength(3);
        java.util.concurrent.atomic.AtomicInteger changed = new java.util.concurrent.atomic.AtomicInteger();
        host.observeChangedForTest(changed::incrementAndGet);

        int indexBefore = host.sensorState().averagingIndex();
        int redstoneBefore = host.sensorState().redstone();
        int displayedBefore = host.sensorState().displayed();
        int length = host.sensorState().averagingLength();

        for (int i = 0; i < 3; i++) {
            host.commitSensorProgressPost();
        }

        assertEquals(3, changed.get(), "progress post commit must dirty every time");
        assertEquals((indexBefore + 3) % length, host.sensorState().averagingIndex(),
                "progress ring index must advance");
        assertEquals(redstoneBefore, host.sensorState().redstone(),
                "progress redstone must remain unchanged for zero input");
        assertEquals(displayedBefore, host.sensorState().displayed(),
                "progress displayed must remain unchanged for zero input");
    }

    @Test
    void oppositeFamilyWrappersDoNothingOnProgressHost() throws Exception {
        MachineBlockEntity host = sensorHost("MultiTileEntityProgressmeter");
        host.sensorState().setAveragingLength(3);
        java.util.concurrent.atomic.AtomicInteger changed = new java.util.concurrent.atomic.AtomicInteger();
        host.observeChangedForTest(changed::incrementAndGet);

        int indexBefore = host.sensorState().averagingIndex();

        host.commitSensorTransportPost();
        host.commitSensorPressurePost();

        assertEquals(0, changed.get(), "opposite-family wrappers must not dirty a progress host");
        assertEquals(indexBefore, host.sensorState().averagingIndex(),
                "opposite-family wrappers must not advance the progress ring");
    }
}
