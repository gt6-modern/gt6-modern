// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.Direction;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Explicit modern counterpart of legacy ITileEntityTapFillable. */
public interface FluidTapFillableHost {
    /** Returns the top-open target for the queried face, or null when taps may not fill it. */
    IFluidHandler fluidTapTarget(Direction side);
}
