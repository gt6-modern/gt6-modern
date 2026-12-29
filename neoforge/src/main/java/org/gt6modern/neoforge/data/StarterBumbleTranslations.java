// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import java.util.Map;
import org.gt6modern.core.bee.BumbleMeta;
import org.gt6modern.core.bee.BumbleSpecies;
import org.gt6modern.core.bee.BumbleSpeciesCatalog;
import org.gt6modern.neoforge.item.bumble.BumbleBeeItem;

import static org.gt6modern.neoforge.data.StarterTranslations.ZH_CN;

/**
 * B10 (#393 phase 1): Bumble bee species names and death messages, split out of
 * StarterTranslations. Behaviour and strings are unchanged.
 */
final class StarterBumbleTranslations {
    private StarterBumbleTranslations() {
    }

    static void addBumbleTranslations(Map<String, String> translations, String locale) {
        boolean chinese = locale.equals(ZH_CN);
        String[][] items = {
            {"bumble_drone", "Bumblebee Drone", "雄蜂"},
            {"bumble_princess", "Bumblebee Princess", "处女王"},
            {"bumble_queen", "Bumblebee Queen", "蜂后"},
            {"bumble_dead", "Dead Bumblebee", "死蜂"},
            {"bumble_hive", "Wild Bumblehive", "野生大黄蜂巢"},
            {"bumbliary", "Bumbliary", "蜂房机"},
            {"bumbliary_advanced", "Advanced Bumbliary", "高级蜂房机"},
            {"bumblelyzer", "Bumblelyzer (LV)", "蜂分析仪（低压）"},
            {"bumblelyzer_tier_2", "Bumblelyzer (MV)", "蜂分析仪（中压）"},
            {"bumblelyzer_tier_3", "Bumblelyzer (HV)", "蜂分析仪（高压）"},
            {"bumblelyzer_tier_4", "Bumblelyzer (EV)", "蜂分析仪（超强压）"},
            {"bumblelyzer_tier_5", "Bumblelyzer (IV)", "蜂分析仪（极端压）"}
        };
        for (String[] entry : items) {
            String key = entry[0].startsWith("bumble_hive") || entry[0].startsWith("bumbliary")
                || entry[0].startsWith("bumblelyzer")
                ? "block.gt6modern." + entry[0]
                : "item.gt6modern." + entry[0];
            translations.put(key, chinese ? entry[2] : entry[1]);
        }
        String[][] combs = {
            {"honey", "Honey Comb", "蜜巢脾"},
            {"water", "Water Comb", "水巢脾"},
            {"magic", "Magic Comb", "魔法巢脾"},
            {"nether", "Nether Comb", "下界巢脾"},
            {"end", "End Comb", "末地巢脾"},
            {"rock", "Rock Comb", "岩石巢脾"},
            {"jungle", "Jungle Comb", "丛林巢脾"},
            {"frozen", "Frozen Comb", "冰霜巢脾"},
            {"shroom", "Shroom Comb", "蘑菇巢脾"},
            {"sandy", "Sandy Comb", "沙漠巢脾"},
            {"clay", "Clay Comb", "粘土巢脾"},
            {"sticky", "Sticky Comb", "粘性巢脾"},
            {"royal", "Royal Comb", "皇室巢脾"},
            {"soul", "Soul Comb", "灵魂巢脾"},
            {"amnesic", "Amnesic Comb", "遗忘巢脾"},
            {"military", "Military Comb", "军事巢脾"},
            {"pyro", "Pyro Comb", "炽焱巢脾"},
            {"cryo", "Cryo Comb", "冰晶巢脾"},
            {"aero", "Aero Comb", "风驰巢脾"},
            {"tera", "Tera Comb", "大地巢脾"}
        };
        for (String[] comb : combs) {
            translations.put("item.gt6modern.comb_" + comb[0],
                chinese ? comb[2] : comb[1]);
        }
        // Legacy DamageSourceBumble L33 ("bumble") reports "<player> was allergic to
        // Bumblebees" (pinned 3703e403 L39); BumbleDamage#getLocalizedDeathMessage passes
        // the victim name as %1$s.
        translations.put("death.attack.gt6modern.chemical_pipe", chinese
            ? "%1$s 遭遇了化学事故" : "%1$s had a chemical accident");
        translations.put("death.attack.gt6modern.bumble", chinese
            ? "%1$s 对熊蜂过敏" : "%1$s was allergic to Bumblebees");
    }

