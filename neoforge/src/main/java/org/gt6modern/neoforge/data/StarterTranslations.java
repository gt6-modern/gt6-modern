// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import org.gt6modern.neoforge.registration.MaterialFormRegistration;
import org.gt6modern.neoforge.registration.StarterRegistrationPlan;
import org.gt6modern.neoforge.data.generated.GeneratedBulkMaterialPresentation;
import org.gt6modern.core.content.CompleteContentCatalog;
import org.gt6modern.core.content.ContentKind;
import org.gt6modern.core.content.FormCatalogEntry;
import org.gt6modern.core.material.MaterialCatalog;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.fluid.CompleteFluidCatalog;
import org.gt6modern.core.machine.MachineFamily;
import org.gt6modern.neoforge.item.MaterialFormItem;

/** Deterministic starter translation catalogs derived from domain registrations. */
public final class StarterTranslations {
    public static final String EN_US = "en_us";
    public static final String ZH_CN = "zh_cn";

    private StarterTranslations() {
    }

    public static Map<String, String> catalog(String locale) {
        Map<String, String> translations = new TreeMap<>();
        addBootstrapTranslations(translations, locale);
        for (MaterialFormRegistration registration : StarterRegistrationPlan.materialFormItems()) {
            translations.put(
                translationKey(registration),
                displayName(registration, locale)
            );
        }
        addDeepslateOreTranslations(translations, locale);
        addBedrockOreFloorTranslations(translations, locale);
        addStoneLayerTranslations(translations, locale);
        addDecorBlockTranslations(translations, locale);
        addBedrockIndicatorFlowerTranslations(translations, locale);
        addColoredClayPitTranslations(translations, locale);
        addCompleteCatalogTranslations(translations, locale);
        return Collections.unmodifiableMap(translations);
    }

