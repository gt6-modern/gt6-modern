// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.TpsMeasurementWindow;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/**
 * B04 dirty-marking regression coverage (P2).
 *
 * <p>Before the fix the host shell called {@code setChanged()} on every sensor
 * tick, including ticks that produce no persisted state change: the TPS local
 * window sample (nothing persisted) and unsupported/rejected branches. The fix
 * must only mark dirty when a real persisted sample is executed, while the TPS
 * server-post commit stays dirty.</p>
 *
 * <p>These tests compile against the pre-fix production code (they only use the
 * existing {@code observeChangedForTest} hook, the existing package-private
 * {@code commitSensorTpsPost()} seam and reflection on the private
 * {@code tickServer(Level)} method) and the dirty-marking regression cases fail
 * against the pre-fix code, passing with the fix. They never depend on the new
 * {@code SensorRuntime.sampledThisTick()} accessor.</p>
 */
class B04SensorDirtyPersistenceTest {

    private static Method tickServerMethod() throws NoSuchMethodException {
        Method method = MachineBlockEntity.class.getDeclaredMethod("tickServer", Level.class);
        method.setAccessible(true);
        return method;
    }

    private static void tickServer(MachineBlockEntity be, Level level) {
        try {
            tickServerMethod().invoke(be, level);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("failed to invoke tickServer", exception);
        }
    }

    private static MachineCatalogEntry sensorEntryByLegacyClass(String legacyClass) {
        return MachineCatalog.loadDefault().ofFamily(MachineFamily.SENSOR).stream()
                .filter(entry -> legacyClass.equals(entry.legacyClass()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no sensor entry for " + legacyClass));
    }

    private static MachineBlockEntity sensorHost(String legacyClass) {
        MachineCatalogEntry entry = sensorEntryByLegacyClass(legacyClass);
        MachineBlock block = (MachineBlock) Gt6Blocks.machineBlocks()
                .get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        entry.id().namespace(), entry.id().path()))
                .get();
        BlockState state = block.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
        return new MachineBlockEntity(
                Gt6BlockEntities.familyType(MachineFamily.SENSOR),
                new BlockPos(3, 70, 5), state, entry);
    }

    // ------------------------------------------------------------------
    // Unsupported runtime: never a persisted sample, never dirty.
    // ------------------------------------------------------------------

    @Test
    void unsupportedSensorNeverDirties() throws Exception {
        MachineCatalogEntry unsupported = MachineCatalog.loadDefault().ofFamily(MachineFamily.SENSOR).stream()
                .filter(entry -> SensorMeasurementKind.ofLegacyClass(entry.legacyClass()).isEmpty())
                .findFirst()
                .orElseThrow(() -> new AssertionError("catalog has no unsupported sensor"));

        MachineBlockEntity host = sensorHost(unsupported.legacyClass());
        AtomicInteger changed = new AtomicInteger();
        host.observeChangedForTest(changed::incrementAndGet);

        // Null level is valid for the unsupported branch: it returns before any
        // level access. Every tick must leave setChanged untouched.
        for (int i = 0; i < 5; i++) {
            tickServer(host, null);
        }
        assertEquals(0, changed.get(), "unsupported sensor must not dirty");
    }

    // ------------------------------------------------------------------
    // TPS meter: local window sample is non-persistent, post commit is.
    // ------------------------------------------------------------------

    @Test
    void tpsOrdinaryTicksDoNotDirty() throws Exception {
        MachineBlockEntity host = sensorHost(SensorMeasurementKind.TPS_METER.legacyClass());
        AtomicInteger changed = new AtomicInteger();
        host.observeChangedForTest(changed::incrementAndGet);

        // Ordinary ticks advance only the non-persisted TPS window.
        for (int i = 0; i < 10; i++) {
            tickServer(host, null);
        }
        assertEquals(0, changed.get(), "TPS ordinary ticks must not dirty");
    }

    @Test
    void tpsPostCommitStaysDirty() throws Exception {
        MachineBlockEntity host = sensorHost(SensorMeasurementKind.TPS_METER.legacyClass());

        // Seed the state deterministically (fallback/max) before observing so
        // the post commit definitely runs through the persisted sample path.
        host.sensorState().tick(TpsMeasurementWindow.FALLBACK, TpsMeasurementWindow.MAX);
        AtomicInteger changed = new AtomicInteger();
        host.observeChangedForTest(changed::incrementAndGet);

        int before = changed.get();
        host.commitSensorTpsPost();
        assertEquals(before + 1, changed.get(), "TPS post commit must dirty");
    }

    // ------------------------------------------------------------------
    // Container samples: real samples always dirty, even unchanged output.
    // ------------------------------------------------------------------

    @Test
    void thermometerRejectedSampleDoesNotDirty() throws Exception {
        MachineBlockEntity host = sensorHost(SensorMeasurementKind.THERMOMETER.legacyClass());
        AtomicInteger changed = new AtomicInteger();
        host.observeChangedForTest(changed::incrementAndGet);

        // Null level is rejected before any state.tick executes.
        tickServer(host, null);
        assertEquals(0, changed.get(), "rejected thermometer sample must not dirty");
    }

    @Test
    void realZeroContainerSampleDirtyWithRingAdvanceAndUnchangedRedstone() throws Exception {
        MachineBlockEntity host = sensorHost(SensorMeasurementKind.ITEMOMETER.legacyClass());
        host.sensorState().setAveragingLength(2);
        AtomicInteger changed = new AtomicInteger();
        host.observeChangedForTest(changed::incrementAndGet);

        // A real, supported sample of an absent container yields (0, 0). The
        // redstone/display stay unchanged, but the ring index must advance and
        // the host must still be dirty on every real sample.
        int indexBefore = host.sensorState().averagingIndex();
        int redstoneBefore = host.sensorState().redstone();
        int displayedBefore = host.sensorState().displayed();
        int length = host.sensorState().averagingLength();

        tickServer(host, null);

        assertEquals(1, changed.get(), "real zero sample must dirty");
        assertEquals((indexBefore + 1) % length, host.sensorState().averagingIndex(),
                "ring index must advance");
        assertEquals(redstoneBefore, host.sensorState().redstone());
        assertEquals(displayedBefore, host.sensorState().displayed());
    }
}
