// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.food;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.machine.FoodTrackerState;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/** Direct coverage for {@link FoodItemDefinitions} (zero test references): the audited FoodStat
 * declarations plus lookup and the derived eating time. */
class FoodItemDefinitionsTest {
    private static FoodItemDefinition find(String path) {
        return FoodItemDefinitions.find(NamespacedId.parse("gt6modern:" + path)).orElseThrow();
    }

    @Test
    void everyDeclarationHasAUniqueStandaloneFoodId() {
        List<FoodItemDefinition> all = FoodItemDefinitions.all();
        assertFalse(all.isEmpty());
        Set<NamespacedId> ids = new HashSet<>();
        for (FoodItemDefinition definition : all) {
            assertTrue(ids.add(definition.itemId()), "duplicate food id: " + definition.itemId());
            assertEquals("gt6modern", definition.itemId().namespace());
            assertTrue(definition.itemId().path().startsWith("standalone_multi_item_"),
                    definition.itemId().path());
            assertTrue(definition.legacyLine() > 0);
        }
        assertEquals(all.size(), ids.size());
    }

    @Test
    void findRoundTripsEveryEntryAndRejectsUnknownIds() {
        for (FoodItemDefinition definition : FoodItemDefinitions.all()) {
            assertEquals(Optional.of(definition), FoodItemDefinitions.find(definition.itemId()));
        }
        assertEquals(Optional.empty(), FoodItemDefinitions.find(NamespacedId.parse("gt6modern:nope")));
    }

    @Test
    void eatingTicksIsNutritionTimesEightWithAFifteenFloor() {
        assertEquals(16, find("standalone_multi_item_food_0").eatingTicks());
        assertEquals(72, find("standalone_multi_item_food_20").eatingTicks());
        assertEquals(32, find("standalone_multi_item_food_210").eatingTicks());
    }

    @Test
    void knownRowsKeepTheirSourceValues() {
        FoodItemDefinition food0 = find("standalone_multi_item_food_0");
        assertEquals(1, food0.nutrition());
        assertEquals(0.6F, food0.saturationModifier(), 0.0001F);
        assertEquals(273, food0.legacyLine());
        assertFalse(food0.rotten());
        assertFalse(food0.craftingRemainder());
        assertEquals(List.of(new FoodItemDefinition.Effect("PotionsGT.ID_CONDUCTIVE", 300, 0, 70)),
                food0.effects());

        FoodItemDefinition food20 = find("standalone_multi_item_food_20");
        assertEquals(9, food20.nutrition());
        assertEquals(List.of(new FoodItemDefinition.Effect("Potion.regeneration.id", 60, 4, 100)),
                food20.effects());

        FoodItemDefinition cans71 = find("standalone_multi_item_cans_71");
        assertTrue(cans71.rotten());
        assertTrue(cans71.autoDetectEmpty());
        assertTrue(cans71.craftingRemainder());
        assertEquals(Optional.of(NamespacedId.parse(
                        "gt6modern:standalone_multi_item_random_tools_998")),
                cans71.consumptionRemainder());
        assertEquals(new FoodTrackerState.Values(0, 0, 10, 0, 0, 0), cans71.tracker());
        assertEquals(2, cans71.effects().size());
        assertTrue(cans71.legacyFile().endsWith("MultiItemCans.java"), cans71.legacyFile());
    }

