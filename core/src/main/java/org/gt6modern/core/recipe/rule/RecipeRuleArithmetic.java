// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe.rule;

import org.gt6modern.core.material.MaterialAmount;

/** Pinned handler arithmetic, separate from constructor aOptimize normalization. */
public final class RecipeRuleArithmetic {
    private RecipeRuleArithmetic() {}
    public static long prefixDuration(MaterialAmount inputs, MaterialAmount outputs,
            long multiplier, RuleMaterialProfile material) {
        long qualityMultiplier = Math.multiplyExact(multiplier, Math.addExact(1L, material.toolQuality()));
        return scale(qualityMultiplier, Math.max(inputs.units(), outputs.units()), true);
    }
    public static long forgingDuration(MaterialAmount inputs, long rate,
            RuleMaterialProfile material, RuleMaterialProfile forgingTarget) {
        if (rate <= 0) throw new IllegalArgumentException("Nonpositive forging rate");
        double cost = Math.abs((forgingTarget.meltingPointKelvin() - 293.0) * material.weight(inputs)
            / Math.multiplyExact(75L, rate));
        if (!Double.isFinite(cost) || cost >= Long.MAX_VALUE) throw new ArithmeticException("Forging work overflow");
        return Math.max(16, Math.addExact(1, (long) cost));
    }
    public static long materialInputFluid(long perWholeMb, MaterialAmount amount) {
        return scale(perWholeMb, amount.units(), true);
    }
    public static long materialOutputFluid(long perWholeMb, MaterialAmount amount) {
        return scale(perWholeMb, amount.units(), false);
    }
    private static long scale(long multiplier, long units, boolean roundUp) {
        if (multiplier < 0) throw new IllegalArgumentException("Negative material multiplier");
        var product = java.math.BigInteger.valueOf(multiplier).multiply(java.math.BigInteger.valueOf(units));
        var parts = product.divideAndRemainder(java.math.BigInteger.valueOf(MaterialAmount.UNITS_PER_WHOLE));
        return (roundUp && parts[1].signum() != 0 ? parts[0].add(java.math.BigInteger.ONE) : parts[0]).longValueExact();
    }
}
