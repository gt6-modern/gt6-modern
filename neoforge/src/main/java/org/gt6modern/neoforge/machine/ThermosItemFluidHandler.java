// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.gt6modern.core.machine.ThermosState;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

public final class ThermosItemFluidHandler implements IFluidHandlerItem {
    static final String MACHINE_SCHEMA = ThermosState.MACHINE_ID + "#1";
    private final ItemStack item;
    private final ThermosState state = new ThermosState();
    private final ThermosFluidTank tank = new ThermosFluidTank(state, this::save);

    public ThermosItemFluidHandler(ItemStack item) { this.item = item; reload(); }
    @Override public ItemStack getContainer() { return item; }
    @Override public int getTanks() { return 1; }
    @Override public FluidStack getFluidInTank(int tank) { return reload() ? this.tank.getFluidInTank(tank) : FluidStack.EMPTY; }
    @Override public int getTankCapacity(int tank) { return this.tank.getTankCapacity(tank); }
    @Override public boolean isFluidValid(int tank, FluidStack stack) { return reload() && this.tank.isFluidValid(tank, stack); }
    @Override public int fill(FluidStack stack, FluidAction action) { return reload() ? tank.fill(stack, action) : 0; }
    @Override public FluidStack drain(FluidStack stack, FluidAction action) { return reload() ? tank.drain(stack, action) : FluidStack.EMPTY; }
    @Override public FluidStack drain(int amount, FluidAction action) { return reload() ? tank.drain(amount, action) : FluidStack.EMPTY; }

    public static boolean isValidPlacementState(ItemStack item) {
        if (item == null || item.isEmpty()) return false;
        boolean hasContents = item.has(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get());
        boolean hasMarker = item.has(Gt6DataComponents.PORTABLE_FLUID_MACHINE_SCHEMA.get());
        if (hasContents != hasMarker) return false;
        if (!hasContents) return item.getCount() <= 16 && item.getMaxStackSize() == 16;
        if (item.getCount() != 1 || !Integer.valueOf(1).equals(item.get(DataComponents.MAX_STACK_SIZE))) return false;
        return new ThermosItemFluidHandler(item).reload();
    }

    static void writePortable(ItemStack item, FluidStack fluid) {
        if (fluid.isEmpty()) {
            item.remove(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get());
            item.remove(Gt6DataComponents.PORTABLE_FLUID_MACHINE_SCHEMA.get());
            item.remove(DataComponents.MAX_STACK_SIZE);
        } else {
            item.set(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get(), SimpleFluidContent.copyOf(fluid));
            item.set(Gt6DataComponents.PORTABLE_FLUID_MACHINE_SCHEMA.get(), MACHINE_SCHEMA);
            item.set(DataComponents.MAX_STACK_SIZE, 1);
        }
    }

    private boolean reload() {
        if (item.getCount() != 1) return false;
        boolean contents = item.has(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get());
        boolean marker = item.has(Gt6DataComponents.PORTABLE_FLUID_MACHINE_SCHEMA.get());
        if (contents != marker) return false;
        if (!contents) { tank.loadPortable(FluidStack.EMPTY); return true; }
        if (!MACHINE_SCHEMA.equals(item.get(Gt6DataComponents.PORTABLE_FLUID_MACHINE_SCHEMA.get()))
            || !Integer.valueOf(1).equals(item.get(DataComponents.MAX_STACK_SIZE))) return false;
        FluidStack portable = item.get(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get()).copy();
        if (portable.isEmpty()) return false;
        try { tank.loadPortable(portable); return true; } catch (RuntimeException ignored) { return false; }
    }

    private void save() { writePortable(item, tank.portable()); }
}
