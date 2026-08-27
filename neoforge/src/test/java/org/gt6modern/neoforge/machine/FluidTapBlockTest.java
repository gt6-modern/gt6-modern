// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.FluidTapCauldronPlan;
import org.gt6modern.neoforge.fluid.VersionedFluidTank;
import org.junit.jupiter.api.Test;

class FluidTapBlockTest {
    @Test
    void placementFacesTheClickedHostAndPresentsTheOppositeSideBackToIt() {
        assertEquals(Direction.WEST, FluidTapBlock.facingTowardHost(Direction.EAST));
        assertEquals(Direction.EAST, FluidTapBlock.sidePresentedToHost(Direction.WEST));
        assertEquals(Direction.EAST, FluidTapBlock.facingTowardHost(Direction.WEST));
        assertEquals(Direction.WEST, FluidTapBlock.sidePresentedToHost(Direction.EAST));
        assertEquals(null, FluidTapBlock.facingTowardHost(Direction.UP));
        assertEquals(null, FluidTapBlock.facingTowardHost(Direction.DOWN));
    }

    @Test
    void failedCauldronWorldUpdateRestoresTheExactSourceDrain() {
        TapSource source = waterSource(1_000);
        FakeCauldron world = new FakeCauldron(Blocks.CAULDRON.defaultBlockState(), false, false);

        assertFalse(FluidTapBlock.transferToCauldron(
            source,
            source.getFluidInTank(0),
            new FluidTapCauldronPlan(1_000, 3),
            world.current(),
            world
        ));
        assertEquals(1_000, source.getFluidInTank(0).getAmount());
        assertTrue(world.current().is(Blocks.CAULDRON));
    }

    @Test
    void throwingWorldUpdateThatMutatedFirstCompensatesBothSides() {
        TapSource source = waterSource(667);
        BlockState before = Blocks.WATER_CAULDRON.defaultBlockState()
            .setValue(LayeredCauldronBlock.LEVEL, 1);
        FakeCauldron world = new FakeCauldron(before, true, true);

        assertThrows(IllegalStateException.class, () -> FluidTapBlock.transferToCauldron(
            source,
            source.getFluidInTank(0),
            new FluidTapCauldronPlan(667, 3),
            before,
            world
        ));
        assertEquals(667, source.getFluidInTank(0).getAmount());
        assertEquals(before, world.current());
    }

    @Test
    void successfulCauldronTransactionCommitsWorldAndFluidTogether() {
        TapSource source = waterSource(334);
        BlockState before = Blocks.WATER_CAULDRON.defaultBlockState()
            .setValue(LayeredCauldronBlock.LEVEL, 2);
        FakeCauldron world = new FakeCauldron(before, true, false);

        assertTrue(FluidTapBlock.transferToCauldron(
            source,
            source.getFluidInTank(0),
            new FluidTapCauldronPlan(334, 3),
            before,
            world
        ));
        assertTrue(source.getFluidInTank(0).isEmpty());
        assertEquals(3, world.current().getValue(LayeredCauldronBlock.LEVEL));
    }

    private static TapSource waterSource(int amount) {
        TapSource source = new TapSource();
        source.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, amount),
            IFluidHandler.FluidAction.EXECUTE);
        return source;
    }

    private static final class FakeCauldron implements FluidTapBlock.CauldronWorldAccess {
        private BlockState state;
        private final boolean accepts;
        private boolean throwAfterFirstMutation;

        private FakeCauldron(BlockState state, boolean accepts, boolean throwAfterFirstMutation) {
            this.state = state;
            this.accepts = accepts;
            this.throwAfterFirstMutation = throwAfterFirstMutation;
        }

        @Override public BlockState current() { return state; }
        @Override public boolean set(BlockState next) {
            if (!accepts) return false;
            state = next;
            if (throwAfterFirstMutation) {
                throwAfterFirstMutation = false;
                throw new IllegalStateException("synthetic world failure");
            }
            return true;
        }
    }

    private static final class TapSource implements FluidTapTransactionalSource {
        private final VersionedFluidTank tank = new VersionedFluidTank(1_000, () -> { });
        @Override public void restoreExactly(FluidStack stack) {
            int restored = tank.fill(stack, FluidAction.EXECUTE);
            if (restored != stack.getAmount()) throw new IllegalStateException("restore invariant");
        }
        @Override public int getTanks() { return tank.getTanks(); }
        @Override public FluidStack getFluidInTank(int index) { return tank.getFluidInTank(index); }
        @Override public int getTankCapacity(int index) { return tank.getTankCapacity(index); }
        @Override public boolean isFluidValid(int index, FluidStack stack) { return tank.isFluidValid(index, stack); }
        @Override public int fill(FluidStack stack, FluidAction action) { return tank.fill(stack, action); }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) { return tank.drain(stack, action); }
        @Override public FluidStack drain(int maximum, FluidAction action) { return tank.drain(maximum, action); }
    }
}
