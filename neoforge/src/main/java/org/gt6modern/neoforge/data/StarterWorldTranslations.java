// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Map;

import static org.gt6modern.neoforge.data.StarterMaterialTerms.englishMaterialName;
import static org.gt6modern.neoforge.data.StarterMaterialTerms.simplifiedChineseMaterialName;
import static org.gt6modern.neoforge.data.StarterTranslations.ZH_CN;
import static org.gt6modern.neoforge.data.StarterTranslations.put;

/**
 * B10 (#393 phase 1): worldgen, ore-host, stone-layer and decoration block names, split out of
 * StarterTranslations. Behaviour and strings are unchanged.
 */
final class StarterWorldTranslations {
    private StarterWorldTranslations() {
    }

    static void addBedrockOreFloorTranslations(
        Map<String, String> translations,
        String locale
    ) {
        boolean chinese = locale.equals(ZH_CN);
        put(translations, chinese, "bedrock_ore", "Bedrock Ore", "基岩矿");
        put(
            translations,
            chinese,
            "bedrock_small_ore",
            "Small Bedrock Ore",
            "小型基岩矿"
        );
    }

    /**
     * T127G task 4 deepslate lang-key completion: every registered host-aware ore
     * block family gets a deepslate block name derived from the same reviewed
     * material/form terminology as the stone variant (previously only the four
     * T103 metals had hand-written bootstrap entries).
     */
    static void addDeepslateOreTranslations(Map<String, String> translations, String locale) {
        for (org.gt6modern.neoforge.registration.StarterOreBlockFamilies.Family family
                : org.gt6modern.neoforge.registration.StarterOreBlockFamilies.entries()) {
            String path = family.material().id().value().path();
            translations.put(
                "block.gt6modern." + family.deepslateId().getPath(),
                locale.equals(ZH_CN)
                    ? "深层" + simplifiedChineseMaterialName(path) + "矿石"
                    : "Deepslate " + englishMaterialName(path) + " Ore"
            );
            // T127G task 6 (D092): the legacy oreSmall prefix names both
            // host-aware small-ore blocks.
            if (family.hasSmallOre()) {
                translations.put(
                    "block.gt6modern." + family.smallStoneId().getPath(),
                    locale.equals(ZH_CN)
                        ? "小" + simplifiedChineseMaterialName(path) + "矿石"
                        : "Small " + englishMaterialName(path) + " Ore"
                );
                translations.put(
                    "block.gt6modern." + family.smallDeepslateId().getPath(),
                    locale.equals(ZH_CN)
                        ? "深层小" + simplifiedChineseMaterialName(path) + "矿石"
                        : "Deepslate Small " + englishMaterialName(path) + " Ore"
                );
            }
            if (family.hasNetherrackSmallOre()) {
                translations.put(
                    "block.gt6modern." + family.netherrackSmallId().getPath(),
                    locale.equals(ZH_CN)
                        ? "下界岩小" + simplifiedChineseMaterialName(path) + "矿石"
                        : "Netherrack Small " + englishMaterialName(path) + " Ore"
                );
            }
            if (family.hasSedimentOre()) {
                translations.put("block.gt6modern." + family.gravelOreId().getPath(),
                    locale.equals(ZH_CN)
                        ? "砂砾" + simplifiedChineseMaterialName(path) + "矿石"
                        : "Gravel " + englishMaterialName(path) + " Ore");
                translations.put("block.gt6modern." + family.sandOreId().getPath(),
                    locale.equals(ZH_CN)
                        ? "沙子" + simplifiedChineseMaterialName(path) + "矿石"
                        : "Sand " + englishMaterialName(path) + " Ore");
            }
            if (family.hasGravelSmallOre()) {
                translations.put(
                    "block.gt6modern." + family.gravelSmallId().getPath(),
                    locale.equals(ZH_CN)
                        ? "砂砾小" + simplifiedChineseMaterialName(path) + "矿石"
                        : "Gravel Small " + englishMaterialName(path) + " Ore"
                );
            }
            if (family.hasSandSmallOre()) {
                translations.put(
                    "block.gt6modern." + family.sandSmallId().getPath(),
                    locale.equals(ZH_CN)
                        ? "沙子小" + simplifiedChineseMaterialName(path) + "矿石"
                        : "Sand Small " + englishMaterialName(path) + " Ore"
                );
            }
            // T127G-W-I2 (D100): normal netherrack-hosted ore names.
            if (family.hasNetherrackOre()) {
                translations.put(
                    "block.gt6modern." + family.netherrackOreId().getPath(),
                    locale.equals(ZH_CN)
                        ? "下界岩" + simplifiedChineseMaterialName(path) + "矿石"
                        : "Netherrack " + englishMaterialName(path) + " Ore"
                );
            }
            // T127G-W-END (D122; renumbers the void predeclared D103): the
            // endstone carrier lanes (legacy oreEndstone / oreSmallEndstone
            // host names).
            if (family.hasEndStoneSmallOre()) {
                translations.put(
                    "block.gt6modern." + family.endStoneSmallId().getPath(),
                    locale.equals(ZH_CN)
                        ? "末地石小" + simplifiedChineseMaterialName(path) + "矿石"
                        : "Small " + englishMaterialName(path) + " Ore (End Stone)"
                );
            }
            if (family.hasEndStoneOre()) {
                translations.put(
                    "block.gt6modern." + family.endStoneOreId().getPath(),
                    locale.equals(ZH_CN)
                        ? "末地石" + simplifiedChineseMaterialName(path) + "矿石"
                        : englishMaterialName(path) + " Ore (End Stone)"
                );
            }
        }
    }

