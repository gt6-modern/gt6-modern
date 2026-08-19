// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.fluid;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.gt6modern.core.fluid.FixedFluidContainerDefinition;

/** Exact 250 mB selector for filling an empty bottle with one reviewed GT6 fluid. */
public final class EmptyFixedFluidContainerHandler implements IFluidHandlerItem {
    private final Map<Fluid, FixedFluidContainerDefinition> definitions;
    private final int capacity;
    private ItemStack container;
    private FixedFluidContainerDefinition selected;

    public EmptyFixedFluidContainerHandler(
        ItemStack stack,
        List<FixedFluidContainerDefinition> definitions
    ) {
        Objects.requireNonNull(stack, "stack");
        Objects.requireNonNull(definitions, "definitions");
        if (!stack.is(Items.GLASS_BOTTLE) || stack.getCount() != 1 || definitions.isEmpty()) {
            throw new IllegalArgumentException("Fixed-fluid filling requires one glass bottle");
        }
        this.container = stack.copy();
        LinkedHashMap<Fluid, FixedFluidContainerDefinition> indexed = new LinkedHashMap<>();
        int expectedCapacity = Math.toIntExact(definitions.getFirst().contents().amountMb());
        for (FixedFluidContainerDefinition definition : definitions) {
            if (definition.contents().amountMb() != expectedCapacity) {
                throw new IllegalArgumentException("Fixed bottle capacities differ");
            }
            Fluid fluid = Gt6Fluids.source(definition.contents().fluidId()).get();
            if (indexed.putIfAbsent(fluid, definition) != null) {
                throw new IllegalArgumentException(
                    "Multiple fixed bottles contain " + definition.contents().fluidId()
                );
            }
        }
        this.definitions = Map.copyOf(indexed);
        this.capacity = expectedCapacity;
    }

    @Override
    public ItemStack getContainer() {
        return container;
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        requireTank(tank);
        return selected == null ? FluidStack.EMPTY : contents(selected);
    }

    @Override
    public int getTankCapacity(int tank) {
        requireTank(tank);
        return capacity;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        requireTank(tank);
        return selected == null && !stack.isEmpty() && definitions.containsKey(stack.getFluid());
    }

    @Override
    public int fill(FluidStack resource, IFluidHandler.FluidAction action) {
        if (selected != null || resource.isEmpty() || resource.getAmount() < capacity) return 0;
        FixedFluidContainerDefinition definition = definitions.get(resource.getFluid());
        if (definition == null) return 0;
        if (action == IFluidHandler.FluidAction.EXECUTE) {
            selected = definition;
            container = new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.parse(definition.fullItemId().toString())
            ));
        }
        return capacity;
    }

    @Override
    public FluidStack drain(FluidStack resource, IFluidHandler.FluidAction action) {
        if (selected == null || resource.isEmpty()
                || !resource.is(contents(selected).getFluid())) {
            return FluidStack.EMPTY;
        }
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, IFluidHandler.FluidAction action) {
        if (selected == null || maxDrain < capacity) return FluidStack.EMPTY;
        FluidStack result = contents(selected);
        if (action == IFluidHandler.FluidAction.EXECUTE) {
            selected = null;
            container = new ItemStack(Items.GLASS_BOTTLE);
        }
        return result;
    }

    private static FluidStack contents(FixedFluidContainerDefinition definition) {
        return new FluidStack(
            Gt6Fluids.source(definition.contents().fluidId()).get(),
            Math.toIntExact(definition.contents().amountMb())
        );
    }

    private static void requireTank(int tank) {
        if (tank != 0) throw new IndexOutOfBoundsException("Empty fixed container tank: " + tank);
    }

}
