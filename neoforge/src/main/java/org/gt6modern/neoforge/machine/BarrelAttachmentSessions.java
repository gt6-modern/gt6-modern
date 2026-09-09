// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Exclusive all-side barrel attachments; external mutation is gated while a session owns the tank. */
final class BarrelAttachmentSessions {
    private final IFluidHandler tank;
    private final BooleanSupplier unavailable;
    private final Supplier<Runnable> openingRestore;
    private Object active;
    BarrelAttachmentSessions(IFluidHandler tank, BooleanSupplier unavailable, Supplier<Runnable> openingRestore) {
        this.tank = tank;
        this.unavailable = unavailable;
        this.openingRestore = openingRestore;
    }
    boolean busy() { return active != null; }
    FluidFunnelTransactionalTarget funnel() {
        if (busy() || unavailable.getAsBoolean()) return null;
        Object token = new Object();
        Runnable restore = openingRestore.get();
        active = token;
        return new FluidFunnelTransactionalTarget() {
            private FluidStack inserted = FluidStack.EMPTY;
            private void check() {
                if (active != token) throw new IllegalStateException("Closed barrel funnel session");
            }
            @Override public int fill(FluidStack stack, boolean simulate) {
                check();
                if (!inserted.isEmpty()) return 0;
                int amount = tank.fill(stack, simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE);
                if (!simulate && amount > 0) inserted = stack.copyWithAmount(amount);
                return amount;
            }
            @Override public FluidStack removeExactly(FluidStack stack) {
                check();
                if (inserted.isEmpty() || stack.getAmount() != inserted.getAmount()
                    || !FluidStack.isSameFluidSameComponents(stack, inserted)) return FluidStack.EMPTY;
                restore.run();
                var result = inserted;
                inserted = FluidStack.EMPTY;
                return result;
            }
            @Override public void close() { if (active == token) active = null; }
        };
    }
    FluidTapTransactionalSource tap() {
        if (busy() || unavailable.getAsBoolean()) return null;
        Object token = new Object();
        FluidStack openingIdentity = tank.getFluidInTank(0).copyWithAmount(1);
        active = token;
        return new FluidTapTransactionalSource() {
            private long outstanding;
            private void check() {
                if (active != token) throw new IllegalStateException("Closed barrel tap session");
            }
            @Override public int getTanks() { check(); return tank.getTanks(); }
            @Override public FluidStack getFluidInTank(int index) { check(); return tank.getFluidInTank(index); }
            @Override public int getTankCapacity(int index) { check(); return tank.getTankCapacity(index); }
            @Override public boolean isFluidValid(int index, FluidStack stack) { check(); return false; }
            @Override public int fill(FluidStack stack, FluidAction action) { check(); return 0; }
            @Override public FluidStack drain(FluidStack stack, FluidAction action) {
                check();
                var result = tank.drain(stack, action);
                if (action.execute()) outstanding = Math.addExact(outstanding, result.getAmount());
                return result;
            }
            @Override public FluidStack drain(int amount, FluidAction action) {
                check();
                var result = tank.drain(amount, action);
                if (action.execute()) outstanding = Math.addExact(outstanding, result.getAmount());
                return result;
            }
            @Override public void restoreExactly(FluidStack stack) {
                check();
                if (stack.isEmpty() || stack.getAmount() > outstanding
                    || !FluidStack.isSameFluidSameComponents(stack, openingIdentity)) {
                    throw new IllegalArgumentException("Barrel tap rollback does not match its extraction");
                }
                if (tank.fill(stack, FluidAction.SIMULATE) != stack.getAmount()
                    || tank.fill(stack, FluidAction.EXECUTE) != stack.getAmount()) {
                    throw new IllegalStateException("Barrel tap rollback could not restore exact contents");
                }
                outstanding -= stack.getAmount();
            }
            @Override public void close() { if (active == token) active = null; }
        };
    }
}
