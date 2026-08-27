// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.Direction;

/** Explicit host-side tap access; ordinary fluid capabilities are never treated as tap sources. */
public interface FluidTapHost {
    /** Opens one exclusive server-thread source session for the face occupied by the tap. */
    FluidTapTransactionalSource openFluidTapSource(Direction side);
}
