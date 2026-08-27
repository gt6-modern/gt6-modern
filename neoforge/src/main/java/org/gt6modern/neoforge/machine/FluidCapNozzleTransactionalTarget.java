// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.neoforged.neoforge.fluids.FluidStack;

/**
 * The distinct modern equivalent of legacy {@code capnozzleFill}. It is not a
 * {@link FluidFunnelTransactionalTarget}: hosts may expose different attachment policy.
 */
public interface FluidCapNozzleTransactionalTarget extends AutoCloseable {
    int capnozzleFill(FluidStack stack, boolean simulate);

    FluidStack removeExactly(FluidStack stack);

    @Override default void close() { }
}
