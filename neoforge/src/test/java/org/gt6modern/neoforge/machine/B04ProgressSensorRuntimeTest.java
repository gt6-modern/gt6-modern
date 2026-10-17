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

    // ------------------------------------------------------------------
    // Real pipe bridge runtime: seeded state from the real registered pipe
    // bridges, then a null-world normal tick must not commit/advance, and a
    // null-world post commit must commit ZERO and clear max. Isolated scope:
    // this drives the pure SensorState seam via runtime with a null Level and
    // exercises the new real pipe bridge readings; genuine world post dispatch
    // and native GameTest world fixtures are covered separately.
    // ------------------------------------------------------------------

    private static org.gt6modern.neoforge.transport.CatalogTransportBlockEntity newPipe(
            org.gt6modern.core.transport.TransportKind kind, BlockPos pos) {
        org.gt6modern.core.transport.TransportCatalogEntry entry =
                org.gt6modern.core.transport.CompleteTransportCatalog.loadDefault().entries(kind).stream()
                        .findFirst()
                        .orElseThrow(() -> new AssertionError("no transport entry for " + kind));
        net.minecraft.world.level.block.Block block = org.gt6modern.neoforge.registration.Gt6Blocks.catalogTransportBlocks()
                .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        entry.id().namespace(), entry.id().path()))
                .get();
        return new org.gt6modern.neoforge.transport.CatalogTransportBlockEntity(pos, block.defaultBlockState());
    }

    @Test
    void realPipeBridgeSeedRunsNormalExclusionAndNullWorldPost() {
        org.gt6modern.neoforge.transport.CatalogTransportBlockEntity itemPipe =
                newPipe(org.gt6modern.core.transport.TransportKind.ITEM_PIPE, BlockPos.ZERO);
        org.gt6modern.neoforge.transport.CatalogTransportBlockEntity fluidPipe =
                newPipe(org.gt6modern.core.transport.TransportKind.FLUID_PIPE, BlockPos.ZERO);

        org.gt6modern.core.machine.sensor.SensorReading itemRead =
                itemPipe.itemPipeProgressReading(0L).orElseThrow();
        org.gt6modern.core.machine.sensor.SensorReading fluidRead =
                fluidPipe.fluidPipeProgressReading().orElseThrow();
        assertTrue(itemRead.max() > 0L, "item bridge reading must expose a positive max");
        assertEquals(0L, itemRead.value(), "item bridge empty reading value is zero");
        assertTrue(fluidRead.max() > 0L, "fluid bridge empty reading max must be positive");
        assertEquals(0L, fluidRead.value(), "fluid bridge empty reading value is zero");

        for (org.gt6modern.core.machine.sensor.SensorReading seed
                : java.util.List.of(itemRead, fluidRead)) {
            SensorRuntime runtime = new SensorRuntime("MultiTileEntityProgressmeter");
            runtime.load(SensorMode.FULL, 0);
            runtime.state().setAveragingLength(3);
            runtime.state().tick(seed.value(), seed.max());
            int indexBefore = runtime.state().averagingIndex();
            long valueBefore = runtime.state().currentValue();
            int maxBefore = runtime.state().currentMax();

            assertFalse(runtime.tick(null, BlockPos.ZERO, Direction.NORTH),
                    "normal progress tick must not sample with a null world");
            assertFalse(runtime.sampledThisTick(), "normal tick must not sample");
            assertTrue(runtime.lastReading().isEmpty(), "normal tick must not publish a reading");
            assertEquals(indexBefore, runtime.state().averagingIndex(),
                    "normal tick must not advance the ring");
            assertEquals(valueBefore, runtime.state().currentValue(),
                    "normal tick must not change the committed value");
            assertEquals(maxBefore, runtime.state().currentMax(),
                    "normal tick must not change the committed max");

            runtime.commitProgressPost(null, BlockPos.ZERO, Direction.NORTH);
            assertEquals((indexBefore + 1) % 3, runtime.state().averagingIndex(),
                    "null-world post commit must advance the ring");
            assertEquals(0, runtime.state().currentMax(),
                    "null-world post commit must clear max to zero");
            assertTrue(runtime.lastReading().isPresent(), "post commit must publish a reading");
            assertEquals(0L, runtime.lastReading().get().value(),
                    "null-world post commit must publish ZERO value");
            assertEquals(0L, runtime.lastReading().get().max(),
                    "null-world post commit must publish ZERO max");
        }
    }

    private static org.gt6modern.neoforge.transport.CatalogTransportBlockEntity newEnergyWire(int legacyId, BlockPos pos) {
        org.gt6modern.core.transport.TransportCatalogEntry entry =
                org.gt6modern.core.transport.CompleteTransportCatalog.loadDefault().byLegacyId(legacyId)
                        .orElseThrow(() -> new AssertionError("no transport entry " + legacyId));
        net.minecraft.world.level.block.Block block = org.gt6modern.neoforge.registration.Gt6Blocks.catalogTransportBlocks()
                .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        entry.id().namespace(), entry.id().path()))
                .get();
        return new org.gt6modern.neoforge.transport.CatalogTransportBlockEntity(pos, block.defaultBlockState());
    }

    private static int lowestBandwidthEnergyLegacyId() {
        return org.gt6modern.core.transport.CompleteTransportCatalog.loadDefault()
                .entries(org.gt6modern.core.transport.TransportKind.ELECTRIC_WIRE).stream()
                .min(java.util.Comparator.comparingLong(org.gt6modern.core.transport.TransportCatalogEntry::bandwidth))
                .map(org.gt6modern.core.transport.TransportCatalogEntry::legacyId)
                .orElseThrow(() -> new AssertionError("no ELECTRIC_WIRE entry"));
    }

    private static int highestBandwidthEnergyLegacyId() {
        return org.gt6modern.core.transport.CompleteTransportCatalog.loadDefault()
                .entries(org.gt6modern.core.transport.TransportKind.ELECTRIC_CABLE).stream()
                .max(java.util.Comparator.comparingLong(org.gt6modern.core.transport.TransportCatalogEntry::bandwidth))
                .map(org.gt6modern.core.transport.TransportCatalogEntry::legacyId)
                .orElseThrow(() -> new AssertionError("no ELECTRIC_CABLE entry"));
    }


    org.gt6modern.core.machine.sensor.SensorReading electricReading(int legacyId, long count) {
        org.gt6modern.neoforge.transport.CatalogTransportBlockEntity host = newEnergyWire(legacyId, BlockPos.ZERO);
        org.gt6modern.core.transport.energy.ElectricWireState wire = host.energyRuntime().state();
        wire.advanceTick(100L);
        if (count < 0) {
            count = wire.packetBandwidth();
        }
        if (count > 0) {
            wire.accountAccepted(new org.gt6modern.core.energy.EnergyPacket(org.gt6modern.core.energy.StarterEnergyTypes.ELECTRICITY, wire.maximumPacketSize(), count), count, false);
        }
        return presentProgressReading(SensorProgressMeasurements.measureSource(org.gt6modern.core.machine.sensor.SensorMeasurementKind.PROGRESSMETER, host));
    }

    @Test
    void electricModes() {
        int lowId = lowestBandwidthEnergyLegacyId();
        org.gt6modern.core.machine.sensor.SensorReading full = electricReading(lowId, -1);
        org.gt6modern.core.machine.sensor.SensorReading empty = electricReading(lowId, 0);

        SensorRuntime percentRuntime = new SensorRuntime("MultiTileEntityProgressmeter");
        percentRuntime.load(SensorMode.PERCENT, 0);
        percentRuntime.state().tick(full.value(), full.max());
        assertEquals(15, percentRuntime.state().redstone());

        SensorRuntime fullRuntime = new SensorRuntime("MultiTileEntityProgressmeter");
        fullRuntime.load(SensorMode.FULL, 0);
        fullRuntime.state().tick(full.value(), full.max());
        assertEquals(15, fullRuntime.state().redstone());

        SensorRuntime notFullRuntime = new SensorRuntime("MultiTileEntityProgressmeter");
        notFullRuntime.load(SensorMode.NOT_FULL, 0);
        notFullRuntime.state().tick(empty.value(), empty.max());
        assertEquals(15, notFullRuntime.state().redstone());

        SensorRuntime greaterRuntime = new SensorRuntime("MultiTileEntityProgressmeter");
        greaterRuntime.load(SensorMode.GREATER, 0);
        greaterRuntime.state().tick(full.value(), full.max());
        assertEquals(15, greaterRuntime.state().redstone());
    }

    @Test
    void electricNormalTick() {
        int highId = highestBandwidthEnergyLegacyId();
        org.gt6modern.core.machine.sensor.SensorReading real = electricReading(highId, -1);

        SensorRuntime runtime = new SensorRuntime("MultiTileEntityProgressmeter");
        runtime.load(SensorMode.FULL, 0);
        runtime.state().setAveragingLength(4);
        runtime.state().tick(real.value(), real.max());
        long beforeIndex = runtime.state().averagingIndex();
        long beforeValue = runtime.state().currentValue();
        long beforeMax = runtime.state().currentMax();

        assertFalse(runtime.tick(null, BlockPos.ZERO, Direction.NORTH));
        assertFalse(runtime.sampledThisTick());
        assertTrue(runtime.lastReading().isEmpty());
        assertEquals(beforeIndex, runtime.state().averagingIndex());
        assertEquals(beforeValue, runtime.state().currentValue());
        assertEquals(beforeMax, runtime.state().currentMax());

        runtime.commitProgressPost(null, BlockPos.ZERO, Direction.NORTH);
        assertEquals((beforeIndex + 1L) % 4L, runtime.state().averagingIndex());
        assertEquals(0L, runtime.state().currentMax());
        assertTrue(runtime.lastReading().isPresent());
        assertEquals(0L, runtime.lastReading().get().value());
    }

    @Test
    void electricAveraging() {
        int lowId = lowestBandwidthEnergyLegacyId();
        int highId = highestBandwidthEnergyLegacyId();
        org.gt6modern.core.machine.sensor.SensorReading low = electricReading(lowId, 1);
        org.gt6modern.core.machine.sensor.SensorReading high = electricReading(highId, -1);
        assertTrue(low.value() != high.value());

        SensorRuntime runtime = new SensorRuntime("MultiTileEntityProgressmeter");
        runtime.load(SensorMode.FULL, 0);
        runtime.state().setAveragingLength(2);

        runtime.state().tick(low.value(), low.max());
        assertEquals(0L, runtime.state().currentValue());

        long highValue = high.value();
        runtime.state().tick(highValue, high.max());
        assertEquals((1L + highValue) / 2L, runtime.state().currentValue());
        assertEquals(high.max(), runtime.state().currentMax());

        runtime.commitProgressPost(null, BlockPos.ZERO, Direction.NORTH);
        assertEquals(highValue / 2L, runtime.state().currentValue());
        assertEquals(0L, runtime.state().currentMax());
    }

    @Test
    void electricPersistence() {
        int lowId = lowestBandwidthEnergyLegacyId();
        int highId = highestBandwidthEnergyLegacyId();
        org.gt6modern.core.machine.sensor.SensorReading low = electricReading(lowId, 1);
        org.gt6modern.core.machine.sensor.SensorReading high = electricReading(highId, -1);

        SensorRuntime runtime = new SensorRuntime("MultiTileEntityProgressmeter");
        runtime.load(SensorMode.GREATER, 1);
        runtime.state().setAveragingLength(3);
        runtime.state().tick(low.value(), low.max());
        runtime.state().tick(high.value(), high.max());
        runtime.state().toggleHexadecimal();
        runtime.state().setSetPoint(1234);

        var snapshot = runtime.state().snapshot();

        SensorRuntime restored = new SensorRuntime("MultiTileEntityProgressmeter");
        restored.load(snapshot);
        var restoredState = restored.state();

        assertEquals(snapshot.mode(), restoredState.mode());
        assertEquals(snapshot.hexadecimal(), restoredState.hexadecimal());
        assertEquals(snapshot.setPoint(), restoredState.setPoint());
        assertEquals(snapshot.averagingIndex(), restoredState.averagingIndex());
        assertEquals(snapshot.currentValue(), restoredState.currentValue());
        assertEquals(snapshot.currentMax(), restoredState.currentMax());
        assertEquals(snapshot.redstone(), restoredState.redstone());
        assertEquals(snapshot.displayed(), restoredState.displayed());
        org.junit.jupiter.api.Assertions.assertArrayEquals(snapshot.averagingValues(), restoredState.averagingValues());
        assertTrue(restored.lastReading().isEmpty());
    }


    private static org.gt6modern.core.machine.sensor.SensorReading presentProgressReading(
            java.util.Optional<org.gt6modern.core.machine.sensor.SensorReading> reading) {
        org.junit.jupiter.api.Assertions.assertTrue(reading.isPresent(),
            "existing progress source must remain representable");
        return reading.orElseThrow();
    }
}
