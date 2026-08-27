// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.machine.CeramicJugFluid;
import org.gt6modern.core.machine.CeramicJugState;
import org.junit.jupiter.api.Test;

class CeramicJugFluidTankTest {
    @Test void componentIdentityAndSimulationCannotDriftIntoExecution() {
        AtomicInteger changes = new AtomicInteger();
        CeramicJugFluidTank tank = tank(changes);
        FluidStack named = new FluidStack(Fluids.WATER, 1_500);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("preserve me"));
        assertEquals(1_500, tank.fill(named, IFluidHandler.FluidAction.SIMULATE));
        assertTrue(tank.getFluidInTank(0).isEmpty());
        assertEquals(1_500, tank.fill(named, IFluidHandler.FluidAction.EXECUTE));
        assertEquals(1, changes.get());
        FluidStack ordinary = new FluidStack(Fluids.WATER, 500);
        assertEquals(0, tank.fill(ordinary, IFluidHandler.FluidAction.SIMULATE));
        assertEquals(0, tank.fill(ordinary, IFluidHandler.FluidAction.EXECUTE));
        FluidStack contents = tank.getFluidInTank(0);
        assertEquals(1_500, contents.getAmount());
        assertTrue(FluidStack.isSameFluidSameComponents(named, contents));
        assertTrue(tank.drain(ordinary, IFluidHandler.FluidAction.EXECUTE).isEmpty());
        assertEquals(1_500, tank.getFluidInTank(0).getAmount());
    }

    @Test void overflowWrongPhaseAndTemperatureAreRejectedBeforeMutation() {
        CeramicJugFluidTank tank = tank(new AtomicInteger());
        assertEquals(2_000, tank.fill(new FluidStack(Fluids.WATER, 2_500), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, tank.fill(new FluidStack(Fluids.WATER, 1), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, tank.fill(new FluidStack(Fluids.LAVA, 1), IFluidHandler.FluidAction.SIMULATE));
        assertEquals(2_000, tank.getFluidInTank(0).getAmount());
    }

    private static CeramicJugFluidTank tank(AtomicInteger changes) {
        return new CeramicJugFluidTank(new CeramicJugState(), changes::incrementAndGet, stack -> {
            if (stack.getFluid() == Fluids.LAVA) return Optional.of(new CeramicJugFluid(
                FluidId.parse("minecraft:lava"), stack.getAmount(), CeramicJugFluid.Phase.GAS,
                false, false, false, false, 2_001, "lava"));
            if (stack.getFluid() != Fluids.WATER) return Optional.empty();
            return Optional.of(new CeramicJugFluid(
                FluidId.parse(ResourceLocation.parse("minecraft:water").toString()), stack.getAmount(),
                CeramicJugFluid.Phase.LIQUID, false, false, false, false, 300,
                Integer.toUnsignedString(FluidStack.hashFluidAndComponents(stack))));
        });
    }
}
