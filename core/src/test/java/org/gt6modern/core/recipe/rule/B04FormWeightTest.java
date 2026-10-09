// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.gt6modern.core.material.MaterialAmount;
import org.junit.jupiter.api.Test;

/**
 * Independent tests for the legacy OreDictPrefix weight/amount split
 * ({@code setMaterialStats(amount[, weight])}).
 */
class B04FormWeightTest {

    private static final long U = MaterialAmount.UNITS_PER_WHOLE;

    @Test
    void unitConstantMatchesMaterialAmountUnit() {
        MaterialAmount resolved = RuleMaterialEvaluator.formWeight("U", "test:U");
        assertEquals(U, resolved.units(), "U constant must equal CS.U / UNITS_PER_WHOLE");
        assertEquals(MaterialAmount.ONE_WHOLE, resolved);
    }

    @Test
    void scaledUnitConstantsAreExactMultiples() {
        assertEquals(2L * U, RuleMaterialEvaluator.formWeight("2*U", "test:2U").units());
        assertEquals(32L * U, RuleMaterialEvaluator.formWeight("U * 32", "test:U32").units());
        assertEquals(128L * U, RuleMaterialEvaluator.formWeight("U *128", "test:U128").units());
        assertEquals(18L * U, RuleMaterialEvaluator.formWeight("U * 18", "test:U18").units());
    }

    @Test
    void zeroWeightIsAccepted() {
        assertEquals(0L, RuleMaterialEvaluator.formWeight("0", "test:zero").units());
    }

    @Test
    void blankOrUnknownWeightIsRejected() {
        assertThrows(IllegalArgumentException.class,
            () -> RuleMaterialEvaluator.formWeight("", "test:blank"));
        assertThrows(IllegalArgumentException.class,
            () -> RuleMaterialEvaluator.formWeight("   ", "test:blankSpaces"));
        assertThrows(IllegalArgumentException.class,
            () -> RuleMaterialEvaluator.formWeight(null, "test:null"));
        assertThrows(IllegalArgumentException.class,
            () -> RuleMaterialEvaluator.formWeight("Z", "test:unknown"));
        assertThrows(IllegalArgumentException.class,
            () -> RuleMaterialEvaluator.formWeight("2*Q", "test:unknownScaled"));
    }

    @Test
    void negativeWeightIsRejected() {
        assertThrows(IllegalArgumentException.class,
            () -> RuleMaterialEvaluator.formWeight("-1", "test:negative"));
        assertThrows(IllegalArgumentException.class,
            () -> RuleMaterialEvaluator.formWeight("-U", "test:negativeUnit"));
    }

    @Test
    void dualArgumentAmountIgnoresWeightForAvailability() {
        assertThrows(RuleMaterialEvaluator.FixedMaterialAmountUnavailableException.class,
            () -> RuleMaterialEvaluator.formAmount("-1,U*32", "test:-1,weight"));
        assertThrows(RuleMaterialEvaluator.FixedMaterialAmountUnavailableException.class,
            () -> RuleMaterialEvaluator.formAmount("-1, U * 32", "test:-1,spacedWeight"));
        assertThrows(RuleMaterialEvaluator.FixedMaterialAmountUnavailableException.class,
            () -> RuleMaterialEvaluator.formAmount("-1, U * 18", "test:-1,u18"));
        assertThrows(RuleMaterialEvaluator.FixedMaterialAmountUnavailableException.class,
            () -> RuleMaterialEvaluator.formAmount("-1, U *128", "test:-1,u128"));
    }

    @Test
    void dualArgumentAmountUsesFirstArgumentAsAmountAndSecondAsWeightIndependently() {
        MaterialAmount amount = RuleMaterialEvaluator.formAmount("U,U*32", "test:U,U32");
        assertEquals(U, amount.units());

        MaterialAmount weight = RuleMaterialEvaluator.formWeight("U*32", "test:U,U32.weight");
        assertEquals(32L * U, weight.units());
    }

    @Test
    void singleArgumentAmountIsParsedAsAmount() {
        assertEquals(U, RuleMaterialEvaluator.formAmount("U", "test:ingotU").units());
        assertEquals(2L * U, RuleMaterialEvaluator.formAmount("2*U", "test:raw2U").units());
    }

    @Test
    void blankSingleArgumentAmountIsUnavailable() {
        assertThrows(RuleMaterialEvaluator.FixedMaterialAmountUnavailableException.class,
            () -> RuleMaterialEvaluator.formAmount("", "test:blankAmount"));
        assertThrows(RuleMaterialEvaluator.FixedMaterialAmountUnavailableException.class,
            () -> RuleMaterialEvaluator.formAmount("U * -1", "test:negativeAmount"));
    }
}
