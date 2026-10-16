// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;
import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;
class PumpCoverTooltipsTest {
    @Test void onlyTenRealItemsReceiveParameterizedThroughput() {
        int[] periods = {250,1000,4000,16000,64000,256000,1024000,4096000,16384000,65536000};
        for (int i=0; i<10; i++) {
            var lines=PumpCoverTooltips.lines(ResourceLocation.parse("gt6modern:standalone_multi_item_technological_"+(12020+i)));
            assertEquals(5,lines.size());
            var contents=(TranslatableContents)lines.getFirst().getContents();
            assertEquals("tooltip.gt6modern.cover.pump.throughput",contents.getKey());
            assertArrayEquals(new Object[]{periods[i]},contents.getArgs());
        }
        assertTrue(PumpCoverTooltips.lines(ResourceLocation.parse("gt6modern:standalone_multi_item_technological_12030")).isEmpty());
        assertTrue(PumpCoverTooltips.lines(ResourceLocation.parse("minecraft:stone")).isEmpty());
    }
    @Test void actualTooltipEventsHandleNullPlayerAndFreshRepeatedRequestsWithoutCachingResolvedText() {
        for (int meta = 12020; meta <= 12029; meta++) for (int repeat = 0; repeat < 2; repeat++) {
            var stack = new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                ResourceLocation.parse("gt6modern:standalone_multi_item_technological_" + meta)));
            assertFalse(stack.isEmpty());
            var lines = new java.util.ArrayList<net.minecraft.network.chat.Component>();
            lines.add(net.minecraft.network.chat.Component.literal("existing"));
            var event = new net.neoforged.neoforge.event.entity.player.ItemTooltipEvent(stack, null, lines,
                net.minecraft.world.item.TooltipFlag.NORMAL, net.minecraft.world.item.Item.TooltipContext.EMPTY);
            PumpCoverTooltips.tooltip(event);
            assertEquals(6, lines.size());
            assertEquals("existing", lines.getFirst().getString());
            for (int index = 1; index < lines.size(); index++) assertInstanceOf(TranslatableContents.class, lines.get(index).getContents());
        }
        var lines = new java.util.ArrayList<net.minecraft.network.chat.Component>();
        PumpCoverTooltips.tooltip(new net.neoforged.neoforge.event.entity.player.ItemTooltipEvent(
            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE), null, lines,
            net.minecraft.world.item.TooltipFlag.NORMAL, net.minecraft.world.item.Item.TooltipContext.EMPTY));
        assertTrue(lines.isEmpty());
    }
}
