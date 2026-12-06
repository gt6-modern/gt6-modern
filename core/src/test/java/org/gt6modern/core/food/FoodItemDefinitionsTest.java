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
}
