// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Static item guidance only. Installed ghost samples are queried on the server. */
@EventBusSubscriber(modid = "gt6modern", value = Dist.CLIENT)
public final class RetrieverCoverTooltips {
    private RetrieverCoverTooltips() { }
    @SubscribeEvent public static void tooltip(ItemTooltipEvent event) {
        event.getToolTip().addAll(lines(BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem())));
    }
    static List<Component> lines(ResourceLocation id) {
        if (!ResourceLocation.parse("gt6modern:standalone_multi_item_technological_1031").equals(id)) return List.of();
        return List.of(Component.translatable("tooltip.gt6modern.cover.retriever.no_nbt"),
            Component.translatable("tooltip.gt6modern.cover.conveyor.controller"),
            Component.translatable("tooltip.gt6modern.cover.retriever.screwdriver"),
            Component.translatable("tooltip.gt6modern.cover.retriever.soft_hammer"));
    }
}
