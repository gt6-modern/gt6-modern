// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.fluid.StarterFluids;
import org.gt6modern.core.machine.BasicProcessingSnapshot;
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.core.machine.ProcessingPhase;
import org.gt6modern.core.machine.ProcessingTickEvent;
import org.gt6modern.core.machine.sensor.SensorMeasurementKind;
import org.gt6modern.core.machine.sensor.SensorReading;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIndex;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/**
 * Registered runtime/codec checks, without an invented world. Oversized tasks
 * are valid domain-save fixtures, not naturally admitted recipes. Real loaded
 * provider authority, completion timestamps and direct/universal Post recovery
 * are exercised by the corresponding native GameTests.
 */
class B04BasicProcessingProgressMeasurementsTest {
    private static final RegistryAccess REGISTRIES =
        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final RecipeIndex NO_RECIPES = new RecipeIndex(List.of());
    private static final List<FluidVolume> ONE_WATER =
        List.of(new FluidVolume(StarterFluids.WATER, 1));

    @Test
    void registeredRuntimeReportsActualPauseProgressAndBlockedWorkWithoutMutatingReads() {
        MachineBlockEntity host = host(20021);
        BasicProcessingMachineRuntime runtime = host.basicProcessing();
        restore(runtime, task(ProcessingPhase.PROCESSING, 1, 3, 16, ONE_WATER));
        fillOutputTanks(runtime);

        assertEquals(ProcessingTickEvent.PAUSED, runtime.tick(NO_RECIPES).event());
        assertReadingAndNoMutation(runtime, new SensorReading(1, 3));
        for (int slot = 0; slot < BasicProcessingInventory.INPUT_SLOTS; slot++) {
            assertTrue(runtime.inventory().getStackInSlot(slot).isEmpty(),
                "an empty input inventory does not mean an owned task completed");
        }

        runtime.energyBuffer().receive(
            new EnergyPacket(runtime.config().acceptedEnergyType(), 16, 2), false);
        assertEquals(ProcessingTickEvent.PROGRESSED, runtime.tick(NO_RECIPES).event());
        assertReadingAndNoMutation(runtime, new SensorReading(2, 3));
        assertEquals(ProcessingTickEvent.OUTPUT_BLOCKED, runtime.tick(NO_RECIPES).event());
        assertReadingAndNoMutation(runtime, new SensorReading(48, 48));
        assertEquals(0, runtime.energyBuffer().storedUnits());

        assertEquals(ProcessingTickEvent.OUTPUT_BLOCKED, runtime.tick(NO_RECIPES).event());
        assertReadingAndNoMutation(runtime, new SensorReading(48, 48));
        assertEquals(1, runtime.fluids().outputView().drain(
            1, IFluidHandler.FluidAction.EXECUTE).getAmount());
        assertEquals(ProcessingTickEvent.COMPLETED, runtime.tick(NO_RECIPES).event());
        assertEquals(0, runtime.energyBuffer().storedUnits(), "blocked retry charges no energy");
        assertReadingAndNoMutation(runtime, new SensorReading(0, 1));
        assertEquals(ProcessingTickEvent.IDLE, runtime.tick(NO_RECIPES).event());
        assertReadingAndNoMutation(runtime, new SensorReading(0, 1));
        // Calling a runtime directly cannot manufacture the world host's one-tick success pulse.
        assertEquals(SensorReading.ZERO, present(SensorProgressMeasurements.measureSource(
            SensorMeasurementKind.PROGRESSMETER, host)));
    }

    @Test
    void timeUnitRuntimeKeepsZeroRateAdvancementAndPositiveStoredRateDistinct() {
        BasicProcessingMachineRuntime runtime = host(22004).basicProcessing();
        assertTrue(runtime.config().timeUnit());
        restore(runtime, task(ProcessingPhase.PROCESSING, 1, 2, 0, ONE_WATER));
        fillOutputTanks(runtime);
        assertEquals(ProcessingTickEvent.OUTPUT_BLOCKED, runtime.tick(NO_RECIPES).event());
        assertReadingAndNoMutation(runtime, new SensorReading(2, 2));
        assertEquals(0, runtime.energyBuffer().storedUnits());

        restore(runtime, task(ProcessingPhase.OUTPUT_BLOCKED, 2, 2, 3, ONE_WATER));
        assertReadingAndNoMutation(runtime, new SensorReading(6, 6));
        assertEquals(ProcessingTickEvent.OUTPUT_BLOCKED, runtime.tick(NO_RECIPES).event());
        assertReadingAndNoMutation(runtime, new SensorReading(6, 6));
    }

