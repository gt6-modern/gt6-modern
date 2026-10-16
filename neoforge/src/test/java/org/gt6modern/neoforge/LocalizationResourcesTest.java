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

    @Test void retrieverStaticGuidanceAndSampleFeedbackAreRealBilingualCatalogKeys() throws IOException {
        var english = loadCatalog("en_us"); var chinese = loadCatalog("zh_cn");
        for (String key : new String[] {"message.gt6modern.cover.retriever.sample", "message.gt6modern.cover.retriever.empty",
                "message.gt6modern.cover.retriever.invalid", "message.gt6modern.cover.retriever.normal",
                "message.gt6modern.cover.retriever.inverted", "tooltip.gt6modern.cover.retriever.no_nbt",
                "tooltip.gt6modern.cover.retriever.screwdriver", "tooltip.gt6modern.cover.retriever.soft_hammer"}) {
            assertTrue(english.containsKey(key), key); assertTrue(chinese.containsKey(key), key);
            assertNotEquals(english.get(key), chinese.get(key), key);
        }
        assertEquals("Filter sample: %1$s", english.get("message.gt6modern.cover.retriever.sample"));
        assertEquals("过滤样本：%1$s", chinese.get("message.gt6modern.cover.retriever.sample"));
    }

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

    @Test
    void allTenConveyorNamesRetainTheirExactSourceTierInBothPackagedLocales() throws IOException {
        var english = loadCatalog("en_us");
        var chinese = loadCatalog("zh_cn");
        for (String row : java.util.List.of("12040:ULV", "12041:LV", "12042:MV", "12043:HV", "12044:EV",
                "12045:IV", "12046:LuV", "12047:ZPM", "12048:UV", "12049:PUV1")) {
            String[] source = row.split(":");
            String key = "item.gt6modern.standalone_multi_item_technological_" + source[0];
            assertEquals("Compact Electric Conveyor (" + source[1] + ")", english.get(key));
            assertEquals("紧凑型电动输送带（" + source[1] + "）", chinese.get(key));
        }
    }

    @Test
    void conveyorTooltipsAndFeedbackArePackagedInBothLocalesWithTheSameIntervalArgument() throws IOException {
        var english = loadCatalog("en_us");
        var chinese = loadCatalog("zh_cn");
        var expected = Map.of(
            "tooltip.gt6modern.cover.conveyor.interval", new String[] {
                "Transfers up to one stack every %1$s ticks", "每 %1$s 游戏刻最多搬运一组物品"},
            "tooltip.gt6modern.cover.conveyor.screwdriver", new String[] {
                "Screwdriver: reverse transfer direction", "螺丝刀：切换搬运方向"},
            "tooltip.gt6modern.cover.conveyor.controller", new String[] {
                "Cover controller: stop or resume transfer", "覆板控制器：停止或恢复搬运"},
            "tooltip.gt6modern.cover.conveyor.pipe_import", new String[] {
                "Conveyors on item pipes always import into the pipe", "物品管道上的输送带始终向管道内输入"},
            "message.gt6modern.cover.conveyor.outward", new String[] {
                "Conveyor: exporting", "输送带：向外输出"},
            "message.gt6modern.cover.conveyor.inward", new String[] {
                "Conveyor: importing", "输送带：向内输入"},
            "message.gt6modern.cover.conveyor.unsupported_host", new String[] {
                "This host does not currently support Conveyor Covers", "当前宿主暂不支持输送带覆板"}
        );
        expected.forEach((key, values) -> {
            assertEquals(values[0], english.get(key));
            assertEquals(values[1], chinese.get(key));
        });
        Language original = Language.getInstance();
        Component interval = Component.translatable("tooltip.gt6modern.cover.conveyor.interval", 512);
        Component tierName = Component.translatable("item.gt6modern.standalone_multi_item_technological_12049");
        try {
            Language.inject(new MapLanguage(english));
            assertEquals("Transfers up to one stack every 512 ticks", interval.getString());
            assertEquals("Compact Electric Conveyor (PUV1)", tierName.getString());
            Language.inject(new MapLanguage(chinese));
            assertEquals("每 512 游戏刻最多搬运一组物品", interval.getString());
            assertEquals("紧凑型电动输送带（PUV1）", tierName.getString());
        } finally {
            Language.inject(original);
        }
    }

    @Test
    void allTenPumpNamesRetainTheirExactSourceTierInBothPackagedLocales() throws IOException {
        var english = loadCatalog("en_us");
        var chinese = loadCatalog("zh_cn");
        for (String row : java.util.List.of("12020:ULV", "12021:LV", "12022:MV", "12023:HV", "12024:EV",
                "12025:IV", "12026:LuV", "12027:ZPM", "12028:UV", "12029:PUV1")) {
            String[] source = row.split(":");
            String key = "item.gt6modern.standalone_multi_item_technological_" + source[0];
            assertEquals("Compact Electric Pump (" + source[1] + ")", english.get(key));
            assertEquals("紧凑型电动泵（" + source[1] + "）", chinese.get(key));
        }
    }

    @Test
    void pumpTooltipsAndFeedbackArePackagedInBothLocalesWithTheSameIntervalArgument() throws IOException {
        var english = loadCatalog("en_us");
        var chinese = loadCatalog("zh_cn");
        var expected = Map.of(
            "tooltip.gt6modern.cover.pump.throughput", new String[] {
                "Transfers up to %1$s L of fluid every 20 ticks", "每 20 游戏刻最多搬运 %1$s 升流体"},
            "tooltip.gt6modern.cover.pump.no_world_fluid", new String[] {
                "Transfers stored fluid only; does not pump world fluids", "只搬运容器中的流体；不会抽取世界流体"},
            "tooltip.gt6modern.cover.pump.screwdriver", new String[] {
                "Screwdriver: reverse transfer direction", "螺丝刀：切换搬运方向"},
            "tooltip.gt6modern.cover.pump.controller", new String[] {
                "Cover controller: stop or resume transfer", "覆板控制器：停止或恢复搬运"},
            "tooltip.gt6modern.cover.pump.pipe_import", new String[] {
                "Pumps on fluid pipes always import into the pipe", "流体管道上的泵始终向管道内输入"},
            "message.gt6modern.cover.pump.outward", new String[] {
                "Pump: exporting", "泵：向外输出"},
            "message.gt6modern.cover.pump.inward", new String[] {
                "Pump: importing", "泵：向内输入"},
            "message.gt6modern.cover.pump.unsupported_host", new String[] {
                "This host does not currently support Pump Covers", "当前宿主暂不支持泵覆板"}
        );
        expected.forEach((key, values) -> {
            assertEquals(values[0], english.get(key));
            assertEquals(values[1], chinese.get(key));
        });
        Language original = Language.getInstance();
        Component interval = Component.translatable("tooltip.gt6modern.cover.pump.throughput", 65536000);
        Component tierName = Component.translatable("item.gt6modern.standalone_multi_item_technological_12029");
        try {
            Language.inject(new MapLanguage(english));
            assertEquals("Transfers up to 65536000 L of fluid every 20 ticks", interval.getString());
            assertEquals("Compact Electric Pump (PUV1)", tierName.getString());
            Language.inject(new MapLanguage(chinese));
            assertEquals("每 20 游戏刻最多搬运 65536000 升流体", interval.getString());
            assertEquals("紧凑型电动泵（PUV1）", tierName.getString());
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
