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
import org.gt6modern.core.attachment.VentCoverProfile;

/** Client-only tooltip for the already registered1022 item. */
@EventBusSubscriber(modid = "gt6modern", value = Dist.CLIENT)
public final class VentCoverTooltips {
    private VentCoverTooltips() { }
    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        event.getToolTip().addAll(lines(BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem())));
    }
    static List<Component> lines(ResourceLocation itemId) {
        if (!VentCoverProfile.all().getFirst().itemId().toString().equals(itemId.toString())) return List.of();
        return List.of(
            Component.translatable("tooltip.gt6modern.cover.vent.collection", VentCoverProfile.AIR_AMOUNT),
            Component.translatable("tooltip.gt6modern.cover.vent.native_dimensions"),
            Component.translatable("tooltip.gt6modern.cover.vent.controller"));
    }
}
