// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class MeasuringPotStorageParityTest {
    @Test void everyPotRetainsFluidComponentsInsteadOfSilentlyStrippingThem() {
        for (int id : new int[]{32738, 32743, 32744, 32077}) {
            var tank = tank(id);
            var water = new FluidStack(Fluids.WATER, 500);
            water.set(DataComponents.CUSTOM_NAME, Component.literal("Measured identity"));
            assertEquals(500, tank.fill(water, IFluidHandler.FluidAction.EXECUTE));
            var drained = tank.drain(500, IFluidHandler.FluidAction.EXECUTE);
            assertEquals(500, drained.getAmount());
            assertTrue(FluidStack.isSameFluidSameComponents(water, drained), "Pot erased fluid identity " + id);
        }
    }
    @Test void everyOpenPotRejectsGasBeforeStorageMutation() {
        // Loader_MultiTileEntities2096-2099: GASPROOF=false for all four open measuring pots.
        var hydrogen = Gt6Fluids.catalog().resolveLegacyName("hydrogen").orElseThrow().id();
        for (int id : new int[]{32738, 32743, 32744, 32077}) {
            var tank = tank(id);
            assertEquals(0, tank.fill(new FluidStack(Gt6Fluids.source(hydrogen).get(), 500), IFluidHandler.FluidAction.EXECUTE));
            assertTrue(tank.getFluidInTank(0).isEmpty());
        }
    }
    private static IFluidHandler tank(int id) {
        var block = (MeasuringPotBlock) Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/" + id)).get();
        return new MeasuringPotBlockEntity(BlockPos.ZERO, block.defaultBlockState()).fluidHandler(Direction.UP);
    }
}
