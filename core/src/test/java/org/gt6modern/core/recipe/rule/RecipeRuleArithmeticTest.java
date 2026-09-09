// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.gt6modern.core.material.MaterialAmount;
import org.gt6modern.core.material.MaterialId;
import org.junit.jupiter.api.Test;

class RecipeRuleArithmeticTest {
    @Test
    void prefixQualityAndForgingThermalCostsRemainDistinctSourceFormulas() {
        var copper = RuleMaterialProfiles.require(MaterialId.gt6Modern("copper"));
        assertEquals(16, RecipeRuleArithmetic.prefixDuration(MaterialAmount.ONE_WHOLE,
            MaterialAmount.ONE_WHOLE, 16, copper));
        assertEquals(883, RecipeRuleArithmetic.forgingDuration(MaterialAmount.ONE_WHOLE, 16, copper, copper));
    }
    @Test
    void materialHandlerRoundsInputFluidUpAndOutputFluidDown() {
        var nugget = MaterialAmount.ofWholeFraction(1, 9);
        assertEquals(1, RecipeRuleArithmetic.materialInputFluid(1, nugget));
        assertEquals(0, RecipeRuleArithmetic.materialOutputFluid(1, nugget));
        assertEquals(112, RecipeRuleArithmetic.materialInputFluid(1000, nugget));
        assertEquals(111, RecipeRuleArithmetic.materialOutputFluid(1000, nugget));
    }
}
