// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import java.util.Objects;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Bounded simulate/execute transfer with exact source rollback on destination shortfall. */
public final class TransactionalFluidTransfer {
    private TransactionalFluidTransfer() {
    }

    public static int move(IFluidHandler source, IFluidHandler destination, int limitMb) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(destination, "destination");
        if (limitMb <= 0) {
            return 0;
        }
        FluidStack available = source.drain(limitMb, IFluidHandler.FluidAction.SIMULATE);
        if (available.isEmpty()) {
            return 0;
        }
        int planned = Math.min(
            available.getAmount(),
            destination.fill(available, IFluidHandler.FluidAction.SIMULATE)
        );
        if (planned <= 0) {
            return 0;
        }

        FluidStack drained = source.drain(
            available.copyWithAmount(planned),
            IFluidHandler.FluidAction.EXECUTE
        );
        if (drained.isEmpty()) {
            return 0;
        }
        int delivered;
        try {
            delivered = Math.min(
                drained.getAmount(),
                destination.fill(drained, IFluidHandler.FluidAction.EXECUTE)
            );
        } catch (RuntimeException exception) {
            rollback(source, drained);
            throw exception;
        }
        int remainder = drained.getAmount() - delivered;
        if (remainder > 0) {
            rollback(source, drained.copyWithAmount(remainder));
        }
        return delivered;
    }

    private static void rollback(IFluidHandler source, FluidStack stack) {
        int restored = source.fill(stack, IFluidHandler.FluidAction.EXECUTE);
        if (restored != stack.getAmount()) {
            throw new IllegalStateException(
                "Fluid transfer rollback failed: " + restored + " / " + stack.getAmount()
            );
        }
    }
}
