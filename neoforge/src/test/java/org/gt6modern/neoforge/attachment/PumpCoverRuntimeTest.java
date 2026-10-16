// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.attachment;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.gt6modern.neoforge.machine.CatalogFluidStorageBlockEntity;
import org.gt6modern.neoforge.registration.Gt6Blocks;
import org.junit.jupiter.api.Test;

/** Transfer algorithm tests use an actual Barrel session; destination faults are explicit test doubles. */
class PumpCoverRuntimeTest {
    static CatalogFluidStorageBlockEntity drum(int amount) {
        var id = ResourceLocation.parse("gt6modern:machine/fluid_tank/32067");
        var block = Gt6Blocks.machineBlocks().get(id).get();
        var drum = new CatalogFluidStorageBlockEntity(BlockPos.ZERO, block.defaultBlockState());
        assertEquals(amount, drum.fluidHandler(Direction.NORTH).fill(new FluidStack(Fluids.WATER, amount), IFluidHandler.FluidAction.EXECUTE));
        return drum;
    }
    @Test void everyLiteralTierHonorsFullBudgetUsingActualTenBillionMbDrum() {
        for (int limit : new int[]{250,1000,4000,16000,64000,256000,1024000,4096000,16384000,65536000}) {
            var host = drum(limit + 1);
            var target = new FluidTank(Integer.MAX_VALUE);
            try (var source = host.openFluidTapSource(Direction.NORTH)) {
                assertEquals(limit, PumpCoverRuntime.move(source, target, limit));
                assertEquals(1, source.getFluidInTank(0).getAmount());
            }
            assertEquals(limit, target.getFluidAmount());
        }
    }
    @Test void executionShortfallRestoresActualBarrelAndStopsAtFirstZero() {
        var host = drum(1000);
        var target = new FluidTank(1000) {
            int executions;
            @Override public int fill(FluidStack stack, FluidAction action) {
                if (action.simulate()) return stack.getAmount();
                executions++;
                return executions == 1 ? super.fill(stack.copyWithAmount(73), action) : 0;
            }
        };
        try (var source = host.openFluidTapSource(Direction.NORTH)) {
            assertEquals(73, PumpCoverRuntime.move(source, target, 500));
            assertEquals(927, source.getFluidInTank(0).getAmount());
        }
        assertEquals(1000, host.fluidHandler(Direction.NORTH).getFluidInTank(0).getAmount() + target.getFluidAmount());
    }
    @Test void rejectionAndExecutionBeforeCommitExceptionLoseNothing() {
        var host = drum(1000);
        var rejecting = new FluidTank(1000, stack -> false);
        try (var source = host.openFluidTapSource(Direction.NORTH)) {
            assertEquals(0, PumpCoverRuntime.move(source, rejecting, 1000));
            assertEquals(1000, source.getFluidInTank(0).getAmount());
            var throwing = new FluidTank(1000) {
                @Override public int fill(FluidStack stack, FluidAction action) {
                    if (action.execute()) throw new IllegalStateException("before committing");
                    return stack.getAmount();
                }
            };
            assertThrows(IllegalStateException.class, () -> PumpCoverRuntime.move(source, throwing, 500));
            assertEquals(1000, source.getFluidInTank(0).getAmount());
        }
        try (var reopened = host.openFluidTapSource(Direction.NORTH)) { assertNotNull(reopened); }
    }
    @Test void reverseViewOnlyReturnsThisDebitAndRejectsWrongComponentsRepeatedOrClosedRestores() {
        var host = drum(1000);
        try (var source = host.openFluidTapSource(Direction.NORTH)) {
            var view = new PumpCoverRuntime.ReturnView(source);
            assertEquals(0, view.fill(new FluidStack(Fluids.WATER, 1), IFluidHandler.FluidAction.EXECUTE));
            var simulated = view.drain(300, IFluidHandler.FluidAction.SIMULATE);
            assertEquals(1000, source.getFluidInTank(0).getAmount());
            var debit = view.drain(simulated, IFluidHandler.FluidAction.EXECUTE);
            var named = debit.copy(); named.set(DataComponents.CUSTOM_NAME, Component.literal("other"));
            assertEquals(0, view.fill(named, IFluidHandler.FluidAction.EXECUTE));
            assertEquals(0, view.fill(debit.copyWithAmount(301), IFluidHandler.FluidAction.EXECUTE));
            assertEquals(300, view.fill(debit, IFluidHandler.FluidAction.SIMULATE));
            assertEquals(700, source.getFluidInTank(0).getAmount());
            assertEquals(300, view.fill(debit, IFluidHandler.FluidAction.EXECUTE));
            assertEquals(0, view.fill(debit, IFluidHandler.FluidAction.EXECUTE));
            assertEquals(1000, source.getFluidInTank(0).getAmount());
            view.close();
            assertThrows(IllegalStateException.class, () -> view.fill(debit, IFluidHandler.FluidAction.EXECUTE));
        }
    }
    @Test void zeroNegativeAndEmptyAreNoOpsAndBarrelComponentsReachDestination() {
        var host = drum(0);
        var stack = new FluidStack(Fluids.WATER, 100);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Pump components"));
        host.fluidHandler(Direction.NORTH).fill(stack, IFluidHandler.FluidAction.EXECUTE);
        var target = new FluidTank(1000);
        try (var source = host.openFluidTapSource(Direction.NORTH)) {
            assertEquals(0, PumpCoverRuntime.move(source, target, 0));
            assertEquals(0, PumpCoverRuntime.move(source, target, -1));
            assertEquals(100, PumpCoverRuntime.move(source, target, 250));
            assertEquals(0, PumpCoverRuntime.move(source, target, 250));
        }
        assertTrue(FluidStack.isSameFluidSameComponents(stack, target.getFluid()));
    }
}
