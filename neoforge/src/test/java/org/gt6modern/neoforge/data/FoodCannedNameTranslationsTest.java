// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.data;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class FoodCannedNameTranslationsTest {
    private static final String PREFIX = "item.gt6modern.canned_food.";
    // Complete fixed literals from pinned 3703e403 Loader_Recipes_Food/Crops.
    // Explicit expected keys retain source spelling (including Manderines/Prickly Pairs).
    private static final String FIXED_NAMES_AND_KEYS = """
            Canned Acorns|acorns
            Canned Acresias|acresias
            Canned Allspice|allspice
            Canned Almonds|almonds
            Canned Ananas|ananas
            Canned Apples|apples
            Canned Apricots|apricots
            Canned Avocados|avocados
            Canned Bacon|bacon
            Canned Bananas|bananas
            Canned Beechnuts|beechnuts
            Canned Beef|beef
            Canned Beets|beets
            Canned Berries|berries
            Canned Black Cherries|black_cherries
            Canned Black Currants|black_currants
            Canned Blackberries|blackberries
            Canned Blackthorn|blackthorn
            Canned Blueberries|blueberries
            Canned Brazilnuts|brazilnuts
            Canned Buddha Hands|buddha_hands
            Canned Butternuts|butternuts
            Canned Cactusfruits|cactusfruits
            Canned Candleberries|candleberries
            Canned Candlenuts|candlenuts
            Canned Carrots|carrots
            Canned Cashews|cashews
            Canned Cherries|cherries
            Canned Cherry Plums|cherry_plums
            Canned Chestnuts|chestnuts
            Canned Chicken|chicken
            Canned Chilipeppers|chilipeppers
            Canned Citrons|citrons
            Canned Cloves|cloves
            Canned Coconuts|coconuts
            Canned Corn|corn
            Canned Crab|crab
            Canned Crabapples|crabapples
            Canned Cranberries|cranberries
            Canned Cucumbers|cucumbers
            Canned Currants|currants
            Canned Dark Fruits|dark_fruits
            Canned Dark Red Apples|dark_red_apples
            Canned Dates|dates
            Canned Devilish Maize|devilish_maize
            Canned Dog|dog
            Canned Dragonfruits|dragonfruits
            Canned Elderberries|elderberries
            Canned Emerald Green|emerald_green
            Canned Figs|figs
            Canned Finger Limes|finger_limes
            Canned Fish|fish
            Canned Gingkonuts|gingkonuts
            Canned Gooseberries|gooseberries
            Canned Grapefruits|grapefruits
            Canned Grapes|grapes
            Canned Green Apples|green_apples
            Canned Ham|ham
            Canned Hazelnuts|hazelnuts
            Canned Heartberries|heartberries
            Canned Hellderberries|hellderberries
            Canned Horse|horse
            Canned Hydra|hydra
            Canned Junipers|junipers
            Canned Key Limes|key_limes
            Canned Kiwis|kiwis
            Canned Kumquats|kumquats
            Canned Lemons|lemons
            Canned Limes|limes
            Canned Manderines|manderines
            Canned Mangos|mangos
            Canned Meat|meat
            Canned Melons|melons
            Canned Mutton|mutton
            Canned Nectarines|nectarines
            Canned Nutmegs|nutmegs
            Canned Olives|olives
            Canned Onions|onions
            Canned Oranges|oranges
            Canned Osange Oranges|osange_oranges
            Canned Ostrich|ostrich
            Canned Papayas|papayas
            Canned Peaches|peaches
            Canned Peanuts|peanuts
            Canned Pears|pears
            Canned Pecannuts|pecannuts
            Canned Persimmons|persimmons
            Canned Pickles|pickles
            Canned Pistachios|pistachios
            Canned Plantains|plantains
            Canned Plums|plums
            Canned Pomegranates|pomegranates
            Canned Pomelos|pomelos
            Canned Pork|pork
            Canned Potatoes|potatoes
            Canned Prickly Pairs|prickly_pairs
            Canned Pumpkin|pumpkin
            Canned Rabbit|rabbit
            Canned Raspberries|raspberries
            Canned Rat|rat
            Canned Red Apples|red_apples
            Canned Red Currants|red_currants
            Canned Ribs|ribs
            Canned Rowan Berries|rowan_berries
            Canned Sand Pears|sand_pears
            Canned Satsumas|satsumas
            Canned Sour Cherries|sour_cherries
            Canned Soybeans|soybeans
            Canned Starfruits|starfruits
            Canned Strawberries|strawberries
            Canned Swampberries|swampberries
            Canned Tangerines|tangerines
            Canned Titan Meat|titan_meat
            Canned Tofu|tofu
            Canned Tomatoes|tomatoes
            Canned Truffles|truffles
            Canned Turkey|turkey
            Canned Turtle|turtle
            Canned Venison|venison
            Canned Walnuts|walnuts
            Canned White Apples|white_apples
            Canned White Currants|white_currants
            Canned Wild Cherries|wild_cherries
            Canned Wyndberries|wyndberries
            Canned Yellow Apples|yellow_apples
            SPAM|spam
            """;

    @Test
    void everyFixedCannedNameHasItsExactEnglishValueAndUniqueStableKey() {
        // Missing entries, spelling corrections or collisions break actual catalog consumers.
        Map<String, String> english = StarterTranslations.catalog("en_us");
        String[][] expected = entries();
        Set<String> expectedKeys = Arrays.stream(expected)
            .map(row -> PREFIX + row[1]).collect(Collectors.toSet());
        assertEquals(126, expected.length);
        assertEquals(126, expectedKeys.size());
        assertEquals(expectedKeys, english.keySet().stream()
            .filter(key -> key.startsWith(PREFIX)).collect(Collectors.toSet()));
        assertAll(Arrays.stream(expected).map(row -> () ->
            assertEquals(row[0], english.get(PREFIX + row[1]), PREFIX + row[1])));
    }

    @Test
    void everyFixedCannedNameHasACompleteChineseNameAtTheSameKey() {
        // A fallback English value or a missing zh_cn row must fail.
        Map<String, String> chinese = StarterTranslations.catalog("zh_cn");
        Set<String> expectedKeys = Arrays.stream(entries())
            .map(row -> PREFIX + row[1]).collect(Collectors.toSet());
        assertEquals(expectedKeys, chinese.keySet().stream()
            .filter(key -> key.startsWith(PREFIX)).collect(Collectors.toSet()));
        assertAll(expectedKeys.stream().map(key -> () -> {
            String value = chinese.get(key);
            assertNotNull(value, key);
            assertTrue(value.startsWith("罐装") && value.length() > 2, key + ": " + value);
            assertTrue(value.codePoints().noneMatch(c -> c < 128 && Character.isLetter(c)),
                key + ": untranslated English fragment");
        }));
        assertEquals("罐装肉", chinese.get("item.gt6modern.canned_food.meat"));
    }

    private static String[][] entries() {
        return FIXED_NAMES_AND_KEYS.lines().map(line -> line.split("\\|", -1))
            .toArray(String[][]::new);
    }
}
