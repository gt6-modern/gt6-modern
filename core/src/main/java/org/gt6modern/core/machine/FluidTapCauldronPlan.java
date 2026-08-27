// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.Optional;

/** Exact legacy vanilla-cauldron increments for an eligible water tap click. */
public record FluidTapCauldronPlan(int drainMb, int resultingLevel) {
    public FluidTapCauldronPlan {
        if (drainMb != 334 && drainMb != 667 && drainMb != 1_000) {
            throw new IllegalArgumentException("Unexpected legacy cauldron drain: " + drainMb);
        }
        if (resultingLevel < 1 || resultingLevel > 3) {
            throw new IllegalArgumentException("Cauldron level must be 1..3");
        }
    }

    public static Optional<FluidTapCauldronPlan> forWater(int currentLevel, long availableMb) {
        if (currentLevel < 0 || currentLevel > 3 || currentLevel == 3 || availableMb < 334) {
            return Optional.empty();
        }
        if (currentLevel == 0 && availableMb >= 1_000) {
            return Optional.of(new FluidTapCauldronPlan(1_000, 3));
        }
        if (currentLevel <= 1 && availableMb >= 667) {
            return Optional.of(new FluidTapCauldronPlan(667, currentLevel + 2));
        }
        return Optional.of(new FluidTapCauldronPlan(334, currentLevel + 1));
    }
}
