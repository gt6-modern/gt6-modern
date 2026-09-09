// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import org.gt6modern.core.machine.MachineCatalogEntry;

public final class CatalogFluidStorageBlockItem extends MachineBlockItem {
    public CatalogFluidStorageBlockItem(Block block, MachineCatalogEntry entry, Properties properties) {
        super(block, entry, properties.stacksTo(entry.legacyClass().equals("MultiTileEntityCell") ? 64 : 16));
    }
    @Override protected boolean canPlace(net.minecraft.world.item.context.BlockPlaceContext context,
            net.minecraft.world.level.block.state.BlockState state) {
        if (!entry().legacyClass().equals("MultiTileEntityCell")) return super.canPlace(context, state);
        // Cell78 + MultiTileEntityItemInternal176 skip the entity-collision guard only.
        // Keep replaceability and survival; useOn retains source sneaking and portable-state checks.
        return context.canPlace() && context.getLevel().getBlockState(context.getClickedPos()).canBeReplaced(context)
            && state.canSurvive(context.getLevel(), context.getClickedPos());
    }
    @Override public InteractionResult useOn(UseOnContext context) {
        if (entry().legacyClass().equals("MultiTileEntityCell")
            && context.getPlayer() != null && !context.getPlayer().isShiftKeyDown()) return InteractionResult.PASS;
        if (!new CatalogFluidStorageItemHandler(context.getItemInHand()).validPlacement()) return InteractionResult.PASS;
        return super.useOn(context);
    }
}