    @Test
    void validOversizedSaveRetainsEmptyBlockedReadingAcrossReloadAndRecovery() {
        MachineBlockEntity host = host(20021);
        BasicProcessingMachineRuntime runtime = host.basicProcessing();
        BasicProcessingSnapshot overflow = task(ProcessingPhase.OUTPUT_BLOCKED,
            2, 2, Long.MAX_VALUE / 2 + 1, ONE_WATER);
        restore(runtime, overflow);
        fillOutputTanks(runtime);
        CompoundTag saved = runtime.save(REGISTRIES);
        long energy = runtime.energyBuffer().storedUnits();

        for (int repeat = 0; repeat < 3; repeat++) {
            assertTrue(runtime.state().progressReading().isEmpty());
            assertEquals(overflow, runtime.state());
            assertEquals(saved, runtime.save(REGISTRIES));
            assertEquals(energy, runtime.energyBuffer().storedUnits());
        }
        assertEquals(ProcessingTickEvent.OUTPUT_BLOCKED, runtime.tick(NO_RECIPES).event());
        assertTrue(runtime.state().progressReading().isEmpty());
        assertEquals(saved, runtime.save(REGISTRIES));

        BasicProcessingMachineRuntime reloaded = host(20021).basicProcessing();
        reloaded.load(saved, REGISTRIES);
        assertEquals(overflow, reloaded.state());
        assertTrue(reloaded.state().progressReading().isEmpty());
        assertEquals(saved, reloaded.save(REGISTRIES));
        restore(reloaded, task(ProcessingPhase.OUTPUT_BLOCKED, 2, 2, 16, ONE_WATER));
        assertReadingAndNoMutation(reloaded, new SensorReading(32, 32));
    }

    @Test
    void maximumRepresentableWorkAndSameOversizedProcessingRateRemainValidReadings() {
        BasicProcessingMachineRuntime runtime = host(20021).basicProcessing();
        restore(runtime, task(ProcessingPhase.OUTPUT_BLOCKED,
            1, 1, Long.MAX_VALUE, ONE_WATER));
        assertReadingAndNoMutation(runtime, new SensorReading(Long.MAX_VALUE, Long.MAX_VALUE));

        restore(runtime, task(ProcessingPhase.PROCESSING,
            1, 2, Long.MAX_VALUE / 2 + 1, ONE_WATER));
        assertReadingAndNoMutation(runtime, new SensorReading(1, 2));
        assertEquals(ProcessingTickEvent.PAUSED, runtime.tick(NO_RECIPES).event());
        assertReadingAndNoMutation(runtime, new SensorReading(1, 2));
    }

    @Test
    void malformedReloadDoesNotReplaceTheRetainedValidDomainState() {
        BasicProcessingMachineRuntime runtime = host(20021).basicProcessing();
        restore(runtime, task(ProcessingPhase.OUTPUT_BLOCKED, 3, 3, 16, ONE_WATER));
        fillOutputTanks(runtime);
        CompoundTag before = runtime.save(REGISTRIES);
        CompoundTag invalid = before.copy();
        invalid.getCompound("processing").putLong("duration", 0);
        assertThrows(IllegalArgumentException.class, () -> runtime.load(invalid, REGISTRIES));
        assertEquals(before, runtime.save(REGISTRIES));
        assertReadingAndNoMutation(runtime, new SensorReading(48, 48));
    }

