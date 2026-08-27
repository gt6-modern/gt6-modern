// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.machine.FluidFunnelDefinition;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.junit.jupiter.api.Test;

class FluidFunnelTransferTest {
    @Test
    void fullRegularContainerNeedsFullTargetAcceptanceAndProducesTheEmptyContainer() {
        MutableContainer container = new MutableContainer(fluid("minecraft:water", 1_000), false, 1_000);
        TestTarget target = new TestTarget(1_000, 1_000, false);

        var result = FluidFunnelTransfer.transfer(new ItemStack(Items.BUCKET, 2), container, target);

        assertEquals(1_000, result.transferredMb());
        assertEquals(1, result.remainingHeld().getCount());
        assertTrue(result.producedContainer().is(Items.GLASS_BOTTLE));
        assertEquals(0, container.amount());
        assertEquals(1_000, target.storedMb);
    }

    @Test
    void stackedDisposableFullContainersConsumeOneWithoutRequiringAnEmptyOutputSlot() {
        MutableContainer container = new MutableContainer(fluid("minecraft:water", 1_000), false, 1_000, true);
        TestTarget target = new TestTarget(1_000, 1_000, false);

        var result = FluidFunnelTransfer.transfer(new ItemStack(Items.BUCKET, 2), container, target);

        assertEquals(1_000, result.transferredMb());
        assertEquals(1, result.remainingHeld().getCount());
        assertTrue(result.producedContainer().isEmpty());
        assertEquals(1_000, target.storedMb);
    }

    @Test
    void emptyDisposableOutputIsAValidProductionCommitWithoutAnInventorySlot() {
        assertTrue(FluidFunnelBlock.canCommitOutput(null, ItemStack.EMPTY));
    }

    @Test
    void definitionIsEnforcedBeforeTargetForPreviewAndTransfer() {
        FluidFunnelDefinition ceramic = FluidFunnelDefinition.forLegacyId(32723);
        for (boolean preview : new boolean[] {true, false}) {
            MutableContainer container = new MutableContainer(
                fluid("gt6modern:sulfuric_acid", 1_000), false, 1_000
            );
            TestTarget target = new TestTarget(1_000, 1_000, false);
            var result = preview
                ? FluidFunnelTransfer.preview(ceramic, new ItemStack(Items.BUCKET), container, target)
                : FluidFunnelTransfer.transfer(ceramic, new ItemStack(Items.BUCKET), container, target);
            assertEquals(0, result.transferredMb());
            assertEquals(0, target.fillCalls);
            assertEquals(1_000, container.amount());
        }
    }

    @Test
    void transferredFluidPreservesIdentityComponentsAndIsDefensivelyCopied() {
        FluidStack namedWater = fluid("minecraft:water", 1_000);
        namedWater.set(DataComponents.CUSTOM_NAME, Component.literal("identity"));
        var result = FluidFunnelTransfer.transfer(
            FluidFunnelDefinition.forLegacyId(32723), new ItemStack(Items.BUCKET),
            new MutableContainer(namedWater, false, 1_000), new TestTarget(1_000, 1_000, false)
        );
        assertEquals(1_000, result.transferredMb());
        assertTrue(FluidStack.isSameFluidSameComponents(namedWater, result.transferredFluid()));
        FluidStack leakedCopy = result.transferredFluid();
        leakedCopy.set(DataComponents.CUSTOM_NAME, Component.literal("mutated"));
        assertTrue(FluidStack.isSameFluidSameComponents(namedWater, result.transferredFluid()));
    }

    @Test
    void controllerResultComparisonRequiresTheActualTransferredFluidIdentity() {
        ItemStack remaining = new ItemStack(Items.BUCKET);
        ItemStack produced = new ItemStack(Items.GLASS_BOTTLE);
        var water = new FluidFunnelTransfer.Result(fluid("minecraft:water", 1_000), remaining, produced);
        var waterCopy = new FluidFunnelTransfer.Result(fluid("minecraft:water", 1_000), remaining, produced);
        var acid = new FluidFunnelTransfer.Result(
            fluid("gt6modern:sulfuric_acid", 1_000), remaining, produced
        );

        assertTrue(FluidFunnelBlock.sameResult(water, waterCopy));
        assertFalse(FluidFunnelBlock.sameResult(water, acid));
    }

