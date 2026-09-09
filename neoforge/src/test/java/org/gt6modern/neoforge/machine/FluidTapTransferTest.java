// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Set;
import java.util.stream.Collectors;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.minecraft.world.item.Items;
import org.gt6modern.core.machine.FluidTapDefinition;
import org.gt6modern.core.machine.FluidTapCauldronPlan;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidTags;
import org.gt6modern.neoforge.fluid.Gt6Fluids;
import org.gt6modern.neoforge.fluid.VersionedFluidTank;
import org.junit.jupiter.api.Test;

class FluidTapTransferTest {
    @Test
    void waterFamilyUsesSourceQuarterBucketRatherThanMaterialUnitAmount() {
        TapSource source = tank(500);
        VersionedFluidTank target = new VersionedFluidTank(1_000, () -> { });
        assertEquals(250, FluidTapTransfer.fillTopOpenTarget(FluidTapDefinition.forLegacyId(32732), source, target));
        assertEquals(250, source.getFluidInTank(0).getAmount());
        assertEquals(250, target.getFluidInTank(0).getAmount());
    }

    @Test
    void unboundConstructionFoamUsesQuarterBucketNotItsCatalogContainerAmount() {
        TapSource source = source("gt6modern:cfoam_black", 500);
        VersionedFluidTank target = new VersionedFluidTank(1_000, () -> { });
        // Source FluidTap110–114 uses FLUID_MAP material bindings, not any catalog row.
        assertEquals(250, FluidTapTransfer.fillTopOpenTarget(FluidTapDefinition.forLegacyId(32732), source, target));
        assertEquals(250, source.getFluidInTank(0).getAmount());
        assertEquals(250, target.getFluidInTank(0).getAmount());
    }

    @Test
    void lavaRetainsItsSourceFullBucketCap() {
        // BASE VersionedFluidTank maps only water/catalog fluids, not vanilla lava.
        // Use the real platform tank here to test the tap's existing lava branch itself.
        TapSource source = new TapSource(new net.neoforged.neoforge.fluids.capability.templates.FluidTank(2_000));
        assertEquals(1_500, source.fill(new FluidStack(net.minecraft.world.level.material.Fluids.LAVA, 1_500),
            IFluidHandler.FluidAction.EXECUTE));
        var target = new net.neoforged.neoforge.fluids.capability.templates.FluidTank(2_000);
        assertEquals(1_000, FluidTapTransfer.fillTopOpenTarget(FluidTapDefinition.forLegacyId(32732), source, target));
        assertEquals(500, source.getFluidInTank(0).getAmount());
        assertEquals(1_000, target.getFluidInTank(0).getAmount());
    }

    @Test
    void fillUsesLegacyMaterialUnitCapAndConservesAnExecutionShortfall() {
        TapSource source = tank(500);
        ShortTarget target = new ShortTarget(75);

        assertEquals(75, FluidTapTransfer.fillTopOpenTarget(
            FluidTapDefinition.forLegacyId(32732), source, target
        ));
        assertEquals(425, source.getFluidInTank(0).getAmount());
        assertEquals(75, target.stored);
    }

    @Test
    void nonAcidproofTapRefusesTheLegacyAcidNameWithoutDraining() {
        TapSource source = new TapSource(1_000);
        source.fill(new FluidStack(
            Gt6Fluids.source(FluidId.parse("gt6modern:sulfuric_acid")).get(), 500
        ), IFluidHandler.FluidAction.EXECUTE);
        ShortTarget target = new ShortTarget(500);

        assertEquals(0, FluidTapTransfer.fillTopOpenTarget(
            FluidTapDefinition.forLegacyId(32728), source, target
        ));
        assertEquals(500, source.getFluidInTank(0).getAmount());
        assertEquals(0, target.stored);
    }

    @Test
    void nonAcidproofTapAlsoRefusesCatalogDerivedAcidOutsideTheInitialNameSet() {
        TapSource source = new TapSource(1_000);
        source.fill(new FluidStack(
            Gt6Fluids.source(FluidId.parse("gt6modern:chloroauric_acid")).get(), 500
        ), IFluidHandler.FluidAction.EXECUTE);
        ShortTarget target = new ShortTarget(500);

        assertEquals(0, FluidTapTransfer.fillTopOpenTarget(
            FluidTapDefinition.forLegacyId(32728), source, target
        ));
        assertEquals(500, source.getFluidInTank(0).getAmount());
    }

