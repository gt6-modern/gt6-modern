// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.BarrelOperatingState;
import org.gt6modern.core.machine.CeramicJugFluid;
import org.gt6modern.neoforge.fluid.TransactionalFluidTransfer;

/** Legacy gravity/gas vertical output, using the existing bounded rollback transfer. */
final class BarrelAutomaticOutput {
    private BarrelAutomaticOutput() { }
    static void tick(BlockEntity entity, IFluidHandler tank, BarrelOperatingState state) {
        var level = entity.getLevel();
        if (level == null || level.isClientSide || state.sealed() || !state.automaticOutput()) return;
        var stack = tank.getFluidInTank(0);
        var fluid = CeramicJugFluidPolicy.classify(stack).orElse(null);
        if (fluid == null) return;
        Direction[] sides = fluid.phase() == CeramicJugFluid.Phase.GAS
            ? new Direction[]{Direction.DOWN, Direction.UP}
            : new Direction[]{stack.getFluid().getFluidType().getDensity(stack) < 0 ? Direction.UP : Direction.DOWN};
        for (Direction side : sides) {
            var targetPos = entity.getBlockPos().relative(side);
            if (!level.hasChunkAt(targetPos)) continue;
            var target = level.getCapability(Capabilities.FluidHandler.BLOCK, targetPos, side.getOpposite());
            if (target != null && target != tank) TransactionalFluidTransfer.move(tank, target, Integer.MAX_VALUE);
        }
    }
}
