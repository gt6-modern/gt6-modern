// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.transport;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Pure planner for legacy-style pressure equalization with a per-edge limit. */
public final class FluidPipeFlow {
    private FluidPipeFlow() {
    }

    public static FluidPipeFlowPlan plan(
        long sourceAmountMb,
        long sourceCapacityMb,
        long perConnectionLimitMb,
        List<FluidPipeFlowTarget> targets
    ) {
        if (sourceCapacityMb <= 0 || perConnectionLimitMb <= 0
            || sourceAmountMb < 0 || sourceAmountMb > sourceCapacityMb) {
            throw new IllegalArgumentException(
                "Invalid source storage/limit: " + sourceAmountMb + " / "
                    + sourceCapacityMb + ", limit=" + perConnectionLimitMb
            );
        }
        targets = List.copyOf(targets);
        if (sourceAmountMb == 0 || targets.isEmpty()) {
            return new FluidPipeFlowPlan(List.of());
        }
        Set<Integer> indices = new HashSet<>();
        for (FluidPipeFlowTarget target : targets) {
            if (!indices.add(target.index())) {
                throw new IllegalArgumentException("Duplicate flow target: " + target.index());
            }
        }

        long pressureTotal = sourceAmountMb;
        for (FluidPipeFlowTarget target : targets) {
            if (target.pipe()) {
                pressureTotal = Math.addExact(pressureTotal, target.storedMb());
            }
        }
        long share = divideUp(pressureTotal, Math.addExact(targets.size(), 1));
        long remaining = sourceAmountMb;
        long[] allocated = new long[targets.size()];

        remaining = allocateFirstPass(
            targets,
            true,
            share,
            perConnectionLimitMb,
            remaining,
            allocated
        );
        remaining = allocateFirstPass(
            targets,
            false,
            share,
            perConnectionLimitMb,
            remaining,
            allocated
        );

        int pipeCount = (int) targets.stream().filter(FluidPipeFlowTarget::pipe).count();
        if (remaining > sourceCapacityMb / 2 && pipeCount > 0) {
            long pressurePerPipe = (remaining - sourceCapacityMb / 2) / pipeCount;
            for (int i = 0; i < targets.size() && remaining > 0; i++) {
                FluidPipeFlowTarget target = targets.get(i);
                if (!target.pipe()) {
                    continue;
                }
                long targetSpace = target.capacityMb() - target.storedMb() - allocated[i];
                long edgeSpace = perConnectionLimitMb - allocated[i];
                long amount = min(pressurePerPipe, targetSpace, edgeSpace, remaining);
                allocated[i] += amount;
                remaining -= amount;
            }
        }

        List<FluidPipeFlowAllocation> allocations = new ArrayList<>();
        for (int i = 0; i < targets.size(); i++) {
            if (allocated[i] > 0) {
                allocations.add(new FluidPipeFlowAllocation(targets.get(i).index(), allocated[i]));
            }
        }
        FluidPipeFlowPlan plan = new FluidPipeFlowPlan(allocations);
        if (plan.totalAllocatedMb() > sourceAmountMb) {
            throw new IllegalStateException("Fluid flow plan violates conservation");
        }
        return plan;
    }

    private static long allocateFirstPass(
        List<FluidPipeFlowTarget> targets,
        boolean pipes,
        long share,
        long limit,
        long remaining,
        long[] allocated
    ) {
        for (int i = 0; i < targets.size() && remaining > 0; i++) {
            FluidPipeFlowTarget target = targets.get(i);
            if (target.pipe() != pipes) {
                continue;
            }
            long desired = target.pipe() ? Math.max(0, share - target.storedMb()) : share;
            long targetSpace = target.capacityMb() - target.storedMb();
            long amount = min(desired, targetSpace, limit, remaining);
            allocated[i] = amount;
            remaining -= amount;
        }
        return remaining;
    }

    private static long divideUp(long value, long divisor) {
        return value / divisor + (value % divisor == 0 ? 0 : 1);
    }

    private static long min(long first, long... values) {
        long result = first;
        for (long value : values) {
            result = Math.min(result, value);
        }
        return Math.max(0, result);
    }
}
