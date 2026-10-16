// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.junit.jupiter.api.Test;

/** Algorithm fault injection. Actual exclusive owned tanks are tested separately in transport. */
class PressureValveCoverRuntimeTest {
    @Test void longFullExhaustConsumesEveryTypedSliceAndNotItsIntSnapshot() {
        long total = 2L * Integer.MAX_VALUE + 53;
        var source = new LongSource(total, total);
        assertEquals(Integer.MAX_VALUE, source.getFluidInTank(0).getAmount());
        assertEquals(total, PressureValveCoverRuntime.exhaust(source, source.getFluidInTank(0), total));
        assertEquals(0, source.amount); assertEquals(3, source.executions);
        var notFull = new LongSource(total, total - 1);
        assertEquals(0, PressureValveCoverRuntime.exhaust(notFull, notFull.getFluidInTank(0), total - 1));
        assertEquals(total - 1, notFull.amount); assertEquals(0, notFull.executions);
    }
    @Test void interruptedMultiSliceExhaustRollsBackEveryEarlierPiece() {
        long total = Integer.MAX_VALUE + 7L;
        var source = new LongSource(total, total); source.failExecution = 2;
        assertEquals(0, PressureValveCoverRuntime.exhaust(source, source.getFluidInTank(0), total));
        assertEquals(total, source.amount); assertEquals(0, source.outstanding);
    }
    @Test void refusalAndShortExecutionNeverEraseUndeliveredFluid() {
        var source = new LongSource(1000, 1000);
        var refusal = new FluidTank(1000, f -> false);
        assertEquals(0, PressureValveCoverRuntime.move(source, refusal, 1000, () -> true));
        assertEquals(1000, source.amount);
        var shortTarget = new FluidTank(1000) {
            @Override public int fill(FluidStack stack, FluidAction action) {
                return action.simulate() ? stack.getAmount() : super.fill(stack.copyWithAmount(17), action);
            }
        };
        assertEquals(17, PressureValveCoverRuntime.move(source, shortTarget, 1000, () -> true));
        assertEquals(983, source.amount); assertEquals(17, shortTarget.getFluidAmount());
    }
    @Test void beforeCommitExceptionRestoresOriginalSourceAndStaleOwnerDoesNotMove() {
        var source = new LongSource(1000, 1000);
        var target = new FluidTank(1000) {
            @Override public int fill(FluidStack stack, FluidAction action) {
                if (action.execute()) throw new IllegalStateException("before commit");
                return stack.getAmount();
            }
        };
        assertThrows(IllegalStateException.class, () -> PressureValveCoverRuntime.move(source, target, 1000, () -> true));
        assertEquals(1000, source.amount);
        assertEquals(0, PressureValveCoverRuntime.move(source, target, 1000, () -> false));
    }
    static final class LongSource implements PressureValveOwnedSource {
        final long capacity;
        long amount, outstanding;
        int executions, failExecution = -1;
        LongSource(long capacity, long amount) { this.capacity = capacity; this.amount = amount; }
        public long storedAmount() { return amount; }
        public long capacity() { return capacity; }
        public int getTanks() { return 1; }
        public FluidStack getFluidInTank(int slot) { return amount == 0 ? FluidStack.EMPTY : water((int)Math.min(Integer.MAX_VALUE, amount)); }
        public int getTankCapacity(int slot) { return (int)Math.min(Integer.MAX_VALUE, capacity); }
        public boolean isFluidValid(int slot, FluidStack fluid) { return false; }
        public int fill(FluidStack fluid, FluidAction action) { return 0; }
        public FluidStack drain(int maximum, FluidAction action) {
            if (action.execute()) throw new IllegalStateException("typed only");
            return water((int)Math.min(amount, maximum));
        }
        public FluidStack drain(FluidStack fluid, FluidAction action) {
            if (action.execute() && ++executions == failExecution) return FluidStack.EMPTY;
            int n = (int)Math.min(amount, fluid.getAmount());
            if (action.execute()) { amount -= n; outstanding += n; }
            return n <= 0 ? FluidStack.EMPTY : water(n);
        }
        public void restoreExactly(FluidStack fluid) {
            if (fluid.getAmount() > outstanding) throw new IllegalStateException("wrong outstanding");
            amount += fluid.getAmount(); outstanding -= fluid.getAmount();
        }
        public void close() { }
        static FluidStack water(int amount) { return amount <= 0 ? FluidStack.EMPTY : new FluidStack(Fluids.WATER, amount); }
    }
}
