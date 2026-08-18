// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.energy;

import java.util.Objects;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.KineticEnergyBuffer;
import org.gt6modern.core.energy.StarterEnergyTypes;

/** Compatibility adapter exposing the existing KU starter machine on the complete native API. */
public final class KineticPacketEnergyAdapter implements Gt6EnergyHandler {
    private final KineticEnergyBuffer buffer;
    private final Runnable changed;

    public KineticPacketEnergyAdapter(KineticEnergyBuffer buffer, Runnable changed) {
        this.buffer = Objects.requireNonNull(buffer, "buffer");
        this.changed = Objects.requireNonNull(changed, "changed");
    }

    @Override public EnergyTypeId energyType() { return StarterEnergyTypes.KINETIC_PUSH; }

    @Override
    public EnergyReception receive(EnergyPacket packet, boolean simulate) {
        long accepted = buffer.receive(packet, simulate);
        if (!simulate && accepted > 0) changed.run();
        return new EnergyReception(accepted, buffer.storedUnits(), false);
    }
}