    /**
     * T127G task 7 (D093): the Overworld stone-layer block family. English
     * names follow the legacy T120 oreDictionaryNames (GraniteRed/Black carry
     * the legacy {@code setLocal("Red Granite"/"Black Granite")} aliases);
     * deepslate hosts use the same 深层 prefix as the ore family.
     */
    /**
     * T127G task 10 (D097): the decoration block names (legacy LH.add
     * strings of BlocksGT.Sands/BlockDiggable/prismarine/tree saplings;
     * the water fluids use the T127C fluid names).
     */
    static void addDecorBlockTranslations(Map<String, String> translations, String locale) {
        boolean chinese = locale.equals(ZH_CN);
        // Prismarine pair.
        put(translations, chinese, "prismarine_dark", "Dark Prismarine", "暗海晶石");
        put(translations, chinese, "prismarine_light", "Light Prismarine", "亮海晶石");
        // The three GT sand variants (BlockSands.java L34-L36).
        put(translations, chinese, "sand_magnetite", "Black Sand", "黑沙");
        put(translations, chinese, "sand_basaltic_mineral", "Basaltic Black Sand", "玄武岩黑沙");
        put(translations, chinese, "sand_granitic_mineral", "Granitic Black Sand", "花岗岩黑沙");
        // Peat (BlockDiggable.java L38 "Turf").
        put(translations, chinese, "peat", "Turf", "泥炭");
        // Red Clay (BlockDiggable.java L39 "Red Clay"; W-I3a, D101 — the
        // zh name is a verbatim translation pending the T127H review).
        put(translations, chinese, "red_clay", "Red Clay", "红粘土");
        // Ground logs.
        put(translations, chinese, "log_dry", "Dry Log", "干燥的原木");
        put(translations, chinese, "log_rotten", "Rotten Log", "腐朽的原木");
        put(translations, chinese, "log_mossy", "Mossy Log", "长苔的原木");
        put(translations, chinese, "log_frozen", "Frozen Log", "冰冻的原木");
        // Tree logs and leaves.
        put(translations, chinese, "rubber_log", "Rubber Log", "橡胶木原木");
        put(translations, chinese, "rubber_leaves", "Rubber Leaves", "橡胶树叶");
        put(translations, chinese, "rubber_sapling", "Rubber Sapling", "橡胶树苗");
        put(translations, chinese, "maple_log", "Maple Log", "枫木原木");
        put(translations, chinese, "maple_leaves", "Maple Leaves", "枫树叶");
        put(translations, chinese, "maple_sapling", "Maple Sapling", "枫树苗");
        put(translations, chinese, "willow_log", "Willow Log", "柳木原木");
        put(translations, chinese, "willow_leaves", "Willow Leaves", "柳树叶");
        put(translations, chinese, "willow_sapling", "Willow Sapling", "柳树苗");
        put(translations, chinese, "bluemahoe_log", "Blue Mahoe Log", "蓝槿原木");
        put(translations, chinese, "bluemahoe_leaves", "Blue Mahoe Leaves", "蓝槿树叶");
        put(translations, chinese, "bluemahoe_sapling", "Blue Mahoe Sapling", "蓝槿树苗");
        put(translations, chinese, "hazel_log", "Hazel Log", "榛木原木");
        put(translations, chinese, "hazel_leaves", "Hazel Leaves", "榛树叶");
        put(translations, chinese, "hazel_sapling", "Hazel Sapling", "榛树苗");
        put(translations, chinese, "cinnamon_log", "Cinnamon Log", "桂皮原木");
        put(translations, chinese, "cinnamon_leaves", "Cinnamon Leaves", "桂皮树叶");
        put(translations, chinese, "cinnamon_sapling", "Cinnamon Sapling", "桂皮树苗");
        put(translations, chinese, "coconut_log", "Coconut Log", "椰木原木");
        put(translations, chinese, "coconut_leaves", "Coconut Leaves", "椰树叶");
        put(translations, chinese, "coconut_sapling", "Coconut Sapling", "椰树苗");
        put(translations, chinese, "rainbowood_log", "Rainbowood Log", "虹木原木");
        put(translations, chinese, "rainbowood_leaves", "Rainbowood Leaves", "虹木树叶");
        put(translations, chinese, "rainbowood_sapling", "Rainbowood Sapling", "虹木树苗");
        put(translations, chinese, "bluespruce_log", "Blue Spruce Log", "蓝云杉原木");
        put(translations, chinese, "bluespruce_leaves", "Blue Spruce Leaves", "蓝云杉树叶");
        put(translations, chinese, "bluespruce_sapling", "Blue Spruce Sapling", "蓝云杉树苗");
        put(translations, chinese, "rubber_beam", "Rubber Beam", "橡胶木梁");
        translations.put("machine.gt6modern.tree_product.32736", chinese ? "采胶袋" : "Sap Bag");
        translations.put("machine.gt6modern.tree_product.32760", chinese ? "虹木树液孔" : "Rainbowood Sap Hole");
        translations.put("machine.gt6modern.tree_product.32761", chinese ? "枫树树液孔" : "Maple Sap Hole");
        translations.put("machine.gt6modern.tree_product.32762", chinese ? "橡胶树脂孔" : "Rubber Resin Hole");
        put(translations, chinese, "maple_beam", "Maple Beam", "枫木梁");
        put(translations, chinese, "willow_beam", "Willow Beam", "柳木梁");
        put(translations, chinese, "bluemahoe_beam", "Blue Mahoe Beam", "蓝槿木梁");
        put(translations, chinese, "hazel_beam", "Hazel Beam", "榛木梁");
        put(translations, chinese, "cinnamon_beam", "Cinnamon Beam", "桂皮木梁");
        put(translations, chinese, "coconut_beam", "Coconut Beam", "椰木梁");
        put(translations, chinese, "rainbowood_beam", "Rainbowood Beam", "虹木梁");
        put(translations, chinese, "bluespruce_beam", "Blue Spruce Beam", "蓝云杉木梁");
        // Plants.
        put(translations, chinese, "sticks", "Sticks", "树枝");
        put(translations, chinese, "glowtus", "Glowtus", "发光莲花");
        String[] lilyEnglish = {"Black", "Red", "Green", "Brown", "Blue", "Purple", "Cyan", "Light Gray", "Gray", "Pink", "Lime", "Yellow", "Light Blue", "Magenta", "Orange", "White"};
        String[] lilyChinese = {"黑色", "红色", "绿色", "棕色", "蓝色", "紫色", "青色", "淡灰色", "灰色", "粉色", "黄绿色", "黄色", "淡蓝色", "品红色", "橙色", "白色"};
        for (int color = 0; color < 16; color++) translations.put("block.gt6modern.glowtus.variant." + color,
            chinese ? lilyChinese[color] + "发光莲花" : lilyEnglish[color] + " Glowtus");
        put(translations, chinese, "fluid_spring_indicator_grass", "Fluid Spring Indicator Grass", "流体泉指示草");
        put(translations, chinese, "bush", "Bush", "灌木丛");
    }

