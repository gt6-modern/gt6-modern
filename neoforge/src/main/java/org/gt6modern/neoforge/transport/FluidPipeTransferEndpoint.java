// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.Objects;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Ordered platform destination classified for legacy pipe-first distribution. */
public record FluidPipeTransferEndpoint(boolean pipe, IFluidHandler handler) {
    public FluidPipeTransferEndpoint {
        Objects.requireNonNull(handler, "handler");
    }
}
