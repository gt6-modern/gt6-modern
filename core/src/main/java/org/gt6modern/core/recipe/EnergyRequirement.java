// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.Objects;
import org.gt6modern.core.energy.EnergyTypeId;

/** Family-qualified positive process-power requirement. */
public record EnergyRequirement(EnergyTypeId energyType, long unitsPerTick) {
    public EnergyRequirement {
        Objects.requireNonNull(energyType, "energyType");
        if (unitsPerTick <= 0) {
            throw new IllegalArgumentException("Required energy must be positive");
        }
    }
}
