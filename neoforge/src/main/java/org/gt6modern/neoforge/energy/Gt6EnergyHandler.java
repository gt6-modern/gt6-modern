// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.energy;

import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;

/** Native sided GT packet boundary shared by EU, RU, KU and HU; never Forge Energy. */
public interface Gt6EnergyHandler {
    EnergyTypeId energyType();

    /** Existing single-family handlers retain their exact admission by default. */
    default boolean acceptsEnergyType(EnergyTypeId offered) { return energyType().equals(offered); }

    EnergyReception receive(EnergyPacket packet, boolean simulate);
}
