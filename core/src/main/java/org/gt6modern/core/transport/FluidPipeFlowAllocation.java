// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

/** Planned amount sent to one target during one server tick. */
public record FluidPipeFlowAllocation(int targetIndex, long amountMb) {
    public FluidPipeFlowAllocation {
        if (targetIndex < 0 || amountMb <= 0) {
            throw new IllegalArgumentException(
                "Invalid fluid flow allocation: " + targetIndex + " -> " + amountMb
            );
        }
    }
}
