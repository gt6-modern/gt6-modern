// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import org.gt6modern.core.machine.PorcelainCupDefinition;
import org.gt6modern.core.machine.PorcelainCupState;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/**
 * Portable 32739 cup adapter backed by the immutable, synchronized portable-fluid component.
 * Every unrelated item component survives item-to-block and block-to-item state transfer.
 */
public final class PorcelainCupItemFluidHandler extends PortableFluidItemHandler {
    private final PorcelainCupState state = new PorcelainCupState();
    private final PorcelainCupFluidTank tank;

    public PorcelainCupItemFluidHandler(ItemStack container) {
        super(requireNonEmpty(container, "A portable porcelain cup must be non-empty"));
        this.tank = new PorcelainCupFluidTank(state, PorcelainCupFluidPolicy::allows, this::save);
        reload();
    }

    /** Validates the synchronized component before a portable cup may create a block. */
    public static boolean isValidPlacementState(ItemStack container) {
        if (container == null || container.isEmpty()) return false;
        var componentType = Gt6DataComponents.PORTABLE_FLUID_CONTENT.get();
        if (!container.has(componentType)) return true;
        if (container.getCount() != 1 || !Integer.valueOf(1).equals(container.get(
                net.minecraft.core.component.DataComponents.MAX_STACK_SIZE))) {
            return false;
        }
        FluidStack contents = container.getOrDefault(
            componentType, SimpleFluidContent.EMPTY
        ).copy();
        return !contents.isEmpty()
            && contents.getAmount() <= PorcelainCupDefinition.CAPACITY_MB
            && new PorcelainCupFluidAdapter().toCore(contents).isPresent()
            && PorcelainCupFluidPolicy.allows(contents);
    }

    @Override protected boolean reload() {
        if (container.getCount() != 1) return false;
        try {
            SimpleFluidContent content = container.getOrDefault(
                Gt6DataComponents.PORTABLE_FLUID_CONTENT.get(), SimpleFluidContent.EMPTY
            );
            tank.loadPortable(content.copy());
            return true;
        } catch (IllegalArgumentException ignored) {
            tank.loadPortable(FluidStack.EMPTY);
            return false;
        }
    }

    @Override protected PorcelainCupFluidTank tank() { return tank; }

    private void save() {
        writePortableContents(container, tank.portableContents());
    }
}
