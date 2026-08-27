// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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

class FluidCapNozzleTransferTest {
    private static final FluidCapNozzleDefinition PLASTIC = FluidCapNozzleDefinition.forLegacyId(32059);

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
        assertFalse(FluidCapNozzleTransfer.isAllowed(PLASTIC, fluid("gt6modern:sulfuric_acid", 1000)));
        Target target = new Target(1000, 1000, false);
        var result = FluidCapNozzleTransfer.transfer(PLASTIC, new ItemStack(Items.BUCKET),
            new Container(fluid("gt6modern:sulfuric_acid", 1000), false, 1000, false), target);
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
    void executeExceptionRollsBackTargetAndPreservesInput() {
        Container container = new Container(fluid("gt6modern:heliumplasma", 1000), false, 1000, false);
        Target target = new Target(1000, 1000, true);
        assertThrows(IllegalStateException.class, () -> FluidCapNozzleTransfer.transfer(
            PLASTIC, new ItemStack(Items.BUCKET), container, target));
        assertEquals(1000, container.amount());
        assertEquals(0, target.storedMb);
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
        Target(int previewLimit, int executeLimit, boolean throwOnExecute) {
            this.previewLimit = previewLimit; this.executeLimit = executeLimit; this.throwOnExecute = throwOnExecute;
        }
        @Override public int capnozzleFill(FluidStack stack, boolean simulate) {
            calls++;
            if (!simulate && throwOnExecute) throw new IllegalStateException("changed");
            int accepted = Math.min(simulate ? previewLimit : executeLimit, stack.getAmount());
            if (!simulate && accepted > 0) { stored = stack.copyWithAmount(accepted); storedMb += accepted; }
            return accepted;
        }
        @Override public FluidStack removeExactly(FluidStack stack) {
            if (!FluidStack.isSameFluidSameComponents(stored, stack) || storedMb < stack.getAmount()) return FluidStack.EMPTY;
            storedMb -= stack.getAmount(); if (storedMb == 0) stored = FluidStack.EMPTY; return stack.copy();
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
