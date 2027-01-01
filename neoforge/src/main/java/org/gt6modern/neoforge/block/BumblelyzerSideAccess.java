// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.block;

import java.util.function.BiPredicate;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Legacy Bumblelyzer side table (pinned legacy 3703e403, Loader_MultiTileEntities.java:1608-1612
 * and MultiTileEntityBasicMachine ACCESSIBLE / canInsertItem2 / canExtractItem2):
 * {@code NBT_INV_SIDE_IN = SBIT_U|SBIT_L}, {@code NBT_INV_SIDE_OUT = SBIT_R|SBIT_D},
 * {@code NBT_TANK_SIDE_IN = SBIT_U|SBIT_D}, {@code NBT_ENERGY_ACCEPTED_SIDES = SBIT_B}.
 * The legacy side names are machine-relative (SIDE_LEFT/SIDE_RIGHT/SIDE_BACK):
 * LEFT = {@code facing.getClockWise()}, RIGHT = {@code facing.getCounterClockWise()},
 * BACK = {@code facing.getOpposite()}; UP and DOWN are fixed.
 * {@code NBT_PARALLEL = 64} is modelled by {@link BumblelyzerBlockEntity}/
 * {@code BumblelyzerRuntime} as a voltage- and resource-capped batch per run.
 * The item gate mirrors the GUI placement predicates (bee in slot 0, tiny paper plate in
 * slot 1); the legacy {@code canInsertItem2} duplicate-slot and {@code mMode} branches are
 * not modelled.
 */
final class BumblelyzerSideAccess {

    private BumblelyzerSideAccess() {
    }

    static boolean isItemInputSide(Direction facing, Direction side) {
        return side == Direction.UP || side == facing.getClockWise();
    }

    static boolean isItemOutputSide(Direction facing, Direction side) {
        return side == Direction.DOWN || side == facing.getCounterClockWise();
    }

    static boolean isTankInputSide(Direction side) {
        return side == Direction.UP || side == Direction.DOWN;
    }

    static boolean isEnergyInputSide(Direction facing, Direction side) {
        return side == facing.getOpposite();
    }

    /**
     * Input slots (bee, plate): insert-only; legacy canExtractItem2 refuses input slots, and
     * the legacy canInsertItem2 slot identity gate is supplied by {@code accepts}.
     */
    static IItemHandler inputView(ItemStackHandler inventory, int inputSlots,
        BiPredicate<Integer, ItemStack> accepts) {
        return new InputView(inventory, inputSlots, accepts);
    }

    /** Output slot: extract-only; legacy canInsertItem2 refuses slots at or past the input count. */
    static IItemHandler outputView(ItemStackHandler inventory, int outputSlot) {
        return new OutputView(inventory, outputSlot);
    }

    /** Input tank: fillable but never drainable (legacy input tanks are not in mTanksOutput). */
    static IFluidHandler fillOnly(IFluidHandler tank) {
        return new FillOnly(tank);
    }

    private record InputView(ItemStackHandler inventory, int inputSlots,
        BiPredicate<Integer, ItemStack> accepts) implements IItemHandler {
        @Override public int getSlots() {
            return inputSlots;
        }

        @Override public ItemStack getStackInSlot(int slot) {
            return inventory.getStackInSlot(checkSlot(slot));
        }

        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            int target = checkSlot(slot);
            if (stack.isEmpty() || !accepts.test(target, stack)) return stack;
            return inventory.insertItem(target, stack, simulate);
        }

        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            checkSlot(slot);
            return ItemStack.EMPTY;
        }

        @Override public int getSlotLimit(int slot) {
            return inventory.getSlotLimit(checkSlot(slot));
        }

        @Override public boolean isItemValid(int slot, ItemStack stack) {
            return accepts.test(checkSlot(slot), stack);
        }

        private int checkSlot(int slot) {
            if (slot < 0 || slot >= inputSlots) {
                throw new IndexOutOfBoundsException("input view slot " + slot);
            }
            return slot;
        }
    }

    private record OutputView(ItemStackHandler inventory, int outputSlot) implements IItemHandler {
        @Override public int getSlots() {
            return 1;
        }

        @Override public ItemStack getStackInSlot(int slot) {
            checkSlot(slot);
            return inventory.getStackInSlot(outputSlot);
        }

        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            checkSlot(slot);
            return stack;
        }

        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            checkSlot(slot);
            return inventory.extractItem(outputSlot, amount, simulate);
        }

        @Override public int getSlotLimit(int slot) {
            checkSlot(slot);
            return inventory.getSlotLimit(outputSlot);
        }

        @Override public boolean isItemValid(int slot, ItemStack stack) {
            checkSlot(slot);
            return false;
        }

        private void checkSlot(int slot) {
            if (slot != 0) throw new IndexOutOfBoundsException("output view slot " + slot);
        }
    }

    private record FillOnly(IFluidHandler tank) implements IFluidHandler {
        @Override public int getTanks() {
            return tank.getTanks();
        }

        @Override public FluidStack getFluidInTank(int tankIndex) {
            return tank.getFluidInTank(tankIndex);
        }

        @Override public int getTankCapacity(int tankIndex) {
            return tank.getTankCapacity(tankIndex);
        }

        @Override public boolean isFluidValid(int tankIndex, FluidStack stack) {
            return tank.isFluidValid(tankIndex, stack);
        }

        @Override public int fill(FluidStack resource, FluidAction action) {
            return tank.fill(resource, action);
        }

        @Override public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    }
}
