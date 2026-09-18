// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FoodCanningRuleTest {
    @Test
    void everySwitchArmUsesHalfNutritionAndPreservesOddRounding() {
        // Independent expected pairs for quotient foodValue/2, RM.java L742-753.
        int[] tiers = {0,0,1,2,3,4,5,5,3,3,4,4,5,5,5,4,4,4,
                       5,5,4,4,4,4,5,4,4,4,4,4,5,5,5,5,5,5,5};
        int[] counts = {1,1,1,1,1,1,1,1,2,2,2,2,2,2,2,3,3,3,
                        3,3,4,4,4,4,4,5,5,5,5,5,5,5,5,5,5,5,6};
        for (int foodValue = 1; foodValue <= 73; foodValue++) {
            var result = FoodCanningRule.evaluate(foodValue).orElseThrow();
            assertEquals(tiers[foodValue / 2], result.familyIndex(), "tier at " + foodValue);
            assertEquals(counts[foodValue / 2], result.canCount(), "count at " + foodValue);
        }
        assertTrue(FoodCanningRule.evaluate(0).isEmpty());
        assertTrue(FoodCanningRule.evaluate(-1).isEmpty());
    }
}
