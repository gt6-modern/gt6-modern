// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;
import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;
class ConveyorCoverTooltipsTest {
    @Test void onlyTenRealItemsReceiveParameterizedTicks() {
        int[] periods = {512,256,128,64,32,16,8,4,2,1};
        for (int i=0; i<10; i++) {
            var lines=ConveyorCoverTooltips.lines(ResourceLocation.parse("gt6modern:standalone_multi_item_technological_"+(12040+i)));
            assertEquals(4,lines.size());
            var contents=(TranslatableContents)lines.getFirst().getContents();
            assertEquals("tooltip.gt6modern.cover.conveyor.interval",contents.getKey());
            assertArrayEquals(new Object[]{periods[i]},contents.getArgs());
        }
        assertTrue(ConveyorCoverTooltips.lines(ResourceLocation.parse("gt6modern:standalone_multi_item_technological_12050")).isEmpty());
        assertTrue(ConveyorCoverTooltips.lines(ResourceLocation.parse("minecraft:stone")).isEmpty());
    }
}
