// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.BronzeDrumState;
import org.junit.jupiter.api.Test;

class BronzeDrumFluidTankTest {
    @Test void hasOne64kTankAndSimulationOrComponentMismatchCannotMutateIt() {
        AtomicInteger changed = new AtomicInteger();
        BronzeDrumFluidTank tank = new BronzeDrumFluidTank(new BronzeDrumState(), changed::incrementAndGet);
        FluidStack water = new FluidStack(Fluids.WATER, 64_100);
        assertEquals(64_000, tank.fill(water, IFluidHandler.FluidAction.SIMULATE));
        assertTrue(tank.getFluidInTank(0).isEmpty());
        assertEquals(64_000, tank.fill(water, IFluidHandler.FluidAction.EXECUTE));
        assertEquals(1, changed.get());
        assertEquals(0, tank.fill(new FluidStack(Fluids.LAVA, 1), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(64_000, tank.getFluidInTank(0).getAmount());
    }
}
