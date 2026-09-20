// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.gt6modern.core.machine.tool.MoltenMaterialState;

/** Source crucible receiver: simulate is read-only; execution accepts the complete offered cast or zero. */
public interface ToolMoltenReceiver {
    Level getLevel();
    long fillMold(MoltenMaterialState material, long temperature, Direction side, boolean simulate);
}
