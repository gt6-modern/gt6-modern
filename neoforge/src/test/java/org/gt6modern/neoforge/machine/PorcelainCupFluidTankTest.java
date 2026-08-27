// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.PorcelainCupState;
import org.gt6modern.neoforge.registration.Gt6DataComponents;
import org.junit.jupiter.api.Test;

class PorcelainCupFluidTankTest {
    @Test
    void policyAndHandlerRejectWrongPhaseProofTemperatureAndComponentsBeforeMutation() {
        PorcelainCupState state = new PorcelainCupState();
        AtomicInteger changes = new AtomicInteger();
        PorcelainCupFluidTank tank = new PorcelainCupFluidTank(state, PorcelainCupFluidPolicy::allows, changes::incrementAndGet);
        FluidStack water = new FluidStack(Fluids.WATER, 300);
        FluidStack namedWater = water.copy();
        namedWater.set(DataComponents.CUSTOM_NAME, Component.literal("component-bearing"));

        assertTrue(PorcelainCupFluidPolicy.allows(water));
        assertFalse(tank.isFluidValid(0, namedWater));
        assertEquals(0, tank.fill(namedWater, IFluidHandler.FluidAction.SIMULATE));
        assertEquals(0, tank.fill(new FluidStack(Fluids.EMPTY, 1), IFluidHandler.FluidAction.EXECUTE));
        assertTrue(state.contents().isEmpty());
        assertEquals(250, tank.fill(water, IFluidHandler.FluidAction.SIMULATE));
        assertTrue(state.contents().isEmpty());
        assertEquals(250, tank.fill(water, IFluidHandler.FluidAction.EXECUTE));
        assertEquals(1, changes.get());
        assertEquals(0, tank.fill(new FluidStack(Fluids.LAVA, 1), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(250, tank.getFluidInTank(0).getAmount());
    }

    @Test
    void persistenceIsStrictAndLeavesLiveFluidUntouchedOnFailure() {
        PorcelainCupState state = new PorcelainCupState();
        PorcelainCupFluidTank tank = new PorcelainCupFluidTank(state, PorcelainCupFluidPolicy::allows, () -> {});
        tank.fill(new FluidStack(Fluids.WATER, 250), IFluidHandler.FluidAction.EXECUTE);
        CompoundTag saved = tank.save();
        assertThrows(IllegalArgumentException.class, () -> {
            CompoundTag future = saved.copy(); future.putInt(PorcelainCupFluidTank.SCHEMA, 2); tank.load(future);
        });
        assertThrows(IllegalArgumentException.class, () -> {
            CompoundTag malformed = saved.copy(); malformed.remove(PorcelainCupFluidTank.AMOUNT); tank.load(malformed);
        });
        assertThrows(IllegalArgumentException.class, () -> {
            CompoundTag wrongType = saved.copy(); wrongType.putString(PorcelainCupFluidTank.AMOUNT, "250"); tank.load(wrongType);
        });
        assertEquals(250, tank.getFluidInTank(0).getAmount());
        assertTrue(tank.getFluidInTank(0).is(Fluids.WATER));
    }

    @Test
    void portableItemRoundTripPreservesItsOtherComponentsAndDoesNotDuplicate() {
        ItemStack cup = new ItemStack(Items.BOWL);
        cup.set(DataComponents.CUSTOM_NAME, Component.literal("keep me"));
        PorcelainCupItemFluidHandler first = new PorcelainCupItemFluidHandler(cup);
        assertEquals(250, first.fill(new FluidStack(Fluids.WATER, 250), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(Component.literal("keep me"), cup.get(DataComponents.CUSTOM_NAME));
        assertNotNull(cup.get(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get()));
        assertEquals(1, cup.getMaxStackSize());
        assertTrue(PorcelainCupItemFluidHandler.isValidPlacementState(cup));
        ItemStack missingLimit = cup.copy();
        missingLimit.remove(DataComponents.MAX_STACK_SIZE);
        assertFalse(
            PorcelainCupItemFluidHandler.isValidPlacementState(missingLimit),
            () -> "hasFluid=" + missingLimit.has(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get())
                + ", max=" + missingLimit.getMaxStackSize()
                + ", maxComponent=" + missingLimit.get(DataComponents.MAX_STACK_SIZE)
        );
        ItemStack duplicated = cup.copy();
        duplicated.setCount(2);
        assertFalse(PorcelainCupItemFluidHandler.isValidPlacementState(duplicated));

        PorcelainCupItemFluidHandler reloaded = new PorcelainCupItemFluidHandler(cup);
        assertEquals(250, reloaded.getFluidInTank(0).getAmount());
        assertEquals(250, reloaded.drain(250, IFluidHandler.FluidAction.SIMULATE).getAmount());
        assertEquals(250, reloaded.getFluidInTank(0).getAmount());
        assertEquals(250, reloaded.drain(250, IFluidHandler.FluidAction.EXECUTE).getAmount());
        assertTrue(reloaded.getFluidInTank(0).isEmpty());
        assertEquals(Component.literal("keep me"), cup.get(DataComponents.CUSTOM_NAME));
        PorcelainCupItemFluidHandler stacked = new PorcelainCupItemFluidHandler(
            new ItemStack(Items.BOWL, 2)
        );
        assertEquals(0, stacked.fill(
            new FluidStack(Fluids.WATER, 250), IFluidHandler.FluidAction.EXECUTE
        ));
    }

    @Test
    void parallelHandlersReloadTheSharedItemComponentBeforeEveryOperation() {
        ItemStack cup = new ItemStack(Items.BOWL);
        PorcelainCupItemFluidHandler stale = new PorcelainCupItemFluidHandler(cup);
        PorcelainCupItemFluidHandler writer = new PorcelainCupItemFluidHandler(cup);

        assertEquals(250, writer.fill(
            new FluidStack(Fluids.WATER, 250), IFluidHandler.FluidAction.EXECUTE
        ));
        assertEquals(0, stale.fill(
            new FluidStack(Fluids.LAVA, 250), IFluidHandler.FluidAction.EXECUTE
        ));
        assertTrue(stale.getFluidInTank(0).is(Fluids.WATER));
        assertEquals(250, stale.drain(250, IFluidHandler.FluidAction.EXECUTE).getAmount());
        assertTrue(writer.getFluidInTank(0).isEmpty());
        assertNull(cup.get(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get()));
    }
}
