// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

/** Positive kinetic power rate, in legacy-compatible KU per tick. */
public record KineticPowerRequirement(long unitsPerTick) {
    public KineticPowerRequirement {
        if (unitsPerTick <= 0) {
            throw new IllegalArgumentException("Kinetic power per tick must be positive");
        }
    }
}