    @Test
    void voidingBypassesEligibilityAndCauldronPlanUsesTheExactLegacyWaterSet() {
        TapSource source = tank(500);
        assertEquals(500, FluidTapTransfer.voidAll(source));
        assertEquals(0, source.getFluidInTank(0).getAmount());

        assertEquals(new FluidTapCauldronPlan(667, 3), FluidTapTransfer.cauldronPlan(
            FluidTapDefinition.forLegacyId(32728), new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 667), 1
        ).orElseThrow());
        assertEquals(new FluidTapCauldronPlan(1_000, 3), FluidTapTransfer.cauldronPlan(
            FluidTapDefinition.forLegacyId(32728), new FluidStack(Gt6Fluids.DISTILLED_WATER.get(), 1_000), 0
        ).orElseThrow());

        Set<String> expectedCatalogWater = Set.of(
            "gt6modern:distilled_water",
            "gt6modern:ice",
            "gt6modern:potion_mineralwater",
            "gt6modern:riverwater",
            "gt6modern:spectral_dew",
            "gt6modern:watergeothermal"
        );
        Set<String> actualCatalogWater = Gt6Fluids.catalog().entries().stream()
            .filter(entry -> entry.definition().hasTag(FluidTags.WATER))
            .map(entry -> entry.id().toString())
            .collect(Collectors.toUnmodifiableSet());
        assertEquals(expectedCatalogWater, actualCatalogWater);
        for (String id : expectedCatalogWater) {
            FluidStack water = new FluidStack(Gt6Fluids.source(FluidId.parse(id)).get(), 1_000);
            assertTrue(FluidTapTransfer.isLegacyWater(water), id);
            assertTrue(FluidTapTransfer.cauldronPlan(
                FluidTapDefinition.forLegacyId(32728), water, 0
            ).isPresent(), id);
        }
        assertTrue(FluidTapTransfer.cauldronPlan(
            FluidTapDefinition.forLegacyId(32728),
            new FluidStack(Gt6Fluids.source(FluidId.parse("gt6modern:cryotheum")).get(), 1_000), 0
        ).isEmpty());
    }

    @Test
    void unsupportedStandardSourceIsRejectedBeforeAnyDrain() {
        VersionedFluidTank source = new VersionedFluidTank(1_000, () -> { });
        source.fill(new FluidStack(Gt6Fluids.DISTILLED_WATER.get(), 100), IFluidHandler.FluidAction.EXECUTE);
        assertEquals(0, FluidTapTransfer.fillTopOpenTarget(
            FluidTapDefinition.forLegacyId(32732), source, new ShortTarget(100)
        ));
        assertEquals(100, source.getFluidInTank(0).getAmount());
    }

    @Test
    void changingTargetShortfallRollsBackExactlyAndConservesTotal() {
        TapSource source = tank(500);
        ChangingTarget target = new ChangingTarget(75);
        assertEquals(75, FluidTapTransfer.fillTopOpenTarget(
            FluidTapDefinition.forLegacyId(32732), source, target
        ));
        assertEquals(500, source.getFluidInTank(0).getAmount() + target.stored);
    }

    @Test
    void heldEmptyBucketUsesOneItemCopyAndDrainsExactlyItsFilledAmount() {
        TapSource source = new TapSource(1_000);
        source.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1_000), IFluidHandler.FluidAction.EXECUTE);

        var result = FluidTapTransfer.fillHeldContainer(
            FluidTapDefinition.forLegacyId(32728), source, new net.minecraft.world.item.ItemStack(Items.BUCKET, 16)
        );
        assertTrue(result.transferred());
        assertEquals(1_000, result.transferredMb());
        assertTrue(result.filledContainer().is(Items.WATER_BUCKET));
        assertEquals(1, result.filledContainer().getCount());
        assertEquals(0, source.getFluidInTank(0).getAmount());
    }

    @Test
    void heldContainerPreviewProducesTheResultWithoutDrainingTheSource() {
        TapSource source = new TapSource(1_000);
        source.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1_000),
            IFluidHandler.FluidAction.EXECUTE);

        var preview = FluidTapTransfer.previewHeldContainer(
            FluidTapDefinition.forLegacyId(32728), source,
            new net.minecraft.world.item.ItemStack(Items.BUCKET, 16)
        );
        assertTrue(preview.transferred());
        assertEquals(1_000, preview.transferredMb());
        assertTrue(preview.filledContainer().is(Items.WATER_BUCKET));
        assertEquals(1_000, source.getFluidInTank(0).getAmount());
    }

    @Test
    void magicCryotheumIsAcceptedButCatalogGasAndBothPlasmasAreNotDrained() {
        for (int tapId : new int[] {32728, 32732}) {
            TapSource cryotheum = source("gt6modern:cryotheum", 100);
            assertEquals(100, FluidTapTransfer.fillTopOpenTarget(
                FluidTapDefinition.forLegacyId(tapId), cryotheum, new ShortTarget(100)
            ));
        }
        for (String id : new String[] {
            "gt6modern:carbon_trioxide", "gt6modern:heliumplasma", "gt6modern:nitrogenplasma"
        }) {
            TapSource source = source(id, 100);
            assertEquals(0, FluidTapTransfer.fillTopOpenTarget(
                FluidTapDefinition.forLegacyId(32732), source, new ShortTarget(100)
            ));
            assertEquals(100, source.getFluidInTank(0).getAmount());
        }
    }

    @Test
    void voidingActualGasAndAcidPrecedesTheEligibilityFilters() {
        TapSource gas = source("gt6modern:carbon_trioxide", 100);
        TapSource acid = source("gt6modern:sulfuric_acid", 100);
        assertEquals(100, FluidTapTransfer.voidAll(gas));
        assertEquals(100, FluidTapTransfer.voidAll(acid));
        assertTrue(gas.getFluidInTank(0).isEmpty());
        assertTrue(acid.getFluidInTank(0).isEmpty());
    }

    @Test
    void targetExecuteExceptionRestoresTheGuaranteedTransactionalSource() {
        TapSource source = tank(500);
        IFluidHandler target = new ShortTarget(500) {
            @Override public int fill(FluidStack stack, FluidAction action) {
                if (action == FluidAction.EXECUTE) throw new IllegalStateException("target changed");
                return stack.getAmount();
            }
        };
        assertThrows(IllegalStateException.class, () -> FluidTapTransfer.fillTopOpenTarget(
            FluidTapDefinition.forLegacyId(32732), source, target
        ));
        assertEquals(500, source.getFluidInTank(0).getAmount());
    }

    private static TapSource source(String fluidId, int amount) {
        TapSource source = new TapSource(1_000);
        source.fill(new FluidStack(Gt6Fluids.source(FluidId.parse(fluidId)).get(), amount), IFluidHandler.FluidAction.EXECUTE);
        return source;
    }

    private static TapSource tank(int amount) {
        TapSource tank = new TapSource(1_000);
        tank.fill(new FluidStack(Gt6Fluids.DISTILLED_WATER.get(), amount), IFluidHandler.FluidAction.EXECUTE);
        return tank;
    }

    private static class ShortTarget implements IFluidHandler {
        private final int executeLimit;
        protected int stored;

        private ShortTarget(int executeLimit) {
            this.executeLimit = executeLimit;
        }

        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int tank) { return FluidStack.EMPTY; }
        @Override public int getTankCapacity(int tank) { return 1_000; }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return true; }
        @Override public int fill(FluidStack stack, FluidAction action) {
            int accepted = Math.min(executeLimit - stored, stack.getAmount());
            if (action == FluidAction.EXECUTE) stored += accepted;
            return Math.max(0, accepted);
        }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) { return FluidStack.EMPTY; }
        @Override public FluidStack drain(int maxDrain, FluidAction action) { return FluidStack.EMPTY; }
    }

    private static final class ChangingTarget extends ShortTarget {
        private ChangingTarget(int executeLimit) {
            super(executeLimit);
        }

        @Override public int fill(FluidStack stack, FluidAction action) {
            if (action == FluidAction.SIMULATE) return stack.getAmount();
            return super.fill(stack, action);
        }
    }

    private static final class TapSource implements FluidTapTransactionalSource {
        private final IFluidHandler delegate;
        private TapSource(int capacity) { delegate = new VersionedFluidTank(capacity, () -> { }); }
        private TapSource(IFluidHandler delegate) { this.delegate = delegate; }
        @Override public void restoreExactly(FluidStack stack) {
            int restored = delegate.fill(stack, FluidAction.EXECUTE);
            if (restored != stack.getAmount()) throw new IllegalStateException("test source restore invariant");
        }
        @Override public int getTanks() { return delegate.getTanks(); }
        @Override public FluidStack getFluidInTank(int tank) { return delegate.getFluidInTank(tank); }
        @Override public int getTankCapacity(int tank) { return delegate.getTankCapacity(tank); }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return delegate.isFluidValid(tank, stack); }
        @Override public int fill(FluidStack stack, FluidAction action) { return delegate.fill(stack, action); }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) { return delegate.drain(stack, action); }
        @Override public FluidStack drain(int amount, FluidAction action) { return delegate.drain(amount, action); }
    }
}
