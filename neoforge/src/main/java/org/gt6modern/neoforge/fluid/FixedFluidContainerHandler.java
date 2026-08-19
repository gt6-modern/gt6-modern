// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import java.util.Objects;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.gt6modern.core.fluid.FixedFluidContainerDefinition;
import org.gt6modern.core.registry.NamespacedId;

/** Reversible one-tank handler for a fixed full-item fluid container. */
public final class FixedFluidContainerHandler implements IFluidHandlerItem {
    private final FixedFluidContainerDefinition definition;
    private final FluidStack fixedContents;
    private ItemStack container;
    private boolean full;

    public FixedFluidContainerHandler(
        ItemStack stack,
        FixedFluidContainerDefinition definition,
        FluidStack fixedContents
    ) {
        this.container = Objects.requireNonNull(stack, "stack").copy();
        this.definition = Objects.requireNonNull(definition, "definition");
        this.fixedContents = Objects.requireNonNull(fixedContents, "fixedContents").copy();
        if (stack.getCount() != 1 || fixedContents.isEmpty()
                || fixedContents.getAmount() != definition.contents().amountMb()) {
            throw new IllegalArgumentException("Fixed fluid containers must be singular and exact");
        }
        this.full = itemId(stack).equals(definition.fullItemId());
        if (!full && !itemId(stack).equals(definition.emptyItemId())) {
            throw new IllegalArgumentException("Stack is not this fixed container's full or empty item");
        }
    }

    @Override
    public ItemStack getContainer() { return container; }

    @Override
    public int getTanks() { return 1; }

    @Override
    public FluidStack getFluidInTank(int tank) {
        requireTank(tank);
        return full ? fixedContents.copy() : FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int tank) {
        requireTank(tank);
        return fixedContents.getAmount();
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        requireTank(tank);
        return stack.is(fixedContents.getFluid());
    }

    @Override
    public int fill(FluidStack resource, IFluidHandler.FluidAction action) {
        if (full || resource.isEmpty() || !resource.is(fixedContents.getFluid())
                || resource.getAmount() < fixedContents.getAmount()) return 0;
        if (action == IFluidHandler.FluidAction.EXECUTE) {
            container = new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.parse(definition.fullItemId().toString())
            ));
            full = true;
        }
        return fixedContents.getAmount();
    }

    @Override
    public FluidStack drain(FluidStack resource, IFluidHandler.FluidAction action) {
        if (resource.isEmpty() || !resource.is(fixedContents.getFluid())) {
            return FluidStack.EMPTY;
        }
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, IFluidHandler.FluidAction action) {
        if (!full || maxDrain < fixedContents.getAmount()) return FluidStack.EMPTY;
        FluidStack result = fixedContents.copy();
        if (action == IFluidHandler.FluidAction.EXECUTE) {
            container = new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.parse(definition.emptyItemId().toString())
            ));
            full = false;
        }
        return result;
    }

    private static NamespacedId itemId(ItemStack stack) {
        return NamespacedId.parse(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    private static void requireTank(int tank) {
        if (tank != 0) throw new IndexOutOfBoundsException("Fixed container tank: " + tank);
    }
}
