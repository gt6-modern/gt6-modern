// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.Direction;

/** Explicit attachment point for the six catalog fluid funnels. */
public interface FluidFunnelHost {
    FluidFunnelTransactionalTarget openFluidFunnelTarget(Direction side);
}
