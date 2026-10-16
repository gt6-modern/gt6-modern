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
import org.gt6modern.core.attachment.PressureValveCoverProfile;

/** Client-only, lazily translated instructions for exact item 2000. */
@EventBusSubscriber(modid = "gt6modern", value = Dist.CLIENT)
public final class PressureValveCoverTooltips {
    private PressureValveCoverTooltips() { }
    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        event.getToolTip().addAll(lines(BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem())));
    }
    static List<Component> lines(ResourceLocation itemId) {
        if (!PressureValveCoverProfile.all().getFirst().itemId().toString().equals(itemId.toString())) return List.of();
        return List.of(
            Component.translatable("tooltip.gt6modern.cover.pressure_valve.full_only"),
            Component.translatable("tooltip.gt6modern.cover.pressure_valve.tank_priority"),
            Component.translatable("tooltip.gt6modern.cover.pressure_valve.gas_exhaust"),
            Component.translatable("tooltip.gt6modern.cover.pressure_valve.controller"));
    }
}
