// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.capabilities.Capabilities;

/**
 * Loaded-chunk-only fluid-block extraction. Sources produce 1000 mB; flowing liquid is deliberately removed with
 * zero yield, matching the legacy pump's "clear large bodies" behavior. It never fabricates fluid.
 */
public final class RotationalPumpSourceAdapter {
    public static final int SOURCE_BLOCK_MB = 1000;

    private RotationalPumpSourceAdapter() { }

    public static Optional<InspectedFluid> inspectLoadedFluid(Level level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return Optional.empty();
        BlockState blockState = level.getBlockState(pos);
        if (!isStandaloneFluidBlock(blockState)) return Optional.empty();
        FluidState state = blockState.getFluidState();
        if (state.isEmpty()) return Optional.empty();
        return Optional.of(new InspectedFluid(new FluidStack(state.getType(), SOURCE_BLOCK_MB),
            state.isSource() ? SOURCE_BLOCK_MB : 0));
    }

    /** Side capability lookup that never asks the level for an unloaded chunk. */
    public static IFluidHandler loadedFluidHandler(Level level, BlockPos pos, Direction side) {
        if (!level.hasChunkAt(pos)) return null;
        return level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
    }

    /** Rejects waterlogged or otherwise fluid-containing host blocks; only an actual fluid block may be removed. */
    public static boolean isStandaloneFluidBlock(BlockState state) {
        FluidState fluid = state.getFluidState();
        return !fluid.isEmpty() && state.is(fluid.createLegacyBlock().getBlock());
    }

    /** Returns -1 for no mutation/failure, 0 for a removed flowing block, or exactly 1000 for a removed source. */
    public static int drainFluidBlockAtomically(Level level, BlockPos pos, IFluidHandler destination) {
        Optional<InspectedFluid> source = inspectLoadedFluid(level, pos);
        if (source.isEmpty()) return -1;
        InspectedFluid inspected = source.orElseThrow();
        if (inspected.yieldedMb() == 0) {
            return level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2) ? 0 : -1;
        }
        FluidStack offered = inspected.stack();
        if (destination.fill(offered, IFluidHandler.FluidAction.SIMULATE) != offered.getAmount()) return -1;
        if (!executeFillFullyOrRollback(destination, offered)) return -1;
        if (level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2)) return inspected.yieldedMb();
        rollback(destination, offered);
        return -1;
    }

    private static void rollback(IFluidHandler destination, FluidStack accepted) {
        if (accepted.isEmpty()) return;
        FluidStack restored = destination.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
        if (restored.getAmount() != accepted.getAmount()) throw new IllegalStateException("rotational pump rollback failed");
    }

    static boolean executeFillFullyOrRollback(IFluidHandler destination, FluidStack offered) {
        int accepted = destination.fill(offered, IFluidHandler.FluidAction.EXECUTE);
        if (accepted == offered.getAmount()) return true;
        rollback(destination, offered.copyWithAmount(accepted));
        return false;
    }

    public record InspectedFluid(FluidStack stack, int yieldedMb) { }
}
