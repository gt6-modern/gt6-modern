// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.MeasuringPotState;
import org.junit.jupiter.api.Test;

class MeasuringPotFluidTankTest {
    @Test
    void simulationAgreesWithExecutionAndRejectsMixing() {
        MeasuringPotFluidTank tank = new MeasuringPotFluidTank(new MeasuringPotState(), () -> {});
        FluidStack water = new FluidStack(Fluids.WATER, 600);
        assertEquals(600, tank.fill(water, IFluidHandler.FluidAction.SIMULATE));
        assertTrue(tank.getFluidInTank(0).isEmpty());
        assertEquals(600, tank.fill(water, IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, tank.fill(new FluidStack(Fluids.LAVA, 1), IFluidHandler.FluidAction.SIMULATE));
        assertEquals(600, tank.drain(1_000, IFluidHandler.FluidAction.SIMULATE).getAmount());
    }

    @Test
    void strictNbtLoadPreservesBelowLimitContentsAndFailsClosed() {
        MeasuringPotState state = new MeasuringPotState();
        MeasuringPotFluidTank tank = new MeasuringPotFluidTank(state, () -> {});
        tank.fill(new FluidStack(Fluids.WATER, 800), IFluidHandler.FluidAction.EXECUTE);
        state.setLimit(100);
        CompoundTag saved = tank.save();
        MeasuringPotState restoredState = new MeasuringPotState();
        MeasuringPotFluidTank restored = new MeasuringPotFluidTank(restoredState, () -> {});
        restored.load(saved);
        assertEquals(100, restored.getTankCapacity(0));
        assertEquals(800, restored.getFluidInTank(0).getAmount());
        CompoundTag incomplete = saved.copy();
        incomplete.remove("amount_mb");
        assertThrows(IllegalArgumentException.class, () -> restored.load(incomplete));
        assertEquals(800, restored.getFluidInTank(0).getAmount());
    }
}
