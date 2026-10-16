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
import org.gt6modern.core.attachment.ConveyorCoverProfile;

/** Presentation-only consumer; does not replace or add a registered item. */
@EventBusSubscriber(modid = "gt6modern", value = Dist.CLIENT)
public final class ConveyorCoverTooltips {
    private ConveyorCoverTooltips() { }
    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        event.getToolTip().addAll(lines(BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem())));
    }
    static List<Component> lines(ResourceLocation itemId) {
        for (var profile : ConveyorCoverProfile.all()) {
            if (!profile.itemId().toString().equals(itemId.toString())) continue;
            return List.of(Component.translatable("tooltip.gt6modern.cover.conveyor.interval", profile.timing()),
                Component.translatable("tooltip.gt6modern.cover.conveyor.screwdriver"),
                Component.translatable("tooltip.gt6modern.cover.conveyor.controller"),
                Component.translatable("tooltip.gt6modern.cover.conveyor.pipe_import"));
        }
        return List.of();
    }
}
