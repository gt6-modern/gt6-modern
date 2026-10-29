// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.Direction;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.LiquidMotorState;
import org.gt6modern.neoforge.fluid.FluidStackAdapter;

/** Fluid views and exclusive attachment transactions over the motor's sole semantic state. */
final class LiquidMotorFluidAccess implements IFluidHandler, FluidTapTransactionalSource, FluidFunnelTransactionalTarget {
    private static final FluidStackAdapter ADAPTER = new FluidStackAdapter();
    private final LiquidMotorBlockEntity host;
    private final Direction side, facing;
    private final boolean transaction, tap;
    private boolean closed;
    private LiquidMotorState.Snapshot before, after;
    private FluidStack outstanding = FluidStack.EMPTY;

    LiquidMotorFluidAccess(LiquidMotorBlockEntity host, Direction side, boolean transaction, boolean tap) {
        this.host = host; this.side = side; this.facing = host.facing();
        this.transaction = transaction; this.tap = tap;
    }
    static FluidStack stack(org.gt6modern.core.fluid.FluidVolume volume) {
        return volume == null ? FluidStack.EMPTY : ADAPTER.toPlatform(volume);
    }
    private boolean live() {
        return !closed && host.live() && host.facing() == facing
            && host.portAllowed(side) && (transaction ? host.session == this : host.session == null);
    }
    private void index(int tank) { if (tank < 0 || tank >= 2) throw new IllegalArgumentException("tank"); }
    @Override public int getTanks() { return 2; }
    @Override public int getTankCapacity(int tank) { index(tank); return Math.toIntExact(host.motor.definition().tankCapacity()); }
    @Override public FluidStack getFluidInTank(int tank) {
        index(tank); return !live() ? FluidStack.EMPTY : stack(tank == 0 ? host.state().input() : host.state().output());
    }
    @Override public boolean isFluidValid(int tank, FluidStack fluid) {
        index(tank); return tank == 0 && !tap && fill(fluid, FluidAction.SIMULATE) > 0;
    }
    @Override public int fill(FluidStack fluid, FluidAction action) {
        if (!live() || tap || !outstanding.isEmpty() || fluid.isEmpty() || !fluid.getComponentsPatch().isEmpty()
                || !host.allowsFluid(side, fluid, true)) return 0;
        var semantic = ADAPTER.toCore(fluid);
        if (semantic.isEmpty()) return 0;
        var opening = host.state();
        int amount = Math.toIntExact(host.motor.fill(semantic.orElseThrow(), action.simulate()));
        if (amount > 0 && action.execute()) {
            host.setChanged();
            if (transaction) remember(opening, fluid.copyWithAmount(amount));
        }
        return amount;
    }
    @Override public int fill(FluidStack stack, boolean simulate) {
        return fill(stack, simulate ? FluidAction.SIMULATE : FluidAction.EXECUTE);
    }
    @Override public FluidStack drain(int maximum, FluidAction action) {
        if (!live() || transaction && !tap || !outstanding.isEmpty()) return FluidStack.EMPTY;
        var candidate = tap ? host.motor.tapDrain(maximum, true) : host.motor.drainOutput(maximum, true);
        if (candidate.isEmpty()) return FluidStack.EMPTY;
        var fluid = stack(candidate.orElseThrow());
        if (!host.allowsFluid(side, fluid, false)) return FluidStack.EMPTY;
        if (action.execute()) {
            var opening = host.state();
            if (tap) host.motor.tapDrain(maximum, false); else host.motor.drainOutput(maximum, false);
            host.setChanged();
            if (transaction) remember(opening, fluid);
        }
        return fluid;
    }
    @Override public FluidStack drain(FluidStack requested, FluidAction action) {
        var candidate = drain(requested.getAmount(), FluidAction.SIMULATE);
        return FluidStack.isSameFluidSameComponents(candidate, requested)
            ? drain(requested.getAmount(), action) : FluidStack.EMPTY;
    }
    private void remember(LiquidMotorState.Snapshot opening, FluidStack fluid) {
        before = opening; after = host.state(); outstanding = fluid.copy();
    }
    private void rollback(FluidStack fluid) {
        if (!transaction || closed || host.session != this || outstanding.isEmpty()
                || !FluidStack.isSameFluidSameComponents(outstanding, fluid)
                || fluid.getAmount() > outstanding.getAmount() || !after.equals(host.state()))
            throw new IllegalStateException("Liquid motor transaction no longer owns its exact delta");
        // Partial rollback restores only the rejected amount, leaving accepted fluid committed.
        var restored = tap ? (before.output() != null ? after.output() : after.input()) : after.input();
        long quantity = (restored == null ? 0 : restored.amountMb()) + (tap ? fluid.getAmount() : -fluid.getAmount());
        var identity = tap ? (before.output() != null ? before.output() : before.input()) : after.input();
        var replacement = quantity == 0 ? null : identity.withAmount(quantity);
        host.motor.restore(new LiquidMotorState.Snapshot(after.schema(), after.legacyId(),
            tap && before.output() != null ? after.input() : replacement,
            tap && before.output() != null ? replacement : after.output(),
            after.energy(), after.stopped(), after.active(), after.activityHistory()));
        outstanding.shrink(fluid.getAmount()); after = host.state(); host.setChanged();
    }
    @Override public FluidStack removeExactly(FluidStack fluid) {
        if (tap || fluid.isEmpty()) return FluidStack.EMPTY;
        rollback(fluid); return fluid.copy();
    }
    @Override public void restoreExactly(FluidStack fluid) {
        if (!tap || fluid.isEmpty()) throw new IllegalStateException("Not an open tap delta");
        rollback(fluid);
    }
    @Override public void close() {
        closed = true; if (host.session == this) host.session = null;
    }
}
