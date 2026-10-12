// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Fluid operations over the shared loaded-world pipeline discovery. Never owns any fluid. */
public final class LongDistanceFluidPipelines {
    private LongDistanceFluidPipelines() {}

    public record PipelineInfo(Optional<BlockPos> sender, boolean hasLoadedTarget,
                               Optional<BlockPos> targetHint) {}

    public static void rescan(LongDistanceFluidPipelineBlockEntity source) {
        LongDistancePipelines.rescan(source);
    }

    public static PipelineInfo inspect(LongDistanceFluidPipelineBlockEntity source) {
        var info = LongDistancePipelines.inspect(source);
        return new PipelineInfo(info.sender(), info.hasLoadedTarget(), info.targetHint());
    }

    static int fill(LongDistanceFluidPipelineBlockEntity source, FluidStack offered,
                    IFluidHandler.FluidAction action) {
        var fluid = CeramicJugFluidPolicy.classify(offered);
        if (fluid.isEmpty()) return 0;
        return query(source, fluid.get().temperatureKelvin(), 0, destination -> {
            int accepted = destination.fill(offered.copy(), action);
            return Math.max(0, Math.min(offered.getAmount(), accepted));
        });
    }

    static int tanks(LongDistanceFluidPipelineBlockEntity source) {
        return query(source, null, 0, IFluidHandler::getTanks);
    }

    static int capacity(LongDistanceFluidPipelineBlockEntity source, int tank) {
        return query(source, null, 0, destination -> tank >= 0 && tank < destination.getTanks()
            ? destination.getTankCapacity(tank) : 0);
    }

    static FluidStack fluidInTank(LongDistanceFluidPipelineBlockEntity source, int tank) {
        return query(source, null, FluidStack.EMPTY, destination -> tank >= 0 && tank < destination.getTanks()
            ? destination.getFluidInTank(tank).copy() : FluidStack.EMPTY);
    }

    static boolean valid(LongDistanceFluidPipelineBlockEntity source, int tank, FluidStack stack) {
        var fluid = CeramicJugFluidPolicy.classify(stack);
        return fluid.isPresent() && query(source, fluid.get().temperatureKelvin(), false,
            destination -> tank >= 0 && tank < destination.getTanks() && destination.isFluidValid(tank, stack.copy()));
    }

    /** A null thermal probe requests tank information. */
    private static <T> T query(LongDistanceFluidPipelineBlockEntity source, Long temperature,
                               T missing, Function<IFluidHandler, T> operation) {
        return LongDistancePipelines.query(source, temperature, missing, target -> {
            var destination = target.level().getCapability(Capabilities.FluidHandler.BLOCK,
                target.position(), target.side());
            return destination == null ? missing : operation.apply(destination);
        });
    }

    static void changed(Level world, BlockPos pos) { LongDistancePipelines.changed(world, pos); }
    static void endpointChanged(LongDistanceFluidPipelineBlockEntity endpoint) {
        LongDistancePipelines.endpointChanged(endpoint);
    }
    static void removed(Level world, BlockPos pos) { LongDistancePipelines.removed(world, pos); }

    // Retained entry points; the shared helper is the single event-bus subscriber.
    public static void chunkUnloaded(ChunkEvent.Unload event) { LongDistancePipelines.chunkUnloaded(event); }
    public static void chunkLoaded(ChunkEvent.Load event) { LongDistancePipelines.chunkLoaded(event); }
    public static void levelUnloaded(LevelEvent.Unload event) { LongDistancePipelines.levelUnloaded(event); }
}
