// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.food;

import java.util.List;
import java.util.Optional;
import org.gt6modern.core.machine.FoodTrackerState;
import org.gt6modern.core.registry.NamespacedId;

/** Source FoodStat values; presentation and item consumption belong to the platform. */
public record FoodItemDefinition(NamespacedId itemId, int nutrition, float saturationModifier,
        FoodTrackerState.Values tracker, boolean alwaysEdible, boolean ambientEffectFlag,
        boolean rotten, boolean autoDetectEmpty, Optional<NamespacedId> consumptionRemainder,
        boolean craftingRemainder, List<Effect> effects, String legacyFile, int legacyLine) {
    public record Effect(String legacySymbol, int durationTicks, int amplifier, int chancePercent) {}
    public FoodItemDefinition {
        effects = List.copyOf(effects);
        java.util.Objects.requireNonNull(consumptionRemainder);
    }
    public int eatingTicks() { return Math.max(nutrition * 8, 16); }
}
