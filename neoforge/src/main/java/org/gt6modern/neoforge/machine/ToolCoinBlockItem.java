// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import org.gt6modern.core.machine.MachineCatalogEntry;
import org.gt6modern.neoforge.machine.tool.CoinItemStateAdapter;

public final class ToolCoinBlockItem extends MachineBlockItem {
    public ToolCoinBlockItem(Block block, MachineCatalogEntry entry, Properties properties) { super(block, entry, properties); }
    @Override public InteractionResult place(BlockPlaceContext context) {
        var state = CoinItemStateAdapter.read(context.getItemInHand());
        if (state.isEmpty()) return InteractionResult.FAIL;
        var pos = context.getClickedPos();
        var location = context.getClickLocation();
        int x = (int) (Math.max(0, Math.min(.99, location.x - pos.getX())) * 4);
        int z = (int) (Math.max(0, Math.min(.99, location.z - pos.getZ())) * 4);
        var result = super.place(context);
        if (result.consumesAction() && !context.getLevel().isClientSide
            && context.getLevel().getBlockEntity(pos) instanceof ToolCoinBlockEntity coin) {
            coin.initialize(state.get(), x * 4 + z);
        }
        return result;
    }
}
