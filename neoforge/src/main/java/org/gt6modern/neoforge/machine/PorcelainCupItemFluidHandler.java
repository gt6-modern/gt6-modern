// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.gt6modern.core.machine.PorcelainCupState;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/**
 * Portable 32739 cup adapter backed by the immutable, synchronized portable-fluid component.
 * Every unrelated item component survives item-to-block and block-to-item state transfer.
 */
public final class PorcelainCupItemFluidHandler implements IFluidHandlerItem {
    private final ItemStack container;
    private final PorcelainCupState state = new PorcelainCupState();
    private final PorcelainCupFluidTank tank;

    public PorcelainCupItemFluidHandler(ItemStack container) {
        if (container == null || container.isEmpty()) {
            throw new IllegalArgumentException("A portable porcelain cup must be non-empty");
        }
        this.container = container;
        this.tank = new PorcelainCupFluidTank(state, PorcelainCupFluidPolicy::allows, this::save);
        load();
    }

    @Override public ItemStack getContainer() { return container; }
    @Override public int getTanks() { return tank.getTanks(); }
    @Override public FluidStack getFluidInTank(int index) {
        return singular() ? tank.getFluidInTank(index) : FluidStack.EMPTY;
    }
    @Override public int getTankCapacity(int index) { return tank.getTankCapacity(index); }
    @Override public boolean isFluidValid(int index, FluidStack stack) {
        return singular() && tank.isFluidValid(index, stack);
    }
    @Override public int fill(FluidStack stack, FluidAction action) {
        return singular() ? tank.fill(stack, action) : 0;
    }
    @Override public FluidStack drain(FluidStack stack, FluidAction action) {
        return singular() ? tank.drain(stack, action) : FluidStack.EMPTY;
    }
    @Override public FluidStack drain(int amount, FluidAction action) {
        return singular() ? tank.drain(amount, action) : FluidStack.EMPTY;
    }

    private void load() {
        if (!singular()) return;
        SimpleFluidContent content = container.getOrDefault(
            Gt6DataComponents.PORTABLE_FLUID_CONTENT.get(), SimpleFluidContent.EMPTY
        );
        tank.loadPortable(content.copy());
    }

    private void save() {
        FluidStack contents = tank.portableContents();
        if (contents.isEmpty()) {
            container.remove(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get());
            container.remove(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE);
        } else {
            container.set(
                Gt6DataComponents.PORTABLE_FLUID_CONTENT.get(),
                SimpleFluidContent.copyOf(contents)
            );
            container.set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 1);
        }
    }

    private boolean singular() { return container.getCount() == 1; }
}
