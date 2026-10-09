// SPDX-License-Identifier: AGPL-3.0-or-later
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
                int matchedTank = -1;
                int emptyTank = -1;
                for (int tank = 0; tank < handler.getTanks(); tank++) {
                    FluidStack targetStack = handler.getFluidInTank(tank);
                    if (targetStack.isEmpty()) {
                        if (emptyTank < 0 && handler.getTankCapacity(tank) > 0) {
                            emptyTank = tank;
                        }
                    } else if (FluidStack.isSameFluidSameComponents(
                        sourceStack,
                        targetStack
                    ) && targetStack.getAmount() < handler.getTankCapacity(tank)) {
                        matchedTank = tank;
                        break;
                    }
                }
                int selectedTank = matchedTank >= 0 ? matchedTank : emptyTank;
                if (selectedTank < 0) {
                    continue;
                }
                FluidStack targetStack = handler.getFluidInTank(selectedTank);
                stored = targetStack.getAmount();
                if (stored >= sourceStack.getAmount()) {
                    continue;
                }
                targetCapacity = handler.getTankCapacity(selectedTank);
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
