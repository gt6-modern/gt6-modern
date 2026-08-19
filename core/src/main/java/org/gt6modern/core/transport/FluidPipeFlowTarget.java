// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

/** Snapshot of one eligible destination used by the pure fluid-pipe flow planner. */
public record FluidPipeFlowTarget(
    int index,
    boolean pipe,
    long storedMb,
    long capacityMb
) {
    public FluidPipeFlowTarget {
        if (index < 0) {
            throw new IllegalArgumentException("Target index must not be negative: " + index);
        }
        if (storedMb < 0 || capacityMb <= 0 || storedMb > capacityMb) {
            throw new IllegalArgumentException(
                "Invalid target storage: " + storedMb + " / " + capacityMb
            );
        }
    }
}
