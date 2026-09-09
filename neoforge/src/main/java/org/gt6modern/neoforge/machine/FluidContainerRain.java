// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.FluidContainerRainPolicy;

/** Loaded placed-container weather interaction on the authoritative server. */
final class FluidContainerRain {
    private FluidContainerRain() { }
    static void tick(Level level, BlockPos pos, BlockState state, BlockEntity entity) {
        if (level.isClientSide || level.getGameTime() % 600 != 10) return;
        var above = level.getBlockState(pos.above());
        var biome = level.getBiome(pos).value();
        boolean exposed = level.isRainingAt(pos.above()) && above.getFluidState().isEmpty()
            && !above.isFaceSturdy(level, pos.above(), Direction.UP)
            && !above.isFaceSturdy(level, pos.above(), Direction.DOWN);
        int amount = FluidContainerRainPolicy.amount(level.getGameTime(), level.isRaining(), exposed,
            biome.getBaseTemperature(), biome.getModifiedClimateSettings().downfall(), level.isThundering());
        if (amount <= 0) return;
        var tank = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
        if (tank != null) tank.fill(new FluidStack(Fluids.WATER, amount), IFluidHandler.FluidAction.EXECUTE);
    }
}
