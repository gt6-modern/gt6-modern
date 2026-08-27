// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.machine.FluidCapNozzleDefinition;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.junit.jupiter.api.Test;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

class FluidCapNozzleTransferTest {
    private static final FluidCapNozzleDefinition PLASTIC = FluidCapNozzleDefinition.forLegacyId(32059);
    private static final FluidCapNozzleDefinition STAINLESS = FluidCapNozzleDefinition.forLegacyId(32060);

    @Test
    void legacyHorizontalAttachmentRejectsBothVerticalPlacementFaces() {
        assertEquals(Set.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST),
            FluidCapNozzleBlock.FACING.getPossibleValues());
        assertEquals(Direction.SOUTH, FluidCapNozzleBlock.facingTowardHost(Direction.NORTH));
        assertEquals(Direction.NORTH, FluidCapNozzleBlock.facingTowardHost(Direction.SOUTH));
        assertEquals(Direction.WEST, FluidCapNozzleBlock.facingTowardHost(Direction.EAST));
        assertEquals(Direction.EAST, FluidCapNozzleBlock.facingTowardHost(Direction.WEST));
        assertEquals(null, FluidCapNozzleBlock.facingTowardHost(Direction.UP));
        assertEquals(null, FluidCapNozzleBlock.facingTowardHost(Direction.DOWN));
    }

    @Test
    void gasAndPlasmaPassButLiquidAndAcidCannotOpenTheTarget() {
        assertTrue(FluidCapNozzleTransfer.isAllowed(PLASTIC, fluid("gt6modern:heliumplasma", 1000)));
        assertFalse(FluidCapNozzleTransfer.isAllowed(PLASTIC, fluid("gt6modern:cryotheum", 1000)));
        FluidStack acidGas = fluid("gt6modern:hydrosulfuric_acid", 1000);
        assertFalse(FluidCapNozzleTransfer.isAllowed(PLASTIC, acidGas));
        assertTrue(FluidCapNozzleTransfer.isAllowed(STAINLESS, acidGas));
        Target target = new Target(1000, 1000, false);
        var result = FluidCapNozzleTransfer.transfer(PLASTIC, new ItemStack(Items.BUCKET),
            new Container(acidGas, false, 1000, false), target);
        assertEquals(0, result.transferredMb());
        assertEquals(0, target.calls);
    }

    @Test
    void fullContainerRequiresWholeTargetAcceptanceAndProducesEmptyOutput() {
        Target target = new Target(1000, 1000, false);
        Container container = new Container(fluid("gt6modern:heliumplasma", 1000), false, 1000, false);
        var result = FluidCapNozzleTransfer.transfer(PLASTIC, new ItemStack(Items.BUCKET, 2), container, target);
        assertEquals(1000, result.transferredMb());
        assertEquals(1, result.remainingHeld().getCount());
        assertTrue(result.producedContainer().is(Items.GLASS_BOTTLE));
        assertEquals(1000, target.storedMb);
        assertEquals(0, container.amount());
    }

    @Test
    void stackedDisposableFullContainersCommitWithoutAnOutputSlot() {
        Target target = new Target(1000, 1000, false);
        var result = FluidCapNozzleTransfer.transfer(PLASTIC, new ItemStack(Items.BUCKET, 2),
            new Container(fluid("gt6modern:heliumplasma", 1000), false, 1000, true), target);
        assertEquals(1000, result.transferredMb());
        assertEquals(1, result.remainingHeld().getCount());
        assertTrue(result.producedContainer().isEmpty());
        assertTrue(FluidCapNozzleBlock.canCommitOutput(null, result.producedContainer()));
    }

    @Test
    void stackedContainersRejectPartialPathButSingularMutableContainerUsesIt() {
        Target target = new Target(400, 400, false);
        Container stacked = new Container(fluid("gt6modern:heliumplasma", 1000), true, 1000, false);
        assertEquals(0, FluidCapNozzleTransfer.transfer(PLASTIC, new ItemStack(Items.BUCKET, 2), stacked, target).transferredMb());
        assertEquals(1000, stacked.amount());
        Container singular = new Container(fluid("gt6modern:heliumplasma", 1000), true, 1000, false);
        var result = FluidCapNozzleTransfer.transfer(PLASTIC, new ItemStack(Items.BUCKET), singular, target);
        assertEquals(400, result.transferredMb());
        assertEquals(600, singular.amount());
        assertEquals(400, target.storedMb);
    }

    @Test
    void previewExecuteDriftAndShortWriteRollbackBothSidesExactly() {
        Target shortWrite = new Target(1000, 500, false);
        Container whole = new Container(fluid("gt6modern:heliumplasma", 1000), false, 1000, false);
        assertEquals(0, FluidCapNozzleTransfer.transfer(PLASTIC, new ItemStack(Items.BUCKET), whole, shortWrite).transferredMb());
        assertEquals(1000, whole.amount());
        assertEquals(0, shortWrite.storedMb);

        Target target = new Target(1000, 1000, false);
        Container drifting = new Container(fluid("gt6modern:heliumplasma", 1000), true, 500, false);
        assertEquals(0, FluidCapNozzleTransfer.transfer(PLASTIC, new ItemStack(Items.BUCKET), drifting, target).transferredMb());
        assertEquals(1000, drifting.amount());
        assertEquals(0, target.storedMb);
    }

    @Test
    void zeroReportingMutatingTargetAndUncommittedCloseRestoreTheOpeningSnapshot() {
        FluidStack opening = fluid("gt6modern:heliumplasma", 250);
        opening.set(DataComponents.CUSTOM_NAME, Component.literal("opening snapshot"));
        FluidStack offered = opening.copyWithAmount(1000);
        ZeroReportingMutatingTarget liar = new ZeroReportingMutatingTarget(opening);
        Container source = new Container(
            offered, false, 1000, false
        );
        assertEquals(0, FluidCapNozzleTransfer.transfer(
            PLASTIC, new ItemStack(Items.BUCKET), source, liar
        ).transferredMb());
        assertFluidEquals(opening, liar.stored);
        assertEquals(1, liar.rollbacks);
        assertEquals(1000, source.amount());

        Target uncommitted = new Target(1000, 1000, false, opening);
        assertEquals(1000, FluidCapNozzleTransfer.transfer(
            PLASTIC,
            new ItemStack(Items.BUCKET),
            new Container(offered, false, 1000, false),
            uncommitted
        ).transferredMb());
        assertFluidEquals(opening.copyWithAmount(1250), uncommitted.stored);
        uncommitted.close();
        assertFluidEquals(opening, uncommitted.stored);

        Target committed = new Target(1000, 1000, false, opening);
        assertEquals(1000, FluidCapNozzleTransfer.transfer(
            PLASTIC,
            new ItemStack(Items.BUCKET),
            new Container(offered, false, 1000, false),
            committed
        ).transferredMb());
        committed.commit();
        committed.close();
        assertFluidEquals(opening.copyWithAmount(1250), committed.stored);
    }

    @Test
    void resultRetainsFluidIdentityComponentsAndDefensivelyCopiesIt() {
        FluidStack named = fluid("gt6modern:heliumplasma", 1000);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("cap identity"));
        var result = FluidCapNozzleTransfer.transfer(PLASTIC, new ItemStack(Items.BUCKET),
            new Container(named, false, 1000, false), new Target(1000, 1000, false));
        assertTrue(FluidStack.isSameFluidSameComponents(named, result.transferredFluid()));
        FluidStack copy = result.transferredFluid();
        copy.set(DataComponents.CUSTOM_NAME, Component.literal("changed"));
        assertTrue(FluidStack.isSameFluidSameComponents(named, result.transferredFluid()));
    }

    @Test
    void controllerComparisonRejectsSameAmountButDifferentFluidIdentity() {
        ItemStack remaining = new ItemStack(Items.BUCKET);
        ItemStack output = new ItemStack(Items.GLASS_BOTTLE);
        var helium = new FluidCapNozzleTransfer.Result(fluid("gt6modern:heliumplasma", 1000), remaining, output);
        var nitrogen = new FluidCapNozzleTransfer.Result(fluid("gt6modern:nitrogenplasma", 1000), remaining, output);
        assertFalse(FluidCapNozzleBlock.sameResult(helium, nitrogen));
    }

    @Test
    void playerCommitCoversSingleStackedAndInventoryFullWithoutPrematureConsumption() {
        var result = new FluidCapNozzleTransfer.Result(
            fluid("gt6modern:heliumplasma", 1000),
            new ItemStack(Items.BUCKET),
            new ItemStack(Items.GLASS_BOTTLE)
        );
        Inventory full = new Inventory(null);
        for (int slot = 0; slot < full.getContainerSize(); slot++) {
            full.setItem(slot, new ItemStack(Items.STONE, 64));
        }
        ItemStack blockedHeld = new ItemStack(Items.BUCKET, 2);
        assertFalse(FluidCapNozzleBlock.canCommitOutput(full, result.producedContainer()));
        assertFalse(FluidCapNozzleBlock.commitPlayerResult(
            full, blockedHeld, result, ignored -> { throw new AssertionError("not single"); }
        ));
        assertEquals(2, blockedHeld.getCount());

        Inventory available = new Inventory(null);
        ItemStack stackedHeld = new ItemStack(Items.BUCKET, 2);
        assertTrue(FluidCapNozzleBlock.canCommitOutput(available, result.producedContainer()));
        assertTrue(FluidCapNozzleBlock.commitPlayerResult(
            available, stackedHeld, result, ignored -> { throw new AssertionError("not single"); }
        ));
        assertEquals(1, stackedHeld.getCount());
        assertEquals(1, available.countItem(Items.GLASS_BOTTLE));

        AtomicReference<ItemStack> replacement = new AtomicReference<>();
        ItemStack singleHeld = new ItemStack(Items.BUCKET);
        assertTrue(FluidCapNozzleBlock.commitPlayerResult(
            new Inventory(null), singleHeld, result, replacement::set
        ));
        assertTrue(replacement.get().is(Items.GLASS_BOTTLE));
        assertEquals(1, replacement.get().getCount());
    }

    @Test
    void mutateThenThrowExecuteRestoresOpeningTargetSnapshotAndPreservesInput() {
        FluidStack opening = fluid("gt6modern:heliumplasma", 250);
        opening.set(DataComponents.CUSTOM_NAME, Component.literal("opening snapshot"));
        Container container = new Container(opening.copyWithAmount(1000), false, 1000, false);
        Target target = new Target(1000, 1000, true, opening);
        assertThrows(IllegalStateException.class, () -> FluidCapNozzleTransfer.transfer(
            PLASTIC, new ItemStack(Items.BUCKET), container, target));
        assertEquals(1000, container.amount());
        assertFluidEquals(opening, target.stored);
        assertEquals(1, target.rollbacks);
    }

    private static void assertFluidEquals(FluidStack expected, FluidStack actual) {
        assertTrue(FluidStack.isSameFluidSameComponents(expected, actual));
        assertEquals(expected.getAmount(), actual.getAmount());
    }

    private static FluidStack fluid(String id, int amount) {
        return new FluidStack(Gt6Fluids.source(FluidId.parse(id)).get(), amount);
    }

    private static final class Target implements FluidCapNozzleTransactionalTarget {
        private final int previewLimit;
        private final int executeLimit;
        private final boolean throwOnExecute;
        private FluidStack stored = FluidStack.EMPTY;
        private int storedMb;
        private int calls;
        private int rollbacks;
        private boolean committed;
        Target(int previewLimit, int executeLimit, boolean throwOnExecute) {
            this(previewLimit, executeLimit, throwOnExecute, FluidStack.EMPTY);
        }
        Target(int previewLimit, int executeLimit, boolean throwOnExecute, FluidStack openingSnapshot) {
            this.previewLimit = previewLimit;
            this.executeLimit = executeLimit;
            this.throwOnExecute = throwOnExecute;
            this.openingSnapshot = openingSnapshot.copy();
            this.stored = openingSnapshot.copy();
            this.storedMb = openingSnapshot.getAmount();
        }
        private final FluidStack openingSnapshot;
        @Override public int capnozzleFill(FluidStack stack, boolean simulate) {
            calls++;
            int accepted = Math.min(simulate ? previewLimit : executeLimit, stack.getAmount());
            if (!simulate && accepted > 0) {
                storedMb += accepted;
                stored = stack.copyWithAmount(storedMb);
            }
            if (!simulate && throwOnExecute) throw new IllegalStateException("changed after write");
            return accepted;
        }
        @Override public void commit() { committed = true; }
        @Override public void rollbackExactly() {
            if (committed) return;
            stored = openingSnapshot.copy();
            storedMb = openingSnapshot.getAmount();
            rollbacks++;
        }
    }

    private static final class ZeroReportingMutatingTarget
        implements FluidCapNozzleTransactionalTarget {
        private final FluidStack openingSnapshot;
        private FluidStack stored;
        private int rollbacks;
        private boolean committed;

        ZeroReportingMutatingTarget(FluidStack openingSnapshot) {
            this.openingSnapshot = openingSnapshot.copy();
            this.stored = openingSnapshot.copy();
        }

        @Override public int capnozzleFill(FluidStack stack, boolean simulate) {
            if (simulate) return stack.getAmount();
            stored = stack.copyWithAmount(stored.getAmount() + stack.getAmount());
            return 0;
        }
        @Override public void commit() { committed = true; }
        @Override public void rollbackExactly() {
            if (committed) return;
            stored = openingSnapshot.copy();
            rollbacks++;
        }
    }

    private static final class Container implements IFluidHandlerItem {
        private FluidStack contents;
        private final boolean partial;
        private final int executeDrainLimit;
        private final boolean disposable;
        private ItemStack output = new ItemStack(Items.BUCKET);
        Container(FluidStack contents, boolean partial, int executeDrainLimit, boolean disposable) {
            this.contents = contents.copy(); this.partial = partial; this.executeDrainLimit = executeDrainLimit; this.disposable = disposable;
        }
        int amount() { return contents.getAmount(); }
        @Override public ItemStack getContainer() { return output.copy(); }
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int tank) { return contents.copy(); }
        @Override public int getTankCapacity(int tank) { return 1000; }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return true; }
        @Override public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !contents.isEmpty() && !FluidStack.isSameFluidSameComponents(contents, resource)) return 0;
            int filled = Math.min(1000 - amount(), resource.getAmount());
            if (action == FluidAction.EXECUTE && filled > 0) { contents = resource.copyWithAmount(amount() + filled); output = new ItemStack(Items.BUCKET); }
            return filled;
        }
        @Override public FluidStack drain(FluidStack resource, FluidAction action) {
            return resource.isEmpty() || !FluidStack.isSameFluidSameComponents(contents, resource) ? FluidStack.EMPTY : drain(resource.getAmount(), action);
        }
        @Override public FluidStack drain(int requested, FluidAction action) {
            if (contents.isEmpty() || requested <= 0 || !partial && requested < amount()) return FluidStack.EMPTY;
            int limit = action == FluidAction.EXECUTE ? executeDrainLimit : Integer.MAX_VALUE;
            int drained = Math.min(Math.min(requested, amount()), limit);
            FluidStack result = contents.copyWithAmount(drained);
            if (action == FluidAction.EXECUTE) { int remaining = amount() - drained; contents = remaining == 0 ? FluidStack.EMPTY : contents.copyWithAmount(remaining); if (contents.isEmpty()) output = disposable ? ItemStack.EMPTY : new ItemStack(Items.GLASS_BOTTLE); }
            return result;
        }
    }
}
