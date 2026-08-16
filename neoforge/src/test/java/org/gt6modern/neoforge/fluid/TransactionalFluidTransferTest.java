// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.junit.jupiter.api.Test;

class TransactionalFluidTransferTest {
    @Test
    void executionShortfallRollsUnacceptedFluidBackIntoSource() {
        VersionedFluidTank source = distilledTank(100);
        ChangingDestination destination = new ChangingDestination(40, false);

        assertEquals(40, TransactionalFluidTransfer.move(source, destination, 100));
        assertEquals(60, source.getFluidInTank(0).getAmount());
        assertEquals(40, destination.storedMb);
    }

    @Test
    void destinationExceptionRestoresAllDrainedFluid() {
        VersionedFluidTank source = distilledTank(100);
        ChangingDestination destination = new ChangingDestination(100, true);

        assertThrows(
            IllegalStateException.class,
            () -> TransactionalFluidTransfer.move(source, destination, 100)
        );
        assertEquals(100, source.getFluidInTank(0).getAmount());
        assertEquals(0, destination.storedMb);
    }

    private static VersionedFluidTank distilledTank(int amount) {
        VersionedFluidTank tank = new VersionedFluidTank(1_000, () -> { });
        tank.fill(
            new FluidStack(Gt6Fluids.DISTILLED_WATER.get(), amount),
            IFluidHandler.FluidAction.EXECUTE
        );
        return tank;
    }

    private static final class ChangingDestination implements IFluidHandler {
        private final int executeLimit;
        private final boolean throwOnExecute;
        private int storedMb;

        private ChangingDestination(int executeLimit, boolean throwOnExecute) {
            this.executeLimit = executeLimit;
            this.throwOnExecute = throwOnExecute;
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return 1_000;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return true;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (action == FluidAction.SIMULATE) {
                return resource.getAmount();
            }
            if (throwOnExecute) {
                throw new IllegalStateException("destination changed");
            }
            int accepted = Math.min(executeLimit, resource.getAmount());
            storedMb += accepted;
            return accepted;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    }
}
