// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.core.energy;

/** Stable energy identities referenced by the current progression and recipe slices. */
public final class StarterEnergyTypes {
    public static final EnergyTypeId ELECTRICITY = EnergyTypeId.gt6Modern("electricity");
    public static final EnergyTypeId KINETIC_PUSH = EnergyTypeId.gt6Modern("kinetic_push");
    public static final EnergyTypeId KINETIC_ROTATION =
        EnergyTypeId.gt6Modern("kinetic_rotation");
    public static final EnergyTypeId HEAT = EnergyTypeId.gt6Modern("heat");

    private StarterEnergyTypes() {
    }
}
