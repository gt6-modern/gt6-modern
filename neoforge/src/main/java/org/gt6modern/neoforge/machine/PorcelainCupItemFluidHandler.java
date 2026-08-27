// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.gt6modern.core.machine.PorcelainCupState;

/**
 * Portable 32739 cup adapter. It owns only a namespaced child in {@code CUSTOM_DATA}, preserving
 * every unrelated item component during item-to-block and block-to-item state transfer.
 * Registration of the eventual shared portable-fluid component/capability is intentionally owned
 * by the controller; this adapter is its lossless, independently testable implementation seam.
 */
public final class PorcelainCupItemFluidHandler implements IFluidHandlerItem {
    static final String DATA_KEY = "gt6modern_porcelain_cup";
    private final ItemStack container;
    private final PorcelainCupState state = new PorcelainCupState();
    private final PorcelainCupFluidTank tank;

    public PorcelainCupItemFluidHandler(ItemStack container) {
        if (container == null || container.isEmpty() || container.getCount() != 1) {
            throw new IllegalArgumentException("A portable porcelain cup must be one non-empty stack");
        }
        this.container = container;
        this.tank = new PorcelainCupFluidTank(state, PorcelainCupFluidPolicy::allows, this::save);
        load();
    }

    @Override public ItemStack getContainer() { return container; }
    @Override public int getTanks() { return tank.getTanks(); }
    @Override public FluidStack getFluidInTank(int index) { return tank.getFluidInTank(index); }
    @Override public int getTankCapacity(int index) { return tank.getTankCapacity(index); }
    @Override public boolean isFluidValid(int index, FluidStack stack) { return tank.isFluidValid(index, stack); }
    @Override public int fill(FluidStack stack, FluidAction action) { return tank.fill(stack, action); }
    @Override public FluidStack drain(FluidStack stack, FluidAction action) { return tank.drain(stack, action); }
    @Override public FluidStack drain(int amount, FluidAction action) { return tank.drain(amount, action); }

    private void load() {
        CustomData data = container.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag root = data.copyTag();
        if (root.contains(DATA_KEY)) {
            if (!root.contains(DATA_KEY, net.minecraft.nbt.Tag.TAG_COMPOUND)) {
                throw new IllegalArgumentException("Wrong porcelain cup item data type");
            }
            tank.load(root.getCompound(DATA_KEY));
        }
    }

    private void save() {
        CustomData data = container.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag root = data.copyTag();
        root.put(DATA_KEY, tank.save());
        container.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }
}
