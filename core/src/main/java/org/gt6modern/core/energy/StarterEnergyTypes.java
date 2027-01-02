// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

/** Stable energy identities referenced by the current progression and recipe slices. */
public final class StarterEnergyTypes {
    public static final EnergyTypeId ELECTRICITY = EnergyTypeId.gt6Modern("electricity");
    public static final EnergyTypeId KINETIC_PUSH = EnergyTypeId.gt6Modern("kinetic_push");
    public static final EnergyTypeId KINETIC_ROTATION =
        EnergyTypeId.gt6Modern("kinetic_rotation");
    public static final EnergyTypeId HEAT = EnergyTypeId.gt6Modern("heat");
    public static final EnergyTypeId CRYO = EnergyTypeId.gt6Modern("cryo");
    public static final EnergyTypeId VIS_IGNIS = EnergyTypeId.gt6Modern("vis_ignis");
    public static final EnergyTypeId LIGHT = EnergyTypeId.gt6Modern("light");
    public static final EnergyTypeId QUANTUM = EnergyTypeId.gt6Modern("qu");

    private StarterEnergyTypes() {
    }
}
