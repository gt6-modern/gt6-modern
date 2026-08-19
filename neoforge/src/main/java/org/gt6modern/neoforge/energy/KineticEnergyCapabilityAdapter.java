// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.energy;

import java.util.Objects;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.KineticEnergyBuffer;

/** Change-aware platform adapter over the pure-core KU receiver. */
public final class KineticEnergyCapabilityAdapter implements KineticEnergyHandler {
    private final KineticEnergyBuffer buffer;
    private final Runnable changed;

    public KineticEnergyCapabilityAdapter(KineticEnergyBuffer buffer, Runnable changed) {
        this.buffer = Objects.requireNonNull(buffer, "buffer");
        this.changed = Objects.requireNonNull(changed, "changed");
    }

    @Override
    public long receive(EnergyPacket packet, boolean simulate) {
        long accepted = buffer.receive(packet, simulate);
        if (!simulate && accepted > 0) {
            changed.run();
        }
        return accepted;
    }
}
