// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/**
 * B04 phase 1 isolated runtime checks for the transport-flow meters.
 * Construction and the normal tick path must not sample, dirty or read a
 * source; this is exercised with a null level so a regression that reaches
 * any measurement helper would fail immediately.
 */
class B04TransportSensorRuntimeTest {

    @Test
    void electrometerNormalTickDoesNotSampleEvenWithNullLevel() {
        SensorRuntime runtime = new SensorRuntime("MultiTileEntityElectrometer");
        assertTrue(runtime.supportsMeasurement());
        assertTrue(runtime.isPostTickMeasurement());
        assertTrue(runtime.isTransportFlowMeter());
        assertFalse(runtime.isTpsMeter());
        assertFalse(runtime.tick(null, BlockPos.ZERO, Direction.NORTH));
        assertFalse(runtime.sampledThisTick());
        assertTrue(runtime.lastReading().isEmpty());
    }

    @Test
    void laserometerNormalTickDoesNotSampleEvenWithNullLevel() {
        SensorRuntime runtime = new SensorRuntime("MultiTileEntityLaserometer");
        assertTrue(runtime.supportsMeasurement());
        assertTrue(runtime.isPostTickMeasurement());
        assertTrue(runtime.isTransportFlowMeter());
        assertFalse(runtime.isTpsMeter());
        assertFalse(runtime.tick(null, BlockPos.ZERO, Direction.NORTH));
        assertFalse(runtime.sampledThisTick());
        assertTrue(runtime.lastReading().isEmpty());
    }

    @Test
    void tachometerNormalTickDoesNotSampleOrAdvanceHistory() {
        SensorRuntime runtime = new SensorRuntime("MultiTileEntityTachometer");
        runtime.state().setAveragingLength(3);
        int before = runtime.state().averagingIndex();
        assertTrue(runtime.supportsMeasurement());
        assertTrue(runtime.isPostTickMeasurement());
        assertTrue(runtime.isTransportFlowMeter());
        assertFalse(runtime.isTpsMeter());
        for (int i = 0; i < 5; i++) assertFalse(runtime.tick(null, BlockPos.ZERO, Direction.UP));
        org.junit.jupiter.api.Assertions.assertEquals(before, runtime.state().averagingIndex());
        assertFalse(runtime.sampledThisTick());
        assertTrue(runtime.lastReading().isEmpty());
    }

    // ------------------------------------------------------------------
    // Dirty-marking checks for all flow sensors via the real host seam.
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
    void flowMetersOrdinaryTickDoesNotDirty() throws Exception {
        for (String legacy : new String[] {
                "MultiTileEntityElectrometer", "MultiTileEntityLaserometer", "MultiTileEntityTachometer"}) {
            MachineBlockEntity host = sensorHost(legacy);
            java.util.concurrent.atomic.AtomicInteger changed = new java.util.concurrent.atomic.AtomicInteger();
            host.observeChangedForTest(changed::incrementAndGet);
            for (int i = 0; i < 5; i++) {
                tickServer(host, null);
            }
            org.junit.jupiter.api.Assertions.assertEquals(0, changed.get(),
                    legacy + " ordinary tick must not dirty");
        }
    }

    @Test
    void flowMetersPostCommitDirtyUnchangedZeroReading() throws Exception {
        for (String legacy : new String[] {
                "MultiTileEntityElectrometer", "MultiTileEntityLaserometer", "MultiTileEntityTachometer"}) {
            MachineBlockEntity host = sensorHost(legacy);
            host.sensorState().setAveragingLength(3);
            java.util.concurrent.atomic.AtomicInteger changed = new java.util.concurrent.atomic.AtomicInteger();
            host.observeChangedForTest(changed::incrementAndGet);

            int indexBefore = host.sensorState().averagingIndex();
            int redstoneBefore = host.sensorState().redstone();
            int displayedBefore = host.sensorState().displayed();
            int length = host.sensorState().averagingLength();

            for (int i = 0; i < 3; i++) {
                host.commitSensorTransportPost();
            }

            org.junit.jupiter.api.Assertions.assertEquals(3, changed.get(),
                    legacy + " post commit must dirty every time");
            org.junit.jupiter.api.Assertions.assertEquals((indexBefore + 3) % length,
                    host.sensorState().averagingIndex(),
                    legacy + " ring index must advance");
            org.junit.jupiter.api.Assertions.assertEquals(redstoneBefore, host.sensorState().redstone(),
                    legacy + " redstone must remain unchanged for zero input");
            org.junit.jupiter.api.Assertions.assertEquals(displayedBefore, host.sensorState().displayed(),
                    legacy + " displayed must remain unchanged for zero input");
        }
    }
}
