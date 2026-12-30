// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.transport;

import java.util.Objects;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import org.gt6modern.core.transport.TransportCatalogEntry;
import org.gt6modern.neoforge.item.MaterialFormItem;

/** One stable registry item for one expanded legacy transport definition. */
public final class CatalogTransportBlockItem extends BlockItem {
    private final TransportCatalogEntry definition;

    public CatalogTransportBlockItem(CatalogTransportBlock block, Properties properties) {
        super(block, properties);
        definition = Objects.requireNonNull(block.definition(), "definition");
    }

    public TransportCatalogEntry definition() { return definition; }

    @Override public net.minecraft.world.InteractionResult place(net.minecraft.world.item.context.BlockPlaceContext context) {
        return CatalogFluidPipeFoam.validItem(context.getItemInHand(), definition)
            ? super.place(context) : net.minecraft.world.InteractionResult.FAIL;
    }

    @Override protected boolean canPlace(net.minecraft.world.item.context.BlockPlaceContext context,
            net.minecraft.world.level.block.state.BlockState state) {
        if (CatalogFluidPipeFoam.itemState(context.getItemInHand()).dried()
                && !context.getLevel().isUnobstructed(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),
                    context.getClickedPos(), net.minecraft.world.phys.shapes.CollisionContext.empty())) return false;
        return super.canPlace(context, state);
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context,
            java.util.List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        var foam = CatalogFluidPipeFoam.itemState(stack);
        if (foam.foamed()) {
            tooltip.add(Component.translatable(foam.dried() ? "tooltip.gt6modern.foam.dry" : "tooltip.gt6modern.foam.wet"));
            if (foam.owned()) tooltip.add(Component.translatable("tooltip.gt6modern.foam.owned"));
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(
            "transport.gt6modern." + definition.kind().name().toLowerCase(java.util.Locale.ROOT),
            Component.translatable(MaterialFormItem.materialTranslationKey(definition.materialId())),
            definition.variant()
        );
    }
}