    /** id|nutrition|saturation|legacy line|flags (rotten, autoDetectEmpty, craftingRemainder)
     * |effects (symbol:duration:amplifier:chance, ';'-joined), one row per audited FoodStat. */
    private static final List<String> EXPECTED = List.of(
        "food_0|1|0.6|273|010|PotionsGT.ID_CONDUCTIVE:300:0:70",
        "food_10|1|0.6|279|010|-",
        "food_30|1|1.2|290|010|-",
        "food_40|1|1.2|296|010|-",
        "food_50|1|1.2|307|010|PotionsGT.ID_FLAMMABLE:300:0:70;Potion.confusion.id:200:1:40",
        "food_60|1|0.6|311|010|-",
        "food_63|1|0.6|315|010|-",
        "food_66|1|0.6|319|010|-",
        "food_70|1|0.6|323|010|-",
        "food_90|1|0.6|384|010|PotionsGT.ID_SLIPPERY:300:1:70",
        "food_100|1|0.6|390|010|-",
        "food_120|1|0.6|399|010|-",
        "food_200|1|0.6|431|010|-",
        "food_210|4|0.4|436|010|-",
        "food_220|5|0.3|443|010|-",
        "food_240|5|0.4|457|010|-",
        "food_250|2|0.3|467|010|-",
        "food_270|4|0.3|476|010|-",
        "food_1071|2|1.2|500|010|PotionsGT.ID_SLIPPERY:300:0:30;PotionsGT.ID_STICKY:300:0:30",
        "food_1112|1|0.9|541|010|-",
        "food_1113|3|1.8|542|010|-",
        "food_1998|2|0.6|581|010|Potion.hunger.id:300:0:70;Potion.confusion.id:300:0:10",
        "food_1|0|0.15|274|010|PotionsGT.ID_CONDUCTIVE:300:0:70",
        "food_11|0|0.15|280|010|-",
        "food_20|9|1.0|285|010|Potion.regeneration.id:60:4:100",
        "food_31|0|0.3|291|010|-",
        "food_41|0|0.3|297|010|-",
        "food_42|1|1.2|298|010|-",
        "food_43|0|0.3|299|010|-",
        "food_61|2|0.6|312|010|-",
        "food_64|2|0.6|316|010|-",
        "food_67|2|0.6|320|010|-",
        "food_71|2|0.6|324|010|-",
        "food_72|3|1.2|327|010|-",
        "food_81|0|0.3|331|010|-",
        "food_32700|1|0.6|341|010|-",
        "food_8000|1|1.2|354|010|-",
        "food_9000|1|1.2|364|010|-",
        "food_9010|7|1.2|365|010|-",
        "food_9020|7|1.2|374|010|PotionsGT.ID_FLAMMABLE:300:0:70",
        "food_91|0|0.15|385|010|PotionsGT.ID_SLIPPERY:300:1:70",
        "food_101|2|0.6|391|010|-",
        "food_110|1|0.6|395|010|-",
        "food_130|1|0.6|403|010|PotionsGT.ID_FLAMMABLE:300:0:30",
        "food_140|1|0.6|407|010|-",
        "food_150|1|0.6|411|010|-",
        "food_160|1|0.6|415|010|-",
        "food_170|1|0.6|419|010|-",
        "food_180|1|0.6|423|010|-",
        "food_190|1|0.6|427|010|-",
        "food_211|1|0.4|437|010|-",
        "food_221|1|0.3|444|010|-",
        "food_231|1|0.3|451|010|-",
        "food_241|1|0.4|458|010|-",
        "food_260|2|0.3|472|010|-",
        "food_271|1|0.3|477|010|-",
        "food_280|2|0.3|482|010|-",
        "food_290|2|0.3|486|010|-",
        "food_1000|2|1.2|490|010|-",
        "food_1001|1|0.6|491|010|-",
        "food_1060|2|1.2|497|010|-",
        "food_1061|2|1.2|498|010|-",
        "food_1070|2|1.2|499|010|-",
        "food_1072|1|0.6|501|010|-",
        "food_1073|1|1.2|502|010|PotionsGT.ID_SLIPPERY:300:0:30",
        "food_1074|1|1.2|503|010|PotionsGT.ID_STICKY:300:0:30",
        "food_1202|10|1.6|548|010|Potion.heal.id:1:0:10;Potion.moveSpeed.id:200:0:20",
        "food_32000|1|1.0|583|010|-",
        "food_32001|1|1.0|584|010|-",
        "food_32002|1|1.0|585|010|-",
        "food_32003|1|1.0|586|010|-",
        "food_32004|1|1.0|587|010|-",
        "food_32005|1|1.0|588|010|-",
        "food_32006|1|1.0|589|010|-",
        "food_10000|5|1.6|594|110|Potion.hunger.id:1000:4:100;Potion.confusion.id:300:1:80",
        "food_3000|2|0.2|632|010|-",
        "food_4000|1|0.2|640|010|-",
        "food_5000|1|0.6|675|010|-",
        "food_6000|1|0.6|714|010|-",
        "food_7000|1|0.6|744|010|-",
        "food_14000|1|0.6|774|010|-",
        "food_10010|5|1.6|798|110|PotionsGT.ID_STICKY:300:0:90;Potion.hunger.id:1000:4:100;Potion.confusion.id:300:1:80",
        "food_13000|1|0.6|809|010|-",
        "food_13002|1|0.6|811|010|-",
        "food_13006|1|0.6|815|010|-",
        "food_13021|1|0.6|830|010|-",
        "food_13029|1|0.6|838|110|Potion.hunger.id:250:4:100;Potion.confusion.id:100:1:80",
        "food_31000|0|0.0|911|010|-",
        "food_31003|0|0.0|914|010|Potion.confusion.id:-1:-1:100",
        "food_31004|0|0.0|915|010|Potion.blindness.id:-1:-1:100",
        "food_32117|1|4.0|933|010|PotionsGT.ID_SLIPPERY:300:1:90",
        "food_32119|1|4.0|934|010|PotionsGT.ID_SLIPPERY:300:1:90",
        "cans_1|2|0.1|46|011|-",
        "cans_2|4|0.2|47|011|-",
        "cans_3|6|0.3|48|011|-",
        "cans_4|8|0.4|49|011|-",
        "cans_5|10|0.5|50|011|-",
        "cans_6|12|0.6|51|011|-",
        "cans_11|2|0.1|53|111|Potion.hunger.id:300:0:40",
        "cans_12|4|0.2|54|111|Potion.hunger.id:300:0:50",
        "cans_13|6|0.3|55|111|Potion.hunger.id:300:0:60",
        "cans_14|8|0.4|56|111|Potion.hunger.id:300:0:70",
        "cans_15|10|0.5|57|111|Potion.hunger.id:300:0:80",
        "cans_16|12|0.6|58|111|Potion.hunger.id:300:0:90",
        "cans_21|2|0.1|60|011|-",
        "cans_22|4|0.2|61|011|-",
        "cans_23|6|0.3|62|011|-",
        "cans_24|8|0.4|63|011|-",
        "cans_25|10|0.5|64|011|-",
        "cans_26|12|0.6|65|011|-",
        "cans_31|2|0.1|67|011|-",
        "cans_32|4|0.2|68|011|-",
        "cans_33|6|0.3|69|011|-",
        "cans_34|8|0.4|70|011|-",
        "cans_35|10|0.5|71|011|-",
        "cans_36|12|0.6|72|011|-",
        "cans_51|2|0.1|81|011|-",
        "cans_52|4|0.2|82|011|-",
        "cans_53|6|0.3|83|011|-",
        "cans_54|8|0.4|84|011|-",
        "cans_55|10|0.5|85|011|-",
        "cans_56|12|0.6|86|011|-",
        "cans_61|2|0.1|88|011|-",
        "cans_62|4|0.2|89|011|-",
        "cans_63|6|0.3|90|011|-",
        "cans_64|8|0.4|91|011|-",
        "cans_65|10|0.5|92|011|-",
        "cans_66|12|0.6|93|011|-",
        "cans_71|2|0.1|95|111|Potion.hunger.id:1000:4:100;Potion.confusion.id:300:1:80",
        "cans_72|4|0.2|96|111|Potion.hunger.id:1000:4:100;Potion.confusion.id:300:1:80",
        "cans_73|6|0.3|97|111|Potion.hunger.id:1000:4:100;Potion.confusion.id:300:1:80",
        "cans_74|8|0.4|98|111|Potion.hunger.id:1000:4:100;Potion.confusion.id:300:1:80",
        "cans_75|10|0.5|99|111|Potion.hunger.id:1000:4:100;Potion.confusion.id:300:1:80",
        "cans_76|12|0.6|100|111|Potion.hunger.id:1000:4:100;Potion.confusion.id:300:1:80"
        );

