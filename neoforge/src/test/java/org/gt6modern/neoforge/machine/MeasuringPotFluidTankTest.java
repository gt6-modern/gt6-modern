// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.MeasuringPotState;
import org.gt6modern.core.fluid.FluidId;
import org.junit.jupiter.api.Test;

class MeasuringPotFluidTankTest {
    @Test
    void acceptsRegisteredFluidsWhileEmptyAndRejectsOnlyActualMixing() {
        MeasuringPotFluidTank tank = new MeasuringPotFluidTank(new MeasuringPotState(), () -> {});
        FluidStack water = new FluidStack(Fluids.WATER, 600);
        assertEquals(600, tank.fill(water, IFluidHandler.FluidAction.SIMULATE));
        assertTrue(tank.getFluidInTank(0).isEmpty());
        assertEquals(600, tank.fill(water, IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, tank.fill(new FluidStack(Fluids.LAVA, 1), IFluidHandler.FluidAction.SIMULATE));
        assertEquals(600, tank.drain(1_000, IFluidHandler.FluidAction.SIMULATE).getAmount());

        MeasuringPotFluidTank lavaPot = new MeasuringPotFluidTank(new MeasuringPotState(), () -> {});
        assertEquals(600, lavaPot.fill(new FluidStack(Fluids.LAVA, 600), IFluidHandler.FluidAction.SIMULATE));
        assertEquals(600, lavaPot.fill(new FluidStack(Fluids.LAVA, 600), IFluidHandler.FluidAction.EXECUTE));
        assertTrue(lavaPot.getFluidInTank(0).is(Fluids.LAVA));
        assertEquals(0, lavaPot.fill(water, IFluidHandler.FluidAction.SIMULATE));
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

        CompoundTag unknown = saved.copy();
        unknown.putString("fluid_id", "example:removed_fluid");
        assertThrows(IllegalArgumentException.class, () -> restored.load(unknown));
        assertEquals(800, restored.getFluidInTank(0).getAmount());

        CompoundTag lava = saved.copy();
        // Explicit old id/amount-only schema fixture, not contradictory new full-identity data.
        lava.remove("fluid_identity_version");
        lava.remove("fluid_identity");
        lava.putString("fluid_id", "minecraft:lava");
        restored.load(lava);
        assertTrue(restored.getFluidInTank(0).is(Fluids.LAVA));

        CompoundTag tooLarge = saved.copy();
        tooLarge.putLong("amount_mb", 1_001);
        assertThrows(IllegalArgumentException.class, () -> restored.load(tooLarge));
        assertTrue(restored.getFluidInTank(0).is(Fluids.LAVA));
    }

    @Test
    void emptyFluidSentinelCannotRestoreOrSilentlyDrainCoreContents() {
        MeasuringPotState state = new MeasuringPotState();
        MeasuringPotFluidTank tank = new MeasuringPotFluidTank(state, () -> {});
        assertFalse(tank.isFluidValid(0, FluidStack.EMPTY));
        assertFalse(new MeasuringPotFluidAdapter().isResolvable(FluidId.parse("minecraft:empty")));
        assertEquals(800, tank.fill(new FluidStack(Fluids.LAVA, 800), IFluidHandler.FluidAction.EXECUTE));
        state.setLimit(100);

        CompoundTag malformed = tank.save();
        malformed.putString("fluid_id", "minecraft:empty");
        assertThrows(IllegalArgumentException.class, () -> tank.load(malformed));

        assertEquals(100, state.limitMb());
        assertTrue(tank.getFluidInTank(0).is(Fluids.LAVA));
        assertEquals(800, tank.getFluidInTank(0).getAmount());
        FluidStack drained = tank.drain(800, IFluidHandler.FluidAction.EXECUTE);
        assertTrue(drained.is(Fluids.LAVA));
        assertEquals(800, drained.getAmount());
        assertTrue(state.contents().isEmpty());
    }
}
