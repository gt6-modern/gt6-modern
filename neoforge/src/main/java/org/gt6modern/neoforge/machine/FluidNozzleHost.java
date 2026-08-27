// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.Direction;

/** Explicit host-side nozzle access, distinct from a tap's liquid-first source selection. */
public interface FluidNozzleHost {
    /** Opens one exclusive server-thread gas-first source session for the nozzle face. */
    FluidTapTransactionalSource openFluidNozzleSource(Direction side);
}
