// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.transport;

import java.util.List;
import java.util.Objects;

/** Immutable, conservation-checked transfer plan for one pipe tick. */
public record FluidPipeFlowPlan(List<FluidPipeFlowAllocation> allocations) {
    public FluidPipeFlowPlan {
        Objects.requireNonNull(allocations, "allocations");
        allocations = List.copyOf(allocations);
    }

    public long totalAllocatedMb() {
        long total = 0;
        for (FluidPipeFlowAllocation allocation : allocations) {
            total = Math.addExact(total, allocation.amountMb());
        }
        return total;
    }
}
