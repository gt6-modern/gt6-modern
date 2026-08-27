// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.gt6modern.core.machine.CeramicJugState;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Portable 32740 handler which preserves the full platform FluidStack component identity. */
public final class CeramicJugItemFluidHandler implements IFluidHandlerItem {
    private final ItemStack container;
    private final CeramicJugState state = new CeramicJugState();
    private final CeramicJugFluidTank tank = new CeramicJugFluidTank(
        state, this::save, CeramicJugFluidPolicy::classify
    );

    public CeramicJugItemFluidHandler(ItemStack container) {
        if (container == null || container.isEmpty()) {
            throw new IllegalArgumentException("A portable ceramic jug must be non-empty");
        }
        this.container = container;
        reload();
    }

    @Override public ItemStack getContainer() { return container; }
    @Override public int getTanks() { return tank.getTanks(); }
    @Override public FluidStack getFluidInTank(int index) {
        return reload() ? tank.getFluidInTank(index) : FluidStack.EMPTY;
    }
    @Override public int getTankCapacity(int index) { return tank.getTankCapacity(index); }
    @Override public boolean isFluidValid(int index, FluidStack stack) {
        return reload() && tank.isFluidValid(index, stack);
    }
    @Override public int fill(FluidStack stack, FluidAction action) {
        return reload() ? tank.fill(stack, action) : 0;
    }
    @Override public FluidStack drain(FluidStack stack, FluidAction action) {
        return reload() ? tank.drain(stack, action) : FluidStack.EMPTY;
    }
    @Override public FluidStack drain(int amount, FluidAction action) {
        return reload() ? tank.drain(amount, action) : FluidStack.EMPTY;
    }

    public static boolean isValidPlacementState(ItemStack container) {
        if (container == null || container.isEmpty()) return false;
        var componentType = Gt6DataComponents.PORTABLE_FLUID_CONTENT.get();
        if (!container.has(componentType)) return true;
        if (container.getCount() != 1
            || !Integer.valueOf(1).equals(container.get(DataComponents.MAX_STACK_SIZE))) {
            return false;
        }
        FluidStack contents = container.getOrDefault(
            componentType, SimpleFluidContent.EMPTY
        ).copy();
        return CeramicJugFluidPolicy.classify(contents)
            .filter(fluid -> new CeramicJugState().accepts(fluid))
            .filter(fluid -> fluid.amountMb() <= CeramicJugState.CAPACITY_MB)
            .isPresent();
    }

    private boolean reload() {
        if (container.getCount() != 1) return false;
        try {
            tank.loadPortable(container.getOrDefault(
                Gt6DataComponents.PORTABLE_FLUID_CONTENT.get(), SimpleFluidContent.EMPTY
            ).copy());
            return true;
        } catch (IllegalArgumentException ignored) {
            tank.loadPortable(FluidStack.EMPTY);
            return false;
        }
    }

    private void save() {
        FluidStack contents = tank.portableContents();
        if (contents.isEmpty()) {
            container.remove(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get());
            container.remove(DataComponents.MAX_STACK_SIZE);
        } else {
            container.set(
                Gt6DataComponents.PORTABLE_FLUID_CONTENT.get(),
                SimpleFluidContent.copyOf(contents)
            );
            container.set(DataComponents.MAX_STACK_SIZE, 1);
        }
    }
}
