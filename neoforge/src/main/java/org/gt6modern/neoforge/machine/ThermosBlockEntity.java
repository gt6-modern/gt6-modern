// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.gt6modern.core.machine.ThermosSnapshot;
import org.gt6modern.core.machine.ThermosState;
import org.gt6modern.neoforge.registration.Gt6BlockEntities;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/**
 * The Thermos has no generic capability. Its two legacy attachment routes share a
 * short-lived epoch so a cached tap cannot mutate a concurrently opened funnel transaction.
 */
public final class ThermosBlockEntity extends BlockEntity implements FluidTapFillableHost, FluidFunnelHost {
    private static final String DATA = "gt6modern_thermos";
    private static final String ID = "machine_id";
    private final ThermosState state = new ThermosState();
    private final ThermosFluidTank tank = new ThermosFluidTank(state, this::setChanged);
    private long epoch;
    private boolean funnelOpen;

    public ThermosBlockEntity(BlockPos pos, BlockState state) {
        super(Gt6BlockEntities.THERMOS.get(), pos, state);
    }

    public ThermosState state() { return state; }

    @Override
    public IFluidHandler fluidTapTarget(Direction side) {
        if (side != Direction.UP || funnelOpen) return null;
        long issued = ++epoch;
        return new GuardedTap(issued);
    }

    @Override
    public FluidFunnelTransactionalTarget openFluidFunnelTarget(Direction side) {
        if (side != Direction.UP || funnelOpen) return null;
        funnelOpen = true;
        return new Session(++epoch, state.snapshot(), tank.portable());
    }

    public void loadFromItem(ItemStack stack) {
        invalidateAttachments();
        try {
            if (!ThermosItemFluidHandler.isValidPlacementState(stack)) return;
            tank.loadPortable(stack.getOrDefault(
                Gt6DataComponents.PORTABLE_FLUID_CONTENT.get(), SimpleFluidContent.EMPTY
            ).copy());
        } catch (RuntimeException ignored) { }
    }

    public void writeToItem(ItemStack stack) { ThermosItemFluidHandler.writePortable(stack, tank.portable()); }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag data = tank.save(registries);
        data.putString(ID, ThermosState.MACHINE_ID.toString());
        tag.put(DATA, data);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        invalidateAttachments();
        try {
            CompoundTag data = tag.getCompound(DATA);
            if (!ThermosState.MACHINE_ID.toString().equals(data.getString(ID))) {
                throw new IllegalArgumentException("Wrong thermos machine id");
            }
            tank.load(data, registries);
        } catch (RuntimeException ignored) { }
    }

    private void invalidateAttachments() { funnelOpen = false; ++epoch; }
    private boolean tapIsCurrent(long issued) { return !funnelOpen && epoch == issued; }

    private final class GuardedTap implements IFluidHandler {
        private final long issued;
        private GuardedTap(long issued) { this.issued = issued; }
        private boolean current() { return tapIsCurrent(issued); }
        @Override public int getTanks() { return current() ? tank.getTanks() : 0; }
        @Override public FluidStack getFluidInTank(int index) { return current() ? tank.getFluidInTank(index) : FluidStack.EMPTY; }
        @Override public int getTankCapacity(int index) { return current() ? tank.getTankCapacity(index) : 0; }
        @Override public boolean isFluidValid(int index, FluidStack stack) { return current() && tank.isFluidValid(index, stack); }
        @Override public int fill(FluidStack stack, FluidAction action) { return current() ? tank.fill(stack, action) : 0; }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) { return current() ? tank.drain(stack, action) : FluidStack.EMPTY; }
        @Override public FluidStack drain(int amount, FluidAction action) { return current() ? tank.drain(amount, action) : FluidStack.EMPTY; }
    }

    private final class Session implements FluidFunnelTransactionalTarget {
        private final long openedEpoch;
        private final ThermosSnapshot opening;
        private final FluidStack openingPlatform;
        private FluidStack committed = FluidStack.EMPTY;
        private boolean closed;

        private Session(long openedEpoch, ThermosSnapshot opening, FluidStack openingPlatform) {
            this.openedEpoch = openedEpoch;
            this.opening = opening;
            this.openingPlatform = openingPlatform.copy();
        }

        private void requireCurrent() {
            if (closed || !funnelOpen || epoch != openedEpoch) {
                throw new IllegalStateException("Stale thermos funnel session");
            }
        }

        @Override
        public int fill(FluidStack stack, boolean simulate) {
            requireCurrent();
            int accepted = tank.fill(stack, simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE);
            if (!simulate && accepted > 0) {
                FluidStack delta = stack.copyWithAmount(accepted);
                if (committed.isEmpty()) committed = delta;
                else if (FluidStack.isSameFluidSameComponents(committed, delta)) committed.grow(accepted);
                else throw new IllegalStateException("Thermos funnel changed fluid identity");
            }
            return accepted;
        }

        @Override
        public FluidStack removeExactly(FluidStack expected) {
            requireCurrent();
            if (committed.isEmpty()
                || !FluidStack.isSameFluidSameComponents(committed, expected)
                || committed.getAmount() != expected.getAmount()) return FluidStack.EMPTY;
            FluidStack now = tank.portable();
            int requiredAmount = openingPlatform.getAmount() + committed.getAmount();
            if (!FluidStack.isSameFluidSameComponents(now, committed) || now.getAmount() != requiredAmount) {
                return FluidStack.EMPTY;
            }
            state.restore(opening);
            tank.loadPortable(openingPlatform);
            committed = FluidStack.EMPTY;
            setChanged();
            return expected.copy();
        }

        @Override
        public void close() {
            if (!closed) {
                closed = true;
                if (funnelOpen && epoch == openedEpoch) {
                    funnelOpen = false;
                    ++epoch;
                }
            }
        }
    }
}
