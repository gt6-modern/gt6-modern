// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import org.gt6modern.core.machine.MachineCatalogEntry;

/** Sneak-placeable catalog item shell for legacy small portable fluid containers. */
public final class PortableFluidMachineBlockItem extends MachineBlockItem {
    public PortableFluidMachineBlockItem(
        Block block, MachineCatalogEntry entry, Properties properties
    ) {
        super(block, entry, properties.stacksTo(16));
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() != null && !context.getPlayer().isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        return super.useOn(context);
    }
}
