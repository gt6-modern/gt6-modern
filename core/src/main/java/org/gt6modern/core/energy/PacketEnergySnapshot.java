// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import java.util.Objects;

/** Persistable state shared by native EU, RU, KU and HU receivers. */
public record PacketEnergySnapshot(int schemaVersion, EnergyTypeId energyType, long storedUnits, int lastSign) {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    public PacketEnergySnapshot {
        Objects.requireNonNull(energyType, "energyType");
        if (storedUnits < 0 || lastSign < -1 || lastSign > 1 || (storedUnits == 0 && lastSign != 0)) {
            throw new IllegalArgumentException("Invalid packet energy snapshot");
        }
    }
}
