// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.junit.jupiter.api.Test;

class FluidNozzleBlockTest {
    @Test
    void nozzleSelectsItsOwnGasFirstHostContractInsteadOfTheTapContract() {
        StubSource tapSource = new StubSource();
        StubSource nozzleSource = new StubSource();
        DualHost host = new DualHost(tapSource, nozzleSource);

        assertSame(nozzleSource, FluidNozzleBlock.openNozzleSource(host, Direction.EAST));
        assertEquals(Direction.EAST, host.nozzleSide);
        assertEquals(null, host.tapSide);
        assertEquals(null, FluidNozzleBlock.openNozzleSource(new Object(), Direction.EAST));
    }

    @Test
    void executeAmountDriftRollsBackBeforeAnyPlayerMutation() {
        FakeAccess access = new FakeAccess(2, false, true);
        FakeTransaction transaction = new FakeTransaction(
            fill(Items.HONEY_BOTTLE, 1_000), fill(Items.HONEY_BOTTLE, 125)
        );

        assertThrows(IllegalStateException.class, () ->
            FluidNozzleBlock.transactHeldContainer(access, transaction)
        );
        assertEquals(1_000, transaction.sourceAmount);
        assertEquals(1, transaction.rollbackCount);
        assertFalse(access.mutated());
    }

    @Test
    void executeContainerDriftRollsBackBeforeAnyPlayerMutation() {
        FakeAccess access = new FakeAccess(2, false, true);
        FakeTransaction transaction = new FakeTransaction(
            fill(Items.HONEY_BOTTLE, 1_000), fill(Items.POTION, 1_000)
        );

        assertThrows(IllegalStateException.class, () ->
            FluidNozzleBlock.transactHeldContainer(access, transaction)
        );
        assertEquals(1_000, transaction.sourceAmount);
        assertEquals(1, transaction.rollbackCount);
        assertFalse(access.mutated());
    }

    @Test
    void executeExceptionCannotReachPlayerOrInventoryCommit() {
        FakeAccess access = new FakeAccess(1, false, true);
        FakeTransaction transaction = new FakeTransaction(
            fill(Items.HONEY_BOTTLE, 1_000), fill(Items.HONEY_BOTTLE, 1_000)
        );
        transaction.executeFailure = new IllegalStateException("target changed");

        assertThrows(IllegalStateException.class, () ->
            FluidNozzleBlock.transactHeldContainer(access, transaction)
        );
        assertEquals(1_000, transaction.sourceAmount);
        assertFalse(access.mutated());
    }

    @Test
    void failedInventoryPreflightNeverStartsTheSourceTransaction() {
        FakeAccess access = new FakeAccess(2, false, false);
        FakeTransaction transaction = new FakeTransaction(
            fill(Items.HONEY_BOTTLE, 1_000), fill(Items.HONEY_BOTTLE, 1_000)
        );

        assertFalse(FluidNozzleBlock.transactHeldContainer(access, transaction));
        assertEquals(0, transaction.executeCount);
        assertEquals(1_000, transaction.sourceAmount);
        assertFalse(access.mutated());
    }

    private static FluidNozzleTransfer.HeldContainerFill fill(
        net.minecraft.world.item.Item item,
        int amount
    ) {
        return new FluidNozzleTransfer.HeldContainerFill(new ItemStack(item), amount);
    }

    private static final class DualHost implements FluidTapHost, FluidNozzleHost {
        private final FluidTapTransactionalSource tapSource;
        private final FluidTapTransactionalSource nozzleSource;
        private Direction tapSide;
        private Direction nozzleSide;

        private DualHost(
            FluidTapTransactionalSource tapSource,
            FluidTapTransactionalSource nozzleSource
        ) {
            this.tapSource = tapSource;
            this.nozzleSource = nozzleSource;
        }

        @Override public FluidTapTransactionalSource openFluidTapSource(Direction side) {
            tapSide = side;
            return tapSource;
        }

        @Override public FluidTapTransactionalSource openFluidNozzleSource(Direction side) {
            nozzleSide = side;
            return nozzleSource;
        }
    }

    private static final class FakeAccess implements FluidNozzleBlock.HeldContainerAccess {
        private final int heldCount;
        private final boolean creative;
        private final boolean canStore;
        private ItemStack hand = ItemStack.EMPTY;
        private int added;
        private int shrunk;

        private FakeAccess(int heldCount, boolean creative, boolean canStore) {
            this.heldCount = heldCount;
            this.creative = creative;
            this.canStore = canStore;
        }

        @Override public int heldCount() { return heldCount; }
        @Override public boolean creative() { return creative; }
        @Override public boolean canStore(ItemStack output) { return canStore; }
        @Override public void replaceHand(ItemStack output) { hand = output.copy(); }
        @Override public boolean addOutput(ItemStack output) { added++; return true; }
        @Override public void shrinkHeld() { shrunk++; }

        private boolean mutated() {
            return !hand.isEmpty() || added != 0 || shrunk != 0;
        }
    }

    private static final class FakeTransaction
        implements FluidNozzleBlock.HeldContainerTransaction {
        private final FluidNozzleTransfer.HeldContainerFill preview;
        private final FluidNozzleTransfer.HeldContainerFill executed;
        private int sourceAmount = 1_000;
        private int executeCount;
        private int rollbackCount;
        private RuntimeException executeFailure;

        private FakeTransaction(
            FluidNozzleTransfer.HeldContainerFill preview,
            FluidNozzleTransfer.HeldContainerFill executed
        ) {
            this.preview = preview;
            this.executed = executed;
        }

        @Override public FluidNozzleTransfer.HeldContainerFill preview() { return preview; }
        @Override public FluidNozzleTransfer.HeldContainerFill execute() {
            executeCount++;
            if (executeFailure != null) throw executeFailure;
            sourceAmount -= executed.transferredMb();
            return executed;
        }
        @Override public void rollback(FluidNozzleTransfer.HeldContainerFill filled) {
            rollbackCount++;
            sourceAmount += filled.transferredMb();
        }
    }

    private static final class StubSource implements FluidTapTransactionalSource {
        @Override public void restoreExactly(FluidStack stack) { }
        @Override public int getTanks() { return 0; }
        @Override public FluidStack getFluidInTank(int tank) { return FluidStack.EMPTY; }
        @Override public int getTankCapacity(int tank) { return 0; }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return false; }
        @Override public int fill(FluidStack stack, IFluidHandler.FluidAction action) { return 0; }
        @Override public FluidStack drain(FluidStack stack, IFluidHandler.FluidAction action) {
            return FluidStack.EMPTY;
        }
        @Override public FluidStack drain(int amount, IFluidHandler.FluidAction action) {
            return FluidStack.EMPTY;
        }
    }
}