    @Test
    void previewMutatesOnlyItsIsolatedContainerAndNeverTheTarget() {
        MutableContainer container = new MutableContainer(
            fluid("minecraft:water", 1_000), false, 1_000
        );
        TestTarget target = new TestTarget(1_000, 1_000, false);

        var result = FluidFunnelTransfer.preview(
            new ItemStack(Items.BUCKET, 2), container, target
        );

        assertEquals(1_000, result.transferredMb());
        assertEquals(0, container.amount());
        assertEquals(0, target.storedMb);
        assertEquals(1, result.remainingHeld().getCount());
        assertTrue(result.producedContainer().is(Items.GLASS_BOTTLE));
    }

    @Test
    void singularMutableContainerMayTransferOnlyTheAcceptedCryotheumAmount() {
        MutableContainer container = new MutableContainer(fluid("gt6modern:cryotheum", 1_000), true, 1_000);
        TestTarget target = new TestTarget(400, 400, false);

        var result = FluidFunnelTransfer.transfer(new ItemStack(Items.BUCKET), container, target);

        assertEquals(400, result.transferredMb());
        assertTrue(result.remainingHeld().is(Items.BUCKET));
        assertTrue(result.producedContainer().isEmpty());
        assertEquals(600, container.amount());
        assertEquals(400, target.storedMb);
    }

    @Test
    void stackOfContainersCannotTakeTheMutablePartialPath() {
        MutableContainer container = new MutableContainer(fluid("gt6modern:cryotheum", 1_000), true, 1_000);
        TestTarget target = new TestTarget(400, 400, false);

        var result = FluidFunnelTransfer.transfer(new ItemStack(Items.BUCKET, 2), container, target);

        assertEquals(0, result.transferredMb());
        assertEquals(2, result.remainingHeld().getCount());
        assertEquals(1_000, container.amount());
        assertEquals(0, target.storedMb);
    }

    @Test
    void rigidFullContainerRejectsPartialExecutionEvenWhenSingular() {
        MutableContainer container = new MutableContainer(fluid("gt6modern:sulfuric_acid", 1_000), false, 1_000);
        TestTarget target = new TestTarget(500, 500, false);

        var result = FluidFunnelTransfer.transfer(new ItemStack(Items.BUCKET), container, target);

        assertEquals(0, result.transferredMb());
        assertEquals(1_000, container.amount());
        assertEquals(0, target.storedMb);
    }

    @Test
    void targetExecutionShortfallRollsItsOwnInsertionBackWithoutDrainingContainer() {
        MutableContainer container = new MutableContainer(fluid("gt6modern:sulfuric_acid", 1_000), false, 1_000);
        TestTarget target = new TestTarget(1_000, 750, false);

        var result = FluidFunnelTransfer.transfer(new ItemStack(Items.BUCKET), container, target);

        assertEquals(0, result.transferredMb());
        assertEquals(1_000, container.amount());
        assertEquals(0, target.storedMb);
    }

    @Test
    void targetExecutionExceptionLeavesChloroauricContainerAndTargetUntouched() {
        MutableContainer container = new MutableContainer(fluid("gt6modern:chloroauric_acid", 1_000), false, 1_000);
        TestTarget target = new TestTarget(1_000, 1_000, true);

        assertThrows(IllegalStateException.class, () -> FluidFunnelTransfer.transfer(
            new ItemStack(Items.BUCKET), container, target
        ));
        assertEquals(1_000, container.amount());
        assertEquals(0, target.storedMb);
    }

    @Test
    void containerExecuteDriftRestoresBothSidesInsteadOfLosingOrDuplicatingFluid() {
        MutableContainer container = new MutableContainer(fluid("minecraft:water", 1_000), true, 500);
        TestTarget target = new TestTarget(1_000, 1_000, false);

        var result = FluidFunnelTransfer.transfer(new ItemStack(Items.BUCKET), container, target);

        assertEquals(0, result.transferredMb());
        assertEquals(1_000, container.amount());
        assertEquals(0, target.storedMb);
    }

