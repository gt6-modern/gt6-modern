// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.BarometerGasCylinderState;
import org.junit.jupiter.api.Test;

class BarometerGasCylinderFluidTankTest {
    @Test
    void capabilityIsOneSlotTransactionalAndRejectsUnclassifiedFluidBeforeMutation() {
        BarometerGasCylinderState state = new BarometerGasCylinderState();
        AtomicInteger changes = new AtomicInteger();
        BarometerGasCylinderFluidTank tank = new BarometerGasCylinderFluidTank(
            state, stack -> stack.is(Fluids.WATER), changes::incrementAndGet
        );
        assertEquals(0, tank.fill(new FluidStack(Fluids.LAVA, 1_000), IFluidHandler.FluidAction.EXECUTE));
        assertTrue(state.contents().isEmpty());
        assertEquals(8_000, tank.fill(new FluidStack(Fluids.WATER, 9_000), IFluidHandler.FluidAction.SIMULATE));
        assertTrue(state.contents().isEmpty());
        assertEquals(8_000, tank.fill(new FluidStack(Fluids.WATER, 9_000), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(1, changes.get());
        assertEquals(8_000, tank.getFluidInTank(0).getAmount());
        assertEquals(2_000, tank.drain(new FluidStack(Fluids.WATER, 2_000), IFluidHandler.FluidAction.EXECUTE).getAmount());
        assertEquals(6_000, tank.getFluidInTank(0).getAmount());
        assertTrue(tank.drain(new FluidStack(Fluids.LAVA, 1), IFluidHandler.FluidAction.EXECUTE).isEmpty());
    }

    @Test
    void strictPersistenceLeavesExistingStateUntouchedOnUnknownFutureOrMalformedInput() {
        BarometerGasCylinderState state = new BarometerGasCylinderState();
        BarometerGasCylinderFluidTank tank = new BarometerGasCylinderFluidTank(state, stack -> stack.is(Fluids.WATER), () -> {});
        tank.fill(new FluidStack(Fluids.WATER, 800), IFluidHandler.FluidAction.EXECUTE);
        state.setLimit(100);
        CompoundTag saved = tank.save();
        assertThrows(IllegalArgumentException.class, () -> {
            CompoundTag future = saved.copy();
            future.putInt("schema_version", 2);
            tank.load(future);
        });
        assertThrows(IllegalArgumentException.class, () -> {
            CompoundTag malformed = saved.copy();
            malformed.remove("amount_mb");
            tank.load(malformed);
        });
        assertThrows(IllegalArgumentException.class, () -> {
            CompoundTag unknown = saved.copy();
            unknown.putString("fluid_id", "example:removed");
            tank.load(unknown);
        });
        assertThrows(IllegalArgumentException.class, () -> {
            CompoundTag disallowed = saved.copy();
            disallowed.putString("fluid_id", "minecraft:lava");
            tank.load(disallowed);
        });
        assertThrows(IllegalArgumentException.class, () -> {
            CompoundTag wrongTypes = saved.copy();
            wrongTypes.putInt("fluid_id", 1);
            wrongTypes.putString("amount_mb", "800");
            tank.load(wrongTypes);
        });
        assertEquals(100, state.limitMb());
        assertTrue(tank.getFluidInTank(0).is(Fluids.WATER));
        assertEquals(800, tank.getFluidInTank(0).getAmount());
    }

    @Test
    void componentBearingFluidIsRetainedWithoutSimulationMutationOrComponentMixing() {
        BarometerGasCylinderState state = new BarometerGasCylinderState();
        AtomicInteger changes = new AtomicInteger();
        BarometerGasCylinderFluidTank tank = new BarometerGasCylinderFluidTank(
            state, stack -> stack.is(Fluids.WATER), changes::incrementAndGet
        );
        FluidStack namedWater = new FluidStack(Fluids.WATER, 1_000);
        namedWater.set(DataComponents.CUSTOM_NAME, Component.literal("must-not-be-lost"));

        assertTrue(tank.isFluidValid(0, namedWater));
        assertEquals(1000, tank.fill(namedWater, IFluidHandler.FluidAction.SIMULATE));
        assertTrue(state.contents().isEmpty());
        assertEquals(0, changes.get());
        assertEquals(1000, tank.fill(namedWater, IFluidHandler.FluidAction.EXECUTE));
        assertTrue(FluidStack.isSameFluidSameComponents(namedWater, tank.getFluidInTank(0)));
        assertEquals(0, tank.fill(new FluidStack(Fluids.WATER, 100), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(1, changes.get());
        var saved = tank.save();
        var invalidIdentity = saved.copy();
        invalidIdentity.putInt("fluid_identity_version", 2);
        assertThrows(IllegalArgumentException.class, () -> tank.load(invalidIdentity));
        assertTrue(FluidStack.isSameFluidSameComponents(namedWater, tank.getFluidInTank(0)));
        var restored = new BarometerGasCylinderFluidTank(new BarometerGasCylinderState(), stack -> stack.is(Fluids.WATER), () -> {});
        restored.load(saved);
        assertTrue(FluidStack.isSameFluidSameComponents(namedWater, restored.drain(1000, IFluidHandler.FluidAction.EXECUTE)));
    }
}