    /**
     * P12-#321: emits the 640 per-species bumblebee name keys
     * ({@code item.gt6modern.bumble.<species>_<caste>[_scanned]}) that
     * {@code BumbleBeeItem.translationKey} resolves at runtime. The keys are built through
     * that same helper so display and datagen cannot drift, and generating them here
     * instead of hand-writing the lang JSON is what keeps {@code runData} from dropping
     * them again.
     *
     * <p>English is {@code species.name()} plus the pinned legacy suffix; Simplified
     * Chinese is the reviewed species name plus the matching reviewed suffix. Both
     * compositions reproduce the P12-H05 baseline catalog ({@code a8ed51b55}) verbatim for
     * all 640 keys. Fail-closed on a species without a reviewed zh_cn name.
     */
    static void addBumbleSpeciesTranslations(
        Map<String, String> translations, String locale
    ) {
        boolean chinese = locale.equals(ZH_CN);
        for (BumbleSpecies species : BumbleSpeciesCatalog.all()) {
            for (int variant = 0; variant < BUMBLE_VARIANT_CASTES.length; variant++) {
                String key = BumbleBeeItem.translationKey(species.id(),
                    BUMBLE_VARIANT_CASTES[variant], variant >= BUMBLE_SCANNED_FIRST_VARIANT);
                String name = chinese ? chineseBumbleSpeciesName(species) : species.name();
                String suffix = chinese
                    ? BUMBLE_ZH_SUFFIXES[variant] : BUMBLE_EN_SUFFIXES[variant];
                translations.put(key, name + suffix);
            }
        }
    }

    /**
     * Shipped variants per species in pinned legacy {@code MultiItemBumbles.make} order:
     * meta offsets {@code {0,1,2,4}} are the four plain castes and {@code {5,6,7,9}} their
     * scanned counterparts (legacy {@code 3703e403} L582-L597).
     */
    static final int[] BUMBLE_VARIANT_CASTES = {
        BumbleMeta.DRONE, BumbleMeta.PRINCESS, BumbleMeta.QUEEN, BumbleMeta.DEAD,
        BumbleMeta.DRONE, BumbleMeta.PRINCESS, BumbleMeta.QUEEN, BumbleMeta.DEAD
    };

    /** Index of the first scanned variant in {@link #BUMBLE_VARIANT_CASTES}. */
    static final int BUMBLE_SCANNED_FIRST_VARIANT = 4;

    /**
     * English name suffixes in {@link #BUMBLE_VARIANT_CASTES} order, verbatim from the
     * pinned legacy append chain {@code MultiItemBumbles.make} L590-L597
     * ({@code aName + " Drone"} through {@code aName + " (Dead & Scanned)"}).
     */
    static final String[] BUMBLE_EN_SUFFIXES = {
        " Drone", " Princess", " Queen", " (Dead)",
        " Drone (Scanned)", " Princess (Scanned)", " Queen (Scanned)", " (Dead & Scanned)"
    };

    /**
     * zh_cn suffixes in {@link #BUMBLE_VARIANT_CASTES} order, verbatim from the P12-H05
     * baseline catalog ({@code a8ed51b55}).
     */
    static final String[] BUMBLE_ZH_SUFFIXES = {
        "雄蜂", "公主蜂", "蜂后", "（死亡）",
        "雄蜂（已扫描）", "公主蜂（已扫描）", "蜂后（已扫描）", "（死亡且已扫描）"
    };

