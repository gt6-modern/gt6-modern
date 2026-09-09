// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class CellVisualSyncTest {
    @Test void actualCellUpdateTagCarriesChangedAndEmptiedFluidToFreshClientState() {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var server = cell();
        assertEquals(250, server.fluidHandler(Direction.UP).fill(new FluidStack(Fluids.WATER, 250), IFluidHandler.FluidAction.EXECUTE));
        var client = cell();
        client.handleUpdateTag(server.getUpdateTag(registries), registries);
        assertEquals(250, client.fluidHandler(Direction.UP).getFluidInTank(0).getAmount(),
            "Cell initial/chunk visual sync omitted stored fluid");
        server.fluidHandler(Direction.UP).drain(250, IFluidHandler.FluidAction.EXECUTE);
        client.handleUpdateTag(server.getUpdateTag(registries), registries);
        assertTrue(client.fluidHandler(Direction.UP).getFluidInTank(0).isEmpty(), "Emptied Cell leaves a stale client fluid layer");
    }
    private static CatalogFluidStorageBlockEntity cell() {
        var block = Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/32611")).get();
        return new CatalogFluidStorageBlockEntity(BlockPos.ZERO, block.defaultBlockState());
    }
}
