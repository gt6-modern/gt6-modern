// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.gt6modern.core.machine.ThermosState;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

public final class ThermosItemFluidHandler extends PortableFluidItemHandler {
    static final String MACHINE_SCHEMA = ThermosState.MACHINE_ID + "#1";
    private final ThermosState state = new ThermosState();
    private final ThermosFluidTank tank = new ThermosFluidTank(state, this::save);

    public ThermosItemFluidHandler(ItemStack item) { super(item); reload(); }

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
            item.remove(Gt6DataComponents.PORTABLE_FLUID_MACHINE_SCHEMA.get());
        } else {
            item.set(Gt6DataComponents.PORTABLE_FLUID_MACHINE_SCHEMA.get(), MACHINE_SCHEMA);
        }
        writePortableContents(item, fluid);
    }

    @Override protected boolean reload() {
        if (container.getCount() != 1) return false;
        boolean contents = container.has(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get());
        boolean marker = container.has(Gt6DataComponents.PORTABLE_FLUID_MACHINE_SCHEMA.get());
        if (contents != marker) return false;
        if (!contents) { tank.loadPortable(FluidStack.EMPTY); return true; }
        if (!MACHINE_SCHEMA.equals(container.get(Gt6DataComponents.PORTABLE_FLUID_MACHINE_SCHEMA.get()))
            || !Integer.valueOf(1).equals(container.get(DataComponents.MAX_STACK_SIZE))) return false;
        FluidStack portable = container.get(Gt6DataComponents.PORTABLE_FLUID_CONTENT.get()).copy();
        if (portable.isEmpty()) return false;
        try { tank.loadPortable(portable); return true; } catch (RuntimeException ignored) { return false; }
    }

    @Override protected ThermosFluidTank tank() { return tank; }

    private void save() { writePortable(container, tank.portable()); }
}
