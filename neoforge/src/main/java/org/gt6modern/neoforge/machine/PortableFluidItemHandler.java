// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/**
 * Shared {@link IFluidHandlerItem} delegation and portable-component write-back for the
 * single-tank portable containers (issue #278).
 *
 * <p>Every delegated accessor re-reads the synchronized component through {@link #reload()}
 * before it touches {@link #tank()}: a stale handler must never write a cached FluidStack
 * over a newer component value. {@link #writePortableContents(ItemStack, FluidStack)} is
 * the single place that owns the portable content / MAX_STACK_SIZE pair.</p>
 */
abstract class PortableFluidItemHandler implements IFluidHandlerItem {
    protected final ItemStack container;

    protected PortableFluidItemHandler(ItemStack container) {
        this.container = container;
    }

    protected static ItemStack requireNonEmpty(ItemStack container, String message) {
        if (container == null || container.isEmpty()) {
            throw new IllegalArgumentException(message);
        }
        return container;
    }

    /** Re-reads the component into the tank; false rejects every delegated operation. */
    protected abstract boolean reload();

    /** The tank the delegated methods forward to. Never called from a constructor. */
    protected abstract IFluidHandler tank();

    @Override public final ItemStack getContainer() { return container; }
    @Override public final int getTanks() { return tank().getTanks(); }
    @Override public final FluidStack getFluidInTank(int index) {
        return reload() ? tank().getFluidInTank(index) : FluidStack.EMPTY;
    }
    @Override public final int getTankCapacity(int index) { return tank().getTankCapacity(index); }
    @Override public final boolean isFluidValid(int index, FluidStack stack) {
        return reload() && tank().isFluidValid(index, stack);
    }
    @Override public final int fill(FluidStack stack, FluidAction action) {
        return reload() ? tank().fill(stack, action) : 0;
    }
    @Override public final FluidStack drain(FluidStack stack, FluidAction action) {
        return reload() ? tank().drain(stack, action) : FluidStack.EMPTY;
    }
    @Override public final FluidStack drain(int amount, FluidAction action) {
        return reload() ? tank().drain(amount, action) : FluidStack.EMPTY;
    }

    /**
     * Writes the portable component pair: a filled container carries the content and a
     * stack limit of 1; an empty one removes both keys again.
     */
    static void writePortableContents(ItemStack container, FluidStack contents) {
        var content = Gt6DataComponents.PORTABLE_FLUID_CONTENT.get();
        if (contents.isEmpty()) {
            container.remove(content);
            container.remove(DataComponents.MAX_STACK_SIZE);
        } else {
            container.set(content, SimpleFluidContent.copyOf(contents));
            container.set(DataComponents.MAX_STACK_SIZE, 1);
        }
    }
}
