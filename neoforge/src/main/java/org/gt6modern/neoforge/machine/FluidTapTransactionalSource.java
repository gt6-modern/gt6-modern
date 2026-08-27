// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Required source contract for a tap transfer that can require rollback. */
public interface FluidTapTransactionalSource extends IFluidHandler, AutoCloseable {
    /** Restores the complete stack; implementations must fail-fast on invariant violation. */
    void restoreExactly(FluidStack stack);

    /** Test seams without an owning host need no lifecycle action. */
    @Override
    default void close() {
    }
}
