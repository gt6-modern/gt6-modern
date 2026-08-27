// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.machine.FluidNozzleDefinition;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.fluid.VersionedFluidTank;
import org.junit.jupiter.api.Test;

class FluidNozzleTransferTest {
    @Test
    void unlistedFluidFallbackUsesPlatformLighterThanAirInBothDirections() {
        assertEquals(
            org.gt6modern.core.fluid.FluidPhase.GAS,
            FluidNozzleTransfer.resolvePhase(Optional.empty(), true)
        );
        assertEquals(
            org.gt6modern.core.fluid.FluidPhase.LIQUID,
            FluidNozzleTransfer.resolvePhase(Optional.empty(), false)
        );
        assertEquals(
            org.gt6modern.core.fluid.FluidPhase.PLASMA,
            FluidNozzleTransfer.resolvePhase(
                Optional.of(org.gt6modern.core.fluid.FluidPhase.PLASMA), false
            )
        );
    }

    @Test
    void actualCatalogGasAndPlasmasPassButLiquidAndAcidRulesDoNotDrain() {
        FluidNozzleDefinition plastic = FluidNozzleDefinition.forLegacyId(32747);
        FluidNozzleDefinition stainless = FluidNozzleDefinition.forLegacyId(32748);
        assertTrue(FluidNozzleTransfer.isAllowed(plastic, stack("gt6modern:heliumplasma", 250)));
        assertTrue(FluidNozzleTransfer.isAllowed(plastic, stack("gt6modern:nitrogenplasma", 250)));
        assertFalse(FluidNozzleTransfer.isAllowed(plastic, stack("gt6modern:cryotheum", 250)));
        assertFalse(FluidNozzleTransfer.isAllowed(plastic, stack("gt6modern:sulfuric_acid", 250)));
        assertFalse(FluidNozzleTransfer.isAllowed(stainless, stack("gt6modern:chloroauric_acid", 250)));

        Source liquid = source("gt6modern:cryotheum", 250);
        Source acid = source("gt6modern:carbon_trioxide", 250);
        Source sulfuric = source("gt6modern:sulfuric_acid", 250);
        Source chloroauric = source("gt6modern:chloroauric_acid", 250);
        assertFalse(FluidNozzleTransfer.fill(plastic, liquid, new Target(250)).transferred());
        assertFalse(FluidNozzleTransfer.fill(plastic, acid, new Target(250)).transferred());
        assertFalse(FluidNozzleTransfer.fill(plastic, sulfuric, new Target(250)).transferred());
        assertFalse(FluidNozzleTransfer.fill(stainless, chloroauric, new Target(250)).transferred());
        assertEquals(250, liquid.amount());
        assertEquals(250, acid.amount());
        assertEquals(250, sulfuric.amount());
        assertEquals(250, chloroauric.amount());
        assertTrue(FluidNozzleTransfer.fill(stainless, acid, new Target(250)).transferred());
    }

    @Test
    void transfersSingleIsolatedContainerAndConservesWhenTargetChanges() {
        Source source = source("gt6modern:heliumplasma", 500);
        Target target = new Target(125) {
            @Override public int fill(FluidStack stack, FluidAction action) {
                return action == FluidAction.SIMULATE ? stack.getAmount() : super.fill(stack, action);
            }
        };
        FluidNozzleTransfer.HeldContainerFill result = FluidNozzleTransfer.fill(
            FluidNozzleDefinition.forLegacyId(32747), source, target
        );
        assertTrue(result.transferred());
        assertEquals(125, result.transferredMb());
        assertEquals(1, result.filledContainer().getCount());
        assertEquals(500, source.amount() + target.stored);
        ItemStack returned = result.filledContainer();
        returned.setCount(17);
        assertEquals(1, result.filledContainer().getCount());
    }

    @Test
    void previewBuildsAnIsolatedResultWithoutDrainingTheSource() {
        Source source = source("gt6modern:heliumplasma", 1_000);
        FluidNozzleTransfer.HeldContainerFill preview = FluidNozzleTransfer.previewHeldContainer(
            FluidNozzleDefinition.forLegacyId(32747), source, new ItemStack(Items.BUCKET, 16)
        );
        assertTrue(preview.transferred());
        assertEquals(1_000, source.amount());
        assertEquals(1, preview.filledContainer().getCount());
    }

    @Test
    void targetExceptionRestoresTransactionalSourceExactly() {
        Source source = source("gt6modern:heliumplasma", 500);
        Target target = new Target(500) {
            @Override public int fill(FluidStack stack, FluidAction action) {
                if (action == FluidAction.EXECUTE) throw new IllegalStateException("target changed");
                return stack.getAmount();
            }
        };
        assertThrows(IllegalStateException.class, () -> FluidNozzleTransfer.fill(
            FluidNozzleDefinition.forLegacyId(32747), source, target
        ));
        assertEquals(500, source.amount());
        assertEquals(0, target.stored);
    }

    @Test
    void magicProofIsOnlyMetadataForActualGas() {
        FluidStack gas = stack("gt6modern:heliumplasma", 250);
        assertTrue(FluidNozzleTransfer.isAllowed(FluidNozzleDefinition.forLegacyId(32747), gas));
        assertTrue(FluidNozzleTransfer.isAllowed(FluidNozzleDefinition.forLegacyId(32079), gas));
    }

    private static FluidStack stack(String id, int amount) {
        return new FluidStack(Gt6Fluids.source(FluidId.parse(id)).get(), amount);
    }

    private static Source source(String id, int amount) {
        Source source = new Source(1_000);
        source.fill(stack(id, amount), IFluidHandler.FluidAction.EXECUTE);
        return source;
    }

    private static final class Source implements FluidTapTransactionalSource {
        private final VersionedFluidTank delegate;
        private Source(int capacity) { delegate = new VersionedFluidTank(capacity, () -> { }); }
        int amount() { return delegate.getFluidInTank(0).getAmount(); }
        @Override public void restoreExactly(FluidStack stack) {
            if (delegate.fill(stack, FluidAction.EXECUTE) != stack.getAmount()) {
                throw new IllegalStateException("nozzle source restore invariant");
            }
        }
        @Override public int getTanks() { return delegate.getTanks(); }
        @Override public FluidStack getFluidInTank(int tank) { return delegate.getFluidInTank(tank); }
        @Override public int getTankCapacity(int tank) { return delegate.getTankCapacity(tank); }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return delegate.isFluidValid(tank, stack); }
        @Override public int fill(FluidStack stack, FluidAction action) { return delegate.fill(stack, action); }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) { return delegate.drain(stack, action); }
        @Override public FluidStack drain(int amount, FluidAction action) { return delegate.drain(amount, action); }
    }

    private static class Target implements IFluidHandlerItem {
        private final int executeLimit;
        private int stored;
        private ItemStack container = new ItemStack(Items.GLASS_BOTTLE);
        private Target(int executeLimit) { this.executeLimit = executeLimit; }
        @Override public ItemStack getContainer() { return container.copy(); }
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int tank) { return FluidStack.EMPTY; }
        @Override public int getTankCapacity(int tank) { return executeLimit; }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return true; }
        @Override public int fill(FluidStack stack, FluidAction action) {
            int accepted = Math.max(0, Math.min(executeLimit - stored, stack.getAmount()));
            if (action == FluidAction.EXECUTE) {
                stored += accepted;
                if (accepted > 0) container = new ItemStack(Items.HONEY_BOTTLE);
            }
            return accepted;
        }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) { return FluidStack.EMPTY; }
        @Override public FluidStack drain(int amount, FluidAction action) { return FluidStack.EMPTY; }
    }
}