    @Test
    void unplacedAndRemovedProcessingSourcesPreservePresentZeroInsteadOfOverflowEmpty() {
        for (int id : new int[] {20021, 17000}) {
            MachineBlockEntity host = host(id);
            assertNotNull(host.basicProcessing(), "actual processing runtime for " + id);
            restore(host.basicProcessing(), task(ProcessingPhase.OUTPUT_BLOCKED,
                2, 2, Long.MAX_VALUE / 2 + 1, ONE_WATER));
            assertTrue(host.basicProcessing().state().progressReading().isEmpty());
            assertEquals(SensorReading.ZERO, present(SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, host)), "unplaced source " + id);
            host.setRemoved();
            assertEquals(SensorReading.ZERO, present(SensorProgressMeasurements.measureSource(
                SensorMeasurementKind.PROGRESSMETER, host)), "removed source " + id);
        }
    }

    @Test
    void existingRelayProfilesDoNotGainNonItemProcessingSources() {
        for (int id : new int[] {20021, 17000}) {
            MachineBlockEntity host = host(id);
            assertTrue(ExtenderTargetResolver.acceptsProgressTarget(
                ExtenderRuntime.Profile.EXTENDER_UNIVERSAL, host));
            assertTrue(ExtenderTargetResolver.acceptsProgressTarget(
                ExtenderRuntime.Profile.BRIDGE_UNIVERSAL, host));
            assertFalse(ExtenderTargetResolver.acceptsProgressTarget(
                ExtenderRuntime.Profile.EXTENDER_INVENTORY, host));
            assertFalse(ExtenderTargetResolver.acceptsProgressTarget(
                ExtenderRuntime.Profile.BRIDGE_INVENTORY, host));
            assertFalse(ExtenderTargetResolver.acceptsProgressTarget(
                ExtenderRuntime.Profile.EXTENDER_BOTH, host));
            assertFalse(ExtenderTargetResolver.acceptsProgressTarget(
                ExtenderRuntime.Profile.BRIDGE_BOTH, host));
        }
    }

    private static MachineBlockEntity host(int id) {
        var entries = MachineCatalog.loadDefault().getByLegacyId(id);
        assertEquals(1, entries.size(), "unique catalog host " + id);
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse(
            entries.getFirst().id().toString())).get();
        BlockEntity entity = ((EntityBlock) block).newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
        assertTrue(entity instanceof MachineBlockEntity, "registered host " + id);
        MachineBlockEntity host = (MachineBlockEntity) entity;
        assertNotNull(host.basicProcessing(), "registered runtime " + id);
        return host;
    }

    private static BasicProcessingSnapshot task(ProcessingPhase phase, long progress,
            long duration, long rate, List<FluidVolume> output) {
        return new BasicProcessingSnapshot(phase, Optional.of(RecipeId.gt6Modern("test/progress")),
            1, List.of(), output, progress, duration, rate);
    }

    private static void restore(BasicProcessingMachineRuntime runtime, BasicProcessingSnapshot task) {
        CompoundTag saved = runtime.save(REGISTRIES);
        saved.put("processing", BasicProcessingSnapshotNbt.write(task));
        runtime.load(saved, REGISTRIES);
        assertEquals(task, runtime.state());
    }

    private static void fillOutputTanks(BasicProcessingMachineRuntime runtime) {
        for (int tank = 0; tank < BasicProcessingFluidStorage.OUTPUT_TANKS; tank++) {
            runtime.fluids().insertOutputsExact(List.of(
                new FluidVolume(StarterFluids.WATER, Integer.MAX_VALUE)));
        }
        assertFalse(runtime.fluids().outputsFit(ONE_WATER));
    }

    private static SensorReading present(Optional<SensorReading> reading) {
        assertTrue(reading.isPresent(), "expected a representable progress reading");
        return reading.orElseThrow();
    }

    private static void assertReadingAndNoMutation(BasicProcessingMachineRuntime runtime,
            SensorReading expected) {
        CompoundTag before = runtime.save(REGISTRIES);
        var task = runtime.state();
        long energy = runtime.energyBuffer().storedUnits();
        for (int repeat = 0; repeat < 3; repeat++) {
            assertEquals(expected, present(runtime.state().progressReading()));
            assertEquals(task, runtime.state());
            assertEquals(before, runtime.save(REGISTRIES));
            assertEquals(energy, runtime.energyBuffer().storedUnits());
        }
    }
}
