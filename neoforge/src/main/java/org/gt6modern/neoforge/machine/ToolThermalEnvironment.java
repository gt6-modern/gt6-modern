// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Shared platform projection of pinned WD.envTemp for all four thermal tool families. */
public final class ToolThermalEnvironment {
    private ToolThermalEnvironment() {}
    public static long ambientKelvin(Level level, BlockPos pos) {
        return Math.max(1, (long) (270 + level.getBiome(pos).value().getTemperature(pos) * 20));
    }
}
