// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.recipe;

/**
 * Kinetic power rate alias, in legacy-compatible KU per tick.
 *
 * <p>Zero is legal for legacy {@code mEUt = 0} recipes (see {@link EnergyRequirement}); the
 * alias then simply states that the machine's energy network is not drawn from.</p>
 */
public record KineticPowerRequirement(long unitsPerTick) {
    public KineticPowerRequirement {
        if (unitsPerTick < 0) {
            throw new IllegalArgumentException("Kinetic power per tick must not be negative");
        }
    }
}
