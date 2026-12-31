// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.core.fluid.FluidId;
import org.gt6modern.core.fluid.FluidVolume;
import org.gt6modern.core.material.MaterialId;
import org.gt6modern.core.recipe.EnergyRequirement;
import org.gt6modern.core.recipe.RecipeComponentPatch;
import org.gt6modern.core.recipe.RecipeFlags;
import org.gt6modern.core.recipe.RecipeId;
import org.gt6modern.core.recipe.RecipeIngredient;
import org.gt6modern.core.recipe.RecipeItemSelector;
import org.gt6modern.core.recipe.RecipeItemStack;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.gt6modern.core.recipe.UniversalProcessingRecipe;
import org.gt6modern.core.registry.NamespacedId;

/** Crops source crop-helper definitions and source-name replay; no synthetic crop material. */
public final class FoodCropRuleCatalog {
    public record Definition(int sourceLine, String helper, List<String> legacyNames,
            Set<NamespacedId> excludedTags, FluidId fluid, long amountMb, RecipeItemStack remains,
            int chanceBasisPoints, String cannedName, String canFamily, List<Integer> nutrition) {}
    public record Expansion(List<UniversalProcessingRecipe> recipes, Map<RecipeId, FoodRecipeSource> sources) {}
    private record Grain(List<String> names, String mash, int dryingLine, String dryingHash,
            int mixerLine, String mixerHash, int dryingTicks, int distilledAmount) {}
    private static final List<Grain> GRAINS = List.of(
        new Grain(List.of("cropRice", "cropWildRice"), "ricewater", 158, "328b7e0ca91c6bc3", 160, "774f208a1fcbc37a", 40, 20),
        new Grain(List.of("cropOats"), "binnie_mashgrain", 174, "45db97c1a122da5a", 176, "11cdb5e89bca2075", 40, 20),
        new Grain(List.of("cropAbyssalOats"), "binnie_mashgrain", 191, "879b5deb4c076656", 193, "a03e00a02ab57da7", 10, 5),
        new Grain(List.of("cropBarley"), "binnie_mashgrain", 208, "386da058f5139761", 210, "6c695988991ebe4a", 40, 20),
        new Grain(List.of("cropRye"), "binnie_mashrye", 224, "551836f6ab03620a", 226, "a9d4dc7b80354b59", 40, 20),
        new Grain(List.of("cropWheat"), "binnie_mashwheat", 240, "1512cd52c56bf28f", 242, "1cb18192110e8bb9", 40, 20));
    private static final List<Definition> DEFINITIONS = List.of(
        definition(313, "RM.crop", "cropHemp", "", "gt6modern:hemp_oil", 100, item("gt6modern:standalone_multi_item_food_12100", 1), 3000, null, null, List.of(0, 0, 0, 0, 0, 0)),
        definition(346, "RM.crop", "cropCandleberry", "", "gt6modern:juice", 25, material("gt6modern:wax_plant", "dust_small", 4), 3000, "Canned Candleberries", "IL.CANS_FRUIT", List.of(0, 0, 0, 4, 0, 0)),
        definition(351, "RM.crop_fruit", "cropOlive", "", "gt6modern:binnie_juiceolive", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Olives", "IL.CANS_FRUIT", List.of(0, 0, 8, 4, 0, 0)),
        definition(354, "RM.crop", "cropSunflower", "", "gt6modern:sunflower_oil", 100, item("gt6modern:standalone_multi_item_food_12100", 1), 8000, null, null, List.of(0, 0, 8, 2, 0, 0)),
        definition(359, "RM.crop", "cropStarAnise", "", "gt6modern:seed_oil", 100, item("gt6modern:standalone_multi_item_food_12100", 1), 7000, null, null, List.of(0, 0, 0, 8, 0, 0)),
        definition(364, "RM.crop", "cropCocoa", "", "gt6modern:seed_oil", 100, material("gt6modern:cocoa", "dust_small", 4), 8000, null, null, List.of(0, 0, 4, 4, 0, 0)),
        definition(368, "RM.crop", "cropCoffee", "", "gt6modern:seed_oil", 100, material("gt6modern:coffee", "dust_small", 4), 8000, null, null, List.of(0, 4, 4, 4, 0, 0)),
        definition(372, "RM.crop", "cropTea", "", null, 0, material("gt6modern:tea", "dust_tiny", 2), 9000, null, null, List.of(0, 4, 0, 0, 0, 0)),
        definition(398, "RM.crop_nut", "cropPeanut|cropPeanuts", "", "gt6modern:nut_oil", 100, material("gt6modern:peanut", "dust_small", 4), 8000, "Canned Peanuts", "IL.CANS_UNDEFINED", List.of(0, 0, 0, 0, 16, 0)),
        definition(402, "RM.crop_nut", "cropHazelnut", "", "gt6modern:nut_oil", 100, material("gt6modern:hazelnut", "dust_small", 4), 8000, "Canned Hazelnuts", "IL.CANS_UNDEFINED", List.of(0, 0, 0, 0, 16, 0)),
        definition(406, "RM.crop_nut", "cropPistachio", "", "gt6modern:nut_oil", 100, material("gt6modern:pistachio", "dust_small", 4), 8000, "Canned Pistachios", "IL.CANS_UNDEFINED", List.of(0, 0, 0, 0, 16, 0)),
        definition(410, "RM.crop_nut", "cropNutmeg", "", "gt6modern:nut_oil", 100, material("gt6modern:nutmeg", "dust_small", 4), 8000, "Canned Nutmegs", "IL.CANS_UNDEFINED", List.of(0, 0, 0, 0, 16, 0)),
        definition(414, "RM.crop_nut", "cropAlmond", "", "gt6modern:nut_oil", 100, material("gt6modern:almond", "dust_small", 4), 8000, "Canned Almonds", "IL.CANS_UNDEFINED", List.of(0, 0, 0, 0, 16, 0)),
        definition(418, "RM.crop_nut", "cropCandlenut", "", "gt6modern:nut_oil", 100, material("gt6modern:wax_plant", "dust_small", 4), 8000, "Canned Candlenuts", "IL.CANS_UNDEFINED", List.of(0, 0, 0, 0, 16, 0)),
        definition(422, "RM.crop_nut", "cropPecan|cropPecannut", "", "gt6modern:nut_oil", 100, item("gt6modern:standalone_multi_item_food_12103", 1), 8000, "Canned Pecannuts", "IL.CANS_UNDEFINED", List.of(0, 0, 0, 0, 16, 0)),
        definition(425, "RM.crop_nut", "cropBeechnut", "", "gt6modern:nut_oil", 100, item("gt6modern:standalone_multi_item_food_12103", 1), 8000, "Canned Beechnuts", "IL.CANS_UNDEFINED", List.of(0, 0, 0, 0, 16, 0)),
        definition(428, "RM.crop_nut", "cropBrazilNut", "", "gt6modern:nut_oil", 100, item("gt6modern:standalone_multi_item_food_12103", 1), 8000, "Canned Brazilnuts", "IL.CANS_UNDEFINED", List.of(0, 0, 0, 0, 16, 0)),
        definition(431, "RM.crop_nut", "cropGingkoNut", "", "gt6modern:nut_oil", 100, item("gt6modern:standalone_multi_item_food_12103", 1), 8000, "Canned Gingkonuts", "IL.CANS_UNDEFINED", List.of(0, 0, 0, 0, 16, 0)),
        definition(434, "RM.crop_nut", "cropCashew", "", "gt6modern:nut_oil", 100, item("gt6modern:standalone_multi_item_food_12103", 1), 8000, "Canned Cashews", "IL.CANS_UNDEFINED", List.of(0, 0, 0, 0, 16, 0)),
        definition(437, "RM.crop_nut", "cropAcorn", "", "gt6modern:nut_oil", 100, item("gt6modern:standalone_multi_item_food_12103", 1), 6000, "Canned Acorns", "IL.CANS_UNDEFINED", List.of(0, 0, 0, 0, 16, 0)),
        definition(440, "RM.crop_nut", "cropButternut", "", "gt6modern:nut_oil", 125, item("gt6modern:standalone_multi_item_food_12103", 1), 6000, "Canned Butternuts", "IL.CANS_UNDEFINED", List.of(0, 0, 0, 0, 16, 0)),
        definition(444, "RM.crop_nut", "cropWalnut", "cropButternut", "gt6modern:nut_oil", 125, item("gt6modern:standalone_multi_item_food_12103", 1), 6000, "Canned Walnuts", "IL.CANS_UNDEFINED", List.of(0, 0, 0, 0, 16, 0)),
        definition(448, "RM.crop_nut", "cropChestnut", "", "gt6modern:nut_oil", 150, item("gt6modern:standalone_multi_item_food_12103", 1), 4000, "Canned Chestnuts", "IL.CANS_UNDEFINED", List.of(0, 0, 0, 0, 16, 0)),
        definition(470, "RM.crop_fruit", "cropCrabapple", "", "gt6modern:binnie_juiceapple", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Crabapples", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(473, "RM.crop_fruit", "cropAppleWhite", "", "gt6modern:binnie_juiceapple", 150, item("gt6modern:standalone_multi_item_food_12101", 1), 9000, "Canned White Apples", "IL.CANS_FRUIT", List.of(0, 0, 0, 12, 0, 0)),
        definition(476, "RM.crop_fruit", "cropAppleGreen", "", "gt6modern:binnie_juiceapple", 150, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Green Apples", "IL.CANS_FRUIT", List.of(0, 0, 0, 4, 0, 0)),
        definition(480, "RM.crop_fruit", "cropAppleYellow", "", "gt6modern:binnie_juiceapple", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Yellow Apples", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(484, "RM.crop_fruit", "cropAppleDarkRed", "", "gt6modern:binnie_juiceapple", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 9000, "Canned Dark Red Apples", "IL.CANS_FRUIT", List.of(0, 0, 0, 12, 0, 0)),
        definition(488, "RM.crop_fruit", "cropAppleRed", "", "gt6modern:binnie_juiceapple", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Red Apples", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(495, "RM.crop_fruit", "cropApple", "cropAppleWhite|cropCrabapple|cropAppleDarkRed|cropAppleRed|cropAppleYellow|cropAppleGreen", "gt6modern:binnie_juiceapple", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Apples", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(500, "RM.crop_fruit", "cropMelon", "", "gt6modern:melonjuice", 250, item("gt6modern:standalone_multi_item_food_12101", 1), 6000, "Canned Melons", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(505, "RM.crop", "cropCoconut", "", "gt6modern:coconutmilk", 200, item("gt6modern:standalone_multi_item_food_12103", 1), 7000, "Canned Coconuts", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(510, "RM.crop_fruit", "cropBerry", "", "gt6modern:juice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 4000, "Canned Berries", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(513, "RM.crop_fruit", "cropRowanberry", "", "gt6modern:juice", 150, item("gt6modern:standalone_multi_item_food_12101", 1), 3000, "Canned Rowan Berries", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(516, "RM.crop_fruit", "cropSwampberry", "", "gt6modern:juice", 150, item("gt6modern:standalone_multi_item_food_12101", 1), 3000, "Canned Swampberries", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(519, "RM.crop_fruit", "cropHeartberry", "", "gt6modern:juice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 5000, "Canned Heartberries", "IL.CANS_FRUIT", List.of(0, 0, 0, 4, 0, 0)),
        definition(522, "RM.crop_fruit", "cropJuniper", "", "gt6modern:juice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 5000, "Canned Junipers", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(525, "RM.crop_fruit", "cropBlackthorn", "", "gt6modern:juice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 5000, "Canned Blackthorn", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(528, "RM.crop_fruit", "cropBlackberry", "", "gt6modern:blackberryjuice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 4000, "Canned Blackberries", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(531, "RM.crop_fruit", "cropBlueberry", "", "gt6modern:blueberryjuice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 4000, "Canned Blueberries", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(534, "RM.crop_fruit", "cropRaspberry", "", "gt6modern:raspberryjuice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 4000, "Canned Raspberries", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(537, "RM.crop_fruit", "cropCranberry", "", "gt6modern:binnie_juicecranberry", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 4000, "Canned Cranberries", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(540, "RM.crop_fruit", "cropGooseberry", "", "gt6modern:gooseberryjuice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 5000, "Canned Gooseberries", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(543, "RM.crop_fruit", "cropStrawberry", "", "gt6modern:strawberryjuice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 4000, "Canned Strawberries", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(546, "RM.crop_fruit", "fruitsAcresia", "", "gt6modern:juice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 4000, "Canned Acresias", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(549, "RM.crop_fruit", "cropWyndberry", "", "gt6modern:juice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 4000, "Canned Wyndberries", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(552, "RM.crop_fruit", "cropElderberry", "", "gt6modern:binnie_juiceelderberry", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 4000, "Canned Elderberries", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(555, "RM.crop_fruit", "cropHellderberry", "", "gt6modern:hellderberryjuice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 4000, "Canned Hellderberries", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(558, "RM.crop_fruit", "cropTorchberry", "", "gt6modern:glue", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 4000, null, "IL.CANS_FRUIT", List.of(0, 0, 0, 0, 0, 0)),
        definition(561, "RM.crop_fruit", "cropCurrantsRed", "", "gt6modern:currantjuice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 4000, "Canned Red Currants", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(564, "RM.crop_fruit", "cropCurrantsWhite", "", "gt6modern:currantjuice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 4000, "Canned White Currants", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(567, "RM.crop_fruit", "cropCurrantsBlack", "", "gt6modern:currantjuice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 4000, "Canned Black Currants", "IL.CANS_FRUIT", List.of(0, 0, 0, 6, 0, 0)),
        definition(571, "RM.crop_fruit", "cropCurrants", "cropCurrantsRed|cropCurrantsWhite|cropCurrantsBlack", "gt6modern:currantjuice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 4000, "Canned Currants", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(576, "RM.crop_fruit", "cropBlackCherry", "", "gt6modern:binnie_juicecherry", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 5000, "Canned Black Cherries", "IL.CANS_FRUIT", List.of(0, 0, 0, 12, 0, 0)),
        definition(579, "RM.crop_fruit", "cropSourCherry", "", "gt6modern:binnie_juicecherry", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 5000, "Canned Sour Cherries", "IL.CANS_FRUIT", List.of(0, 0, 0, 12, 0, 0)),
        definition(582, "RM.crop_fruit", "cropWildCherry", "", "gt6modern:binnie_juicecherry", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 5000, "Canned Wild Cherries", "IL.CANS_FRUIT", List.of(0, 0, 0, 12, 0, 0)),
        definition(586, "RM.crop_fruit", "cropCherry", "cropBlackCherry|cropSourCherry|cropWildCherry", "gt6modern:binnie_juicecherry", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 5000, "Canned Cherries", "IL.CANS_FRUIT", List.of(0, 0, 0, 12, 0, 0)),
        definition(592, "RM.crop_fruit", "cropCactusfruit", "", "gt6modern:juice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Cactusfruits", "IL.CANS_FRUIT", List.of(0, 0, 8, 8, 0, 0)),
        definition(595, "RM.crop_fruit", "cropPricklyPair", "", "gt6modern:juice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Prickly Pairs", "IL.CANS_FRUIT", List.of(0, 0, 8, 8, 0, 0)),
        definition(600, "RM.crop_fruit", "cropDragonfruit", "", "gt6modern:juice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Dragonfruits", "IL.CANS_FRUIT", List.of(0, 0, 8, 8, 0, 0)),
        definition(605, "RM.crop_fruit", "cropDarkFruit", "", "gt6modern:juice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 6000, "Canned Dark Fruits", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(610, "RM.crop_fruit", "cropKiwi", "", "gt6modern:kiwijuice", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Kiwis", "IL.CANS_FRUIT", List.of(0, 0, 0, 4, 0, 0)),
        definition(615, "RM.crop_fruit", "cropKeyLime", "", "gt6modern:binnie_juicelime", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Key Limes", "IL.CANS_FRUIT", List.of(0, 0, 0, 4, 0, 0)),
        definition(618, "RM.crop_fruit", "cropFingerLime", "", "gt6modern:binnie_juicelime", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Finger Limes", "IL.CANS_FRUIT", List.of(0, 0, 0, 4, 0, 0)),
        definition(622, "RM.crop_fruit", "cropLime", "cropFingerLime|cropKeyLime", "gt6modern:binnie_juicelime", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Limes", "IL.CANS_FRUIT", List.of(0, 0, 0, 4, 0, 0)),
        definition(627, "RM.crop_fruit", "cropBuddhaHand", "", "gt6modern:binnie_juicelemon", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Buddha Hands", "IL.CANS_FRUIT", List.of(0, 0, 0, 4, 0, 0)),
        definition(631, "RM.crop_fruit", "cropCitron", "cropBuddhaHand", "gt6modern:binnie_juicelemon", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Citrons", "IL.CANS_FRUIT", List.of(0, 0, 0, 4, 0, 0)),
        definition(635, "RM.crop_fruit", "cropLemon", "cropCitron|cropBuddhaHand", "gt6modern:binnie_juicelemon", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Lemons", "IL.CANS_FRUIT", List.of(0, 0, 0, 4, 0, 0)),
        definition(642, "RM.crop_fruit", "cropPersimmon", "", "gt6modern:persimmonjuice", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Persimmons", "IL.CANS_FRUIT", List.of(0, 0, 0, 4, 0, 0)),
        definition(645, "RM.crop_fruit", "cropManderin", "", "gt6modern:binnie_juiceorange", 150, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Manderines", "IL.CANS_FRUIT", List.of(0, 0, 0, 4, 0, 0)),
        definition(648, "RM.crop_fruit", "cropTangerine", "", "gt6modern:binnie_juiceorange", 150, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Tangerines", "IL.CANS_FRUIT", List.of(0, 0, 0, 4, 0, 0)),
        definition(651, "RM.crop_fruit", "cropSatsuma", "", "gt6modern:binnie_juiceorange", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Satsumas", "IL.CANS_FRUIT", List.of(0, 0, 0, 4, 0, 0)),
        definition(654, "RM.crop_fruit", "cropOsangeOrange", "", "gt6modern:binnie_juiceorange", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Osange Oranges", "IL.CANS_FRUIT", List.of(0, 0, 0, 4, 0, 0)),
        definition(658, "RM.crop_fruit", "cropOrange", "cropManderin|cropPersimmon|cropSatsuma|cropTangerine", "gt6modern:binnie_juiceorange", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Oranges", "IL.CANS_FRUIT", List.of(0, 0, 0, 4, 0, 0)),
        definition(663, "RM.crop_fruit", "cropPomelo", "", "gt6modern:juice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Pomelos", "IL.CANS_FRUIT", List.of(0, 0, 0, 4, 0, 0)),
        definition(668, "RM.crop_fruit", "cropPear", "", "gt6modern:binnie_juicepear", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Pears", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(671, "RM.crop_fruit", "cropSandPear", "", "gt6modern:binnie_juicepear", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Sand Pears", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(676, "RM.crop_fruit", "cropNectarine", "", "gt6modern:binnie_juicepeach", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Nectarines", "IL.CANS_FRUIT", List.of(0, 0, 0, 12, 0, 0)),
        definition(680, "RM.crop_fruit", "cropPeach", "cropNectarine", "gt6modern:binnie_juicepeach", 150, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Peaches", "IL.CANS_FRUIT", List.of(0, 0, 0, 12, 0, 0)),
        definition(685, "RM.crop_fruit", "cropCherryPlum", "", "gt6modern:binnie_juiceplum", 150, item("gt6modern:standalone_multi_item_food_12101", 1), 6000, "Canned Cherry Plums", "IL.CANS_FRUIT", List.of(0, 0, 4, 8, 0, 0)),
        definition(689, "RM.crop_fruit", "cropPlum", "cropCherryPlum", "gt6modern:binnie_juiceplum", 150, item("gt6modern:standalone_multi_item_food_12101", 1), 6000, "Canned Plums", "IL.CANS_FRUIT", List.of(0, 0, 4, 8, 0, 0)),
        definition(695, "RM.crop_fruit", "cropMango", "", "gt6modern:mangojuice", 150, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Mangos", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(700, "RM.crop_fruit", "cropKumquat", "", "gt6modern:juice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Kumquats", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(705, "RM.crop_fruit", "cropAvocado", "", "gt6modern:juice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Avocados", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(710, "RM.crop_fruit", "cropFig", "", "gt6modern:figjuice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 9000, "Canned Figs", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(715, "RM.crop_fruit", "cropPomegranate", "", "gt6modern:pomegranatejuice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 9000, "Canned Pomegranates", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(722, "RM.crop_fruit", "cropStarfruit", "", "gt6modern:starfruitjuice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Starfruits", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(727, "RM.crop_fruit", "cropApricot", "", "gt6modern:binnie_juiceapricot", 150, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Apricots", "IL.CANS_FRUIT", List.of(0, 0, 0, 12, 0, 0)),
        definition(732, "RM.crop_fruit", "cropPapaya", "", "gt6modern:papayajuice", 400, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Papayas", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(738, "RM.crop_fruit", "cropGrapefruit", "", "gt6modern:binnie_juicegrapefruit", 400, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Grapefruits", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(745, "RM.crop_fruit", "cropGrapeRed", "", "gt6modern:binnie_juiceredgrape", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Grapes", "IL.CANS_FRUIT", List.of(0, 0, 0, 12, 0, 0)),
        definition(750, "RM.crop_fruit", "cropGrapePurple", "", "gt6modern:grc_grapewine0", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Grapes", "IL.CANS_FRUIT", List.of(0, 0, 0, 12, 0, 0)),
        definition(755, "RM.crop_fruit", "cropGrapeWhite", "", "gt6modern:binnie_juicewhitegrape", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Grapes", "IL.CANS_FRUIT", List.of(0, 0, 0, 12, 0, 0)),
        definition(760, "RM.crop_fruit", "cropGrapeGreen", "", "gt6modern:grapejuice", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Grapes", "IL.CANS_FRUIT", List.of(0, 0, 0, 12, 0, 0)),
        definition(766, "RM.crop_fruit", "cropGrape", "cropGrapeWhite|cropGrapeGreen|cropGrapeRed|cropGrapePurple", "gt6modern:grapejuice", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Grapes", "IL.CANS_FRUIT", List.of(0, 0, 0, 12, 0, 0)),
        definition(772, "RM.crop_fruit", "cropDate", "", "gt6modern:juice", 125, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Dates", "IL.CANS_FRUIT", List.of(0, 0, 0, 12, 0, 0)),
        definition(778, "RM.crop_fruit", "cropBanana|cropRedBanana", "", "gt6modern:binnie_juicebanana", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Bananas", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 4)),
        definition(782, "RM.crop_fruit", "cropPlantain", "", "gt6modern:binnie_juicebanana", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 8000, "Canned Plantains", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 4)),
        definition(787, "RM.crop_fruit", "cropAnanas|cropPineapple", "", "gt6modern:binnie_juicepineapple", 200, item("gt6modern:standalone_multi_item_food_12101", 1), 9000, "Canned Ananas", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(793, "RM.crop_veggie", "cropBeet|cropBeetroot", "", "gt6modern:beetjuice", 200, item("gt6modern:standalone_multi_item_food_12102", 1), 7000, "Canned Beets", "IL.CANS_VEGGIE", List.of(0, 0, 0, 8, 0, 0)),
        definition(796, "RM.crop_veggie", "cropCarrot|cropWildcarrots", "", "gt6modern:binnie_juicecarrot", 100, item("gt6modern:standalone_multi_item_food_12102", 1), 7000, "Canned Carrots", "IL.CANS_VEGGIE", List.of(0, 0, 0, 8, 0, 0)),
        definition(801, "RM.crop_veggie", "cropPumpkin", "", "gt6modern:pumpkinjuice", 1000, item("gt6modern:standalone_multi_item_food_12102", 1), 9000, "Canned Pumpkin", "IL.CANS_VEGGIE", List.of(0, 0, 0, 12, 0, 0)),
        definition(806, "RM.crop", "cropPotato", "", "gt6modern:potatojuice", 100, material("gt6modern:potato", "dust_small", 4), 8000, "Canned Potatoes", "IL.CANS_VEGGIE", List.of(0, 0, 0, 4, 0, 0)),
        definition(816, "RM.crop_veggie", "cropTomato", "", "gt6modern:binnie_juicetomato", 100, item("gt6modern:standalone_multi_item_food_12102", 1), 5000, "Canned Tomatoes", "IL.CANS_VEGGIE", List.of(0, 0, 0, 4, 0, 0)),
        definition(824, "RM.crop_veggie", "cropCucumber", "", "gt6modern:juice", 150, item("gt6modern:standalone_multi_item_food_12102", 1), 5000, "Canned Cucumbers", "IL.CANS_VEGGIE", List.of(0, 0, 0, 4, 0, 0)),
        definition(830, "RM.crop_veggie", "cropPickle|foodPickles", "", "gt6modern:juice", 150, item("gt6modern:standalone_multi_item_food_12102", 1), 5000, "Canned Pickles", "IL.CANS_VEGGIE", List.of(4, 0, 0, 4, 0, 0)),
        definition(836, "RM.crop_veggie", "cropOnion", "", "gt6modern:juice", 100, item("gt6modern:standalone_multi_item_food_12102", 1), 7000, "Canned Onions", "IL.CANS_VEGGIE", List.of(0, 0, 0, 4, 0, 0)),
        definition(842, "RM.crop_veggie", "cropSoybean", "", "gt6modern:soymilk", 100, item("gt6modern:standalone_multi_item_food_12102", 1), 5000, "Canned Soybeans", "IL.CANS_VEGGIE", List.of(0, 0, 0, 4, 0, 0)),
        definition(847, "RM.crop", "cropChilipepper", "", "gt6modern:chillysauce", 100, material("gt6modern:chili", "dust_small", 4), 8000, "Canned Chilipeppers", "IL.CANS_VEGGIE", List.of(0, 0, 4, 4, 0, 0)),
        definition(851, "RM.crop", "cropCinnamon", "", null, 0, material("gt6modern:cinnamon", "dust_small", 4), 9000, null, null, List.of(0, 0, 0, 4, 0, 0)),
        definition(854, "RM.crop", "cropCurryleaf", "", null, 0, material("gt6modern:curry", "dust_small", 4), 9000, null, null, List.of(0, 0, 4, 0, 0, 0)),
        definition(857, "RM.crop", "cropPeppercorn", "", null, 0, material("gt6modern:pepper_black", "dust_small", 4), 9000, null, null, List.of(0, 0, 4, 0, 0, 0)),
        definition(860, "RM.crop_fruit", "cropClove", "", "gt6modern:seed_oil", 150, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Cloves", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(863, "RM.crop_fruit", "cropAllspice", "", "gt6modern:juice", 100, item("gt6modern:standalone_multi_item_food_12101", 1), 7000, "Canned Allspice", "IL.CANS_FRUIT", List.of(0, 0, 0, 8, 0, 0)),
        definition(869, "RM.crop_veggie", "cropTruffle", "", "gt6modern:seed_oil", 100, item("gt6modern:standalone_multi_item_food_12102", 1), 5000, "Canned Truffles", "IL.CANS_VEGGIE", List.of(0, 0, 0, 4, 0, 0))
    );

    private FoodCropRuleCatalog() {}

    public static List<Definition> definitions() { return DEFINITIONS; }

    /**
     * Every legacy ore-dict crop name this catalog listens to, in grain-then-definition
     * order (the same name set {@link #expandWithSources} registers against).
     */
    public static List<String> allLegacyNames() {
        var names = new java.util.LinkedHashSet<String>();
        GRAINS.forEach(grain -> names.addAll(grain.names()));
        DEFINITIONS.forEach(definition -> names.addAll(definition.legacyNames()));
        return List.copyOf(names);
    }

    public static List<UniversalProcessingRecipe> expand(List<RecipeItemStack> sourceOrderedRegistrations) {
        return expandWithSources(sourceOrderedRegistrations).recipes();
    }

    public static Expansion expandWithSources(List<RecipeItemStack> sourceOrderedRegistrations) {
        var registry = new OreDictionaryRuleRegistry();
        var names = allLegacyNames();
        int ordinal = 0;
        for (var stack : sourceOrderedRegistrations) {
            for (String name : names) {
                if (stack.tags().contains(tag(name))) {
                    registry.register(String.format(java.util.Locale.ROOT, "%08d", ordinal++) + "/" + name,
                        name, stack);
                }
            }
        }
        var recipes = new LinkedHashMap<RecipeId, UniversalProcessingRecipe>();
        var sources = new LinkedHashMap<RecipeId, FoodRecipeSource>();
        for (var grain : GRAINS) {
            registry.listen("f05_grain_l" + grain.dryingLine(), grain.names(), event -> {
                var input = event.stack();
                if (input.tags().contains(NamespacedId.parse("gt6modern:forms/dust"))
                        || input.itemId().equals(NamespacedId.parse("gt6modern:form_dust"))
                        || input.materialForm().map(variant -> variant.form().id().toString()
                            .equals("gt6modern:dust")).orElse(false)) return;
                var ingredient = new RecipeIngredient(new RecipeItemSelector.Item(input.itemId(), input.components()), 1);
                String suffix = tag(event.name()).path().replace('/', '_') + "_" + identity(input);
                RecipeId dryId = RecipeId.gt6Modern("drying/f05_crop_l" + grain.dryingLine() + "_" + suffix);
                recipes.put(dryId, new UniversalProcessingRecipe(dryId, StarterRecipeMaps.DRYING,
                    List.of(ingredient), List.of(item("gt6modern:standalone_multi_item_food_12001", 1)),
                    List.of(10000), List.of(), List.of(new FluidVolume(FluidId.gt6Modern("distilled_water"),
                        grain.distilledAmount())), grain.dryingTicks(),
                    new EnergyRequirement(StarterEnergyTypes.HEAT, 16), 0, new RecipeFlags(false, true, true)));
                sources.put(dryId, grainSource(grain.dryingLine(), grain.dryingHash(), "RM.Drying.addRecipe1"));
                for (var water : FoodFluidRuleCatalog.waters()) {
                    RecipeId mixId = RecipeId.gt6Modern("mixer/f05_crop_l" + grain.mixerLine() + "_" + suffix
                        + "_" + water.toString().replace(':', '_'));
                    recipes.put(mixId, new UniversalProcessingRecipe(mixId, StarterRecipeMaps.MIXER,
                        List.of(ingredient), List.of(), List.of(), List.of(new FluidVolume(water, 250)),
                        List.of(new FluidVolume(FluidId.gt6Modern(grain.mash()), 250)), 16,
                        new EnergyRequirement(StarterEnergyTypes.ELECTRICITY, 16), 0, new RecipeFlags(false, true, true)));
                    sources.put(mixId, grainSource(grain.mixerLine(), grain.mixerHash(), "RM.Mixer.addRecipe1"));
                }
            });
        }
        for (var definition : DEFINITIONS) {
            registry.listen("f05_crop_l" + definition.sourceLine(), definition.legacyNames(), event -> {
                var input = event.stack();
                if (definition.excludedTags().stream().anyMatch(input.tags()::contains)) return;
                for (var yield : CropYieldRule.evaluate(definition.fluid() != null, definition.amountMb(),
                        definition.remains() != null, definition.chanceBasisPoints())) {
                    // RM772-773 evaluated amount then Recipe899/FL.zero662 remove only nonpositive fluid.
                    var fluids = yield.rawFluidAmountMb() > 0
                        ? List.of(new FluidVolume(definition.fluid(), yield.rawFluidAmountMb())) : List.<FluidVolume>of();
                    String map = yield.recipeMap().toString().replace("gt6modern:", "");
                    String components = new java.util.TreeMap<>(input.components()).toString();
                    String identity = input.itemId().toString().replace(':', '_')
                        + (input.components().isEmpty() ? "" : "_" + java.util.HexFormat.of().formatHex(
                            components.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
                    RecipeId id = RecipeId.gt6Modern(map + "/f05_crop_l" + definition.sourceLine()
                        + "_" + tag(event.name()).path().replace('/', '_') + "_" + identity);
                    var recipe = new UniversalProcessingRecipe(id, yield.recipeMap(),
                        List.of(new RecipeIngredient(new RecipeItemSelector.Item(input.itemId(), input.components()), 1)),
                        List.of(definition.remains()), List.of(yield.solidChanceBasisPoints()),
                        List.of(), fluids, 16,
                        new EnergyRequirement(yield.recipeMap().equals(StarterRecipeMaps.SHREDDER)
                            ? StarterEnergyTypes.KINETIC_ROTATION : StarterEnergyTypes.KINETIC_PUSH, 16),
                        0, new RecipeFlags(false, true, true));
                    // Distinct alias callbacks retain distinct IDs; repeated identical deliveries are idempotent.
                    var previous = recipes.putIfAbsent(id, recipe);
                    if (previous != null && !previous.equals(recipe)) throw new IllegalArgumentException("Conflicting crop recipe " + id);
                    String file = "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Crops.java";
                    sources.put(id, new FoodRecipeSource("source/src/main/java/gregtech/loaders/c/Loader_Recipes_Crops.java#L"
                        + definition.sourceLine() + "#" + definition.helper() + "@" + FoodRecipeSource.PINNED_COMMIT,
                        file, Integer.toString(definition.sourceLine()), definition.helper(), FoodRecipeSource.PINNED_COMMIT));
                }
            });
        }
        FoodSlicingRuleCatalog.append("Crops", sourceOrderedRegistrations, recipes, sources);
        FoodBiomassRuleCatalog.append(sourceOrderedRegistrations, recipes, sources);
        FoodCropMillingRuleCatalog.append(sourceOrderedRegistrations, recipes, sources);
        FoodCropPackingRuleCatalog.append(sourceOrderedRegistrations, recipes, sources);
        FoodFlowerRuleCatalog.append(sourceOrderedRegistrations, recipes, sources);
        FoodCropSeedRuleCatalog.append(sourceOrderedRegistrations, recipes, sources);
        FoodCropBaleDirectRuleCatalog.append(sourceOrderedRegistrations, recipes, sources);
        FoodCropExtractionFallbackRuleCatalog.append(sourceOrderedRegistrations, recipes, sources);
        FoodCropRemainingDirectRuleCatalog.append(sourceOrderedRegistrations, recipes, sources);
        FoodPairedItemRuleCatalog.append("Crops", sourceOrderedRegistrations, recipes, sources);
        return new Expansion(List.copyOf(recipes.values()), java.util.Collections.unmodifiableMap(sources));
    }

    public static NamespacedId tag(String legacyName) {
        return NamespacedId.parse("gt6modern:legacy_oredict/"
            + legacyName.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(java.util.Locale.ROOT));
    }

    private static String identity(RecipeItemStack input) {
        return input.itemId().toString().replace(':', '_') + (input.components().isEmpty() ? "" : "_"
            + java.util.HexFormat.of().formatHex(new java.util.TreeMap<>(input.components()).toString()
                .getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }

    private static FoodRecipeSource grainSource(int line, String hash, String symbol) {
        return new FoodRecipeSource("recipes/src-main-java-gregtech-loaders-c-loader_recipes_crops.java-"
            + line + "-c20-addrecipe1-" + hash,
            "legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Crops.java",
            Integer.toString(line), symbol, FoodRecipeSource.PINNED_COMMIT);
    }

    private static Definition definition(int line, String helper, String names, String exclusions,
            String fluid, long amount, RecipeItemStack remains, int chance, String cannedName,
            String canFamily, List<Integer> nutrition) {
        var excluded = new LinkedHashSet<NamespacedId>();
        if (!exclusions.isEmpty()) for (String name : exclusions.split("\\|")) excluded.add(tag(name));
        return new Definition(line, helper, List.of(names.split("\\|")), Set.copyOf(excluded),
            fluid == null ? null : FluidId.parse(fluid), amount, remains, chance, cannedName, canFamily, nutrition);
    }

    private static RecipeItemStack item(String id, long count) {
        return new RecipeItemStack(NamespacedId.parse(id), count, Set.of(), Map.of(), RecipeComponentPatch.EMPTY, Optional.empty());
    }

    private static RecipeItemStack material(String id, String form, long count) {
        return FoodMaterialItems.resolve(MaterialId.parse(id), form, count).orElseThrow();
    }
}
