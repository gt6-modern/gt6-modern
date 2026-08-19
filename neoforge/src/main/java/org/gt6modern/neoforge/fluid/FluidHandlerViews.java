// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import java.util.Objects;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Capability views that enforce one-way machine ports without copying storage. */
public final class FluidHandlerViews {
    private FluidHandlerViews() {
    }

    public static IFluidHandler fillOnly(IFluidHandler delegate) {
        return new View(delegate, true, false);
    }

    public static IFluidHandler drainOnly(IFluidHandler delegate) {
        return new View(delegate, false, true);
    }

    private record View(IFluidHandler delegate, boolean fillAllowed, boolean drainAllowed)
        implements IFluidHandler {
        private View {
            Objects.requireNonNull(delegate, "delegate");
        }

        @Override
        public int getTanks() {
            return delegate.getTanks();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return delegate.getFluidInTank(tank);
        }

        @Override
        public int getTankCapacity(int tank) {
            return delegate.getTankCapacity(tank);
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return fillAllowed && delegate.isFluidValid(tank, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return fillAllowed ? delegate.fill(resource, action) : 0;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return drainAllowed ? delegate.drain(resource, action) : FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return drainAllowed ? delegate.drain(maxDrain, action) : FluidStack.EMPTY;
        }
    }
}
