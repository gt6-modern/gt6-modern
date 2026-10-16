// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;
import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;
class RetrieverCoverTooltipsTest {
    @Test void exactItemGetsStaticSourceGuidanceAndNoInventedSample() {
        var lines = RetrieverCoverTooltips.lines(ResourceLocation.parse("gt6modern:standalone_multi_item_technological_1031"));
        assertEquals(4, lines.size());
        assertEquals("tooltip.gt6modern.cover.retriever.no_nbt", ((TranslatableContents) lines.getFirst().getContents()).getKey());
        assertTrue(RetrieverCoverTooltips.lines(ResourceLocation.parse("gt6modern:standalone_multi_item_technological_1023")).isEmpty());
        assertTrue(RetrieverCoverTooltips.lines(ResourceLocation.parse("minecraft:stone")).isEmpty());
    }
}
