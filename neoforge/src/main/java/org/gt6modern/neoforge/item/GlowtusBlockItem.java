// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.level.block.Block;
import org.gt6modern.neoforge.block.GlowtusBlock;

/** Source-water raycast placement retains the single existing sixteen-colour carrier. */
public final class GlowtusBlockItem extends PlaceOnWaterBlockItem {
    public GlowtusBlockItem(Block block, Properties properties) { super(block, properties); }
    @Override public Component getName(ItemStack stack) {
        return Component.translatable("block.gt6modern.glowtus.variant." + Math.max(0, GlowtusBlock.itemVariant(stack)));
    }
}
