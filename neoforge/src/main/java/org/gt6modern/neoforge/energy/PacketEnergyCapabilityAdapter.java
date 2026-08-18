// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.energy;

import java.util.Objects;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.EnergyTypeId;
import org.gt6modern.core.energy.PacketEnergyBuffer;

/** Change-aware NeoForge adapter over the family-generic pure-core receiver. */
public final class PacketEnergyCapabilityAdapter implements Gt6EnergyHandler {
    private final PacketEnergyBuffer buffer;
    private final Runnable changed;

    public PacketEnergyCapabilityAdapter(PacketEnergyBuffer buffer, Runnable changed) {
        this.buffer = Objects.requireNonNull(buffer, "buffer");
        this.changed = Objects.requireNonNull(changed, "changed");
    }

    @Override public EnergyTypeId energyType() { return buffer.family().id(); }

    @Override
    public EnergyReception receive(EnergyPacket packet, boolean simulate) {
        long before = buffer.storedUnits();
        EnergyReception reception = buffer.receive(packet, simulate);
        if (!simulate && (buffer.storedUnits() != before || reception.overcharged())) changed.run();
        return reception;
    }
}