    /** Legacy BlockFlowersA/B display names, keyed by stable modern blocks. */
    static void addBedrockIndicatorFlowerTranslations(
        Map<String, String> translations,
        String locale
    ) {
        boolean chinese = locale.equals(ZH_CN);
        put(translations, chinese, "bedrock_indicator_altered_andesite_buckwheat",
            "Altered Andesite Buckwheat", "蚀变安山岩荞麦");
        put(translations, chinese, "bedrock_indicator_crosby_buckwheat",
            "Crosby Buckwheat", "克罗斯比荞麦");
        put(translations, chinese, "bedrock_indicator_alpine_catchfly",
            "Alpine Catchfly", "高山蝇子草");
        put(translations, chinese, "bedrock_indicator_viola_calaminaria",
            "Viola Calaminaria", "锌堇菜");
        put(translations, chinese, "bedrock_indicator_thlaspi_lereschianum",
            "Thlaspi Lereschianum", "莱雷希亚菥蓂");
        put(translations, chinese, "bedrock_indicator_tufted_evening_primrose",
            "Tufted Evening Primrose", "丛生月见草");
        put(translations, chinese, "bedrock_indicator_narcissus_sheldonia",
            "Narcissus Sheldonia", "雪多尼亚水仙");
        put(translations, chinese, "bedrock_indicator_orechid",
            "Orechid", "矿兰");
        put(translations, chinese, "bedrock_indicator_vindicator_flower",
            "Vindicator Flower", "稀土指示花");
        put(translations, chinese, "bedrock_indicator_artemisia_tridentata",
            "Artemisia Tridentata", "三齿蒿");
        put(translations, chinese, "bedrock_indicator_atriplex_canescens",
            "Atriplex Canescens", "灰白滨藜");
        put(translations, chinese, "bedrock_indicator_desert_trumpet",
            "Desert Trumpet", "沙漠号角花");
        put(translations, chinese, "bedrock_indicator_becium_homblei",
            "Becium Homblei", "霍姆布莱贝西姆草");
        put(translations, chinese, "bedrock_indicator_princes_plume",
            "Prince's Plume", "王子羽花");
        put(translations, chinese, "bedrock_indicator_thompsons_locoweed",
            "Thompsons Locoweed", "汤普森疯草");
        put(translations, chinese, "bedrock_indicator_pandanus_candelabrum",
            "Pandanus Candelabrum", "烛台露兜树");
        put(translations, chinese, "bedrock_indicator_tungstus",
            "Tungstus", "钨花");
    }

