// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.Objects;
import org.gt6modern.core.energy.EnergyTypeId;

/**
 * Family-qualified process-power requirement.
 *
 * <p>A rate of {@code 0} is legal and mirrors the legacy {@code mEUt = 0} recipes
 * (gregapi/recipes/Recipe.java accepts a zero EUt; e.g. the Autoclave bauxite rows at
 * Loader_Recipes_Chem.java L273-284 draw their process energy from the consumed steam fluid
 * instead of the machine's energy network). A zero-rate requirement consumes no machine
 * energy, so its family is informational only.</p>
 */
public record EnergyRequirement(EnergyTypeId energyType, long unitsPerTick) {
    public EnergyRequirement {
        Objects.requireNonNull(energyType, "energyType");
        if (unitsPerTick < 0) {
            throw new IllegalArgumentException("Required energy must not be negative");
        }
    }
}
