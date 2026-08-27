// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.Direction;

/** Explicit host boundary for the legacy {@code capnozzleFill} attachment operation. */
public interface FluidCapNozzleHost {
    FluidCapNozzleTransactionalTarget openFluidCapNozzleTarget(Direction side);
}
