// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.food;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.gt6modern.core.machine.FoodTrackerState;
import org.gt6modern.core.registry.NamespacedId;

/** Audited FoodStat declarations in the independently RED-tested 134-item domain scope. */
public final class FoodItemDefinitions {
    private static final List<FoodItemDefinition> ENTRIES = List.of(
        food("food_0").nutrition(1).saturation(0.6F).sugar(4).legacyLine(273).effect("PotionsGT.ID_CONDUCTIVE", 300, 0, 70).build(),
        food("food_10").nutrition(1).saturation(0.6F).sugar(4).legacyLine(279).build(),
        food("food_30").nutrition(1).saturation(1.2F).sugar(4).legacyLine(290).build(),
        food("food_40").nutrition(1).saturation(1.2F).sugar(4).legacyLine(296).build(),
        food("food_50").nutrition(1).saturation(1.2F).dehydration(10).legacyLine(307).effect("PotionsGT.ID_FLAMMABLE", 300, 0, 70).effect("Potion.confusion.id", 200, 1, 40).build(),
        food("food_60").nutrition(1).saturation(0.6F).sugar(12).legacyLine(311).build(),
        food("food_63").nutrition(1).saturation(0.6F).sugar(12).legacyLine(315).build(),
        food("food_66").nutrition(1).saturation(0.6F).sugar(12).legacyLine(319).build(),
        food("food_70").nutrition(1).saturation(0.6F).sugar(12).legacyLine(323).build(),
        food("food_90").nutrition(1).saturation(0.6F).sugar(8).radiation(4).legacyLine(384).effect("PotionsGT.ID_SLIPPERY", 300, 1, 70).build(),
        food("food_100").nutrition(1).saturation(0.6F).sugar(8).legacyLine(390).build(),
        food("food_120").nutrition(1).saturation(0.6F).sugar(8).legacyLine(399).build(),
        food("food_200").nutrition(1).saturation(0.6F).sugar(8).legacyLine(431).build(),
        food("food_210").nutrition(4).saturation(0.4F).sugar(4).remainder("gt6modern:standalone_multi_item_food_212").legacyLine(436).build(),
        food("food_220").nutrition(5).saturation(0.3F).sugar(8).remainder("gt6modern:standalone_multi_item_food_222").legacyLine(443).build(),
        food("food_240").nutrition(5).saturation(0.4F).sugar(12).remainder("gt6modern:standalone_multi_item_food_242").legacyLine(457).build(),
        food("food_250").nutrition(2).saturation(0.3F).fat(16).legacyLine(467).build(),
        food("food_270").nutrition(4).saturation(0.3F).sugar(8).legacyLine(476).build(),
        food("food_1071").nutrition(2).saturation(1.2F).sugar(4).fat(8).legacyLine(500).effect("PotionsGT.ID_SLIPPERY", 300, 0, 30).effect("PotionsGT.ID_STICKY", 300, 0, 30).build(),
        food("food_1112").nutrition(1).saturation(0.9F).fat(6).legacyLine(541).build(),
        food("food_1113").nutrition(3).saturation(1.8F).fat(6).legacyLine(542).build(),
        food("food_1998").nutrition(2).saturation(0.6F).dehydration(4).fat(12).legacyLine(581).effect("Potion.hunger.id", 300, 0, 70).effect("Potion.confusion.id", 300, 0, 10).build(),
        food("food_1").nutrition(0).saturation(0.15F).sugar(1).legacyLine(274).effect("PotionsGT.ID_CONDUCTIVE", 300, 0, 70).build(),
        food("food_11").nutrition(0).saturation(0.15F).sugar(1).legacyLine(280).build(),
        food("food_20").nutrition(9).saturation(1F).sugar(10).legacyLine(285).effect("Potion.regeneration.id", 60, 4, 100).build(),
        food("food_31").nutrition(0).saturation(0.3F).sugar(1).legacyLine(291).build(),
        food("food_41").nutrition(0).saturation(0.3F).sugar(1).legacyLine(297).build(),
        food("food_42").nutrition(1).saturation(1.2F).alcohol(4).sugar(4).legacyLine(298).build(),
        food("food_43").nutrition(0).saturation(0.3F).alcohol(1).sugar(1).legacyLine(299).build(),
        food("food_61").nutrition(2).saturation(0.6F).sugar(12).legacyLine(312).build(),
        food("food_64").nutrition(2).saturation(0.6F).sugar(12).legacyLine(316).build(),
        food("food_67").nutrition(2).saturation(0.6F).sugar(12).legacyLine(320).build(),
        food("food_71").nutrition(2).saturation(0.6F).sugar(12).legacyLine(324).build(),
        food("food_72").nutrition(3).saturation(1.2F).sugar(40).legacyLine(327).build(),
        food("food_81").nutrition(0).saturation(0.3F).sugar(2).legacyLine(331).build(),
        food("food_32700").nutrition(1).saturation(0.6F).sugar(4).remainder("minecraft:stick").legacyLine(341).build(),
        food("food_8000").nutrition(1).saturation(1.2F).sugar(5).legacyLine(354).build(),
        food("food_9000").nutrition(1).saturation(1.2F).legacyLine(364).build(),
        food("food_9010").nutrition(7).saturation(1.2F).dehydration(10).sugar(10).legacyLine(365).build(),
        food("food_9020").nutrition(7).saturation(1.2F).dehydration(30).sugar(10).legacyLine(374).effect("PotionsGT.ID_FLAMMABLE", 300, 0, 70).build(),
        food("food_91").nutrition(0).saturation(0.15F).sugar(2).radiation(1).legacyLine(385).effect("PotionsGT.ID_SLIPPERY", 300, 1, 70).build(),
        food("food_101").nutrition(2).saturation(0.6F).sugar(2).legacyLine(391).build(),
        food("food_110").nutrition(1).saturation(0.6F).sugar(8).legacyLine(395).build(),
        food("food_130").nutrition(1).saturation(0.6F).sugar(8).legacyLine(403).effect("PotionsGT.ID_FLAMMABLE", 300, 0, 30).build(),
        food("food_140").nutrition(1).saturation(0.6F).sugar(8).legacyLine(407).build(),
        food("food_150").nutrition(1).saturation(0.6F).sugar(6).legacyLine(411).build(),
        food("food_160").nutrition(1).saturation(0.6F).sugar(8).legacyLine(415).build(),
        food("food_170").nutrition(1).saturation(0.6F).sugar(8).legacyLine(419).build(),
        food("food_180").nutrition(1).saturation(0.6F).sugar(8).legacyLine(423).build(),
        food("food_190").nutrition(1).saturation(0.6F).sugar(8).legacyLine(427).build(),
        food("food_211").nutrition(1).saturation(0.4F).sugar(1).legacyLine(437).build(),
        food("food_221").nutrition(1).saturation(0.3F).sugar(2).legacyLine(444).build(),
        food("food_231").nutrition(1).saturation(0.3F).sugar(2).legacyLine(451).build(),
        food("food_241").nutrition(1).saturation(0.4F).sugar(3).legacyLine(458).build(),
        food("food_260").nutrition(2).saturation(0.3F).fat(16).legacyLine(472).build(),
        food("food_271").nutrition(1).saturation(0.3F).sugar(2).legacyLine(477).build(),
        food("food_280").nutrition(2).saturation(0.3F).legacyLine(482).build(),
        food("food_290").nutrition(2).saturation(0.3F).sugar(8).fat(8).legacyLine(486).build(),
        food("food_1000").nutrition(2).saturation(1.2F).dehydration(8).fat(8).legacyLine(490).build(),
        food("food_1001").nutrition(1).saturation(0.6F).dehydration(2).fat(2).legacyLine(491).build(),
        food("food_1060").nutrition(2).saturation(1.2F).sugar(4).fat(8).legacyLine(497).build(),
        food("food_1061").nutrition(2).saturation(1.2F).sugar(4).fat(8).legacyLine(498).build(),
        food("food_1070").nutrition(2).saturation(1.2F).sugar(4).fat(8).legacyLine(499).build(),
        food("food_1072").nutrition(1).saturation(0.6F).sugar(1).fat(2).legacyLine(501).build(),
        food("food_1073").nutrition(1).saturation(1.2F).sugar(2).fat(4).legacyLine(502).effect("PotionsGT.ID_SLIPPERY", 300, 0, 30).build(),
        food("food_1074").nutrition(1).saturation(1.2F).sugar(2).fat(4).legacyLine(503).effect("PotionsGT.ID_STICKY", 300, 0, 30).build(),
        food("food_1202").nutrition(10).saturation(1.6F).sugar(30).fat(24).legacyLine(548).effect("Potion.heal.id", 1, 0, 10).effect("Potion.moveSpeed.id", 200, 0, 20).build(),
        food("food_32000").nutrition(1).saturation(1F).legacyLine(583).build(),
        food("food_32001").nutrition(1).saturation(1F).sugar(20).legacyLine(584).build(),
        food("food_32002").nutrition(1).saturation(1F).sugar(20).legacyLine(585).build(),
        food("food_32003").nutrition(1).saturation(1F).sugar(10).legacyLine(586).build(),
        food("food_32004").nutrition(1).saturation(1F).sugar(30).legacyLine(587).build(),
        food("food_32005").nutrition(1).saturation(1F).sugar(40).legacyLine(588).build(),
        food("food_32006").nutrition(1).saturation(1F).legacyLine(589).build(),
        food("food_10000").nutrition(5).saturation(1.6F).dehydration(20).alwaysEdible(true).ambient(false).rotten(true).legacyLine(594).effect("Potion.hunger.id", 1000, 4, 100).effect("Potion.confusion.id", 300, 1, 80).build(),
        food("food_3000").nutrition(2).saturation(0.2F).sugar(20).legacyLine(632).build(),
        food("food_4000").nutrition(1).saturation(0.2F).legacyLine(640).build(),
        food("food_5000").nutrition(1).saturation(0.6F).legacyLine(675).build(),
        food("food_6000").nutrition(1).saturation(0.6F).legacyLine(714).build(),
        food("food_7000").nutrition(1).saturation(0.6F).legacyLine(744).build(),
        food("food_14000").nutrition(1).saturation(0.6F).legacyLine(774).build(),
        food("food_10010").nutrition(5).saturation(1.6F).dehydration(20).alwaysEdible(true).ambient(false).rotten(true).remainder("minecraft:stick").legacyLine(798).effect("PotionsGT.ID_STICKY", 300, 0, 90).effect("Potion.hunger.id", 1000, 4, 100).effect("Potion.confusion.id", 300, 1, 80).build(),
        food("food_13000").nutrition(1).saturation(0.6F).dehydration(5).sugar(10).legacyLine(809).build(),
        food("food_13002").nutrition(1).saturation(0.6F).dehydration(5).sugar(20).legacyLine(811).build(),
        food("food_13006").nutrition(1).saturation(0.6F).dehydration(5).sugar(30).legacyLine(815).build(),
        food("food_13021").nutrition(1).saturation(0.6F).dehydration(5).sugar(20).legacyLine(830).build(),
        food("food_13029").nutrition(1).saturation(0.6F).dehydration(20).sugar(10).alwaysEdible(true).ambient(false).rotten(true).legacyLine(838).effect("Potion.hunger.id", 250, 4, 100).effect("Potion.confusion.id", 100, 1, 80).build(),
        food("food_31000").nutrition(0).saturation(0F).alwaysEdible(true).ambient(false).legacyLine(911).build(),
        food("food_31003").nutrition(0).saturation(0F).alwaysEdible(true).ambient(false).legacyLine(914).effect("Potion.confusion.id", -1, -1, 100).build(),
        food("food_31004").nutrition(0).saturation(0F).alwaysEdible(true).ambient(false).legacyLine(915).effect("Potion.blindness.id", -1, -1, 100).build(),
        food("food_32117").nutrition(1).saturation(4F).fat(80).legacyLine(933).effect("PotionsGT.ID_SLIPPERY", 300, 1, 90).build(),
        food("food_32119").nutrition(1).saturation(4F).dehydration(40).fat(80).legacyLine(934).effect("PotionsGT.ID_SLIPPERY", 300, 1, 90).build(),
        food("cans_1").nutrition(2).saturation(0.1F).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(46).build(),
        food("cans_2").nutrition(4).saturation(0.2F).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(47).build(),
        food("cans_3").nutrition(6).saturation(0.3F).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(48).build(),
        food("cans_4").nutrition(8).saturation(0.4F).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(49).build(),
        food("cans_5").nutrition(10).saturation(0.5F).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(50).build(),
        food("cans_6").nutrition(12).saturation(0.6F).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(51).build(),
        food("cans_11").nutrition(2).saturation(0.1F).alcohol(4).dehydration(4).sugar(4).ambient(false).rotten(true).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(53).effect("Potion.hunger.id", 300, 0, 40).build(),
        food("cans_12").nutrition(4).saturation(0.2F).alcohol(8).dehydration(8).sugar(8).ambient(false).rotten(true).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(54).effect("Potion.hunger.id", 300, 0, 50).build(),
        food("cans_13").nutrition(6).saturation(0.3F).alcohol(12).dehydration(12).sugar(12).ambient(false).rotten(true).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(55).effect("Potion.hunger.id", 300, 0, 60).build(),
        food("cans_14").nutrition(8).saturation(0.4F).alcohol(16).dehydration(16).sugar(16).ambient(false).rotten(true).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(56).effect("Potion.hunger.id", 300, 0, 70).build(),
        food("cans_15").nutrition(10).saturation(0.5F).alcohol(20).dehydration(20).sugar(20).ambient(false).rotten(true).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(57).effect("Potion.hunger.id", 300, 0, 80).build(),
        food("cans_16").nutrition(12).saturation(0.6F).alcohol(24).dehydration(24).sugar(24).ambient(false).rotten(true).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(58).effect("Potion.hunger.id", 300, 0, 90).build(),
        food("cans_21").nutrition(2).saturation(0.1F).sugar(5).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(60).build(),
        food("cans_22").nutrition(4).saturation(0.2F).sugar(10).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(61).build(),
        food("cans_23").nutrition(6).saturation(0.3F).sugar(15).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(62).build(),
        food("cans_24").nutrition(8).saturation(0.4F).sugar(20).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(63).build(),
        food("cans_25").nutrition(10).saturation(0.5F).sugar(25).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(64).build(),
        food("cans_26").nutrition(12).saturation(0.6F).sugar(30).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(65).build(),
        food("cans_31").nutrition(2).saturation(0.1F).sugar(10).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(67).build(),
        food("cans_32").nutrition(4).saturation(0.2F).sugar(20).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(68).build(),
        food("cans_33").nutrition(6).saturation(0.3F).sugar(30).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(69).build(),
        food("cans_34").nutrition(8).saturation(0.4F).sugar(40).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(70).build(),
        food("cans_35").nutrition(10).saturation(0.5F).sugar(50).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(71).build(),
        food("cans_36").nutrition(12).saturation(0.6F).sugar(60).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(72).build(),
        food("cans_51").nutrition(2).saturation(0.1F).dehydration(4).fat(4).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(81).build(),
        food("cans_52").nutrition(4).saturation(0.2F).dehydration(8).fat(8).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(82).build(),
        food("cans_53").nutrition(6).saturation(0.3F).dehydration(12).fat(12).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(83).build(),
        food("cans_54").nutrition(8).saturation(0.4F).dehydration(16).fat(16).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(84).build(),
        food("cans_55").nutrition(10).saturation(0.5F).dehydration(20).fat(20).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(85).build(),
        food("cans_56").nutrition(12).saturation(0.6F).dehydration(24).fat(24).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(86).build(),
        food("cans_61").nutrition(2).saturation(0.1F).dehydration(2).fat(2).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(88).build(),
        food("cans_62").nutrition(4).saturation(0.2F).dehydration(4).fat(4).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(89).build(),
        food("cans_63").nutrition(6).saturation(0.3F).dehydration(8).fat(8).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(90).build(),
        food("cans_64").nutrition(8).saturation(0.4F).dehydration(10).fat(10).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(91).build(),
        food("cans_65").nutrition(10).saturation(0.5F).dehydration(12).fat(12).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(92).build(),
        food("cans_66").nutrition(12).saturation(0.6F).dehydration(14).fat(14).ambient(false).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(93).build(),
        food("cans_71").nutrition(2).saturation(0.1F).dehydration(10).ambient(false).rotten(true).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(95).effect("Potion.hunger.id", 1000, 4, 100).effect("Potion.confusion.id", 300, 1, 80).build(),
        food("cans_72").nutrition(4).saturation(0.2F).dehydration(20).ambient(false).rotten(true).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(96).effect("Potion.hunger.id", 1000, 4, 100).effect("Potion.confusion.id", 300, 1, 80).build(),
        food("cans_73").nutrition(6).saturation(0.3F).dehydration(30).ambient(false).rotten(true).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(97).effect("Potion.hunger.id", 1000, 4, 100).effect("Potion.confusion.id", 300, 1, 80).build(),
        food("cans_74").nutrition(8).saturation(0.4F).dehydration(40).ambient(false).rotten(true).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(98).effect("Potion.hunger.id", 1000, 4, 100).effect("Potion.confusion.id", 300, 1, 80).build(),
        food("cans_75").nutrition(10).saturation(0.5F).dehydration(50).ambient(false).rotten(true).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(99).effect("Potion.hunger.id", 1000, 4, 100).effect("Potion.confusion.id", 300, 1, 80).build(),
        food("cans_76").nutrition(12).saturation(0.6F).dehydration(60).ambient(false).rotten(true).remainder("gt6modern:standalone_multi_item_random_tools_998").legacyLine(100).effect("Potion.hunger.id", 1000, 4, 100).effect("Potion.confusion.id", 300, 1, 80).build()
    );
    private static final Map<NamespacedId, FoodItemDefinition> BY_ITEM = ENTRIES.stream().collect(
        java.util.stream.Collectors.toUnmodifiableMap(FoodItemDefinition::itemId, java.util.function.Function.identity()));
    private FoodItemDefinitions() {}
    public static List<FoodItemDefinition> all() { return ENTRIES; }
    public static Optional<FoodItemDefinition> find(NamespacedId id) { return Optional.ofNullable(BY_ITEM.get(id)); }