    private static void addBedrockOreFloorTranslations(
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
    private static void addDeepslateOreTranslations(Map<String, String> translations, String locale) {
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
    private static void addDecorBlockTranslations(Map<String, String> translations, String locale) {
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
        // Plants.
        put(translations, chinese, "sticks", "Sticks", "树枝");
        put(translations, chinese, "glowtus", "Glowtus", "发光莲花");
        put(translations, chinese, "fluid_spring_indicator_grass", "Fluid Spring Indicator Grass", "流体泉指示草");
        put(translations, chinese, "bush", "Bush", "灌木丛");
    }

    private static void put(
        Map<String, String> translations, boolean chinese,
        String path, String english, String chineseName
    ) {
        translations.put(
            "block.gt6modern." + path,
            chinese ? chineseName : english
        );
    }

    /** Legacy BlockFlowersA/B display names, keyed by stable modern blocks. */
    private static void addBedrockIndicatorFlowerTranslations(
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
    private static void addColoredClayPitTranslations(
        Map<String, String> translations,
        String locale
    ) {
        boolean chinese = locale.equals(ZH_CN);
        put(translations, chinese, "brown_clay", "Brown Clay", "棕色黏土");
        put(translations, chinese, "yellow_clay", "Yellow Clay (Bentonite)", "黄色黏土（膨润土）");
        put(translations, chinese, "blue_clay", "Blue Clay (Palygorskite)", "蓝色黏土（坡缕石）");
        put(translations, chinese, "white_clay", "White Clay (Kaolinite)", "白色黏土（高岭石）");
    }

    private static void addStoneLayerTranslations(Map<String, String> translations, String locale) {
        boolean chinese = locale.equals(ZH_CN);
        for (var definition
                : org.gt6modern.core.worldgen.OverworldStoneLayers.layers()) {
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
        }
    }

    private static String stoneLayerEnglishName(String path) {
        return switch (path) {
            case "basalt" -> "Basalt";
            case "andesite" -> "Andesite";
            case "marble" -> "Marble";
            case "limestone" -> "Limestone";
            case "granite_black" -> "Black Granite"; // legacy setLocal alias, MT.java L3830
            case "granite_red" -> "Red Granite"; // legacy setLocal alias, MT.java L3829
            case "granite" -> "Granite";
            case "diorite" -> "Diorite";
            default -> throw new IllegalArgumentException(
                "Unknown stone layer rock: " + path
            );
        };
    }

    private static String stoneLayerChineseName(String path) {
        return switch (path) {
            case "basalt" -> "玄武岩";
            case "andesite" -> "安山岩";
            case "marble" -> "大理石";
            case "limestone" -> "石灰岩";
            case "granite_black" -> "黑花岗岩";
            case "granite_red" -> "红花岗岩";
            case "granite" -> "花岗岩";
            case "diorite" -> "闪长岩";
            default -> throw new IllegalArgumentException(
                "Unknown stone layer rock: " + path
            );
        };
    }

    private static void addCompleteCatalogTranslations(
        Map<String, String> translations,
        String locale
    ) {
        CompleteContentCatalog content = CompleteContentCatalog.loadDefault();
        MaterialCatalog materials = MaterialCatalog.loadDefault();
        content.variants().keySet().forEach(materialId -> {
            String english = materials.get(materialId).orElseThrow().oreDictionaryName();
            translations.put(
                MaterialFormItem.materialTranslationKey(materialId),
                locale.equals(ZH_CN) ? chineseMaterialName(materialId.value().path(), english) : english
            );
        });
        content.activeForms().forEach(form -> {
            translations.put(
                "form.gt6modern." + form.path(),
                locale.equals(ZH_CN) ? chineseFormPattern(form) : englishFormPattern(form)
            );
            String domain = form.kind() == ContentKind.BLOCK ? "block" : "item";
            translations.put(
                domain + ".gt6modern." + form.registryPath(),
                locale.equals(ZH_CN)
                    ? "未指定材料的GT6形态：" + title(form.path())
                    : "Unconfigured GT6 form: " + title(form.path())
            );
        });
        translations.put(
            "item.gt6modern.invalid_material_form",
            locale.equals(ZH_CN) ? "无效的材料/形态组合" : "Invalid material/form combination"
        );
        content.standaloneItems().forEach(entry -> translations.put(
            "item.gt6modern." + entry.registryPath(),
            locale.equals(ZH_CN) ? entry.zhCn() : entry.enUs()
        ));
        content.standaloneBlocks().forEach(entry -> translations.put(
            "block.gt6modern." + entry.registryPath(),
            locale.equals(ZH_CN) ? entry.zhCn() : entry.enUs()
        ));
        CompleteFluidCatalog.loadDefault().entries().forEach(entry -> {
            String path = entry.id().value().path();
            String name = locale.equals(ZH_CN) ? entry.zhCn() : entry.enUs();
            translations.put("fluid_type.gt6modern." + path, name);
            translations.put(
                "item.gt6modern." + path + "_bucket",
                locale.equals(ZH_CN) ? name + "桶" : name + " Bucket"
            );
        });
    }

    private static String englishFormPattern(FormCatalogEntry form) {
        String pattern = (form.preMaterial() + "%1$s" + form.postMaterial()).strip();
        return pattern.equals("%1$s") ? "%1$s " + title(form.path()) : pattern;
    }

    private static String chineseFormPattern(FormCatalogEntry form) {
        return "%1$s·" + chineseFormName(form.path());
    }

    private static String chineseFormName(String path) {
        String lower = path.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("dust")) return "粉";
        if (lower.contains("ingot")) return "锭";
        if (lower.contains("nugget")) return "粒";
        if (lower.contains("plate")) return "板";
        if (lower.contains("gear")) return "齿轮";
        if (lower.contains("wire")) return "线材";
        if (lower.contains("cable")) return "电缆";
        if (lower.contains("pipe")) return "管道";
        if (lower.contains("ore")) return "矿石";
        if (lower.contains("crushed")) return "粉碎矿";
        if (lower.contains("gem")) return "宝石";
        if (lower.contains("tool_head")) return "工具头";
        if (lower.contains("armor")) return "护甲部件";
        if (lower.contains("block")) return "方块";
        if (lower.contains("stick") || lower.contains("rod")) return "杆";
        if (lower.contains("bolt")) return "螺栓";
        if (lower.contains("screw")) return "螺丝";
        if (lower.contains("spring")) return "弹簧";
        if (lower.contains("ring")) return "环";
        if (lower.contains("foil")) return "箔";
        if (lower.contains("rotor")) return "转子";
        if (lower.contains("lens")) return "透镜";
        return "形态（" + title(path) + "）";
    }

    private static String chineseMaterialName(String path, String fallback) {
        return switch (path) {
            case "copper" -> "铜";
            case "iron" -> "铁";
            case "gold" -> "金";
            case "tin" -> "锡";
            case "bronze" -> "青铜";
            case "silver" -> "银";
            case "lead" -> "铅";
            case "zinc" -> "锌";
            case "nickel" -> "镍";
            case "aluminium" -> "铝";
            case "tungsten" -> "钨";
            case "titanium" -> "钛";
            case "platinum" -> "铂";
            case "water" -> "水";
            case "steam" -> "蒸汽";
            case "wood" -> "木材";
            case "stone" -> "石头";
            case "diamond" -> "钻石";
            case "emerald" -> "绿宝石";
            // T127H-TERMS batch 1: first 214 reviewed Simplified Chinese
            // material terms (elements/isotopes, compounds, alloys, minerals,
            // rocks, woods, foods, fuels) - part of the 1354-entry zh==en
            // backlog; remaining ~1140 follow in rolling batches.
            // Superheavy elements without BMP glyphs stay on the English
            // fallback until a font-safe policy exists (T127H review).
            case "acacia" -> "金合欢木";
            case "actinium" -> "锕";
            case "alder" -> "桤木";
            case "alexandrite" -> "变石";
            case "almond" -> "杏仁";
            case "alumina" -> "氧化铝";
            case "aluminium_alloy" -> "铝合金";
            case "aluminium_brass" -> "铝黄铜";
            case "aluminium_fluoride" -> "氟化铝";
            case "aluminium_hydroxide" -> "氢氧化铝";
            case "alunite" -> "明矾石";
            case "amazonite" -> "天河石";
            case "americium" -> "镅";
            case "americium_241" -> "镅-241";
            case "americium_242" -> "镅-242";
            case "ammonia" -> "氨";
            case "ancient_debris" -> "远古残骸";
            case "andesite" -> "安山岩";
            case "annealed_copper" -> "退火铜";
            case "anthracite" -> "无烟煤";
            case "antimony" -> "锑";
            case "applewood" -> "苹果木";
            case "aqua_regia" -> "王水";
            case "argon" -> "氩";
            case "arsenic" -> "砷";
            case "arsenic_bronze" -> "砷青铜";
            case "arsenic_copper" -> "砷铜";
            case "ashes" -> "灰烬";
            case "ashwood" -> "白蜡木";
            case "aspen" -> "山杨木";
            case "astatine" -> "砹";
            case "azurite" -> "蓝铜矿";
            case "balsa" -> "轻木";
            case "bamboo" -> "竹子";
            case "baobab" -> "猴面包树木";
            case "barite" -> "重晶石";
            case "barium" -> "钡";
            case "bark" -> "树皮";
            case "barley" -> "大麦";
            case "basalt" -> "玄武岩";
            case "basaltic_mineral_sand" -> "玄武质矿物砂";
            case "bastnasite" -> "氟碳铈矿";
            case "battery_alloy" -> "蓄电池合金";
            case "bedrock" -> "基岩";
            case "beech" -> "山毛榉木";
            case "bentonite" -> "膨润土";
            case "berkelium" -> "锫";
            case "beryllium" -> "铍";
            case "beryllium_7" -> "铍-7";
            case "beryllium_8" -> "铍-8";
            case "bio_fuel" -> "生物燃料";
            case "biomass" -> "生物质";
            case "biotite" -> "黑云母";
            case "birch" -> "白桦木";
            case "bischofite" -> "水氯镁石";
            case "bismuth_bronze" -> "铋青铜";
            case "bixbite" -> "红绿柱石";
            case "black_aventurine" -> "黑砂金石";
            case "black_bronze" -> "黑青铜";
            case "black_end_sand" -> "黑色末地沙";
            case "black_fluorite" -> "黑萤石";
            case "black_steel" -> "黑钢";
            case "blackstone" -> "黑石";
            case "blue_alloy" -> "蓝合金";
            case "blue_aventurine" -> "蓝砂金石";
            case "blue_fluorite" -> "蓝萤石";
            case "blue_jasper" -> "蓝碧玉";
            case "blue_steel" -> "蓝钢";
            case "blueschist" -> "蓝片岩";
            case "bone" -> "骨头";
            case "boron" -> "硼";
            case "boron_11" -> "硼-11";
            case "boxwood" -> "黄杨木";
            case "brass" -> "黄铜";
            case "brazilwood" -> "苏木";
            case "bromargyrite" -> "溴银矿";
            case "bromine" -> "溴";
            case "brown_aventurine" -> "棕砂金石";
            case "butane" -> "丁烷";
            case "butter" -> "黄油";
            case "butternutwood" -> "灰胡桃木";
            case "cadmium" -> "镉";
            case "caesium" -> "铯";
            case "calcite" -> "方解石";
            case "calcium" -> "钙";
            case "calcium_chloride" -> "氯化钙";
            case "calcium_sulfate" -> "硫酸钙";
            case "californium" -> "锎";
            case "carbon" -> "碳";
            case "carbon_13" -> "碳-13";
            case "carbon_14" -> "碳-14";
            case "carbon_dioxide" -> "二氧化碳";
            case "carbon_monoxide" -> "一氧化碳";
            case "carbon_trioxide" -> "三氧化碳";
            case "cast_iron" -> "铸铁";
            case "cedar" -> "雪松木";
            case "celestine" -> "天青石";
            case "ceramic" -> "陶瓷";
            case "cerium" -> "铈";
            case "chalk" -> "白垩";
            case "charcoal" -> "木炭";
            case "cheese" -> "奶酪";
            case "cherrywood" -> "樱桃木";
            case "chert" -> "燧石岩";
            case "chestnutwood" -> "栗木";
            case "chili" -> "辣椒";
            case "chlorine" -> "氯";
            case "chloroauric_acid" -> "氯金酸";
            case "chloroplatinic_acid" -> "氯铂酸";
            case "chocolate" -> "巧克力";
            case "chromium" -> "铬";
            case "chromium_dioxide" -> "二氧化铬";
            case "cinnamon" -> "肉桂";
            case "cinnamonwood" -> "肉桂木";
            case "citruswood" -> "柑橘木";
            case "clay" -> "黏土";
            case "clay_brick" -> "黏土砖";
            case "cobalt" -> "钴";
            case "cobalt_60" -> "钴-60";
            case "cobalt_brass" -> "钴黄铜";
            case "cocoa" -> "可可";
            case "cocobolowood" -> "黄檀木";
            case "coconutwood" -> "椰木";
            case "coffee" -> "咖啡";
            case "concrete" -> "混凝土";
            case "constantan" -> "康铜";
            case "corn" -> "玉米";
            case "creosote" -> "杂酚油";
            case "crude_oil" -> "原油";
            case "cryolite" -> "冰晶石";
            case "curium" -> "锔";
            case "curry" -> "咖喱";
            case "cypress" -> "柏木";
            case "dacite" -> "英安岩";
            case "damascus_steel" -> "大马士革钢";
            case "dark_ashes" -> "暗色灰烬";
            case "dark_matter" -> "暗物质";
            case "dark_oak" -> "深色橡木";
            case "datolite" -> "硅钙硼石";
            case "deepslate" -> "深板岩";
            case "deuterium" -> "氘";
            case "diatomite" -> "硅藻土";
            case "diesel" -> "柴油";
            case "dioptase" -> "透视石";
            case "diorite" -> "闪长岩";
            case "disulfuric_acid" -> "二硫酸";
            case "dolomite" -> "白云石";
            case "douglas_fir" -> "花旗松木";
            case "duralumin" -> "硬铝";
            case "dynamite" -> "炸药";
            case "dysprosium" -> "镝";
            case "ebony" -> "乌木";
            case "eclogite" -> "榴辉岩";
            case "einsteinium" -> "锿";
            case "electrical_steel" -> "电工钢";
            case "electron" -> "电子";
            case "electrum" -> "琥珀金";
            case "elm" -> "榆木";
            case "emery" -> "刚玉砂";
            case "endstone" -> "末地石";
            case "epidote" -> "绿帘石";
            case "erbium" -> "铒";
            case "ethanol" -> "乙醇";
            case "europium" -> "铕";
            case "fermium" -> "镄";
            case "ferric_chloride" -> "氯化铁";
            case "ferric_oxyhydroxide" -> "羟基氧化铁";
            case "ferrous_chloride" -> "氯化亚铁";
            case "fish_oil" -> "鱼油";
            case "flint" -> "燧石";
            case "fluorine" -> "氟";
            case "fluorite" -> "萤石";
            case "francium" -> "钫";
            case "fresh_water" -> "淡水";
            case "fuel" -> "燃料";
            case "gabbro" -> "辉长岩";
            case "gadolinium" -> "钆";
            case "gallium" -> "镓";
            case "garnet_sand" -> "石榴石砂";
            case "germanium" -> "锗";
            case "glass" -> "玻璃";
            case "glycerol" -> "甘油";
            case "gneiss" -> "片麻岩";
            case "gold_198" -> "金-198";
            case "hafnium" -> "铪";
            case "helium" -> "氦";
            case "holmium" -> "钬";
            case "hydrogen" -> "氢";
            case "indium" -> "铟";
            case "iodine" -> "碘";
            case "jade" -> "玉";
            case "junglewood" -> "丛林木";
            case "kanthal" -> "铁铬铝合金";
            case "kaolinite" -> "高岭石";
            case "kapok" -> "木棉";
            case "kerosine" -> "煤油";
            case "kimberlite" -> "金伯利岩";
            case "komatiite" -> "科马提岩";
            case "krypton" -> "氪";
            case "kyanite" -> "蓝晶石";
            case "larch" -> "落叶松木";
            case "latex" -> "乳胶";
            case "lava" -> "熔岩";
            case "lawrencium" -> "铹";
            case "lazurite" -> "青金石";
            case "leather" -> "皮革";
            case "licorice" -> "甘草";
            case "lignite" -> "褐煤";
            case "lignite_coke" -> "褐煤焦";
            case "limestone" -> "石灰岩";
            case "limewood" -> "椴木";
            case "lin_oil" -> "亚麻籽油";
            case "lithium" -> "锂";
            case "lithium_6" -> "锂-6";
            // T127H-TERMS batch 2: 300 more reviewed terms - priority 1
            // ores/minerals (garnet family, tungstates, gem color
            // variants, vitriols), priority 2 petrology (schists,
            // greywacke, rhyolite, planet rocks), priority 3 chemical
            // intermediates, elements and isotopes (uranium/plutonium
            // families, rare earths; BMP glyphs only). Backlog 1140 -> 840.
            case "almandine" -> "铁铝榴石";
            case "amber" -> "琥珀";
            case "amethyst" -> "紫水晶";
            case "andradite" -> "钙铁榴石";
            case "apatite" -> "磷灰石";
            case "aquamarine" -> "海蓝宝石";
            case "arsenopyrite" -> "砷黄铁矿";
            case "balas_ruby" -> "巴拉斯红宝石";
            case "bauxite" -> "铝土矿";
            case "black_vitriol" -> "黑矾";
            case "blue_diamond" -> "蓝钻石";
            case "blue_phosphorus" -> "蓝磷";
            case "blue_sapphire" -> "蓝宝石";
            case "blue_vitriol" -> "蓝矾";
            case "borax" -> "硼砂";
            case "carborundum" -> "金刚砂";
            case "cassiterite" -> "锡石";
            case "cat_s_eye" -> "猫眼石";
            case "chalcopyrite" -> "黄铜矿";
            case "chromite" -> "铬铁矿";
            case "cinnabar" -> "朱砂";
            case "cobalt_hexahydrate" -> "六水合钴";
            case "cobaltite" -> "辉钴矿";
            case "coltan" -> "钶钽铁矿";
            case "columbite" -> "铌铁矿";
            case "cooperite" -> "硫铂矿";
            case "copernicium" -> "鎶";
            case "cyan_vitriol" -> "青矾";
            case "dominican_amber" -> "多米尼加琥珀";
            case "ethylene" -> "乙烯";
            case "eudialyte" -> "异性石";
            case "ferberite" -> "铁钨矿";
            case "galena" -> "方铅矿";
            case "garnierite" -> "硅镁镍矿";
            case "glauconite" -> "海绿石";
            case "glue" -> "胶水";
            case "golden_amber" -> "金色琥珀";
            case "goshenite" -> "透绿柱石";
            case "granite" -> "花岗岩";
            case "granite_black" -> "黑花岗岩";
            case "granite_red" -> "红花岗岩";
            case "granitic_mineral_sand" -> "花岗质矿物砂";
            case "graphene" -> "石墨烯";
            case "graphite" -> "石墨";
            case "gray_vitriol" -> "灰矾";
            case "grayschist" -> "灰片岩";
            case "green_aventurine" -> "绿砂金石";
            case "green_diamond" -> "绿钻石";
            case "green_fluorite" -> "绿萤石";
            case "green_jasper" -> "绿碧玉";
            case "green_sapphire" -> "绿色蓝宝石";
            case "green_vitriol" -> "绿矾";
            case "greenschist" -> "绿片岩";
            case "greenstone" -> "绿岩";
            case "greywacke" -> "杂砂岩";
            case "grossular" -> "钙铝榴石";
            case "gunpowder" -> "火药";
            case "hawk_s_eye" -> "鹰眼石";
            case "heavy_water" -> "重水";
            case "heliodor" -> "金绿柱石";
            case "hexafluorosilicic_acid" -> "氟硅酸";
            case "holy_water" -> "圣水";
            case "honey" -> "蜂蜜";
            case "huebnerite" -> "锰钨矿";
            case "hydrochloric_acid" -> "盐酸";
            case "hydrogen_fluoride" -> "氟化氢";
            case "hydrogen_peroxide" -> "过氧化氢";
            case "hydrosulfuric_acid" -> "氢硫酸";
            case "ice" -> "冰";
            case "ilmenite" -> "钛铁矿";
            case "invar" -> "因瓦合金";
            case "iridium" -> "铱";
            case "kesterite" -> "锌黄锡矿";
            case "lanthanium" -> "镧";
            case "lapis" -> "青金岩";
            case "lepidolite" -> "锂云母";
            case "lithium_chlorate" -> "氯酸锂";
            case "lithium_chloride" -> "氯化锂";
            case "lithium_hydroxide" -> "氢氧化锂";
            case "lithium_oxide" -> "氧化锂";
            case "lithium_perchlorate" -> "高氯酸锂";
            case "lonsdaleite" -> "朗斯代尔石";
            case "lutetium" -> "镥";
            case "magenta_fluorite" -> "品红萤石";
            case "magnalium" -> "铝镁合金";
            case "magnesium" -> "镁";
            case "magnesium_carbonate" -> "碳酸镁";
            case "magnesium_chloride" -> "氯化镁";
            case "magnetite" -> "磁铁矿";
            case "malachite" -> "孔雀石";
            case "manganese" -> "锰";
            case "manganese_chloride" -> "氯化锰";
            case "marble" -> "大理石";
            case "mars_sand" -> "火星沙";
            case "mars_stone" -> "火星岩石";
            case "martian_vitriol" -> "火星矾";
            case "maxixe" -> "马克西绿柱石";
            case "mercury" -> "汞";
            case "methane" -> "甲烷";
            case "methane_ice" -> "甲烷冰";
            case "mica" -> "云母";
            case "migmatite" -> "混合岩";
            case "milk" -> "牛奶";
            case "milky_quartz" -> "乳石英";
            case "mirabilite" -> "芒硝";
            case "molybdenite" -> "辉钼矿";
            case "molybdenum" -> "钼";
            case "monazite" -> "独居石";
            case "moon_stone" -> "月球岩石";
            case "moonstone" -> "月长石";
            case "morganite" -> "摩根石";
            case "neon" -> "氖";
            case "neptunium" -> "镎";
            case "nether_brick" -> "下界砖";
            case "netherrack" -> "下界岩";
            case "nichrome" -> "镍铬合金";
            case "niobium" -> "铌";
            case "niter" -> "硝石";
            case "nitric_acid" -> "硝酸";
            case "nitrogen" -> "氮";
            case "nitrogen_dioxide" -> "二氧化氮";
            case "nitrogen_monoxide" -> "一氧化氮";
            case "obsidian" -> "黑曜石";
            case "ocean_jasper" -> "海洋碧玉";
            case "oil" -> "油";
            case "oil_sand" -> "油砂";
            case "oil_shale" -> "油页岩";
            case "opal" -> "蛋白石";
            case "orange_fluorite" -> "橙萤石";
            case "orange_sapphire" -> "橙色蓝宝石";
            case "osmiridium" -> "锇铱合金";
            case "oxygen" -> "氧";
            case "palladium" -> "钯";
            case "palygorskite" -> "坡缕石";
            case "paper" -> "纸";
            case "peat" -> "泥炭";
            case "pentlandite" -> "镍黄铁矿";
            case "perlite" -> "珍珠岩";
            case "petrol" -> "汽油";
            case "petroleum_coke" -> "石油焦";
            case "phosphate" -> "磷酸盐";
            case "phosphorite" -> "磷块岩";
            case "phosphorus" -> "磷";
            case "pinalite" -> "皮纳尔矿";
            case "pink_diamond" -> "粉红钻石";
            case "pink_fluorite" -> "粉红萤石";
            case "pink_vitriol" -> "粉矾";
            case "pinkschist" -> "粉红片岩";
            case "pitchblende" -> "沥青铀矿";
            case "plutonium" -> "钚";
            case "plutonium_238" -> "钚-238";
            case "plutonium_239" -> "钚-239";
            case "plutonium_240" -> "钚-240";
            case "plutonium_241" -> "钚-241";
            case "plutonium_243" -> "钚-243";
            case "pollucite" -> "铯榴石";
            case "polonium" -> "钋";
            case "potassium" -> "钾";
            case "powellite" -> "钼钙矿";
            case "praseodymium" -> "镨";
            case "promethium" -> "钷";
            case "propane" -> "丙烷";
            case "propylene" -> "丙烯";
            case "protactinium" -> "镤";
            case "pumice" -> "浮石";
            case "purple_alloy" -> "紫色合金";
            case "purple_diamond" -> "紫钻石";
            case "purple_sapphire" -> "紫色蓝宝石";
            case "pyrite" -> "黄铁矿";
            case "pyrolusite" -> "软锰矿";
            case "pyrope" -> "镁铝榴石";
            case "quartz_sand" -> "石英砂";
            case "quartzite" -> "石英岩";
            case "quicklime" -> "生石灰";
            case "radium" -> "镭";
            case "radon" -> "氡";
            case "rainforest_jasper" -> "雨林碧玉";
            case "realgar" -> "雄黄";
            case "red_alloy" -> "红色合金";
            case "red_aventurine" -> "红砂金石";
            case "red_diamond" -> "红钻石";
            case "red_fluorite" -> "红萤石";
            case "red_jasper" -> "红碧玉";
            case "red_phosphorus" -> "红磷";
            case "red_sand" -> "红沙";
            case "red_vitriol" -> "红矾";
            case "redrock" -> "红岩";
            case "rhenium" -> "铼";
            case "rhodium" -> "铑";
            case "rhyolite" -> "流纹岩";
            case "rose_gold" -> "玫瑰金";
            case "rubber" -> "橡胶";
            case "rubidium" -> "铷";
            case "ruby" -> "红宝石";
            case "russellite" -> "铋钨矿";
            case "ruthenium" -> "钌";
            case "rutile" -> "金红石";
            // R2: legacy MT.java L1143 SaltWater (NaCl, alias Brine) vs
            // L1160 SaltedWater (KCl) are DIFFERENT fluids - distinct names.
            case "salted_water" -> "钾盐水";
            case "saltwater" -> "盐水";
            case "samarium" -> "钐";
            case "sand" -> "沙";
            case "sapphire" -> "纯蓝宝石";
            case "scandium" -> "钪";
            case "scheelite" -> "白钨矿";
            case "selenium" -> "硒";
            case "semiheavy_water" -> "半重水";
            case "shale" -> "页岩";
            case "silicon" -> "硅";
            case "silicon_dioxide" -> "二氧化硅";
            case "siltstone" -> "粉砂岩";
            case "silver_iodide" -> "碘化银";
            case "slate" -> "板岩";
            case "smithsonite" -> "菱锌矿";
            case "smokey_quartz" -> "烟晶";
            case "snow" -> "雪";
            case "sodalite" -> "方钠石";
            case "sodium" -> "钠";
            case "sodium_aluminate" -> "铝酸钠";
            case "sodium_bisulfate" -> "硫酸氢钠";
            case "sodium_carbonate" -> "碳酸钠";
            case "sodium_fluoride" -> "氟化钠";
            case "sodium_hydrogencarbonate" -> "碳酸氢钠";
            case "sodium_hydroxide" -> "氢氧化钠";
            case "sodium_nitrate" -> "硝酸钠";
            case "sodium_persulfate" -> "过硫酸钠";
            case "sodium_pyrosulfate" -> "焦硫酸钠";
            case "sodium_sulfate" -> "硫酸钠";
            case "sodium_sulfide" -> "硫化钠";
            case "sodium_sulfite" -> "亚硫酸钠";
            case "soldering_alloy" -> "焊料合金";
            case "soulsand" -> "灵魂沙";
            case "spessartine" -> "锰铝榴石";
            case "sphalerite" -> "闪锌矿";
            case "spinel" -> "尖晶石";
            case "spodumene" -> "锂辉石";
            case "stainless_steel" -> "不锈钢";
            case "stannite" -> "黄锡矿";
            case "steel" -> "钢";
            case "sterling_silver" -> "925银";
            case "stibnite" -> "辉锑矿";
            case "strontium" -> "锶";
            case "sugar" -> "糖";
            case "sulfur_dioxide" -> "二氧化硫";
            case "sulfur_trioxide" -> "三氧化硫";
            case "sulfuric_acid" -> "硫酸";
            case "sunstone" -> "日长石";
            case "sylvite" -> "钾盐";
            case "tallow" -> "牛脂";
            case "tantalite" -> "钽铁矿";
            case "tantalum" -> "钽";
            case "tanzanite" -> "坦桑石";
            case "technetium" -> "锝";
            case "tellurium" -> "碲";
            case "terbium" -> "铽";
            case "tetrahedrite" -> "黝铜矿";
            case "thallium" -> "铊";
            case "thorium" -> "钍";
            case "thulium" -> "铥";
            case "tiger_eye" -> "虎眼石";
            case "tiger_iron" -> "虎铁石";
            case "tin_alloy" -> "锡合金";
            case "topaz" -> "托帕石";
            case "tritiated_water" -> "氚水";
            case "tritium" -> "氚";
            case "trona" -> "天然碱";
            case "uraninite" -> "晶质铀矿";
            case "uranium" -> "铀";
            case "uranium_233" -> "铀-233";
            case "uranium_235" -> "铀-235";
            case "uranium_235_hexafluoride" -> "六氟化铀-235";
            case "uranium_235_tetrafluoride" -> "四氟化铀-235";
            case "uranium_238_hexafluoride" -> "六氟化铀-238";
            case "uranium_238_tetrafluoride" -> "四氟化铀-238";
            case "uranium_hexafluoride" -> "六氟化铀";
            case "uranium_tetrafluoride" -> "四氟化铀";
            case "uvarovite" -> "钙铬榴石";
            case "vanadium" -> "钒";
            case "vanadium_magnetite" -> "钒磁铁矿";
            case "vermiculite" -> "蛭石";
            case "vitriol_of_clay" -> "黏土矾";
            case "wax" -> "蜡";
            case "white_end_sand" -> "白色末地沙";
            case "white_fluorite" -> "白萤石";
            case "white_phosphorus" -> "白磷";
            case "white_vitriol" -> "白矾";
            case "wolframite" -> "黑钨矿";
            case "wollastonite" -> "硅灰石";
            case "wrought_iron" -> "熟铁";
            case "wulfenite" -> "钼铅矿";
            case "xenon" -> "氙";
            case "yellow_aventurine" -> "黄砂金石";
            case "yellow_diamond" -> "黄钻石";
            case "yellow_fluorite" -> "黄萤石";
            case "yellow_jasper" -> "黄碧玉";
            case "yellow_sapphire" -> "黄色蓝宝石";
            case "ytterbium" -> "镱";
            case "yttrium" -> "钇";
            case "zeolite" -> "沸石";
            case "zircon" -> "锆石";
            case "zirconium" -> "锆";
            // T127H-TERMS batch 3: 300 more reviewed terms - colour
            // variants, woods and wood treatments, foods/farm oils,
            // community-standard mod proper nouns (Thaumcraft/Botania/
            // Thermal/EIO/Tinkers), Thaumcraft infused shards, astronomy-
            // standard planet rocks, residual safe chemistry, and the
            // first 92 IUPAC-systematic hypothetical superheavy elements
            // rendered as <Chinese-digit>号元素 (unique two/three-root
            // parse of the digit roots; BMP-only by construction).
            // Backlog 840 -> 540.
            case "advanced" -> "高级";
            case "aerotheum" -> "风之馏分";
            case "ardite" -> "阿迪特";
            case "basic" -> "基础";
            case "bibiennium" -> "二二九号元素";
            case "bibihexium" -> "二二六号元素";
            case "bibinilium" -> "二二零号元素";
            case "bibioctium" -> "二二八号元素";
            case "bibipentium" -> "二二五号元素";
            case "bibiquadium" -> "二二四号元素";
            case "bibiseptium" -> "二二七号元素";
            case "biennennium" -> "二九九号元素";
            case "biennhexium" -> "二九六号元素";
            case "biennnilium" -> "二九零号元素";
            case "biennoctium" -> "二九八号元素";
            case "biennpentium" -> "二九五号元素";
            case "biennquadium" -> "二九四号元素";
            case "biennseptium" -> "二九七号元素";
            case "biennunium" -> "二九一号元素";
            case "bihexennium" -> "二六九号元素";
            case "bihexhexium" -> "二六六号元素";
            case "bihexnilium" -> "二六零号元素";
            case "bihexoctium" -> "二六八号元素";
            case "bihexpentium" -> "二六五号元素";
            case "bihexquadium" -> "二六四号元素";
            case "bihexseptium" -> "二六七号元素";
            case "bihexunium" -> "二六一号元素";
            case "binilennium" -> "二零九号元素";
            case "binilhexium" -> "二零六号元素";
            case "binilnilium" -> "二零零号元素";
            case "biniloctium" -> "二零八号元素";
            case "binilpentium" -> "二零五号元素";
            case "binilquadium" -> "二零四号元素";
            case "binilseptium" -> "二零七号元素";
            case "binilunium" -> "二零一号元素";
            case "bioctennium" -> "二八九号元素";
            case "biocthexium" -> "二八六号元素";
            case "bioctnilium" -> "二八零号元素";
            case "bioctoctium" -> "二八八号元素";
            case "bioctpentium" -> "二八五号元素";
            case "bioctquadium" -> "二八四号元素";
            case "bioctseptium" -> "二八七号元素";
            case "bioctunium" -> "二八一号元素";
            case "bipentennium" -> "二五九号元素";
            case "bipenthexium" -> "二五六号元素";
            case "bipentnilium" -> "二五零号元素";
            case "bipentoctium" -> "二五八号元素";
            case "bipentpentium" -> "二五五号元素";
            case "bipentquadium" -> "二五四号元素";
            case "bipentseptium" -> "二五七号元素";
            case "bipentunium" -> "二五一号元素";
            case "biquadennium" -> "二四九号元素";
            case "biquadhexium" -> "二四六号元素";
            case "biquadnilium" -> "二四零号元素";
            case "biquadoctium" -> "二四八号元素";
            case "biquadpentium" -> "二四五号元素";
            case "biquadquadium" -> "二四四号元素";
            case "biquadseptium" -> "二四七号元素";
            case "biquadunium" -> "二四一号元素";
            case "biseptennium" -> "二七九号元素";
            case "bisepthexium" -> "二七六号元素";
            case "biseptnilium" -> "二七零号元素";
            case "biseptoctium" -> "二七八号元素";
            case "biseptpentium" -> "二七五号元素";
            case "biseptquadium" -> "二七四号元素";
            case "biseptseptium" -> "二七七号元素";
            case "biseptunium" -> "二七一号元素";
            case "bitrihexium" -> "二三六号元素";
            case "bitrinilium" -> "二三零号元素";
            case "bitrioctium" -> "二三八号元素";
            case "bitripentium" -> "二三五号元素";
            case "bitriquadium" -> "二三四号元素";
            case "bitriseptium" -> "二三七号元素";
            case "bitriunium" -> "二三一号元素";
            case "biunennium" -> "二一九号元素";
            case "biunhexium" -> "二一六号元素";
            case "biunnilium" -> "二一零号元素";
            case "biunoctium" -> "二一八号元素";
            case "biunpentium" -> "二一五号元素";
            case "biunquadium" -> "二一四号元素";
            case "biunseptium" -> "二一七号元素";
            case "biununium" -> "二一一号元素";
            case "black" -> "黑色";
            case "black_eye" -> "黑龙之眼";
            case "blue" -> "蓝色";
            case "brown" -> "棕色";
            case "callisto_rock" -> "木卫四岩石";
            case "ceres_rock" -> "谷神星岩石";
            case "conductive_iron" -> "导电铁";
            case "cryotheum" -> "寒之馏分";
            case "cyan" -> "青色";
            case "dark_thaumium" -> "暗色神秘锭";
            case "darkwood" -> "暗木";
            case "deimos_rock" -> "火卫二岩石";
            case "dragon_eye" -> "龙之眼";
            case "dreamwood" -> "梦境木";
            case "elderwood" -> "长老木";
            case "elite" -> "精英";
            case "elven_dragonstone" -> "龙石";
            case "elven_elementium" -> "源质钢";
            case "elven_quartz" -> "精灵石英";
            case "end_steel" -> "末影钢";
            case "ender_eye" -> "末影之眼";
            case "ender_pearl" -> "末影珍珠";
            case "enderium" -> "末影合金";
            case "enderium_base" -> "末影合金基底";
            // R2: Endium (MT.java L1824, metalore, HEE HeeEndium) is not
            // Thermal's Enderium alloy (L1794) - use the curated-path name.
            case "endium" -> "末地合金";
            case "energetic_alloy" -> "聚能合金";
            case "eris_rock" -> "阋神星岩石";
            case "eucalyptus" -> "桉木";
            case "europa_rock" -> "木卫二岩石";
            case "fir" -> "冷杉木";
            case "frying_oil_hot" -> "热煎油";
            case "gaia_spirit" -> "盖亚之魂";
            case "ganymede_rock" -> "木卫三岩石";
            case "gingko" -> "银杏木";
            case "glowstone" -> "荧石";
            case "good" -> "优良";
            case "gray" -> "灰色";
            case "greatwood" -> "伟木";
            case "green" -> "绿色";
            case "hawthorn" -> "山楂木";
            case "hazel" -> "榛木";
            case "hemlock" -> "铁杉木";
            case "hemp_oil" -> "大麻油";
            case "hickory" -> "山核桃木";
            case "holly" -> "冬青木";
            case "honeydew" -> "蜜瓜";
            case "hornbeam" -> "鹅耳枥木";
            case "iapetus_rock" -> "土卫八岩石";
            case "indigo" -> "靛青色";
            // R2: Infinite (MT.java L987) is a tier name, not the
            // Infinity alloy material (L1867 setalmachine 8801).
            case "infinite" -> "无限级";
            case "infinity" -> "无限";
            case "infused_air" -> "风之灌注";
            case "infused_balance" -> "平衡灌注";
            case "infused_dull" -> "暗淡灌注";
            case "infused_earth" -> "地之灌注";
            case "infused_entropy" -> "混沌灌注";
            case "infused_fire" -> "火之灌注";
            case "infused_order" -> "秩序灌注";
            case "infused_vis" -> "神秘灌注";
            case "infused_water" -> "水之灌注";
            case "io_rock" -> "木卫一岩石";
            case "ipe" -> "重蚁木";
            case "iroko" -> "绿柄桑木";
            case "ironwood" -> "铁木";
            case "jacaranda" -> "蓝花楹木";
            case "jupiter_rock" -> "木星岩石";
            case "knightmetal" -> "骑士金属";
            case "light_blue" -> "浅蓝色";
            case "light_gray" -> "浅灰色";
            case "lime" -> "青柠色";
            case "livingrock" -> "活石";
            case "livingwood" -> "活木";
            case "locust" -> "洋槐木";
            case "logwood" -> "洋苏木";
            case "lumium" -> "流明合金";
            case "maclura" -> "桑橙木";
            case "magenta" -> "品红色";
            case "magicwood" -> "魔法木";
            case "mahogany" -> "桃花心木";
            case "mana_diamond" -> "魔力钻石";
            case "mana_quartz" -> "魔力石英";
            case "manasteel" -> "魔钢";
            case "mangrove" -> "红树木";
            case "manyullyn" -> "玛玉灵";
            case "maple" -> "枫木";
            case "marshmallow" -> "棉花糖";
            case "master" -> "大师";
            case "mercury_rock" -> "水星岩石";
            case "meteoric_iron" -> "陨铁";
            case "meteoric_steel" -> "陨钢";
            case "meteorite" -> "陨石";
            case "mint" -> "薄荷";
            case "moon_turf" -> "月壤";
            case "neptune_rock" -> "海王星岩石";
            case "nether_quartz" -> "下界石英";
            case "nether_star" -> "下界之星";
            case "netherite" -> "下界合金";
            case "netherized_diamond" -> "下界化钻石";
            case "niobium_nitride" -> "氮化铌";
            case "niobium_pentoxide" -> "五氧化二铌";
            case "niobium_titanium" -> "铌钛合金";
            case "nougat" -> "牛轧糖";
            case "nut_oil" -> "坚果油";
            case "nutmeg" -> "肉豆蔻";
            case "oak" -> "橡木";
            case "oat" -> "燕麦";
            case "oberon_rock" -> "天卫四岩石";
            case "obsidian_steel" -> "黑曜石钢";
            case "olive_oil" -> "橄榄油";
            case "orange" -> "橙色";
            case "palm" -> "棕榈木";
            case "papayawood" -> "番木瓜木";
            case "peanut" -> "花生";
            case "pearwood" -> "梨木";
            case "pepper_black" -> "黑胡椒";
            case "petrotheum" -> "岩之馏分";
            case "phobos_rock" -> "火卫一岩石";
            case "phosphor" -> "磷光体";
            case "pine" -> "松木";
            case "pink" -> "粉红色";
            case "pistachio" -> "开心果";
            case "plumwood" -> "李木";
            case "pluto_rock" -> "冥王星岩石";
            case "poplar" -> "杨木";
            case "potassium_feldspar" -> "钾长石";
            case "potato" -> "土豆";
            case "primitive" -> "原始";
            case "prismane" -> "棱烷";
            case "pulsating_iron" -> "脉冲铁";
            case "purple" -> "紫色";
            case "pyrotheum" -> "炽之馏分";
            case "red" -> "红色";
            case "red_matter" -> "红物质";
            case "red_meteor" -> "红色陨石";
            case "redstone_alloy" -> "红石合金";
            case "redwood" -> "红杉木";
            case "rhea_rock" -> "土卫五岩石";
            case "rice" -> "稻米";
            case "rosewood" -> "玫瑰木";
            case "rowan" -> "花楸木";
            case "rye" -> "黑麦";
            case "sakura" -> "樱花木";
            case "salt" -> "盐";
            case "salted_butter" -> "咸黄油";
            case "saturn_rock" -> "土星岩石";
            case "seed_oil" -> "种子油";
            // R2: Forestry Sequoia (MT.java L3944) is the coast redwood;
            // Giganteum (L3933) is the giant sequoia - three-way split with
            // redwood 红杉木.
            case "sequoia" -> "北美红杉木";
            case "shimmerwood" -> "微光木";
            case "signalum" -> "信号合金";
            case "silverwood" -> "银叶木";
            case "soularium" -> "灵魂合金";
            case "spruce" -> "云杉木";
            case "stannic_chloride" -> "氯化锡";
            case "steeleaf" -> "钢叶";
            case "sunflower_oil" -> "葵花籽油";
            case "sweetgum" -> "枫香木";
            case "sycamore" -> "悬铃木";
            case "tantalum_hafnium_carbide" -> "钽铪碳化物";
            case "tantalum_pentoxide" -> "五氧化二钽";
            case "tea" -> "茶";
            case "teak" -> "柚木";
            case "terrasteel" -> "泰拉钢";
            case "thaumium" -> "神秘锭";
            case "titan_rock" -> "土卫六岩石";
            case "titanium_aluminide" -> "钛铝合金";
            case "titanium_gold" -> "钛金合金";
            case "titanium_iridium" -> "钛铱合金";
            case "titanium_tetrachloride" -> "四氯化钛";
            case "tofu" -> "豆腐";
            case "tribiennium" -> "三二九号元素";
            case "tribihexium" -> "三二六号元素";
            case "tribinilium" -> "三二零号元素";
            case "tribioctium" -> "三二八号元素";
            case "tribipentium" -> "三二五号元素";
            case "tribiquadium" -> "三二四号元素";
            case "tribiseptium" -> "三二七号元素";
            case "tribiunium" -> "三二一号元素";
            case "triennennium" -> "三九九号元素";
            case "triennhexium" -> "三九六号元素";
            case "triennnilium" -> "三九零号元素";
            case "triennoctium" -> "三九八号元素";
            case "triennpentium" -> "三九五号元素";
            case "triennquadium" -> "三九四号元素";
            case "triton_rock" -> "海卫一岩石";
            case "tungsten_carbide" -> "碳化钨";
            case "tungsten_trioxide" -> "三氧化钨";
            case "tungstic_acid" -> "钨酸";
            case "ultimate" -> "终极";
            case "umber" -> "红棕色";
            case "unstable" -> "不稳定";
            case "uranus_rock" -> "天王星岩石";
            case "vanadium_gallium" -> "钒镓合金";
            case "vanadium_steel" -> "钒钢";
            case "vanilla" -> "香草";
            case "venus_rock" -> "金星岩石";
            case "vibrant_alloy" -> "活力合金";
            case "void_metal" -> "虚空金属";
            case "walnutwood" -> "胡桃木";
            case "wenge" -> "鸡翅木";
            case "whale_oil" -> "鲸油";
            case "wheat" -> "小麦";
            case "white" -> "白色";
            case "willow" -> "柳木";
            case "wood_bleached" -> "漂白木";
            case "wood_compressed" -> "压缩木";
            case "wood_dead" -> "枯木";
            case "wood_frozen" -> "冻结木";
            case "wood_mossy" -> "生苔木";
            case "wood_polished" -> "抛光木";
            case "wood_rotten" -> "腐朽木";
            case "wood_rubber" -> "橡胶木";
            case "wood_scorched" -> "焦木";
            case "wood_tainted" -> "污染木";
            case "wood_treated" -> "处理木";
            case "wood_varnished" -> "上漆木";
            case "yellow" -> "黄色";
            case "yew" -> "紫杉木";
            case "yttrium_barium_cuprate" -> "钇钡铜氧";
            // T127H-TERMS batch 4: 300 more reviewed terms - fictional
            // metals with community-standard zh names (vibranium/
            // adamantium/naquadah families incl. tri-/duranium compound
            // series), adjudicated transliterations for Metallurgy and
            // lesser-mod ores/rocks, elemental variant irons/steels,
            // space glowstones, Betweenlands middle gems, misc woods,
            // elementary particles, and the remaining 122 IUPAC-systematic
            // hypothetical superheavy elements as <Chinese-digit>号元素.
            // Backlog 540 -> 240.
            case "abyssal_oat" -> "深渊燕麦";
            case "abyssalnite" -> "深渊矿";
            case "adamantine" -> "精金";
            case "adamantite" -> "精金矿";
            case "adamantium" -> "亚德曼金属";
            case "air" -> "空气";
            case "alduorite" -> "阿尔多矿";
            case "ambrosium" -> "安布罗粉";
            case "amethyst_ender" -> "末地紫水晶";
            case "amordrine" -> "阿莫德矿";
            case "angmallen" -> "安马伦";
            case "aqua_middle" -> "水之髓石";
            case "atlarus" -> "阿特拉矿";
            case "basalz" -> "玄武元素";
            case "bedrock_hsla_alloy" -> "基岩HSLA合金";
            case "bedrockium" -> "基岩合金";
            case "betweenstone" -> "间界石";
            case "blaze" -> "烈焰元素";
            case "blaze_quartz" -> "烈焰石英";
            case "blitz" -> "闪电元素";
            case "blizz" -> "冰雪元素";
            case "blue_mahoe" -> "蓝槿木";
            case "bluestone" -> "蓝岩";
            case "blutonium" -> "蓝钚";
            case "breeze" -> "旋风元素";
            case "carminite" -> "胭脂矿";
            case "castlerock" -> "城堡岩";
            case "celenegil" -> "塞勒矿";
            case "certus_quartz" -> "赛特斯石英";
            case "ceruclase" -> "瑟鲁矿";
            case "charged_certus_quartz" -> "充能赛特斯石英";
            case "chimerite" -> "嵌合矿";
            case "continuum" -> "连续体";
            case "coralium" -> "珊瑚矿";
            case "cosmic_neutronium" -> "宇宙中子素";
            case "cragrock" -> "峭壁岩";
            case "crimson_middle" -> "绯之髓石";
            case "dark_iron" -> "暗铁";
            case "data" -> "数据";
            case "deadrock" -> "死岩";
            case "deep_iron" -> "深渊铁";
            case "desh" -> "德什";
            case "desichalkos" -> "德西铜";
            case "diamond_industrial" -> "工业钻石";
            case "diduranium_trioxide" -> "三氧化二杜拉尼姆";
            case "draconium" -> "龙锭";
            case "draconium_awakened" -> "觉醒龙锭";
            case "dreadium" -> "惧锭";
            case "duranium" -> "杜拉尼姆";
            case "duranium_elemental" -> "元素杜拉尼姆";
            case "duranium_hexaastatide" -> "六砹化杜拉尼姆";
            case "duranium_hexabromide" -> "六溴化杜拉尼姆";
            case "duranium_hexachloride" -> "六氯化杜拉尼姆";
            case "duranium_hexafluoride" -> "六氟化杜拉尼姆";
            case "duranium_hexaiodide" -> "六碘化杜拉尼姆";
            case "ectoplasm" -> "灵质";
            case "efrine" -> "艾弗林";
            case "enori" -> "恩诺里";
            case "ethaxium" -> "埃克萨斯";
            case "eximite" -> "艾克斯矿";
            case "fiery_steel" -> "炽焰钢";
            case "fireleaf" -> "火叶";
            case "flamascus_steel" -> "焰纹钢";
            case "fluix" -> "福洛伊克斯";
            case "force" -> "原力";
            case "foxfirewood" -> "狐火木";
            case "frozen_iron" -> "寒冰铁";
            case "giganteumwood" -> "巨杉木";
            case "gilded_iron" -> "鎏金铁";
            case "gloomstone" -> "幽暗石";
            case "glowstone_ceres" -> "谷神星荧石";
            case "glowstone_enceladus" -> "土卫二荧石";
            case "glowstone_io" -> "木卫一荧石";
            case "glowstone_pluto" -> "冥王星荧石";
            case "glowstone_proteus" -> "海卫八荧石";
            case "glowstone_refined" -> "精炼荧石";
            case "glyceryl" -> "甘油酯";
            case "gold_inductive" -> "感应金";
            case "gravitonium" -> "引力子素";
            case "green_middle" -> "绿之髓石";
            case "haderoth" -> "哈德矿";
            case "holystone" -> "圣石";
            case "hsla_spring_steel" -> "HSLA弹簧钢";
            case "hsla_steel" -> "HSLA钢";
            case "hsla_tungsten_alloy" -> "HSLA钨合金";
            case "hss_e" -> "HSS-E钢";
            case "hss_g" -> "HSS-G钢";
            case "hss_s" -> "HSS-S钢";
            case "iffesal" -> "伊弗萨尔";
            case "ignatius" -> "伊格纳矿";
            case "infuscolium" -> "因福斯矿";
            case "inolashite" -> "因诺矿";
            case "iron_compressed" -> "压缩铁";
            case "iron_magnetic" -> "磁化铁";
            case "kalendrite" -> "卡伦矿";
            case "kreknorite" -> "克雷克矿";
            case "lavender_quartz" -> "薰衣草石英";
            case "lemurite" -> "雷姆矿";
            case "ludicrite" -> "卢迪矿";
            case "magic" -> "魔法";
            case "mahoe" -> "槿木";
            case "mauftrium" -> "莫夫矿";
            case "mazestone" -> "迷宫石";
            case "meutoite" -> "缪托矿";
            case "midasium" -> "弥达斯矿";
            case "naquadah" -> "那夸达";
            case "naquadah_enriched" -> "富集那夸达";
            case "naquadria" -> "那夸德里亚";
            case "neodymium_magnetic" -> "磁化钕";
            case "neutrino" -> "中微子";
            case "neutron" -> "中子";
            case "nitro_carbon" -> "硝基碳";
            case "nitro_fuel" -> "硝基燃料";
            case "obsidian_refined" -> "精炼黑曜石";
            case "octine" -> "奥克汀";
            case "onyx_black" -> "黑缟玛瑙";
            case "onyx_red" -> "红缟玛瑙";
            case "orichalcum" -> "奥利哈刚";
            case "oriharukon" -> "奥里哈康";
            case "photon" -> "光子";
            case "pitstone" -> "坑石";
            case "prometheum" -> "普罗米修姆";
            case "proton" -> "质子";
            case "quantum" -> "量子";
            case "quartz_black" -> "黑石英";
            case "red_quartz" -> "红石英";
            case "redstonia" -> "红石尼亚";
            case "rubracium" -> "鲁布拉矿";
            case "sacred_oak" -> "神圣橡木";
            case "sanguinite" -> "血石矿";
            case "scabyst" -> "痂岩";
            case "shadow_iron" -> "暗影铁";
            case "shadow_steel" -> "暗影钢";
            case "slimy_bone" -> "黏液骨";
            case "spectre_iron" -> "幽灵铁";
            case "steel_galvanized" -> "镀锌钢";
            case "steel_magnetic" -> "磁化钢";
            case "sunnarium" -> "太阳合金";
            case "superconductor" -> "超导体";
            case "syrmorite" -> "瑟莫矿";
            case "tartarite" -> "塔尔矿";
            case "templerock" -> "庙岩";
            case "thorntree" -> "荆棘木";
            case "triennseptium" -> "三九七号元素";
            case "triennunium" -> "三九一号元素";
            case "trihexennium" -> "三六九号元素";
            case "trihexhexium" -> "三六六号元素";
            case "trihexnilium" -> "三六零号元素";
            case "trihexoctium" -> "三六八号元素";
            case "trihexpentium" -> "三六五号元素";
            case "trihexquadium" -> "三六四号元素";
            case "trihexseptium" -> "三六七号元素";
            case "trihexunium" -> "三六一号元素";
            case "trinaquadalloy" -> "三那夸达合金";
            case "trinilennium" -> "三零九号元素";
            case "trinilhexium" -> "三零六号元素";
            case "trinilnilium" -> "三零零号元素";
            case "triniloctium" -> "三零八号元素";
            case "trinilpentium" -> "三零五号元素";
            case "trinilquadium" -> "三零四号元素";
            case "trinilseptium" -> "三零七号元素";
            case "trinilunium" -> "三零一号元素";
            case "trinium" -> "特里尼姆";
            case "trioctennium" -> "三八九号元素";
            case "triocthexium" -> "三八六号元素";
            case "trioctnilium" -> "三八零号元素";
            case "trioctoctium" -> "三八八号元素";
            case "trioctpentium" -> "三八五号元素";
            case "trioctquadium" -> "三八四号元素";
            case "trioctseptium" -> "三八七号元素";
            case "trioctunium" -> "三八一号元素";
            case "tripentennium" -> "三五九号元素";
            case "tripenthexium" -> "三五六号元素";
            case "tripentnilium" -> "三五零号元素";
            case "tripentoctium" -> "三五八号元素";
            case "tripentpentium" -> "三五五号元素";
            case "tripentquadium" -> "三五四号元素";
            case "tripentseptium" -> "三五七号元素";
            case "tripentunium" -> "三五一号元素";
            case "triquadennium" -> "三四九号元素";
            case "triquadhexium" -> "三四六号元素";
            case "triquadnilium" -> "三四零号元素";
            case "triquadoctium" -> "三四八号元素";
            case "triquadpentium" -> "三四五号元素";
            case "triquadquadium" -> "三四四号元素";
            case "triquadseptium" -> "三四七号元素";
            case "triquadunium" -> "三四一号元素";
            case "triseptennium" -> "三七九号元素";
            case "trisepthexium" -> "三七六号元素";
            case "triseptnilium" -> "三七零号元素";
            case "triseptoctium" -> "三七八号元素";
            case "triseptpentium" -> "三七五号元素";
            case "triseptquadium" -> "三七四号元素";
            case "triseptseptium" -> "三七七号元素";
            case "triseptunium" -> "三七一号元素";
            case "tritanium" -> "三钛";
            case "tritanium_dioxide" -> "二氧化三钛";
            case "tritanium_elemental" -> "元素三钛";
            case "tritanium_hexaastatide" -> "六砹化三钛";
            case "tritanium_hexabromide" -> "六溴化三钛";
            case "tritanium_hexachloride" -> "六氯化三钛";
            case "tritanium_hexafluoride" -> "六氟化三钛";
            case "tritanium_hexaiodide" -> "六碘化三钛";
            case "tritriennium" -> "三三九号元素";
            case "tritrihexium" -> "三三六号元素";
            case "tritrinilium" -> "三三零号元素";
            case "tritrioctium" -> "三三八号元素";
            case "tritripentium" -> "三三五号元素";
            case "tritriquadium" -> "三三四号元素";
            case "tritriseptium" -> "三三七号元素";
            case "tritriunium" -> "三三一号元素";
            case "triunennium" -> "三一九号元素";
            case "triunhexium" -> "三一六号元素";
            case "triunnilium" -> "三一零号元素";
            case "triunoctium" -> "三一八号元素";
            case "triunpentium" -> "三一五号元素";
            case "triunquadium" -> "三一四号元素";
            case "triunseptium" -> "三一七号元素";
            case "triununium" -> "三一一号元素";
            case "tungsten_sintered" -> "烧结钨";
            case "unbiennium" -> "一二九号元素";
            case "unbinilium" -> "一二零号元素";
            case "unbioctium" -> "一二八号元素";
            case "unbiquadium" -> "一二四号元素";
            case "unbiseptium" -> "一二七号元素";
            case "unbiunium" -> "一二一号元素";
            case "unennennium" -> "一九九号元素";
            case "unennhexium" -> "一九六号元素";
            case "unennnilium" -> "一九零号元素";
            case "unennoctium" -> "一九八号元素";
            case "unennpentium" -> "一九五号元素";
            case "unennquadium" -> "一九四号元素";
            case "unennseptium" -> "一九七号元素";
            case "unennunium" -> "一九一号元素";
            case "unhexennium" -> "一六九号元素";
            case "unhexhexium" -> "一六六号元素";
            case "unhexnilium" -> "一六零号元素";
            case "unhexoctium" -> "一六八号元素";
            case "unhexpentium" -> "一六五号元素";
            case "unhexquadium" -> "一六四号元素";
            case "unhexseptium" -> "一六七号元素";
            case "unhexunium" -> "一六一号元素";
            case "unoctennium" -> "一八九号元素";
            case "unoctnilium" -> "一八零号元素";
            case "unoctquadium" -> "一八四号元素";
            case "unoctunium" -> "一八一号元素";
            case "unpentennium" -> "一五九号元素";
            case "unpenthexium" -> "一五六号元素";
            case "unpentnilium" -> "一五零号元素";
            case "unpentoctium" -> "一五八号元素";
            case "unpentpentium" -> "一五五号元素";
            case "unpentquadium" -> "一五四号元素";
            case "unpentseptium" -> "一五七号元素";
            case "unpentunium" -> "一五一号元素";
            case "unquadennium" -> "一四九号元素";
            case "unquadhexium" -> "一四六号元素";
            case "unquadnilium" -> "一四零号元素";
            case "unquadoctium" -> "一四八号元素";
            case "unquadquadium" -> "一四四号元素";
            case "unquadseptium" -> "一四七号元素";
            case "unquadunium" -> "一四一号元素";
            case "unseptennium" -> "一七九号元素";
            case "unsepthexium" -> "一七六号元素";
            case "unseptnilium" -> "一七零号元素";
            case "unseptoctium" -> "一七八号元素";
            case "unseptpentium" -> "一七五号元素";
            case "unseptseptium" -> "一七七号元素";
            case "unseptunium" -> "一七一号元素";
            case "untriennium" -> "一三九号元素";
            case "untrihexium" -> "一三六号元素";
            case "untrinilium" -> "一三零号元素";
            case "untrioctium" -> "一三八号元素";
            case "untripentium" -> "一三五号元素";
            case "untriquadium" -> "一三四号元素";
            case "untriseptium" -> "一三七号元素";
            case "untriunium" -> "一三一号元素";
            case "uu_amplifier" -> "UU放大器";
            case "uu_matter" -> "UU物质";
            case "valonite" -> "瓦洛矿";
            case "vibramantium" -> "振德曼金属";
            case "vibranium" -> "振金";
            case "vibranium_silver" -> "振金银合金";
            case "vibranium_steel" -> "振金钢";
            case "vinteum" -> "文特姆";
            case "vinteum_purified" -> "纯化文特姆";
            case "void_crystal" -> "虚空水晶";
            case "void_quartz" -> "虚空石英";
            case "vulcanite" -> "火神矿";
            case "vyroxeres" -> "维罗矿";
            case "wax_amnesic" -> "失忆蜡";
            case "wax_bee" -> "蜂蜡";
            case "wax_magic" -> "魔法蜡";
            case "wax_paraffin" -> "石蜡";
            case "wax_plant" -> "植物蜡";
            case "wax_refractory" -> "耐火蜡";
            case "wax_soulful" -> "灵魂蜡";
            case "witchwood" -> "巫木";
            case "workers_alloy" -> "工人合金";
            case "yellorite" -> "黄铀矿";
            case "yellorium" -> "黄铀";
            // T127H-TERMS batch 5 (final): the remaining 226 terms -
            // T120/legacy reviewed terms never mirrored at the material.*
            // level, potassium salt series, simple organics/plastics,
            // foods/waters, the seven technical.* legacy MT placeholders
            // (圆石/水晶/空/空值/有机物/精炼铁/未知 - catalog entries with
            // tooltip visibility), adjudicated mod nouns (alloys, meteoric
            // steels, hexorium variants, Aether/Betweenlands/Thaumcraft
            // woods and gems) and the last hypothetical superheavies with
            // the IUPAC i-elision parse. The 14 REAL superheavy elements
            // whose standard zh names need CJK-ext glyphs stay on the
            // English fallback per the captain font-safety ruling:
            //   bohrium
            //   darmstadtium
            //   dubnium
            //   flerovium
            //   flerovium_298
            //   hassium
            //   livermorium
            //   meitnerium
            //   moscovium
            //   nihonium
            //   oganesson
            //   roentgenium
            //   rutherfordium
            //   seaborgium
            // Backlog 240 -> 0 (14 whitelisted).
            case "alumite" -> "阿卢米特";
            case "arcane_ashes" -> "奥术灰烬";
            case "arcane_compound" -> "奥术化合物";
            case "aredrite" -> "阿雷德矿";
            case "asbestos" -> "石棉";
            case "asphalt" -> "沥青";
            case "astral_silver" -> "星辉银";
            case "autumnwood" -> "秋木";
            case "bakelite" -> "电木";
            case "bibitrium" -> "二二三号元素";
            case "biennbium" -> "二九二号元素";
            case "bienntrium" -> "二九三号元素";
            case "bihexbium" -> "二六二号元素";
            case "bihextrium" -> "二六三号元素";
            case "binilbium" -> "二零二号元素";
            case "biniltrium" -> "二零三号元素";
            case "bioctbium" -> "二八二号元素";
            case "biocttrium" -> "二八三号元素";
            case "bipentbium" -> "二五二号元素";
            case "bipenttrium" -> "二五三号元素";
            case "biquadbium" -> "二四二号元素";
            case "biquadtrium" -> "二四三号元素";
            case "biseptbium" -> "二七二号元素";
            case "bisepttrium" -> "二七三号元素";
            case "bismuth" -> "铋";
            case "bitribium" -> "二三二号元素";
            case "bitritrium" -> "二三三号元素";
            case "biunbium" -> "二一二号元素";
            case "biuntrium" -> "二一三号元素";
            case "blue_spruce" -> "蓝云杉木";
            case "blue_topaz" -> "蓝托帕石";
            case "brown_limonite" -> "褐铁矿";
            case "carmot" -> "卡莫特矿";
            case "cd_in_ag_alloy" -> "镉铟银合金";
            case "clay_brown" -> "棕黏土";
            case "clay_compound" -> "黏土混合物";
            case "clay_red" -> "红黏土";
            case "coal" -> "煤";
            case "coal_coke" -> "焦炭";
            case "construction_foam" -> "建筑泡沫";
            case "craponite" -> "克拉波尼特";
            case "crimsonwood" -> "绯红木";
            case "crystal_matrix" -> "晶体矩阵";
            case "crystalline_alloy" -> "晶体合金";
            case "crystalline_pink_slime" -> "晶体粉红黏液";
            case "cyanite" -> "青晶石";
            case "diamantine" -> "钻石合金";
            case "dilithium" -> "二锂";
            case "dolamide" -> "多拉迈德";
            case "electrotine_alloy" -> "电石合金";
            case "electrum_flux" -> "通量琥珀金";
            case "elvorium" -> "埃尔沃姆";
            case "emeradic" -> "艾默拉迪克";
            case "energetic_silver" -> "聚能银";
            case "energium_cyan" -> "能量青晶";
            case "energium_red" -> "能量红晶";
            case "etherealwood" -> "缥缈木";
            case "farnsium" -> "法恩西姆";
            case "ferrite" -> "铁氧体";
            case "figwood" -> "无花果木";
            case "firestone" -> "火焰石";
            case "fish_cooked" -> "熟鱼";
            case "fish_raw" -> "生鱼";
            case "fish_rotten" -> "腐鱼";
            case "forcicium" -> "原力晶体";
            case "forcillium" -> "原力矿";
            case "frezarite" -> "弗雷扎矿";
            case "goldwood" -> "金木";
            case "gravitite" -> "重力石";
            case "greenheart" -> "绿心木";
            case "gypsum" -> "石膏";
            case "hard_plastic" -> "硬塑料";
            case "hazelnut" -> "榛子";
            case "helium_3" -> "氦-3";
            case "helium_neon" -> "氦氖混合";
            case "hellbark" -> "地狱皮木";
            case "hematite" -> "赤铁矿";
            case "hepatizon" -> "肝铜";
            case "hexorium_black" -> "黑六索矿";
            case "hexorium_blue" -> "蓝六索矿";
            case "hexorium_green" -> "绿六索矿";
            case "hexorium_red" -> "红六索矿";
            case "hexorium_white" -> "白六索矿";
            case "hydrated_coal" -> "含水煤";
            case "hydrogen_borate" -> "硼酸";
            case "iodine_salt" -> "碘盐";
            case "japanese_maple" -> "日本枫木";
            case "kepler22b_rock" -> "开普勒22b岩石";
            case "live_root" -> "活根";
            case "lubricant" -> "润滑剂";
            case "mac_guffium" -> "麦高芬元素";
            case "meat_cooked" -> "熟肉";
            case "meat_raw" -> "生肉";
            case "meat_rotten" -> "腐肉";
            case "melodic_alloy" -> "律动合金";
            case "mendelevium" -> "钔";
            case "meteoflame_black_steel" -> "黑陨焰钢";
            case "meteoflame_blue_steel" -> "蓝陨焰钢";
            case "meteoflame_red_steel" -> "红陨焰钢";
            case "meteoflame_steel" -> "陨焰钢";
            case "meteoric_black_steel" -> "陨质黑钢";
            case "meteoric_blue_steel" -> "陨质蓝钢";
            case "meteoric_red_steel" -> "陨质红钢";
            case "mingrade" -> "明级";
            case "mithril" -> "秘银";
            case "muspelheim_power" -> "穆斯贝尔海姆之力";
            case "neodymium" -> "钕";
            case "niflheim_power" -> "尼福尔海姆之力";
            case "nikoline_alloy" -> "尼古拉合金";
            case "nikolite" -> "尼古拉石";
            case "nobelium" -> "锘";
            case "ogrewood" -> "食人魔木";
            case "olivewood" -> "橄榄木";
            case "osmium_elemental" -> "元素锇";
            case "oureclase" -> "欧雷矿";
            case "padauk" -> "缅茄木";
            case "palis" -> "帕利斯";
            case "peanut_wood" -> "花生木";
            case "peat_bituminous" -> "沥青质泥炭";
            case "peridot" -> "橄榄石";
            case "petrified_wood" -> "化石木";
            case "pez" -> "PEZ糖";
            case "pig_iron" -> "生铁";
            case "pink_ivory" -> "粉红象牙木";
            case "plastic" -> "塑料";
            case "platinum_group_sludge" -> "铂族泥浆";
            case "porcelain" -> "瓷器";
            case "potassium_aluminate" -> "铝酸钾";
            case "potassium_bisulfate" -> "硫酸氢钾";
            case "potassium_carbonate" -> "碳酸钾";
            case "potassium_fluoride" -> "氟化钾";
            case "potassium_heptafluorotantalate" -> "七氟钽酸钾";
            case "potassium_hydroxide" -> "氢氧化钾";
            case "potassium_nitrate" -> "硝酸钾";
            case "potassium_persulfate" -> "过硫酸钾";
            case "potassium_pyrosulfate" -> "焦硫酸钾";
            case "potassium_sulfate" -> "硫酸钾";
            case "potassium_sulfide" -> "硫化钾";
            case "potassium_sulfite" -> "亚硫酸钾";
            case "prismarine" -> "海晶石";
            case "prismarine_dark" -> "暗海晶石";
            case "purpleheart" -> "紫心木";
            case "pvc" -> "聚氯乙烯";
            case "rainbow_eucalyptus" -> "彩虹桉木";
            case "rainbowood" -> "彩虹木";
            case "rare_earth" -> "稀土";
            case "red_steel" -> "红钢";
            case "redstone" -> "红石";
            case "sea_water" -> "海水";
            case "silver_pine" -> "银松木";
            case "sky_stone" -> "天空石";
            case "skyroot" -> "天根木";
            case "sluice_sand" -> "淘洗砂";
            case "soylent_green" -> "索伦特绿";
            case "space_stone" -> "太空石";
            case "sperrylite" -> "砷铂矿";
            case "stellar_alloy" -> "星辰合金";
            case "stolzite" -> "钨铅矿";
            case "sugilite" -> "苏纪石";
            case "sulfur" -> "硫";
            case "sunny_quartz" -> "阳光石英";
            case "syzgium" -> "蒲桃木";
            case "talc" -> "滑石";
            case "technical/cobblestone" -> "圆石";
            case "technical/crystal" -> "水晶";
            case "technical/empty" -> "空";
            case "technical/null" -> "空值";
            case "technical/organic" -> "有机物";
            case "technical/refined_iron" -> "精炼铁";
            case "technical/unknown" -> "未知";
            case "teflon" -> "特氟龙";
            case "titania_rock" -> "天卫三岩石";
            case "towerwood" -> "塔木";
            case "tribibium" -> "三二二号元素";
            case "tribitrium" -> "三二三号元素";
            case "triennbium" -> "三九二号元素";
            case "trienntrium" -> "三九三号元素";
            case "trihexbium" -> "三六二号元素";
            case "trihextrium" -> "三六三号元素";
            case "trinilbium" -> "三零二号元素";
            case "triniltrium" -> "三零三号元素";
            case "trinitanium" -> "特里尼坦";
            case "trioctbium" -> "三八二号元素";
            case "triocttrium" -> "三八三号元素";
            case "tripentbium" -> "三五二号元素";
            case "tripenttrium" -> "三五三号元素";
            case "triquadbium" -> "三四二号元素";
            case "triquadtrium" -> "三四三号元素";
            case "trisepttrium" -> "三七三号元素";
            case "tritribium" -> "三三二号元素";
            case "tritritrium" -> "三三三号元素";
            case "triunbium" -> "三一二号元素";
            case "triuntrium" -> "三一三号元素";
            case "tungstate" -> "钨酸盐";
            case "tungstensteel" -> "钨钢";
            case "ultimet" -> "极限合金";
            case "unbibium" -> "一二二号元素";
            case "unbitrium" -> "一二三号元素";
            case "unennbium" -> "一九二号元素";
            case "unenntrium" -> "一九三号元素";
            case "unhexbium" -> "一六二号元素";
            case "unhextrium" -> "一六三号元素";
            case "unoctbium" -> "一八二号元素";
            case "unocttrium" -> "一八三号元素";
            case "unpenttrium" -> "一五三号元素";
            case "unquadbium" -> "一四二号元素";
            case "unquadtrium" -> "一四三号元素";
            case "unseptbium" -> "一七二号元素";
            case "unsepttrium" -> "一七三号元素";
            case "untribium" -> "一三二号元素";
            case "untritrium" -> "一三三号元素";
            case "ununennium" -> "一一九号元素";
            case "vanadium_pentoxide" -> "五氧化二钒";
            case "vivid_alloy" -> "鲜活合金";
            case "volcanic_ashes" -> "火山灰";
            case "warpedwood" -> "诡异木";
            case "water_dirty" -> "污水";
            case "water_distilled" -> "蒸馏水";
            case "weedwood" -> "杂草木";
            case "white_cedar" -> "白雪松木";
            case "white_elm" -> "白榆木";
            case "whitebeam" -> "白面子木";
            case "wyvernwood" -> "飞龙木";
            case "yellow_limonite" -> "沼铁矿";
            case "zanite" -> "赞尼特";
            case "zebrawood" -> "斑马木";
            default -> fallback;
        };
    }

    private static String title(String path) {
        StringBuilder result = new StringBuilder();
        for (String part : path.split("_")) {
            if (part.isEmpty()) continue;
            if (!result.isEmpty()) result.append(' ');
            result.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return result.toString();
    }

    public static String translationKey(MaterialFormRegistration registration) {
        String form = registration.variant().form().id().value().path();
        String domain = form.equals("ore") ? "block" : "item";
        return domain + ".gt6modern." + registration.itemId().getPath();
    }

    private static void addMachineTranslations(Map<String, String> translations, String locale) {
        translations.put(
            "itemGroup.gt6modern",
            locale.equals(ZH_CN) ? "GT6 现代机械" : "GT6 Modern"
        );
        for (MachineFamily family : MachineFamily.values()) {
            String key = "machine.gt6modern." + family.name().toLowerCase(java.util.Locale.ROOT);
            translations.put(key, machineFamilyName(family, locale) + " %1$s");
        }
    }

    private static String machineFamilyName(MachineFamily family, String locale) {
        String english = switch (family) {
            case BASIC_PROCESSING -> "Basic Processing Machine";
            case BOILER_TANK -> "Boiler Tank";
            case STEAM_ENGINE -> "Steam Engine";
            case BURNING_BOX_GENERATOR -> "Burning Box Generator";
            case ENERGY_CONVERTER -> "Energy Converter";
            case BATTERY_BOX -> "Battery Box";
            case CRYSTAL_CHARGER -> "Crystal Charger";
            case LASER_CHAIN -> "Laser Chain";
            case GEAR_BOX -> "Gear Box";
            case MULTIBLOCK_ENERGY -> "Multiblock Energy";
            case MULTIBLOCK_PROCESSOR -> "Multiblock Processor";
            case MULTIBLOCK_STORAGE -> "Multiblock Storage";
            case MULTIBLOCK_PART -> "Multiblock Part";
            case NUCLEAR_REACTOR -> "Nuclear Reactor";
            case SENSOR -> "Sensor";
            case PORTAL -> "Portal";
            case COMPUTER -> "Computer";
            case AUTOTOOL -> "Auto Tool";
            case TOOL_MACHINE -> "Tool Machine";
            case FLUID_PUMP -> "Fluid Pump";
            case STORAGE_ITEM -> "Storage Item";
            case FLUID_TANK -> "Fluid Tank";
            case PLACEABLE -> "Placeable Machine";
            case FLUX_COMPAT -> "Flux Compat Machine";
            case BUILDCRAFT_COMPAT -> "BuildCraft Compat Machine";
            case TRANSPORT -> "Transport Machine";
        };
        if (locale.equals(ZH_CN)) {
            return switch (family) {
                case BASIC_PROCESSING -> "基础加工机";
                case BOILER_TANK -> "锅炉罐";
                case STEAM_ENGINE -> "蒸汽引擎";
                case BURNING_BOX_GENERATOR -> "燃烧箱发电机";
                case ENERGY_CONVERTER -> "能量转换器";
                case BATTERY_BOX -> "电池箱";
                case CRYSTAL_CHARGER -> "水晶充电器";
                case LASER_CHAIN -> "激光链";
                case GEAR_BOX -> "齿轮箱";
                case MULTIBLOCK_ENERGY -> "多方块能量";
                case MULTIBLOCK_PROCESSOR -> "多方块处理器";
                case MULTIBLOCK_STORAGE -> "多方块存储";
                case MULTIBLOCK_PART -> "多方块部件";
                case NUCLEAR_REACTOR -> "核反应堆";
                case SENSOR -> "传感器";
                case PORTAL -> "传送门";
                case COMPUTER -> "计算机";
                case AUTOTOOL -> "自动工具";
                case TOOL_MACHINE -> "工具机";
                case FLUID_PUMP -> "流体泵";
                case STORAGE_ITEM -> "存储物品";
                case FLUID_TANK -> "流体罐";
                case PLACEABLE -> "可放置机器";
                case FLUX_COMPAT -> "Flux 兼容机器";
                case BUILDCRAFT_COMPAT -> "BuildCraft 兼容机器";
                case TRANSPORT -> "运输机械";
            };
        }
        return english;
    }

    private static void addBootstrapTranslations(Map<String, String> translations, String locale) {
        switch (locale) {
            case EN_US -> {
                translations.put("transport.gt6modern.rotational_axle", "%1$s %2$s Rotational Axle");
                translations.put("transport.gt6modern.electric_wire", "%1$s %2$s Electric Wire");
                translations.put("transport.gt6modern.electric_cable", "%1$s %2$s Electric Cable");
                translations.put("transport.gt6modern.item_pipe", "%1$s %2$s Item Pipe");
                translations.put("transport.gt6modern.fluid_pipe", "%1$s %2$s Fluid Pipe");
                translations.put("transport.gt6modern.redstone_wire", "%1$s %2$s Redstone Wire");
                translations.put("transport.gt6modern.laser_wire", "%1$s %2$s Laser Wire");
                translations.put("transport.gt6modern.logistics_wire", "%1$s %2$s Logistics Wire");
                translations.put("block.gt6modern.brass_item_pipe", "Brass Item Pipe");
                translations.put("block.gt6modern.bronze_fluid_pipe", "Bronze Fluid Pipe");
                translations.put("block.gt6modern.bronze_steam_engine", "Bronze Steam Engine");
                translations.put("block.gt6modern.surface_rock", "Surface Rock");
                translations.put(
                    "block.gt6modern.stone_layer_indicator_rock",
                    "Stone Layer Indicator Rock"
                );
                // W-I3b (D102): the Nether rack (zh placeholder pending T127H).
                translations.put("block.gt6modern.nether_rock_indicator", "Nether Surface Rack");
                for (String material : org.gt6modern.core.worldgen.NetherCrystalCatalog.MATERIAL_IDS) {
                    translations.put("block.gt6modern.nether_crystal_" + material,
                        material.replace('_', ' ') + " Nether Crystal Ore");
                }
                // T127G task 9 (D096): fluid-spring body blocks.
                translations.put("block.gt6modern.liquid_extra_heavy_oil", "Extra Heavy Oil");
                translations.put("block.gt6modern.liquid_heavy_oil", "Heavy Oil");
                translations.put("block.gt6modern.liquid_medium_oil", "Medium Oil");
                translations.put("block.gt6modern.liquid_light_oil", "Light Oil");
                translations.put("block.gt6modern.gas_natural_gas", "Natural Gas");
                translations.put("block.gt6modern.watergeothermal", "Geothermal Water");
                // T127G task 10 (D097): surface-water liquid blocks (PR #48 R1).
                translations.put("block.gt6modern.sea_water", "Sea Water");
                translations.put("block.gt6modern.riverwater", "River Water");
                translations.put("block.gt6modern.water_dirty", "Dirty Water");
                // Deepslate ore block names are derived per family (task 4 gap fix).
                translations.put(
                    "item.gt6modern.redstone_emitter_cover",
                    "Redstone Emitter Cover"
                );
                translations.put("item.gt6modern.item_filter_cover", "Item Filter Cover");
                translations.put("item.gt6modern.fluid_filter_cover", "Fluid Filter Cover");
                translations.put("item.gt6modern.cover_controller", "Cover Controller");
                translations.put("item.gt6modern.shutter_cover", "Shutter Cover");
                translations.put(
                    "message.gt6modern.cover.redstone_emitter.attached",
                    "Redstone Emitter Cover attached."
                );
                translations.put(
                    "message.gt6modern.cover.redstone_emitter.removed",
                    "Redstone Emitter Cover removed."
                );
                translations.put(
                    "message.gt6modern.cover.side_occupied",
                    "That face already has an attachment."
                );
                translations.put(
                    "message.gt6modern.cover.incompatible_host",
                    "That cover is not compatible with this pipe."
                );
                translations.put(
                    "message.gt6modern.cover.item_filter.attached",
                    "Item Filter Cover attached."
                );
                translations.put(
                    "message.gt6modern.cover.item_filter.removed",
                    "Item Filter Cover removed."
                );
                translations.put(
                    "message.gt6modern.cover.fluid_filter.attached",
                    "Fluid Filter Cover attached."
                );
                translations.put(
                    "message.gt6modern.cover.fluid_filter.removed",
                    "Fluid Filter Cover removed."
                );
                translations.put(
                    "message.gt6modern.cover.cover_controller.attached",
                    "Cover Controller attached."
                );
                translations.put(
                    "message.gt6modern.cover.cover_controller.removed",
                    "Cover Controller removed."
                );
                translations.put(
                    "message.gt6modern.cover.shutter.attached",
                    "Shutter Cover attached."
                );
                translations.put(
                    "message.gt6modern.cover.shutter.removed",
                    "Shutter Cover removed."
                );
                translations.put(
                    "message.gt6modern.cover.catalog.attached",
                    "GT6 cover attached."
                );
                translations.put(
                    "message.gt6modern.cover.catalog.removed",
                    "GT6 cover removed."
                );
                translations.put(
                    "message.gt6modern.cover.catalog.mode_outward",
                    "Cover direction: out of host."
                );
                translations.put(
                    "message.gt6modern.cover.catalog.mode_inward",
                    "Cover direction: into host."
                );
                translations.put(
                    "message.gt6modern.cover.cover_controller.work_input_on",
                    "Attachments work when redstone input is ON."
                );
                translations.put(
                    "message.gt6modern.cover.cover_controller.work_input_off",
                    "Attachments work when redstone input is OFF."
                );
                translations.put(
                    "message.gt6modern.cover.shutter.mode_normal",
                    "Shutter mode: normal."
                );
                translations.put(
                    "message.gt6modern.cover.shutter.mode_inverted",
                    "Shutter mode: inverted."
                );
                translations.put(
                    "message.gt6modern.cover.item_filter.pipe_face_blocked",
                    "An Item Filter cannot be installed between two item pipes."
                );
                translations.put(
                    "message.gt6modern.cover.item_filter.configured",
                    "Item filter set to %1$s."
                );
                translations.put(
                    "message.gt6modern.cover.fluid_filter.configured",
                    "Fluid filter set to %1$s."
                );
                translations.put(
                    "message.gt6modern.cover.filter.cleared",
                    "Filter target cleared."
                );
                translations.put(
                    "message.gt6modern.cover.filter.mode_whitelist",
                    "Filter mode: whitelist."
                );
                translations.put(
                    "message.gt6modern.cover.filter.mode_blacklist",
                    "Filter mode: blacklist."
                );
                translations.put(
                    "message.gt6modern.cover.redstone_emitter.signal",
                    "Redstone signal: %1$s"
                );
                translations.put(
                    "message.gt6modern.cover.redstone_emitter.output_weak",
                    "Redstone Emitter uses weak output."
                );
                translations.put(
                    "message.gt6modern.cover.redstone_emitter.output_strong",
                    "Redstone Emitter uses strong output."
                );
                translations.put("fluid_type.gt6modern.steam", "Steam");
                translations.put("item.gt6modern.steam_bucket", "Steam Bucket");
                translations.put("fluid_type.gt6modern.distilled_water", "Distilled Water");
                translations.put("item.gt6modern.distilled_water_bucket", "Distilled Water Bucket");
                translations.put("fluid_type.gt6modern.molten_copper", "Molten Copper");
                translations.put("item.gt6modern.molten_copper_bucket", "Molten Copper Bucket");
                translations.put("fluid_type.gt6modern.molten_tin", "Molten Tin");
                translations.put("item.gt6modern.molten_tin_bucket", "Molten Tin Bucket");
                translations.put("fluid_type.gt6modern.molten_bronze", "Molten Bronze");
                translations.put("item.gt6modern.molten_bronze_bucket", "Molten Bronze Bucket");
                translations.put("gui.gt6modern.machine.kinetic_stored", "Stored KU: %1$s");
                translations.put(
                    "message.gt6modern.steam_engine.stopped",
                    "Steam engine stopped."
                );
                translations.put(
                    "message.gt6modern.steam_engine.resumed",
                    "Steam engine resumed."
                );
                translations.put(
                    "message.gt6modern.steam_engine.rear_input_only",
                    "Steam can only enter through the rear face."
                );
                translations.put(
                    "message.gt6modern.steam_engine.cannot_accept_steam",
                    "The steam engine cannot accept steam right now."
                );
                translations.put("message.gt6modern.measuring_pot.limit", "Limit: %1$s L");
                translations.put(
                    "message.gt6modern.barometer_gas_cylinder.limit",
                    "Gas cylinder limit: %1$s mB"
                );
                translations.put("block.gt6modern.kinetic_crusher", "Kinetic Crusher");
                translations.put("gui.gt6modern.machine.progress", "Progress: %1$s / %2$s");
                translations.put(
                    "fml.menu.mods.info.description.gt6modern",
                    "A modern, maintainable behavioral port of GregTech 6."
                );
                translations.put(
                    "message.gt6modern.bootstrap.parameterized",
                    "%1$s processed %2$s."
                );
                translations.put(
                    "message.gt6modern.bootstrap.ready",
                    "GT6 Modern language resources are active."
                );
                addMachineTranslations(translations, locale);
            }
            case ZH_CN -> {
                translations.put("transport.gt6modern.rotational_axle", "%1$s %2$s 旋转轴");
                translations.put("transport.gt6modern.electric_wire", "%1$s %2$s 电线");
                translations.put("transport.gt6modern.electric_cable", "%1$s %2$s 电缆");
                translations.put("transport.gt6modern.item_pipe", "%1$s %2$s 物品管道");
                translations.put("transport.gt6modern.fluid_pipe", "%1$s %2$s 流体管道");
                translations.put("transport.gt6modern.redstone_wire", "%1$s %2$s 红石线");
                translations.put("transport.gt6modern.laser_wire", "%1$s %2$s 激光线");
                translations.put("transport.gt6modern.logistics_wire", "%1$s %2$s 物流线");
                translations.put("block.gt6modern.brass_item_pipe", "黄铜物品管道");
                translations.put("block.gt6modern.bronze_fluid_pipe", "青铜流体管道");
                translations.put("block.gt6modern.surface_rock", "地表岩石");
                translations.put(
                    "block.gt6modern.stone_layer_indicator_rock",
                    "岩层指示石"
                );
                translations.put("block.gt6modern.nether_rock_indicator", "下界地表岩架");
                for (String material : org.gt6modern.core.worldgen.NetherCrystalCatalog.MATERIAL_IDS) {
                    translations.put("block.gt6modern.nether_crystal_" + material,
                        material + " 下界晶体矿");
                }
                // T127G task 9 (D096): fluid-spring body blocks.
                translations.put("block.gt6modern.liquid_extra_heavy_oil", "超重质原油");
                translations.put("block.gt6modern.liquid_heavy_oil", "重质原油");
                translations.put("block.gt6modern.liquid_medium_oil", "中质原油");
                translations.put("block.gt6modern.liquid_light_oil", "轻质原油");
                translations.put("block.gt6modern.gas_natural_gas", "天然气");
                translations.put("block.gt6modern.watergeothermal", "地热水");
                // T127G task 10 (D097): surface-water liquid blocks (PR #48 R1).
                translations.put("block.gt6modern.sea_water", "海水");
                translations.put("block.gt6modern.riverwater", "河水");
                translations.put("block.gt6modern.water_dirty", "污水");
                translations.put("fluid_type.gt6modern.distilled_water", "蒸馏水");
                translations.put("item.gt6modern.distilled_water_bucket", "蒸馏水桶");
                translations.put("fluid_type.gt6modern.molten_copper", "熔融铜");
                translations.put("item.gt6modern.molten_copper_bucket", "熔融铜桶");
                translations.put("fluid_type.gt6modern.molten_tin", "熔融锡");
                translations.put("item.gt6modern.molten_tin_bucket", "熔融锡桶");
                translations.put("fluid_type.gt6modern.molten_bronze", "熔融青铜");
                translations.put("item.gt6modern.molten_bronze_bucket", "熔融青铜桶");
                translations.put("block.gt6modern.bronze_steam_engine", "青铜蒸汽机");
                // Deepslate ore block names are derived per family (task 4 gap fix).
                translations.put(
                    "item.gt6modern.redstone_emitter_cover",
                    "红石信号发射器覆板"
                );
                translations.put("item.gt6modern.item_filter_cover", "物品过滤器覆板");
                translations.put("item.gt6modern.fluid_filter_cover", "流体过滤器覆板");
                translations.put("item.gt6modern.cover_controller", "覆板控制器");
                translations.put("item.gt6modern.shutter_cover", "百叶阀覆板");
                translations.put(
                    "message.gt6modern.cover.redstone_emitter.attached",
                    "已安装红石信号发射器覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.redstone_emitter.removed",
                    "已拆下红石信号发射器覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.side_occupied",
                    "这个表面已经装有覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.incompatible_host",
                    "这个覆板不能安装在该管道上。"
                );
                translations.put(
                    "message.gt6modern.cover.item_filter.attached",
                    "已安装物品过滤器覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.item_filter.removed",
                    "已拆下物品过滤器覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.fluid_filter.attached",
                    "已安装流体过滤器覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.fluid_filter.removed",
                    "已拆下流体过滤器覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.cover_controller.attached",
                    "已安装覆板控制器。"
                );
                translations.put(
                    "message.gt6modern.cover.cover_controller.removed",
                    "已拆下覆板控制器。"
                );
                translations.put(
                    "message.gt6modern.cover.shutter.attached",
                    "已安装百叶阀覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.shutter.removed",
                    "已拆下百叶阀覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.catalog.attached",
                    "已安装 GT6 覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.catalog.removed",
                    "已拆下 GT6 覆板。"
                );
                translations.put(
                    "message.gt6modern.cover.catalog.mode_outward",
                    "覆板方向：从宿主向外。"
                );
                translations.put(
                    "message.gt6modern.cover.catalog.mode_inward",
                    "覆板方向：向宿主内部。"
                );
                translations.put(
                    "message.gt6modern.cover.cover_controller.work_input_on",
                    "覆板将在红石输入开启时工作。"
                );
                translations.put(
                    "message.gt6modern.cover.cover_controller.work_input_off",
                    "覆板将在红石输入关闭时工作。"
                );
                translations.put(
                    "message.gt6modern.cover.shutter.mode_normal",
                    "百叶阀模式：普通。"
                );
                translations.put(
                    "message.gt6modern.cover.shutter.mode_inverted",
                    "百叶阀模式：反转。"
                );
                translations.put(
                    "message.gt6modern.cover.item_filter.pipe_face_blocked",
                    "物品过滤器不能安装在两根物品管道之间。"
                );
                translations.put(
                    "message.gt6modern.cover.item_filter.configured",
                    "物品过滤目标已设为：%1$s。"
                );
                translations.put(
                    "message.gt6modern.cover.fluid_filter.configured",
                    "流体过滤目标已设为：%1$s。"
                );
                translations.put(
                    "message.gt6modern.cover.filter.cleared",
                    "已清除过滤目标。"
                );
                translations.put(
                    "message.gt6modern.cover.filter.mode_whitelist",
                    "过滤模式：白名单。"
                );
                translations.put(
                    "message.gt6modern.cover.filter.mode_blacklist",
                    "过滤模式：黑名单。"
                );
                translations.put(
                    "message.gt6modern.cover.redstone_emitter.signal",
                    "红石信号强度：%1$s"
                );
                translations.put(
                    "message.gt6modern.cover.redstone_emitter.output_weak",
                    "红石信号发射器当前使用弱充能输出。"
                );
                translations.put(
                    "message.gt6modern.cover.redstone_emitter.output_strong",
                    "红石信号发射器当前使用强充能输出。"
                );
                translations.put("fluid_type.gt6modern.steam", "蒸汽");
                translations.put("item.gt6modern.steam_bucket", "蒸汽桶");
                translations.put("gui.gt6modern.machine.kinetic_stored", "已储存 KU：%1$s");
                translations.put(
                    "message.gt6modern.steam_engine.stopped",
                    "蒸汽机已停止。"
                );
                translations.put(
                    "message.gt6modern.steam_engine.resumed",
                    "蒸汽机已恢复运行。"
                );
                translations.put(
                    "message.gt6modern.steam_engine.rear_input_only",
                    "蒸汽只能从蒸汽机背面输入。"
                );
                translations.put(
                    "message.gt6modern.steam_engine.cannot_accept_steam",
                    "蒸汽机当前无法接收蒸汽。"
                );
                translations.put("message.gt6modern.measuring_pot.limit", "限额：%1$s L");
                translations.put(
                    "message.gt6modern.barometer_gas_cylinder.limit",
                    "气瓶限额：%1$s mB"
                );
                translations.put("block.gt6modern.kinetic_crusher", "动能粉碎机");
                translations.put("gui.gt6modern.machine.progress", "进度：%1$s / %2$s");
                translations.put(
                    "fml.menu.mods.info.description.gt6modern",
                    "面向现代 Minecraft、可维护的 GregTech 6 行为移植。"
                );
                translations.put(
                    "message.gt6modern.bootstrap.parameterized",
                    "%1$s 已处理 %2$s。"
                );
                translations.put(
                    "message.gt6modern.bootstrap.ready",
                    "GT6 Modern 语言资源已启用。"
                );
                addMachineTranslations(translations, locale);
            }
            default -> throw new IllegalArgumentException("Unsupported generated locale: " + locale);
        }
    }

    private static String displayName(MaterialFormRegistration registration, String locale) {
        String key = translationKey(registration);
        var generated = GeneratedBulkMaterialPresentation.translation(locale, key);
        if (generated.isPresent()) {
            return generated.get();
        }
        String material = registration.variant().material().id().value().path();
        String form = registration.variant().form().id().value().path();
        if ("dust_div72".equals(form)) {
            var generatedDust = GeneratedBulkMaterialPresentation.translation(
                locale,
                "item.gt6modern." + material + "_dust"
            );
            if (generatedDust.isPresent()) {
                return switch (locale) {
                    case EN_US -> "1/72nd of a Pile of "
                        + removeSuffix(generatedDust.get(), " Dust") + " Dust";
                    case ZH_CN -> "1/72 堆" + removeSuffix(generatedDust.get(), "粉") + "粉";
                    default -> throw new IllegalArgumentException(
                        "Unsupported generated locale: " + locale
                    );
                };
            }
        }
        return switch (locale) {
            case EN_US -> englishFormName(englishMaterialName(material), form);
            case ZH_CN -> simplifiedChineseFormName(simplifiedChineseMaterialName(material), form);
            default -> throw new IllegalArgumentException("Unsupported generated locale: " + locale);
        };
    }

    private static String removeSuffix(String value, String suffix) {
        if (!value.endsWith(suffix)) {
            throw new IllegalArgumentException(
                "Generated material translation has unexpected suffix: " + value
            );
        }
        return value.substring(0, value.length() - suffix.length());
    }

    /**
     * Canonical English material names come from the T120 material catalog
     * ({@code migration/generated/material-catalog.json} oreDictionaryName);
     * since T127G task 4 the family switches are no longer hand-maintained.
     */
    private static final MaterialCatalog T120_CATALOG = MaterialCatalog.loadDefault();

    private static String englishMaterialName(String material) {
        return T120_CATALOG
            .get(MaterialId.gt6Modern(material))
            .orElseThrow(() -> new IllegalArgumentException("Missing T120 material identity: " + material))
            .oreDictionaryName();
    }

    private static String englishFormName(String material, String form) {
        return switch (form) {
            case "ore" -> material + " Ore";
            case "crushed" -> "Crushed " + material + " Ore";
            // Legacy OP.java prefix names: "Purified ..." / "Refined ..." (L136-140).
            case "crushed_tiny" -> "Tiny Crushed " + material + " Ore";
            case "crushed_purified" -> "Purified " + material + " Ore";
            case "crushed_purified_tiny" -> "Tiny Purified " + material + " Ore";
            case "crushed_centrifuged" -> "Refined " + material + " Ore";
            case "crushed_centrifuged_tiny" -> "Tiny Refined " + material + " Ore";
            case "dust" -> material + " Dust";
            case "dust_div72" -> "1/72nd of a Pile of " + material + " Dust";
            case "small_dust" -> "Small Pile of " + material + " Dust";
            case "tiny_dust" -> "Tiny Pile of " + material + " Dust";
            case "gem" -> material + " Gem";
            case "ingot" -> material + " Ingot";
            case "nugget" -> material + " Nugget";
            default -> throw new IllegalArgumentException("Missing English form name: " + form);
        };
    }

    /**
     * Reviewed Simplified Chinese material terminology. Standard mineralogical
     * names for the T127G task 4 vein families; final terminology polish stays
     * with the T127H review (same policy as T127B uncommon-name retention).
     */
    private static String simplifiedChineseMaterialName(String material) {
        return switch (material) {
            case "bronze" -> "青铜";
            case "copper" -> "铜";
            case "gold" -> "金";
            case "iron" -> "铁";
            case "tin" -> "锡";
            // T127F batch D2 chemistry/ore extension.
            case "bauxite" -> "铝土矿";
            case "ilmenite" -> "钛铁矿";
            case "rutile" -> "金红石";
            case "kaolinite" -> "高岭石";
            case "alumina" -> "氧化铝";
            case "arsenic" -> "砷";
            case "aluminium_hydroxide" -> "氢氧化铝";
            case "potassium_hydroxide" -> "氢氧化钾";
            case "sodium_hydroxide" -> "氢氧化钠";
            case "potassium_aluminate" -> "铝酸钾";
            case "sodium_aluminate" -> "铝酸钠";
            // P12-F02 reviewed special ore-washing reagents.
            case "mercury" -> "汞";
            case "sodium_persulfate" -> "过硫酸钠";
            case "potassium_persulfate" -> "过硫酸钾";
            case "pyrotheum" -> "炽焱";
            case "octine" -> "奥克汀";
            // T127G coal-system extension (T120 oreDictionaryName).
            case "coal" -> "煤";
            case "coal_coke" -> "焦炭";
            case "lignite" -> "褐煤";
            case "lignite_coke" -> "褐煤焦";
            case "oil_shale" -> "油页岩";
            case "asphalt" -> "沥青";
            // T127G task 4 bulk vein-role metals (D089; ore/crushed items).
            case "silver" -> "银";
            case "lead" -> "铅";
            case "neodymium" -> "钕";
            case "palladium" -> "钯";
            // T127G-W-END (D122; renumbers the void predeclared D103):
            // platinum gains ORE_FORMS, so its ore-family carrier names now
            // resolve through this switch too.
            case "platinum" -> "铂";
            case "iridium" -> "铱";
            case "molybdenum" -> "钼";
            case "nickel" -> "镍";
            case "thorium" -> "钍";
            // T127G task 4 W-A2 gem/mineral families.
            case "apatite" -> "磷灰石";
            case "blue_phosphorus" -> "蓝磷";
            case "phosphate" -> "磷酸盐";
            case "lazurite" -> "青金石";
            case "sodalite" -> "方钠石";
            case "lapis" -> "青金岩";
            case "azurite" -> "蓝铜矿";
            case "blue_sapphire" -> "蓝宝石";
            case "orange_sapphire" -> "橙色蓝宝石";
            case "yellow_sapphire" -> "黄色蓝宝石";
            case "green_sapphire" -> "绿色蓝宝石";
            case "purple_sapphire" -> "紫色蓝宝石";
            case "ruby" -> "红宝石";
            case "almandine" -> "铁铝榴石";
            case "pyrope" -> "镁铝榴石";
            case "andradite" -> "钙铁榴石";
            case "uvarovite" -> "钙铬榴石";
            case "grossular" -> "钙铝榴石";
            case "spessartine" -> "锰铝榴石";
            case "graphite" -> "石墨";
            case "diamond" -> "钻石";
            case "aquamarine" -> "海蓝宝石";
            case "maxixe" -> "马克西绿柱石";
            case "emerald" -> "绿宝石";
            case "bixbite" -> "红绿柱石";
            case "goshenite" -> "透绿柱石";
            case "heliodor" -> "金绿柱石";
            case "morganite" -> "摩根石";
            // T127G-MAT-RANDOM-GEM-AVENTURINE-A, legacy ids 8446-8448.
            case "brown_aventurine" -> "棕砂金石";
            case "yellow_aventurine" -> "黄砂金石";
            case "green_aventurine" -> "绿砂金石";
            // T127G task 8 stone-layer ore primaries (D094).
            case "amethyst" -> "紫水晶";
            case "topaz" -> "托帕石";
            case "tanzanite" -> "坦桑石";
            case "blue_topaz" -> "蓝托帕石";
            // T127G warm Jasper slice; canonical terms match the complete
            // catalog's reviewed zh_cn material-name table.
            case "red_jasper" -> "红碧玉";
            case "ocean_jasper" -> "海洋碧玉";
            case "rainforest_jasper" -> "雨林碧玉";
            case "mithril" -> "秘银";
            case "pink_diamond" -> "粉红钻石";
            case "brown_limonite" -> "褐铁矿";
            case "yellow_limonite" -> "沼铁矿"; // legacy "BogIron" alias, MT.java L3741
            // T127G-MAT-STONE-SITES reviewed material/form families. These
            // terms match the existing ore-block translation catalog above.
            case "bromargyrite" -> "溴银矿";
            case "dioptase" -> "透视石";
            case "dolomite" -> "白云石";
            case "phosphorite" -> "磷块岩";
            case "red_phosphorus" -> "红磷";
            case "alexandrite" -> "变石";
            // T127G task 9 inline-site primaries (D096). Plain Sapphire and
            // BlueSapphire are distinct legacy materials that both render as
            // 蓝宝石; 纯蓝宝石 disambiguates the plain one in the modern ids.
            case "stannite" -> "黄锡矿";
            case "kesterite" -> "锌黄锡矿";
            case "tantalite" -> "钽铁矿";
            case "columbite" -> "铌铁矿";
            case "sapphire" -> "纯蓝宝石";
            // T127G task 4 W-A3 simple/OREMATS families.
            case "iodine_salt" -> "碘盐";
            case "salt" -> "盐";
            case "sylvite" -> "钾盐";
            case "redstone" -> "红石";
            case "milky_quartz" -> "乳石英";
            case "certus_quartz" -> "赛特斯石英";
            case "peridot" -> "橄榄石";
            case "zircon" -> "锆石";
            case "pyrolusite" -> "软锰矿";
            case "magnesium_carbonate" -> "碳酸镁";
            case "talc" -> "滑石";
            case "gypsum" -> "石膏";
            case "asbestos" -> "石棉";
            case "monazite" -> "独居石";
            case "borax" -> "硼砂";
            case "zeolite" -> "沸石";
            case "coltan" -> "钶钽铁矿";
            case "lepidolite" -> "锂云母";
            case "spodumene" -> "锂辉石";
            case "chromite" -> "铬铁矿";
            case "pitchblende" -> "沥青铀矿";
            case "uraninite" -> "晶质铀矿";
            case "bastnasite" -> "氟碳铈矿";
            case "galena" -> "方铅矿";
            case "barite" -> "重晶石";
            case "kyanite" -> "蓝晶石";
            case "glauconite" -> "海绿石";
            case "cooperite" -> "硫铂矿";
            case "sperrylite" -> "砷铂矿";
            case "wulfenite" -> "钼铅矿";
            case "molybdenite" -> "辉钼矿";
            case "powellite" -> "钼钙矿";
            case "scheelite" -> "白钨矿";
            case "russellite" -> "铋钨矿";
            case "tungstate" -> "钨酸盐";
            case "pinalite" -> "皮纳尔矿";
            case "garnierite" -> "硅镁镍矿";
            case "cobaltite" -> "辉钴矿";
            case "pentlandite" -> "镍黄铁矿";
            case "cinnabar" -> "朱砂";
            case "tetrahedrite" -> "黝铜矿";
            case "stibnite" -> "辉锑矿";
            // T127G task 5 bedrock-ore primaries (D091).
            case "ferberite" -> "铁钨矿";
            case "wolframite" -> "黑钨矿";
            case "stolzite" -> "钨铅矿";
            case "huebnerite" -> "锰钨矿";
            case "arsenopyrite" -> "砷黄铁矿";
            case "vanadium_pentoxide" -> "五氧化二钒";
            case "hematite" -> "赤铁矿";
            case "sphalerite" -> "闪锌矿";
            case "smithsonite" -> "菱锌矿";
            case "niter" -> "硝石";
            case "cassiterite" -> "锡石";
            case "chalcopyrite" -> "黄铜矿";
            // T127G task 6 small-ore primaries (D092).
            case "amber" -> "琥珀";
            case "craponite" -> "克拉波尼特";
            case "eudialyte" -> "异性石";
            case "malachite" -> "孔雀石";
            case "pollucite" -> "铯榴石";
            case "pyrite" -> "黄铁矿";
            case "sulfur" -> "硫";
            case "blue_jasper" -> "蓝碧玉";
            case "green_jasper" -> "绿碧玉";
            case "yellow_jasper" -> "黄碧玉";
            // T127G random-small-gem tiger-eye batch B.
            case "black_eye" -> "黑龙之眼";
            case "hawk_s_eye" -> "鹰眼石";
            case "tiger_iron" -> "虎铁石";
            // T127G fluorite random-small-gem family.
            case "fluorite" -> "萤石";
            case "red_fluorite" -> "红萤石";
            case "pink_fluorite" -> "粉红萤石";
            case "blue_fluorite" -> "蓝萤石";
            case "green_fluorite" -> "绿萤石";
            case "black_fluorite" -> "黑萤石";
            case "white_fluorite" -> "白萤石";
            case "yellow_fluorite" -> "黄萤石";
            case "orange_fluorite" -> "橙萤石";
            case "magenta_fluorite" -> "品红萤石";
            // T127G task 11 (D098): nikolite, legacy MT.java L1541
            // aliases "Electrotine"/"Teslatite" are not ported (identity
            // is the T120 oreDictionaryName "Nikolite").
            case "nikolite" -> "尼古拉石";
            // T127G random-small-gem Tiger-Eye-A material slice. Keep these
            // aligned with the reviewed T127H terminology catalog above.
            case "tiger_eye" -> "虎眼石";
            case "cat_s_eye" -> "猫眼石";
            case "dragon_eye" -> "龙之眼";
            // T127G RANDOM_SMALL_GEM_ORE Amazonite/Opal slice.
            case "opal" -> "蛋白石";
            case "amazonite" -> "天河石";
            // T127G-MAT-RANDOM-GEM-AVENTURINE-B (legacy ids 8449-8451).
            case "black_aventurine" -> "黑砂金石";
            case "blue_aventurine" -> "蓝砂金石";
            case "red_aventurine" -> "红砂金石";
            // T127G-MAT-RANDOM-GEM-SPINEL-BALAS: reviewed T127H terms
            // already present in the complete-catalog translation path.
            case "balas_ruby" -> "巴拉斯红宝石";
            case "spinel" -> "尖晶石";
            // T127G-W-I1 (D099): T127H-TERMS R1 dual-path unification -
            // the curated switch now agrees with chineseMaterialName.
            case "efrine" -> "艾弗林";
            // T127G random-gem Jade/Onyx extension. The canonical ids keep
            // the two legacy Onyx colours distinct; alias "Onyx" remains
            // evidence rather than a third material identity.
            case "jade" -> "翡翠";
            case "onyx_red" -> "红玛瑙";
            case "onyx_black" -> "黑玛瑙";
            // T127G-W-I2 (D100): vanilla-aligned terms where the vanilla
            // zh_cn name is canonical; T127H-TERMS R1 unified the rest with
            // chineseMaterialName so both paths render the same name.
            case "glowstone" -> "荧石";
            case "nether_quartz" -> "下界石英";
            case "void_quartz" -> "虚空石英";
            case "gloomstone" -> "幽暗石";
            case "firestone" -> "火焰石";
            // T127G task 6 extraTags (D092): bulk zinc/bismuth gain ORE_FORMS,
            // so their ore-family item names now resolve through this switch.
            case "zinc" -> "锌";
            case "bismuth" -> "铋";
            // T127G-MAT-KNO3-NODEEP: the T127H catalog already owns the
            // reviewed term; this form-rendering switch must agree with it.
            case "potassium_nitrate" -> "硝酸钾";
            // T127G-W-END (D122; renumbers the void predeclared D103): the
            // End-dimension material identities.
            case "naquadah" -> "钠克达";
            case "trinium" -> "特里尼姆";
            case "endium" -> "末地合金";
            case "sugilite" -> "苏纪石";
            default -> throw new IllegalArgumentException("Missing Simplified Chinese material name: " + material);
        };
    }

    private static String simplifiedChineseFormName(String material, String form) {
        return switch (form) {
            case "ore" -> material + "矿石";
            case "crushed" -> "粉碎" + material + "矿石";
            case "crushed_tiny" -> "微量粉碎" + material + "矿石";
            case "crushed_purified" -> "洗净" + material + "矿石";
            case "crushed_purified_tiny" -> "微量洗净" + material + "矿石";
            case "crushed_centrifuged" -> "精炼" + material + "矿石";
            case "crushed_centrifuged_tiny" -> "微量精炼" + material + "矿石";
            case "dust" -> material + "粉";
            case "dust_div72" -> "1/72 堆" + material + "粉";
            case "small_dust" -> "小堆" + material + "粉";
            case "tiny_dust" -> "微小堆" + material + "粉";
            case "gem" -> material + "宝石";
            case "ingot" -> material + "锭";
            case "nugget" -> material + "粒";
            default -> throw new IllegalArgumentException(
                "Missing Simplified Chinese form name: " + form
            );
        };
    }
}
