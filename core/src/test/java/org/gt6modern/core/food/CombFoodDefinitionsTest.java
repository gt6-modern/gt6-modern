// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.food;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import org.gt6modern.core.bee.BumbleComb;
import org.gt6modern.core.machine.FoodTrackerState;
import org.gt6modern.core.registry.NamespacedId;
import org.junit.jupiter.api.Test;

/**
 * Legacy MultiItemFood.java:226-239: the Honey, Water, Jungle, Shroomy and Royal combs are
 * the only edible combs and all five share one FoodStat row.
 */
class CombFoodDefinitionsTest {

    @Test
    void theFiveSourceCombsAreEdibleWithTheSharedFoodStatRow() {
        Map<String, FoodItemDefinition> byId = new TreeMap<>();
        for (FoodItemDefinition definition : CombFoodDefinitions.all()) {
            byId.put(definition.itemId().path(), definition);
        }
        assertEquals(Set.of("comb_honey", "comb_water", "comb_jungle", "comb_shroom",
            "comb_royal"), byId.keySet());
        for (FoodItemDefinition definition : byId.values()) {
            assertEquals(1, definition.nutrition());
            assertEquals(0.1F, definition.saturationModifier(), 0.0001F);
            assertEquals(new FoodTrackerState.Values(0, 0, 0, 20, 0, 0), definition.tracker());
            assertFalse(definition.alwaysEdible());
            assertTrue(definition.ambientEffectFlag());
            assertFalse(definition.rotten());
            assertTrue(definition.autoDetectEmpty());
            assertTrue(definition.effects().isEmpty());
            assertTrue(definition.consumptionRemainder().isEmpty());
            assertEquals("legacy-reference/src/main/java/gregtech/items/MultiItemFood.java",
                definition.legacyFile());
            assertEquals(16, definition.eatingTicks());
        }
        assertEquals(226, byId.get("comb_honey").legacyLine());
        assertEquals(227, byId.get("comb_water").legacyLine());
        assertEquals(232, byId.get("comb_jungle").legacyLine());
        assertEquals(234, byId.get("comb_shroom").legacyLine());
        assertEquals(239, byId.get("comb_royal").legacyLine());
    }

    @Test
    void onlyTheFiveSourceCombsHaveFoodDefinitions() {
        for (BumbleComb comb : BumbleComb.ALL) {
            boolean edible = switch (comb.id()) {
                case "honey", "water", "jungle", "shroom", "royal" -> true;
                default -> false;
            };
            Optional<FoodItemDefinition> found = CombFoodDefinitions.find(
                NamespacedId.parse("gt6modern:comb_" + comb.id()));
            assertEquals(edible, found.isPresent(), comb.id());
        }
        assertEquals(Optional.empty(),
            CombFoodDefinitions.find(NamespacedId.parse("gt6modern:nope")));
    }
}