    private static FluidStack fluid(String id, int amount) {
        if (id.equals("minecraft:water")) return new FluidStack(Fluids.WATER, amount);
        return new FluidStack(Gt6Fluids.source(FluidId.parse(id)).get(), amount);
    }

    private static final class TestTarget implements FluidFunnelTransactionalTarget {
        private final int simulateLimit;
        private final int executeLimit;
        private final boolean throwOnExecute;
        private FluidStack stored = FluidStack.EMPTY;
        private int storedMb;
        private int fillCalls;

        private TestTarget(int simulateLimit, int executeLimit, boolean throwOnExecute) {
            this.simulateLimit = simulateLimit;
            this.executeLimit = executeLimit;
            this.throwOnExecute = throwOnExecute;
        }

        @Override
        public int fill(FluidStack stack, boolean simulate) {
            fillCalls++;
            if (simulate) return Math.min(simulateLimit, stack.getAmount());
            if (throwOnExecute) throw new IllegalStateException("target changed");
            int accepted = Math.min(executeLimit, stack.getAmount());
            if (accepted > 0) {
                stored = stack.copyWithAmount(accepted);
                storedMb += accepted;
            }
            return accepted;
        }

        @Override
        public FluidStack removeExactly(FluidStack stack) {
            if (!FluidStack.isSameFluidSameComponents(stored, stack) || storedMb < stack.getAmount()) {
                return FluidStack.EMPTY;
            }
            storedMb -= stack.getAmount();
            if (storedMb == 0) stored = FluidStack.EMPTY;
            return stack.copy();
        }
    }

    private static final class MutableContainer implements IFluidHandlerItem {
        private FluidStack contents;
        private final boolean allowPartial;
        private final int executeDrainLimit;
        private ItemStack container = new ItemStack(Items.BUCKET);
        private final boolean disappearsWhenEmpty;

        private MutableContainer(FluidStack contents, boolean allowPartial, int executeDrainLimit) {
            this(contents, allowPartial, executeDrainLimit, false);
        }

        private MutableContainer(FluidStack contents, boolean allowPartial, int executeDrainLimit, boolean disappearsWhenEmpty) {
            this.contents = contents.copy();
            this.allowPartial = allowPartial;
            this.executeDrainLimit = executeDrainLimit;
            this.disappearsWhenEmpty = disappearsWhenEmpty;
        }

        private int amount() {
            return contents.getAmount();
        }

        @Override
        public ItemStack getContainer() {
            return container;
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return contents.copy();
        }

        @Override
        public int getTankCapacity(int tank) {
            return 1_000;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return !contents.isEmpty() && FluidStack.isSameFluidSameComponents(contents, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || (!contents.isEmpty()
                    && !FluidStack.isSameFluidSameComponents(contents, resource))) return 0;
            int accepted = Math.min(1_000 - amount(), resource.getAmount());
            if (action == FluidAction.EXECUTE && accepted > 0) {
                contents = resource.copyWithAmount(amount() + accepted);
                container = new ItemStack(Items.BUCKET);
            }
            return accepted;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || contents.isEmpty()
                    || !FluidStack.isSameFluidSameComponents(contents, resource)) return FluidStack.EMPTY;
            return drainAmount(resource.getAmount(), action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return drainAmount(maxDrain, action);
        }

        private FluidStack drainAmount(int requested, FluidAction action) {
            if (contents.isEmpty() || requested <= 0) return FluidStack.EMPTY;
            if (!allowPartial && requested < amount()) return FluidStack.EMPTY;
            int limit = action == FluidAction.EXECUTE ? executeDrainLimit : Integer.MAX_VALUE;
            int drained = Math.min(Math.min(requested, amount()), limit);
            FluidStack result = contents.copyWithAmount(drained);
            if (action == FluidAction.EXECUTE) {
                int remaining = amount() - drained;
                contents = remaining == 0 ? FluidStack.EMPTY : contents.copyWithAmount(remaining);
                if (contents.isEmpty()) container = disappearsWhenEmpty
                    ? ItemStack.EMPTY : new ItemStack(Items.GLASS_BOTTLE);
            }
            return result;
        }
    }
}