    @Test
    void everyDeclarationMatchesTheGoldenTable() {
        var actual = new java.util.TreeMap<String, FoodItemDefinition>();
        for (FoodItemDefinition definition : FoodItemDefinitions.all()) {
            actual.put(definition.itemId().path().replace("standalone_multi_item_", ""), definition);
        }
        Set<String> expectedIds = new java.util.TreeSet<>();
        for (String row : EXPECTED) expectedIds.add(row.split("\\|", -1)[0]);
        assertEquals(expectedIds, actual.keySet(), "the audited food id set must not drift");

        for (String row : EXPECTED) {
            String[] cells = row.split("\\|", -1);
            FoodItemDefinition definition = actual.get(cells[0]);
            String where = "food " + cells[0];
            assertEquals(Integer.parseInt(cells[1]), definition.nutrition(), "nutrition at " + where);
            assertEquals(Float.parseFloat(cells[2]), definition.saturationModifier(), 0.0001F,
                "saturation at " + where);
            assertEquals(Integer.parseInt(cells[3]), definition.legacyLine(), "legacy line at " + where);
            String flags = cells[4];
            assertEquals(flags.charAt(0) == '1', definition.rotten(), "rotten at " + where);
            assertEquals(flags.charAt(1) == '1', definition.autoDetectEmpty(),
                "autoDetectEmpty at " + where);
            assertEquals(flags.charAt(2) == '1', definition.craftingRemainder(),
                "craftingRemainder at " + where);
            assertEquals(cells[5], describeEffects(definition), "effects at " + where);
        }
    }

    @Test
    void cansSeventyOneCarriesItsTwoExactEffects() {
        FoodItemDefinition cans71 = find("standalone_multi_item_cans_71");
        assertEquals(List.of(
            new FoodItemDefinition.Effect("Potion.hunger.id", 1000, 4, 100),
            new FoodItemDefinition.Effect("Potion.confusion.id", 300, 1, 80)),
            cans71.effects(), "MultiItemCans.java line 95 at the pinned commit");
    }

    private static String describeEffects(FoodItemDefinition definition) {
        if (definition.effects().isEmpty()) return "-";
        return definition.effects().stream()
            .map(effect -> effect.legacySymbol() + ":" + effect.durationTicks() + ":"
                + effect.amplifier() + ":" + effect.chancePercent())
            .collect(java.util.stream.Collectors.joining(";"));
    }
}
