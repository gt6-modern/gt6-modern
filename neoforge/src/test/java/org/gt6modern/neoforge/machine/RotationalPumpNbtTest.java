// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.RotationalPumpSnapshot;
import org.gt6modern.core.machine.RotationalPumpTier;
import org.junit.jupiter.api.Test;

class RotationalPumpNbtTest {
    @Test
    void roundTripsPauseActivityTierEnergyAndRescan() {
        RotationalPumpSnapshot snapshot = new RotationalPumpSnapshot(1, RotationalPumpTier.HUGE, 8192, true, false, 3007);
        RotationalPumpSnapshot restored = RotationalPumpNbt.read(RotationalPumpNbt.write(snapshot), RotationalPumpTier.HUGE);
        assertEquals(snapshot.tier(), restored.tier());
        assertEquals(snapshot.storedRu(), restored.storedRu());
        assertTrue(restored.stopped());
        assertEquals(0, restored.nextRescanTick(), "legacy mNextCheck is not persisted");
    }

    @Test
    void rejectsIncompleteOrForgedTierPayload() {
        assertThrows(IllegalArgumentException.class, () -> RotationalPumpNbt.read(new CompoundTag(), RotationalPumpTier.SMALL));
        CompoundTag tag = RotationalPumpNbt.write(new RotationalPumpSnapshot(1, RotationalPumpTier.SMALL, 0, false, false, 0));
        tag.putInt("tier_legacy_id", 99999);
        assertThrows(IllegalArgumentException.class, () -> RotationalPumpNbt.read(tag, RotationalPumpTier.SMALL));
    }

    @Test
    void rejectsAValidButWrongVariantTier() {
        CompoundTag tag = RotationalPumpNbt.write(new RotationalPumpSnapshot(1, RotationalPumpTier.HUGE, 8192, false, true, 0));
        assertThrows(IllegalArgumentException.class, () -> RotationalPumpNbt.read(tag, RotationalPumpTier.SMALL));
    }

    @Test
    void waterloggedSolidIsNotATargetAndPartialExecuteIsRolledBack() {
        assertFalse(RotationalPumpSourceAdapter.isStandaloneFluidBlock(
            Blocks.OAK_STAIRS.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true)
        ));
        PartialHandler handler = new PartialHandler();
        assertFalse(RotationalPumpSourceAdapter.executeFillFullyOrRollback(handler, new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000)));
        assertEquals(0, handler.stored);
    }

    private static final class PartialHandler implements IFluidHandler {
        private int stored;
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int tank) { return FluidStack.EMPTY; }
        @Override public int getTankCapacity(int tank) { return 1000; }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return true; }
        @Override public int fill(FluidStack stack, FluidAction action) {
            int accepted = action == FluidAction.SIMULATE ? stack.getAmount() : Math.min(400, stack.getAmount());
            if (action == FluidAction.EXECUTE) stored += accepted;
            return accepted;
        }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) {
            int amount = Math.min(stored, stack.getAmount()); if (action == FluidAction.EXECUTE) stored -= amount;
            return amount == 0 ? FluidStack.EMPTY : stack.copyWithAmount(amount);
        }
        @Override public FluidStack drain(int amount, FluidAction action) { return FluidStack.EMPTY; }
    }
}
