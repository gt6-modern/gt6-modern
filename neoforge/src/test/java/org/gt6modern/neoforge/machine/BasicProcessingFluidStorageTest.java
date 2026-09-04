// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.junit.jupiter.api.Test;

class BasicProcessingFluidStorageTest {
    private static final FluidId WATER = FluidId.parse("minecraft:water");
    private static final FluidId LAVA = FluidId.parse("minecraft:lava");

    @Test
    void aggregatesConsumptionAcrossInputTanks() {
        BasicProcessingFluidStorage storage = storage(1_000);
        assertEquals(1_500, storage.inputView().fill(
            new FluidStack(Fluids.WATER, 1_500), IFluidHandler.FluidAction.EXECUTE
        ));

        storage.consumeInputsExact(List.of(new FluidVolume(WATER, 1_200)));

        assertTrue(storage.inputView().getFluidInTank(0).isEmpty());
        assertEquals(300, storage.inputView().getFluidInTank(1).getAmount());
    }

    @Test
    void fillsMultipleOutputsAndFailedPreflightChangesNothing() {
        BasicProcessingFluidStorage storage = storage(100);
        List<FluidVolume> full = List.of(
            new FluidVolume(WATER, 500),
            new FluidVolume(LAVA, 400)
        );
        assertTrue(storage.outputsFit(full));
        storage.insertOutputsExact(full);
        CompoundTag before = storage.save();

        assertFalse(storage.outputsFit(List.of(new FluidVolume(WATER, 1))));
        assertFalse(storage.tryInsertOutputs(List.of(new FluidVolume(WATER, 1))));
        assertEquals(before, storage.save());
    }

    @Test
    void capabilityViewsAreFillOnlyAndDrainOnly() {
        BasicProcessingFluidStorage storage = storage(1_000);
        storage.inputView().fill(
            new FluidStack(Fluids.WATER, 250), IFluidHandler.FluidAction.EXECUTE
        );
        assertTrue(storage.inputView().drain(100, IFluidHandler.FluidAction.EXECUTE).isEmpty());
        assertEquals(0, storage.outputView().fill(
            new FluidStack(Fluids.LAVA, 100), IFluidHandler.FluidAction.EXECUTE
        ));

        storage.insertOutputsExact(List.of(new FluidVolume(LAVA, 300)));
        assertEquals(300, storage.outputView().drain(
            new FluidStack(Fluids.LAVA, 400), IFluidHandler.FluidAction.EXECUTE
        ).getAmount());
    }

    @Test
    void nbtRoundTripPreservesEveryTank() {
        BasicProcessingFluidStorage original = storage(1_000);
        original.inputView().fill(
            new FluidStack(Fluids.WATER, 1_500), IFluidHandler.FluidAction.EXECUTE
        );
        original.insertOutputsExact(List.of(
            new FluidVolume(WATER, 1_200),
            new FluidVolume(LAVA, 750)
        ));

        BasicProcessingFluidStorage restored = storage(1_000);
        restored.load(original.save());

        assertEquals(original.save(), restored.save());
        assertEquals(original.semanticInputs(), restored.semanticInputs());
    }

    private static BasicProcessingFluidStorage storage(int tankCapacity) {
        return new BasicProcessingFluidStorage(
            tankCapacity,
            BasicProcessingFluidStorageTest::toCore,
            BasicProcessingFluidStorageTest::toPlatform,
            new AtomicInteger()::incrementAndGet
        );
    }

    private static Optional<FluidVolume> toCore(FluidStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        FluidId id = stack.getFluid().isSame(Fluids.WATER) ? WATER
            : stack.getFluid().isSame(Fluids.LAVA) ? LAVA : null;
        return id == null ? Optional.empty() : Optional.of(new FluidVolume(id, stack.getAmount()));
    }

    private static FluidStack toPlatform(FluidVolume volume) {
        if (volume.fluidId().equals(WATER)) {
            return new FluidStack(Fluids.WATER, Math.toIntExact(volume.amountMb()));
        }
        if (volume.fluidId().equals(LAVA)) {
            return new FluidStack(Fluids.LAVA, Math.toIntExact(volume.amountMb()));
        }
        throw new IllegalArgumentException("Unsupported test fluid");
    }
}
