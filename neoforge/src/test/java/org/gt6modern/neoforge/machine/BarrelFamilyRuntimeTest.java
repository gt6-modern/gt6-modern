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
import org.gt6modern.core.machine.MachineCatalog;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class BarrelFamilyRuntimeTest {
    @Test void everyBarrelHasRealBoundedStorage() throws Exception {
        for (var entry : MachineCatalog.loadDefault().entries()) {
            if (!entry.legacyClass().startsWith("MultiTileEntityBarrel")) continue;
            var tank = handler(entry.legacyId());
            int offered = (int) Math.min(entry.tankCapacity(), Integer.MAX_VALUE);
            assertEquals(offered, tank.fill(new FluidStack(Fluids.WATER, offered), IFluidHandler.FluidAction.SIMULATE));
            assertTrue(tank.getFluidInTank(0).isEmpty());
            assertEquals(offered, tank.fill(new FluidStack(Fluids.WATER, offered), IFluidHandler.FluidAction.EXECUTE));
            assertEquals(offered, tank.drain(offered, IFluidHandler.FluidAction.EXECUTE).getAmount());
            assertTrue(tank.getFluidInTank(0).isEmpty());
        }
    }

    @Test void infinityDrumConservesTenBillionMillibucketsAcrossIntTransfers() throws Exception {
        // Pinned loader: Infinity 32067 capacity 10000000000L.
        var tank = handler(32067);
        long filled = 0;
        for (int i = 0; i < 5; i++) {
            filled += tank.fill(new FluidStack(Fluids.WATER, Integer.MAX_VALUE), IFluidHandler.FluidAction.EXECUTE);
        }
        assertEquals(10_000_000_000L, filled);
        assertEquals(0, tank.fill(new FluidStack(Fluids.WATER, 1), IFluidHandler.FluidAction.EXECUTE));
        long drained = 0;
        for (int i = 0; i < 5; i++) {
            drained += tank.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE).getAmount();
        }
        assertEquals(filled, drained);
        assertTrue(tank.getFluidInTank(0).isEmpty());
    }

    private static IFluidHandler handler(int id) throws Exception {
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/" + id)).get();
        var entity = ((EntityBlock) block).newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
        var tank = (IFluidHandler) entity.getClass().getMethod("fluidHandler", Direction.class).invoke(entity, Direction.UP);
        assertNotNull(tank, "Barrel " + id + " has no fluid handler");
        return tank;
    }
}
