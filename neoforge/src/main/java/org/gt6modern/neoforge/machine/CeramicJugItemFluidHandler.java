// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import org.gt6modern.core.machine.CeramicJugState;
import org.gt6modern.neoforge.registration.Gt6DataComponents;

/** Portable 32740 handler which preserves the full platform FluidStack component identity. */
public final class CeramicJugItemFluidHandler extends PortableFluidItemHandler {
    private final CeramicJugState state = new CeramicJugState();
    private final CeramicJugFluidTank tank = new CeramicJugFluidTank(
        state, this::save, CeramicJugFluidPolicy::classify
    );

    public CeramicJugItemFluidHandler(ItemStack container) {
        super(requireNonEmpty(container, "A portable ceramic jug must be non-empty"));
        reload();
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

    @Override protected boolean reload() {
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

    @Override protected CeramicJugFluidTank tank() { return tank; }

    private void save() {
        writePortableContents(container, tank.portableContents());
    }
}
