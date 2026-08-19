// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.junit.jupiter.api.Test;

class LocalizationResourcesTest {
    private static final String DESCRIPTION_KEY =
        "fml.menu.mods.info.description.gt6modern";

    @Test
    void bootstrapLocalesArePackagedAndDistinct() throws IOException {
        String english = loadLocale("en_us");
        String simplifiedChinese = loadLocale("zh_cn");

        assertTrue(english.contains(DESCRIPTION_KEY));
        assertTrue(simplifiedChinese.contains(DESCRIPTION_KEY));
        assertNotEquals(english, simplifiedChinese);
    }

    @Test
    void thirdLocaleCanBeAddedAsResourcesOnly() throws IOException {
        String testLocale = loadLocale("en_ud");

        assertTrue(testLocale.contains(DESCRIPTION_KEY));
        assertTrue(testLocale.contains("[Test locale]"));
    }

    @Test
    void theSameComponentResolvesInTheSelectedClientLanguage() throws IOException {
        Language original = Language.getInstance();
        Component description = Component.translatable(DESCRIPTION_KEY);

        try {
            Language.inject(new MapLanguage(loadCatalog("en_us")));
            assertEquals(
                "A modern, maintainable behavioral port of GregTech 6.",
                description.getString()
            );

            Language.inject(new MapLanguage(loadCatalog("zh_cn")));
            assertEquals(
                "面向现代 Minecraft、可维护的 GregTech 6 行为移植。",
                description.getString()
            );
        } finally {
            Language.inject(original);
        }
    }

    private static String loadLocale(String locale) throws IOException {
        String path = "/assets/gt6modern/lang/" + locale + ".json";
        try (InputStream stream = LocalizationResourcesTest.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IOException("Missing locale resource: " + path);
            }
            return new String(stream.readAllBytes(), UTF_8);
        }
    }

    private static Map<String, String> loadCatalog(String locale) throws IOException {
        String path = "/assets/gt6modern/lang/" + locale + ".json";
        Map<String, String> translations = new HashMap<>();
        try (InputStream stream = LocalizationResourcesTest.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IOException("Missing locale resource: " + path);
            }
            Language.loadFromJson(stream, translations::put);
        }
        return translations;
    }

    private static final class MapLanguage extends Language {
        private final Map<String, String> translations;

        private MapLanguage(Map<String, String> translations) {
            this.translations = Map.copyOf(translations);
        }

        @Override
        public String getOrDefault(String key, String fallback) {
            return translations.getOrDefault(key, fallback);
        }

        @Override
        public boolean has(String key) {
            return translations.containsKey(key);
        }

        @Override
        public boolean isDefaultRightToLeft() {
            return false;
        }

        @Override
        public FormattedCharSequence getVisualOrder(FormattedText text) {
            return FormattedCharSequence.forward(text.getString(), Style.EMPTY);
        }
    }
}