    private static FoodBuilder food(String suffix) {
        return new FoodBuilder(suffix);
    }

    /** Named-parameter builder: every value of a FoodStat row is set by name, never by position. */
    private static final class FoodBuilder {
        private final String suffix;
        private int nutrition;
        private float saturation;
        private int alcohol;
        private int caffeine;
        private int dehydration;
        private int sugar;
        private int fat;
        private int radiation;
        private boolean alwaysEdible;
        private boolean ambientEffectFlag = true;
        private boolean rotten;
        private boolean autoDetectEmpty = true;
        private String remainder;
        private int legacyLine;
        private final List<FoodItemDefinition.Effect> effects = new ArrayList<>();

        private FoodBuilder(String suffix) {
            this.suffix = suffix;
        }

        FoodBuilder nutrition(int value) { nutrition = value; return this; }
        FoodBuilder saturation(float value) { saturation = value; return this; }
        FoodBuilder alcohol(int value) { alcohol = value; return this; }
        FoodBuilder caffeine(int value) { caffeine = value; return this; }
        FoodBuilder dehydration(int value) { dehydration = value; return this; }
        FoodBuilder sugar(int value) { sugar = value; return this; }
        FoodBuilder fat(int value) { fat = value; return this; }
        FoodBuilder radiation(int value) { radiation = value; return this; }
        FoodBuilder alwaysEdible(boolean value) { alwaysEdible = value; return this; }
        FoodBuilder ambient(boolean value) { ambientEffectFlag = value; return this; }
        FoodBuilder rotten(boolean value) { rotten = value; return this; }
        FoodBuilder autoDetectEmpty(boolean value) { autoDetectEmpty = value; return this; }
        FoodBuilder remainder(String value) { remainder = value; return this; }
        FoodBuilder legacyLine(int value) { legacyLine = value; return this; }

        FoodBuilder effect(String symbol, int duration, int amplifier, int chance) {
            effects.add(new FoodItemDefinition.Effect(symbol, duration, amplifier, chance));
            return this;
        }

        FoodItemDefinition build() {
            boolean cans = suffix.startsWith("cans_");
            return new FoodItemDefinition(
                NamespacedId.parse("gt6modern:standalone_multi_item_" + suffix),
                nutrition, saturation,
                new FoodTrackerState.Values(alcohol, caffeine, dehydration, sugar, fat, radiation),
                alwaysEdible, ambientEffectFlag, rotten, autoDetectEmpty,
                Optional.ofNullable(remainder).map(NamespacedId::parse), cans,
                List.copyOf(effects),
                "legacy-reference/src/main/java/gregtech/items/MultiItem" + (cans ? "Cans" : "Food") + ".java",
                legacyLine);
        }
    }
}
