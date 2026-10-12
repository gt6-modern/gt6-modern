// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import org.gt6modern.core.machine.MachineCatalogEntry;

/** Retains catalog identity/name while validating portable covers before consuming or placing an item. */
public final class LongDistanceItemPipelineBlockItem extends MachineBlockItem {
    public LongDistanceItemPipelineBlockItem(Block block, MachineCatalogEntry entry, Properties properties) {
        super(block, entry, properties);
    }
    @Override public InteractionResult place(BlockPlaceContext context) {
        try { ItemPipelineState.readPortable(context.getItemInHand(), this); }
        catch (IllegalArgumentException invalid) { return InteractionResult.FAIL; }
        return super.place(context);
    }
}
