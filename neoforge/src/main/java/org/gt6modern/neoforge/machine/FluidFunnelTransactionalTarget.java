// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Funnel-owned target boundary. Execute fills are locally atomic and every accepted
 * amount is exactly removable if the held-container mutation cannot be completed.
 */
public interface FluidFunnelTransactionalTarget extends AutoCloseable {
    int fill(FluidStack stack, boolean simulate);

    FluidStack removeExactly(FluidStack stack);

    @Override default void close() { }
}
