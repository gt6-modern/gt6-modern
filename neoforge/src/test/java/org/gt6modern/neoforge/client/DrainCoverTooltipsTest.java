// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.client;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.neoforge.data.StarterTranslations;
import org.junit.jupiter.api.Test;

class DrainCoverTooltipsTest {
    @Test void exact1020HasOnlyFiniteUnresolvedTranslations() {
        var lines = DrainCoverTooltips.lines(ResourceLocation.parse("gt6modern:standalone_multi_item_technological_1020"));
        var keys = List.of("collection", "source_environment", "source_neighborhood", "entities", "hosts", "controller");
        assertEquals(keys.size(), lines.size());
        for (int i = 0; i < keys.size(); i++) {
            var content = assertInstanceOf(TranslatableContents.class, lines.get(i).getContents());
            assertEquals("tooltip.gt6modern.cover.drain." + keys.get(i), content.getKey());
            assertEquals(0, content.getArgs().length);
        }
        for (String item : List.of("minecraft:stone", "minecraft:standalone_multi_item_technological_1020",
                "gt6modern:standalone_multi_item_technological_1019",
                "gt6modern:standalone_multi_item_technological_1021",
                "gt6modern:standalone_multi_item_technological_1022")) {
            assertTrue(DrainCoverTooltips.lines(ResourceLocation.parse(item)).isEmpty(), item);
        }
    }

    @Test void finiteTooltipAndHostRejectionHaveBothCatalogLanguages() {
        var english = StarterTranslations.catalog(StarterTranslations.EN_US);
        var chinese = StarterTranslations.catalog(StarterTranslations.ZH_CN);
        for (String suffix : List.of("collection", "source_environment", "source_neighborhood", "entities", "hosts", "controller")) {
            String key = "tooltip.gt6modern.cover.drain." + suffix;
            assertNotNull(english.get(key), key);
            assertNotNull(chinese.get(key), key);
            assertFalse(english.get(key).isBlank(), key);
            assertFalse(chinese.get(key).isBlank(), key);
            assertNotEquals(english.get(key), chinese.get(key), key);
        }
        assertTrue(english.get("tooltip.gt6modern.cover.drain.source_environment").contains("no extra mods"));
        assertTrue(english.get("tooltip.gt6modern.cover.drain.source_neighborhood").contains("other pipes"));
        assertTrue(english.get("tooltip.gt6modern.cover.drain.source_neighborhood").contains("no registered listeners"));
        String rejection = "message.gt6modern.cover.drain.unsupported_host";
        assertEquals(english.get("tooltip.gt6modern.cover.drain.hosts"), english.get(rejection));
        assertEquals(chinese.get("tooltip.gt6modern.cover.drain.hosts"), chinese.get(rejection));
        assertEquals("Currently supports Bronze and catalog fluid pipes only", english.get(rejection));
        for (var catalog : List.of(english, chinese)) {
            String text = String.join(" ", List.of("collection", "source_environment", "source_neighborhood", "entities", "hosts", "controller").stream()
                .map(key -> catalog.get("tooltip.gt6modern.cover.drain." + key)).toList());
            for (String unsupported : List.of("XP", "Sewage", "Mob Essence", "quanta", "经验", "污物")) {
                assertFalse(text.contains(unsupported), unsupported);
            }
        }
    }
}
