// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class CompleteFluidStorageRuntimeTest {
    // Pinned Loader_MultiTileEntities.java:1784: stainless Cell, 1000 mB.
    // Catches routing Cell to a generic shell with no usable fluid storage.
    @Test void stainlessCellAcceptsWaterWithoutSimulationMutation() throws Exception {
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.fromNamespaceAndPath(
            "gt6modern", "machine/fluid_tank/32611"
        )).get();
        var entity = ((EntityBlock) block).newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
        assertNotNull(entity);
        IFluidHandler handler = (IFluidHandler) entity.getClass()
            .getMethod("fluidHandler", Direction.class).invoke(entity, Direction.UP);
        assertNotNull(handler, "Stainless Cell must expose usable fluid storage");
        assertEquals(1000, handler.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.SIMULATE));
        assertTrue(handler.getFluidInTank(0).isEmpty());
        assertEquals(1000, handler.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(0, handler.fill(new FluidStack(Fluids.WATER, 1), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(1000, handler.getFluidInTank(0).getAmount());
        var drained = handler.drain(1000, IFluidHandler.FluidAction.EXECUTE);
        assertTrue(drained.is(Fluids.WATER));
        assertEquals(1000, drained.getAmount());
        assertTrue(handler.getFluidInTank(0).isEmpty());
    }
}
