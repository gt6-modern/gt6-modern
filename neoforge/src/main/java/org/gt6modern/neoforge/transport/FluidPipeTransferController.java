// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.ArrayList;
import java.util.List;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.transport.FluidPipeFlow;
import org.gt6modern.core.transport.FluidPipeFlowTarget;
import org.gt6modern.neoforge.fluid.TransactionalFluidTransfer;

/** Adapts live fluid handlers to a pure plan, then executes each move transactionally. */
public final class FluidPipeTransferController {
    private FluidPipeTransferController() {
    }

    public static int distribute(
        IFluidHandler source,
        int capacityMb,
        int perConnectionLimitMb,
        List<FluidPipeTransferEndpoint> candidates
    ) {
        FluidStack sourceStack = source.getFluidInTank(0);
        if (sourceStack.isEmpty()) {
            return 0;
        }
        List<FluidPipeTransferEndpoint> eligible = new ArrayList<>();
        List<FluidPipeFlowTarget> snapshots = new ArrayList<>();
        for (FluidPipeTransferEndpoint candidate : candidates) {
            IFluidHandler handler = candidate.handler();
            int accepted = handler.fill(
                sourceStack.copyWithAmount(sourceStack.getAmount()),
                IFluidHandler.FluidAction.SIMULATE
            );
            if (accepted <= 0) {
                continue;
            }
            long stored = 0;
            long targetCapacity = accepted;
            if (candidate.pipe()) {
                FluidStack targetStack = handler.getFluidInTank(0);
                if (!targetStack.isEmpty() && !FluidStack.isSameFluidSameComponents(
                    sourceStack,
                    targetStack
                )) {
                    continue;
                }
                stored = targetStack.getAmount();
                if (stored >= sourceStack.getAmount()) {
                    continue;
                }
                targetCapacity = handler.getTankCapacity(0);
            }
            int index = eligible.size();
            eligible.add(candidate);
            snapshots.add(new FluidPipeFlowTarget(
                index,
                candidate.pipe(),
                stored,
                targetCapacity
            ));
        }

        var plan = FluidPipeFlow.plan(
            sourceStack.getAmount(),
            capacityMb,
            perConnectionLimitMb,
            snapshots
        );
        int moved = 0;
        for (var allocation : plan.allocations()) {
            int transferred = TransactionalFluidTransfer.move(
                source,
                eligible.get(allocation.targetIndex()).handler(),
                Math.toIntExact(allocation.amountMb())
            );
            moved = Math.addExact(moved, transferred);
        }
        return moved;
    }
}
