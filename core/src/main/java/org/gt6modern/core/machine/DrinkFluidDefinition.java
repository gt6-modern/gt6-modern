// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import java.util.List;
import org.gt6modern.core.fluid.FluidId;

/** One resolved pinned DrinksGT registration; quantities describe a250mB serving. */
public record DrinkFluidDefinition(FluidId fluidId, int nutrition, float saturation,
    FoodTrackerState.Values trackers, boolean eating, boolean alwaysDrinkable, boolean invisibleParticles,
    boolean rotten, List<Effect> effects, boolean milk, boolean extinguish, boolean explosive,
    int rebreathe, float hydration, float temperatureKelvin, float temperatureEffect, int sourceLine) {
    public record Effect(String legacySymbol, int durationTicks, int amplifier, int chancePercent) { }
    public DrinkFluidDefinition { effects = List.copyOf(effects); }
}
