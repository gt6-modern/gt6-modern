// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

import java.util.Objects;
import java.util.Optional;
import org.gt6modern.core.energy.EnergyTypeId;

/** Optional non-standard energy semantics retained without changing continuous input power. */
public record RecipeEnergyProfile(Optional<Production> production,
        boolean specialValueIsStartupEnergy) {
    public static final RecipeEnergyProfile STANDARD =
        new RecipeEnergyProfile(Optional.empty(), false);

    public RecipeEnergyProfile {
        Objects.requireNonNull(production, "production");
    }

    public boolean isStandard() {
        return production.isEmpty() && !specialValueIsStartupEnergy;
    }

    /** Continuous energy emitted by the source recipe while it runs. */
    public record Production(EnergyTypeId energyType, long unitsPerTick) {
        public Production {
            Objects.requireNonNull(energyType, "energyType");
            if (unitsPerTick <= 0) {
                throw new IllegalArgumentException("Produced energy must be positive");
            }
        }
    }
}