    /**
     * Reviewed zh_cn species names keyed by legacy species id, verbatim from the P12-H05
     * baseline catalog ({@code a8ed51b55}). Each entry is the common prefix shared by that
     * species' eight baseline values, so {@code name + BUMBLE_ZH_SUFFIXES[variant]}
     * reproduces all 640 baseline strings byte-for-byte.
     */
    static final Map<Integer, String> ZH_CN_BUMBLE_SPECIES_NAMES = Map.<Integer, String>ofEntries(
        Map.entry(0, "野生熊蜂"), // wild_bumblebee
        Map.entry(10, "圈养熊蜂"), // captive_bumblebee
        Map.entry(20, "普通熊蜂"), // common_bumblebee
        Map.entry(30, "培育熊蜂"), // cultivated_bumblebee
        Map.entry(100, "冲浪熊蜂"), // surfing_bumblebee
        Map.entry(110, "游泳熊蜂"), // swimming_bumblebee
        Map.entry(120, "潜水熊蜂"), // diving_bumblebee
        Map.entry(130, "深海熊蜂"), // subnautic_bumblebee
        Map.entry(200, "学徒熊蜂"), // apprentice_bumblebee
        Map.entry(210, "魔术师熊蜂"), // magician_bumblebee
        Map.entry(220, "巫师熊蜂"), // wizard_bumblebee
        Map.entry(230, "邓布熊蜂"), // dumblebee
        Map.entry(300, "下界熊蜂"), // nether_bumblebee
        Map.entry(310, "地狱熊蜂"), // hellish_bumblebee
        Map.entry(320, "小恶魔熊蜂"), // impish_bumblebee
        Map.entry(330, "恶魔熊蜂"), // demonic_bumblebee
        Map.entry(400, "末地熊蜂"), // end_bumblebee
        Map.entry(410, "虚空熊蜂"), // void_bumblebee
        Map.entry(420, "异化熊蜂"), // alienated_bumblebee
        Map.entry(430, "虚无熊蜂"), // nihilistic_bumblebee
        Map.entry(500, "石化熊蜂"), // stoned_bumblebee
        Map.entry(510, "摇滚熊蜂"), // rocking_bumblebee
        Map.entry(520, "硬摇滚熊蜂"), // hard_rock_bumblebee
        Map.entry(530, "猫王蜂"), // bumbelvis
        Map.entry(600, "丛林熊蜂"), // jungle_bumblebee
        Map.entry(610, "丛林熊蜂（T2）"), // jungle_bumblebee_t2
        Map.entry(620, "丛林熊蜂（T3）"), // jungle_bumblebee_t3
        Map.entry(630, "泰山蜂"), // bumblezan
        Map.entry(700, "霜冻熊蜂"), // frosty_bumblebee
        Map.entry(710, "北极熊蜂"), // north_pole_bumblebee
        Map.entry(720, "精灵蜂"), // bumble_elf
        Map.entry(730, "圣诞蜂"), // bumble_claus
        Map.entry(800, "蘑菇蜂"), // bumbleshroom
        Map.entry(810, "蟾蜍蜂"), // bumble_toad
        Map.entry(820, "马里奥蜂"), // bumble_bro
        Map.entry(830, "桃子蜂"), // bumble_peach
        Map.entry(900, "沙地熊蜂"), // sandy_bumblebee
        Map.entry(910, "沙地熊蜂（T2）"), // sandy_bumblebee_t2
        Map.entry(920, "沙地熊蜂（T3）"), // sandy_bumblebee_t3
        Map.entry(930, "邦博蜂"), // bumbobee
        Map.entry(10000, "创造熊蜂"), // creative_bumblebee
        Map.entry(10010, "建筑师蜂"), // builder_bumblebee
        Map.entry(10020, "石匠蜂"), // masonic_bumblebee
        Map.entry(10030, "光明会蜂"), // illuminumblebee
        Map.entry(10100, "工业熊蜂"), // industrial_bumblebee
        Map.entry(10110, "监工蜂"), // overseer_bumblebee
        Map.entry(10120, "大亨蜂"), // bumble_tycoon
        Map.entry(10130, "垄断蜂"), // monopolistic_bumblebee
        Map.entry(10200, "骑士蜂"), // bumbleknight
        Map.entry(10210, "殖民蜂"), // colonial_bumblebee
        Map.entry(10220, "皇室熊蜂"), // royal_bumblebee
        Map.entry(10230, "君主蜂"), // bumblemonarch
        Map.entry(10300, "哥特蜂"), // bumblegoth
        Map.entry(10310, "神秘学蜂"), // occult_bumblebee
        Map.entry(10320, "反基督蜂"), // antichristumblebee
        Map.entry(10330, "撒旦熊蜂"), // satanic_bumblebee
        Map.entry(10400, "健忘熊蜂"), // forgetful_bumblebee
        Map.entry(10410, "失忆熊蜂"), // amnesic_bumblebee
        Map.entry(10420, "阿尔茨海默蜂"), // bumbleheimers
        Map.entry(10430, "黑衣蜂"), // bumble_in_black
        Map.entry(10500, "列兵蜂"), // private_bumble
        Map.entry(10510, "中尉蜂"), // lt_bumbleson
        Map.entry(10520, "上校蜂"), // colonel_bumble_o_beeill
        Map.entry(10530, "将军蜂"), // general_bumblemond
        Map.entry(20000, "炽焰熊蜂"), // blazing_bumblebee
        Map.entry(20010, "燃烧熊蜂"), // flaming_bumblebee
        Map.entry(20020, "特兰陀蜂"), // bumbletrantor
        Map.entry(20030, "烈焰兵蜂"), // pyro_bumble
        Map.entry(20100, "暴雪熊蜂"), // blizzful_bumblebee
        Map.entry(20110, "冰冻熊蜂"), // freezing_bumblebee
        Map.entry(20120, "弗里兹先生蜂"), // mr_bumblefreeze
        Map.entry(20130, "冰霜兵蜂"), // cryo_bumble
        Map.entry(20200, "闪电熊蜂"), // blitzing_bumblebee
        Map.entry(20210, "风暴熊蜂"), // storming_bumblebee
        Map.entry(20220, "安昂蜂"), // bumbleaang
        Map.entry(20230, "气流兵蜂"), // aero_bumble
        Map.entry(20300, "玄武熊蜂"), // basalzed_bumblebee
        Map.entry(20310, "地震熊蜂"), // quakeing_bumblebee
        Map.entry(20320, "大地蜂"), // earth_bound_bumblebee
        Map.entry(20330, "大地兵蜂") // tera_bumble
    );

    static String chineseBumbleSpeciesName(BumbleSpecies species) {
        String chinese = ZH_CN_BUMBLE_SPECIES_NAMES.get(species.id());
        if (chinese == null) {
            throw new IllegalStateException(
                "Missing zh_cn bumblebee species name review entry: " + species.id()
                    + " (" + species.path() + ")"
            );
        }
        return chinese;
    }
}
