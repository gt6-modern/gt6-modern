// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.machine.sensor.SensorState;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/**
 * Direct host-level progress coverage for the registered barrel identities,
 * the registered cell identities, the real barrel attachment sessions, and the
 * live vanilla-spawner exact accessor. These tests use only real registered
 * block / block-entity types and real host adapters; no reflection, mocks or
 * fabricated levels. Native world scheduling, real recipe-manager ticks, player
 * flows and physical unload are out of scope here.
 */
class B04ClockProgressMeasurementsTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final int LOGISTICS_BARREL = 32072;

    private static List<MachineCatalogEntry> barrels() {
        List<MachineCatalogEntry> values = new ArrayList<>();
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (entry.legacyClass().startsWith("MultiTileEntityBarrel")) values.add(entry);
        }
        return values;
    }

    private static List<MachineCatalogEntry> cells() {
        List<MachineCatalogEntry> values = new ArrayList<>();
        for (MachineCatalogEntry entry : MachineCatalog.loadDefault().entries()) {
            if (entry.legacyClass().equals("MultiTileEntityCell")) values.add(entry);
        }
        return values;
    }

    @Test void allRegisteredBarrelsExposeDirectAndSensorProgressWithoutMutation() {
        List<MachineCatalogEntry> barrels = barrels();
        assertEquals(36, barrels.size(), "registered barrel identities");
        assertEquals(40, cells().size(), "registered cell identities");

        int bronze = 0;
        int catalog = 0;
        for (MachineCatalogEntry entry : barrels) {
            int id = entry.legacyId();
            BlockEntity host = createBarrel(id);
            if (host instanceof BronzeDrumBlockEntity) bronze++;
            if (host instanceof CatalogFluidStorageBlockEntity) catalog++;

            assertEquals(SensorReading.ZERO, directProgress(host), "initial direct progress " + id);
            assertEquals(SensorReading.ZERO, sensorProgress(host), "initial sensor progress " + id);

            IFluidHandler handler = handler(host);
            assertEquals(1000, handler.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE),
                "fill 1000 water " + id);
            long storedBefore = handler.getFluidInTank(0).getAmount();
            FluidStack identityBefore = handler.getFluidInTank(0).copyWithAmount(1);

            CompoundTag saved = host.saveWithoutMetadata(REGISTRIES);
            int mode = id == LOGISTICS_BARREL ? 0 : 2;
            saved.put("gt6modern_barrel", operating(mode, 75L));
            load(host, saved);

            SensorReading expected = new SensorReading(75L, 0L);
            assertEquals(expected, directProgress(host), "direct progress 75 " + id);
            assertEquals(expected, sensorProgress(host), "sensor progress 75 " + id);
            assertEquals(expected, directProgress(host), "direct progress stable " + id);
            assertEquals(expected, sensorProgress(host), "sensor progress stable " + id);
            assertEquals(storedBefore, handler.getFluidInTank(0).getAmount(), "fluid count unchanged " + id);
            assertTrue(FluidStack.isSameFluidSameComponents(handler.getFluidInTank(0), identityBefore),
                "fluid identity unchanged " + id);
            assertEquals(saved, host.saveWithoutMetadata(REGISTRIES), "whole saved NBT unchanged " + id);

            host.setRemoved();
            assertEquals(SensorReading.ZERO,
                presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, host)),
                "removed source ZERO " + id);
        }
        assertEquals(3, bronze, "dedicated BronzeDrumBlockEntity hosts");
        assertEquals(33, catalog, "CatalogFluidStorageBlockEntity hosts");
    }

    @Test void logisticsBarrelAcceptsLegalPersistedZeroMode() {
        BlockEntity host = createBarrel(LOGISTICS_BARREL);
        assertTrue(host instanceof CatalogFluidStorageBlockEntity, "logistics barrel host type");
        assertEquals(SensorReading.ZERO, directProgress(host));
        CompoundTag saved = host.saveWithoutMetadata(REGISTRIES);
        saved.put("gt6modern_barrel", operating(0, 75L));
        load(host, saved);
        assertEquals(new SensorReading(75L, 0L), directProgress(host));
        assertEquals(new SensorReading(75L, 0L), sensorProgress(host));
    }

    @Test void allRegisteredCellsAreExcludedFromBarrelProgressWithContent() {
        List<MachineCatalogEntry> cells = cells();
        assertEquals(40, cells.size(), "registered cell identities");
        for (MachineCatalogEntry entry : cells) {
            int id = entry.legacyId();
            BlockEntity host = createBarrel(id);
            assertTrue(host instanceof CatalogFluidStorageBlockEntity, "cell host type " + id);
            assertEquals(SensorReading.ZERO, directProgress(host), "initial cell direct progress " + id);
            assertEquals(SensorReading.ZERO, sensorProgress(host), "initial cell sensor progress " + id);

            IFluidHandler handler = handler(host);
            assertEquals(1000, handler.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE),
                "fill accepted " + id);
            assertEquals(1000, handler.getFluidInTank(0).getAmount(), "content preserved " + id);
            assertEquals(SensorReading.ZERO, directProgress(host), "content-filled cell storage ZERO " + id);
            assertEquals(SensorReading.ZERO, sensorProgress(host), "content-filled cell sensor ZERO " + id);

            CompoundTag saved = host.saveWithoutMetadata(REGISTRIES);
            saved.put("gt6modern_barrel", operating(0, 75L));
            load(host, saved);
            assertEquals(SensorReading.ZERO, directProgress(host),
                "cell excluded even with legal saved mode/progress " + id);
            assertEquals(SensorReading.ZERO, sensorProgress(host),
                "cell sensor excluded with legal saved mode/progress " + id);
            assertEquals(1000, handler.getFluidInTank(0).getAmount(), "cell content retained " + id);
        }
    }

    @Test void largeSavedBarrelProgressReadsExactBeforeSensorStateSaturates() {
        BlockEntity host = createBarrel(32715);
        CompoundTag saved = host.saveWithoutMetadata(REGISTRIES);
        long largeProgress = 5_000_000_000L;
        saved.put("gt6modern_barrel", operating(2, largeProgress));
        load(host, saved);
        assertEquals(new SensorReading(largeProgress, 0L), directProgress(host), "direct exact large progress");
        assertEquals(new SensorReading(largeProgress, 0L), sensorProgress(host), "sensor exact large progress");

        SensorState state = new SensorState();
        state.tick(largeProgress, 0L);
        assertEquals(Integer.MAX_VALUE, state.currentValue(), "SensorState saturates large value to INT_MAX");
    }

    @Test void liveSpawnerDelayIsReadExactlyAndNotMutated() {
        SpawnerBlockEntity spawner = new SpawnerBlockEntity(BlockPos.ZERO, Blocks.SPAWNER.defaultBlockState());
        assertNotNull(spawner.getSpawner(), "live spawner logic");
        for (int delay : new int[]{-1, 0, 20, 40000, Integer.MAX_VALUE}) {
            spawner.getSpawner().spawnDelay = delay;
            SensorReading expected = new SensorReading(delay, Long.MAX_VALUE);
            assertEquals(expected, sensorProgress(spawner), "spawner exact " + delay);
            assertEquals(expected, sensorProgress(spawner), "spawner exact repeat " + delay);
            assertEquals(delay, spawner.getSpawner().spawnDelay, "live field preserved " + delay);
        }

        SpawnerBlockEntity removed = new SpawnerBlockEntity(BlockPos.ZERO, Blocks.SPAWNER.defaultBlockState());
        removed.setRemoved();
        assertEquals(SensorReading.ZERO, sensorProgress(removed), "removed spawner ZERO");
    }

    @Test void spawnerDelayClampIsSensorStateSideNotProviderSide() {
        SpawnerBlockEntity spawner = new SpawnerBlockEntity(BlockPos.ZERO, Blocks.SPAWNER.defaultBlockState());
        spawner.getSpawner().spawnDelay = 40000;
        assertEquals(new SensorReading(40000L, Long.MAX_VALUE), sensorProgress(spawner));
        SensorState high = new SensorState();
        SensorReading highRaw = sensorProgress(spawner);
        high.tick(highRaw.value(), highRaw.max());
        assertEquals(40000, high.currentValue(), "high value left exact below INT_MAX");
        assertEquals(Integer.MAX_VALUE, high.currentMax(), "max clamped at INT_MAX by SensorState, not provider");

        spawner.getSpawner().spawnDelay = -1;
        assertEquals(new SensorReading(-1L, Long.MAX_VALUE), sensorProgress(spawner));
        SensorState negative = new SensorState();
        SensorReading negativeRaw = sensorProgress(spawner);
        negative.tick(negativeRaw.value(), negativeRaw.max());
        assertEquals(-1, negative.currentValue(), "negative delay preserved exactly");
        assertEquals(Integer.MAX_VALUE, negative.currentMax(), "max still clamped at INT_MAX");
    }

    @Test void barrelSessionBusyReadingGatesOrdinaryHandlersWhileExactDrainStillWorks() {
        for (int id : new int[]{32102, 32715}) {
            BlockEntity host = createBarrel(id);
            IFluidHandler handler = handler(host);
            assertEquals(1000, handler.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE),
                "session fill water " + id);
            CompoundTag saved = host.saveWithoutMetadata(REGISTRIES);
            saved.put("gt6modern_barrel", operating(0, 75L));
            load(host, saved);
            assertEquals(new SensorReading(75L, 0L), directProgress(host), "restored progress " + id);

            try (FluidTapTransactionalSource tap = openTap(host, Direction.UP)) {
                assertNotNull(tap, "tap session open " + id);
                assertEquals(new SensorReading(75L, 0L), directProgress(host), "progress readable while busy " + id);
                assertEquals(new SensorReading(75L, 0L), sensorProgress(host), "sensor readable while busy " + id);

                assertEquals(0, handler.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE),
                    "ordinary fill gated while busy " + id);
                assertTrue(handler.drain(1000, IFluidHandler.FluidAction.EXECUTE).isEmpty(),
                    "ordinary drain gated while busy " + id);

                FluidStack drained = tap.drain(1000, IFluidHandler.FluidAction.EXECUTE);
                assertFalse(drained.isEmpty(), "session drain " + id);
                assertSame(Fluids.WATER, drained.getFluid(), "session drained water " + id);
                assertEquals(1000, drained.getAmount(), "session drained amount " + id);
                tap.restoreExactly(drained);
                assertEquals(1000, handler.getFluidInTank(0).getAmount(), "exact restore " + id);
                assertEquals(0, handler.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE),
                    "still gated before close " + id);
            }

            assertEquals(new SensorReading(75L, 0L), directProgress(host), "progress exact after close " + id);
            assertEquals(1000, handler.drain(1000, IFluidHandler.FluidAction.EXECUTE).getAmount(),
                "ordinary drain allowed after close " + id);
            assertEquals(0, handler.getFluidInTank(0).getAmount(), "emptied after close " + id);
        }
    }

    private static BlockEntity createBarrel(int id) {
        Block block = Gt6Blocks.machineBlocks()
            .get(ResourceLocation.parse("gt6modern:machine/fluid_tank/" + id)).get();
        return ((EntityBlock) block).newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }

    private static IFluidHandler handler(BlockEntity host) {
        return host instanceof BronzeDrumBlockEntity barrel ? barrel.fluidHandler(Direction.UP)
            : ((CatalogFluidStorageBlockEntity) host).fluidHandler(Direction.UP);
    }

    private static SensorReading directProgress(BlockEntity host) {
        return host instanceof BronzeDrumBlockEntity barrel ? barrel.progressSensorReading()
            : ((CatalogFluidStorageBlockEntity) host).progressSensorReading();
    }

    private static SensorReading sensorProgress(BlockEntity host) {
        return presentProgressReading(SensorProgressMeasurements.measureSource(SensorMeasurementKind.PROGRESSMETER, host));
    }

    private static FluidTapTransactionalSource openTap(BlockEntity host, Direction side) {
        return host instanceof BronzeDrumBlockEntity barrel
            ? barrel.openFluidTapSource(side) : ((CatalogFluidStorageBlockEntity) host).openFluidTapSource(side);
    }

    private static CompoundTag operating(int mode, long progress) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("mode", mode);
        tag.putLong("sealed_ticks", progress);
        return tag;
    }

    private static void load(BlockEntity host, CompoundTag tag) {
        if (host instanceof BronzeDrumBlockEntity barrel) barrel.loadAdditional(tag, REGISTRIES);
        else ((CatalogFluidStorageBlockEntity) host).loadAdditional(tag, REGISTRIES);
    }

    private static org.gt6modern.core.machine.sensor.SensorReading presentProgressReading(
            java.util.Optional<org.gt6modern.core.machine.sensor.SensorReading> reading) {
        org.junit.jupiter.api.Assertions.assertTrue(reading.isPresent(),
            "existing progress source must remain representable");
        return reading.orElseThrow();
    }
}
