// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class CellFamilyRuntimeTest {
    @Test void everyCellActuallyStoresAndDrainsOneBucket() throws Exception {
        // The source registers every integer 32600..32639 exactly once.
        for (int id = 32600; id <= 32639; id++) {
            var tank = handler(id);
            assertEquals(1000, tank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE), "cell " + id);
            assertEquals(1000, tank.drain(2000, IFluidHandler.FluidAction.EXECUTE).getAmount(), "cell " + id);
            assertTrue(tank.getFluidInTank(0).isEmpty());
        }
    }

    @Test void stainlessRejectsUnsafeFluidsAndRetainsComponentIdentity() throws Exception {
        var tank = handler(32611);
        FluidStack named = new FluidStack(Fluids.WATER, 700);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("cell identity"));
        assertEquals(700, tank.fill(named, IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, tank.fill(new FluidStack(Fluids.WATER, 300), IFluidHandler.FluidAction.EXECUTE));
        assertTrue(FluidStack.isSameFluidSameComponents(named, tank.getFluidInTank(0)));
        assertEquals(700, tank.drain(1000, IFluidHandler.FluidAction.EXECUTE).getAmount());
        assertEquals(0, tank.fill(fluid("steam"), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, tank.fill(fluid("cryotheum"), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, tank.fill(fluid("heliumplasma"), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, tank.fill(fluid("molten_chromium"), IFluidHandler.FluidAction.EXECUTE));
        assertTrue(tank.getFluidInTank(0).isEmpty());
        assertEquals(1000, tank.fill(fluid("hydrochloric_acid"), IFluidHandler.FluidAction.EXECUTE));
    }

    @Test void waxAndStainlessUseDifferentProofPolicies() throws Exception {
        assertEquals(0, handler(32600).fill(fluid("hydrochloric_acid"), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(1000, handler(32611).fill(fluid("nitrogen"), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(1000, handler(32611).fill(fluid("molten_nickel"), IFluidHandler.FluidAction.EXECUTE));
    }

    private static FluidStack fluid(String id) {
        return new FluidStack(Gt6Fluids.source(FluidId.parse("gt6modern:" + id)).get(), 1000);
    }

    private static IFluidHandler handler(int id) throws Exception {
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/" + id)).get();
        var entity = ((EntityBlock) block).newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
        var handler = (IFluidHandler) entity.getClass().getMethod("fluidHandler", Direction.class).invoke(entity, Direction.UP);
        assertNotNull(handler, "Cell " + id + " has no fluid handler");
        return handler;
    }
}
