// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

class CellPhysicalRuntimeTest {
    @Test void cellCollisionAndSelectionLeaveTheSourceSideClearance() {
        // MultiTileEntityCell70-72: 5/16..11/16 horizontally, 0..12/16 vertically.
        var state = block().defaultBlockState();
        var bounds = new AABB(0.3125, 0, 0.3125, 0.6875, 0.75, 0.6875);
        assertEquals(bounds, state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds());
        assertEquals(bounds, state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds());
    }
    @Test void onlyTopTapCanActuallyFillTheCell() {
        var block = block();
        var entity = ((EntityBlock) block).newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
        var host = assertInstanceOf(FluidTapFillableHost.class, entity);
        for (var side : Direction.values()) {
            if (side != Direction.UP) assertNull(host.fluidTapTarget(side));
        }
        var target = host.fluidTapTarget(Direction.UP);
        assertNotNull(target);
        assertEquals(1000, target.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE));
        assertEquals(1000, target.getFluidInTank(0).getAmount());
    }
    private static net.minecraft.world.level.block.Block block() {
        return Gt6Blocks.machineBlocks().get(ResourceLocation.parse("gt6modern:machine/fluid_tank/32611")).get();
    }
}
