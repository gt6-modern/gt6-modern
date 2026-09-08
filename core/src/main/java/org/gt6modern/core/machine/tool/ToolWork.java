// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

/** Exact work accounting used by the hand-operated recipe consumers. */
public final class ToolWork {
    private ToolWork() { }

    public static long total(long durationTicks, long unitsPerTick) {
        if (durationTicks < 0 || unitsPerTick < 0) throw new IllegalArgumentException("Negative tool work");
        return Math.multiplyExact(durationTicks, unitsPerTick);
    }
    public static long toolDamage(long returnedWork, long damagePerTenThousand) {
        if (returnedWork < 0 || damagePerTenThousand < 0) {
            throw new IllegalArgumentException("Negative tool work or damage ratio");
        }
        // Behavior_Tool: UT.Code.units(work, 10000, mDamage, true). Intermediate
        // multiplication need not fit a long even when the final damage does.
        return java.math.BigInteger.valueOf(returnedWork)
            .multiply(java.math.BigInteger.valueOf(damagePerTenThousand))
            .add(java.math.BigInteger.valueOf(9_999))
            .divide(java.math.BigInteger.valueOf(10_000)).longValueExact();
    }
}