    /** T127G-W-F2b (D105): legacy BlockDiggable L52/L55-L57 names. */
    static void addColoredClayPitTranslations(
        Map<String, String> translations,
        String locale
    ) {
        boolean chinese = locale.equals(ZH_CN);
        put(translations, chinese, "brown_clay", "Brown Clay", "棕色黏土");
        put(translations, chinese, "yellow_clay", "Yellow Clay (Bentonite)", "黄色黏土（膨润土）");
        put(translations, chinese, "blue_clay", "Blue Clay (Palygorskite)", "蓝色黏土（坡缕石）");
        put(translations, chinese, "white_clay", "White Clay (Kaolinite)", "白色黏土（高岭石）");
    }

    static void addStoneLayerTranslations(Map<String, String> translations, String locale) {
        boolean chinese = locale.equals(ZH_CN);
        for (var entry : org.gt6modern.core.worldgen.StoneLayerOreHosts.entries()) {
            String hostPath = entry.host().path().replaceFirst("^deepslate_", "");
            String host = entry.host().namespace().equals("minecraft")
                ? (chinese ? "石" : "Stone")
                : (chinese ? stoneLayerChineseName(hostPath) : stoneLayerEnglishName(hostPath));
            String ore = entry.material().value().path();
            String name = chinese
                ? (entry.deepslate() ? "深层" : "") + host + "·" + (entry.small() ? "小" : "")
                    + simplifiedChineseMaterialName(ore) + "矿石"
                : (entry.deepslate() ? "Deepslate " : "") + host + " " + (entry.small() ? "Small " : "")
                    + englishMaterialName(ore) + " Ore";
            translations.put("block.gt6modern." + entry.id().path(), name);
        }
        for (var definition
                : org.gt6modern.core.worldgen.OverworldStoneLayers.layers()) {
            if (!definition.stoneBlock().namespace().equals("gt6modern")) {
                continue;
            }
            // D118 noDeep entries keep sulfur/lignite as semantic materials,
            // but their clean-install physical presentation is Granite.
            String path = definition.stoneBlock().path();
            String english = stoneLayerEnglishName(path);
            String chineseName = stoneLayerChineseName(path);
            translations.put(
                "block.gt6modern." + definition.stoneBlock().path(),
                chinese ? chineseName : english
            );
            translations.put(
                "block.gt6modern." + definition.deepslateBlock().path(),
                chinese ? "深层" + chineseName : "Deepslate " + english
            );
            translations.put("block.gt6modern.cobble_" + path,
                chinese ? chineseName + "圆石" : english + " Cobblestone");
            translations.put("block.gt6modern.mossy_" + path,
                chinese ? "苔藓" + chineseName + "圆石" : "Mossy " + english + " Cobblestone");
        }
    }

