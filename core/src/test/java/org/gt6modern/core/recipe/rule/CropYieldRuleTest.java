// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.gt6modern.core.recipe.StarterRecipeMaps;
import org.junit.jupiter.api.Test;

class CropYieldRuleTest {
    @Test
    void candleberryRetainsAllSolidBranchesAndRawNegativeJuiceForNormalization() {
        assertEquals(List.of(
            new CropYieldRule.MachineYield(StarterRecipeMaps.SQUEEZER, 25, 2000),
            new CropYieldRule.MachineYield(StarterRecipeMaps.JUICER, -175, 3000),
            new CropYieldRule.MachineYield(StarterRecipeMaps.SHREDDER, 0, 3000),
            new CropYieldRule.MachineYield(StarterRecipeMaps.MORTAR, 0, 1500)
        ), CropYieldRule.evaluate(true, 25, true, 3000));
    }

    @Test
    void integerBoundaryRatiosAndOptionalBranchesFollowSource() {
        long[][] ratios = {{0,0}, {25,-175}, {75,-550}, {99,-726},
                           {100,75}, {249,224}, {250,200}, {500,425}};
        for (long[] ratio : ratios) {
            var yields = CropYieldRule.evaluate(true, ratio[0], false, 8000);
            assertEquals(2, yields.size());
            assertEquals(ratio[1], yields.get(1).rawFluidAmountMb());
        }
        assertEquals(List.of(
            new CropYieldRule.MachineYield(StarterRecipeMaps.SHREDDER, 0, 8001),
            new CropYieldRule.MachineYield(StarterRecipeMaps.MORTAR, 0, 4000)
        ), CropYieldRule.evaluate(false, 100, true, 8001));
        assertEquals(List.of(), CropYieldRule.evaluate(false, 100, false, 8000));
    }
}