    static String stoneLayerEnglishName(String path) {
        return switch (path) {
            case "basalt" -> "Basalt";
            case "andesite" -> "Andesite";
            case "marble" -> "Marble";
            case "limestone" -> "Limestone";
            case "granite_black" -> "Black Granite"; // legacy setLocal alias, MT.java L3830
            case "granite_red" -> "Red Granite"; // legacy setLocal alias, MT.java L3829
            case "granite" -> "Granite";
            case "diorite" -> "Diorite";
            case "komatiite" -> "Komatiite";
            case "kimberlite" -> "Kimberlite";
            case "greenschist" -> "Green Schist";
            case "blueschist" -> "Blue Schist";
            case "shale" -> "Shale";
            case "slate" -> "Slate";
            case "quartzite" -> "Quartzite";
            default -> throw new IllegalArgumentException(
                "Unknown stone layer rock: " + path
            );
        };
    }

    static String stoneLayerChineseName(String path) {
        return switch (path) {
            case "basalt" -> "玄武岩";
            case "andesite" -> "安山岩";
            case "marble" -> "大理石";
            case "limestone" -> "石灰岩";
            case "granite_black" -> "黑花岗岩";
            case "granite_red" -> "红花岗岩";
            case "granite" -> "花岗岩";
            case "diorite" -> "闪长岩";
            case "komatiite" -> "科马提岩";
            case "kimberlite" -> "金伯利岩";
            case "greenschist" -> "绿片岩";
            case "blueschist" -> "蓝片岩";
            case "shale" -> "页岩";
            case "slate" -> "板岩";
            case "quartzite" -> "石英岩";
            default -> throw new IllegalArgumentException(
                "Unknown stone layer rock: " + path
            );
        };
    }
}
