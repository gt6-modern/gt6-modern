// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.concurrent.atomic.AtomicInteger;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.KineticEnergyBuffer;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.junit.jupiter.api.Test;

class KineticEnergyCapabilityAdapterTest {
    @Test
    void simulationAndExecutionKeepChangeNotificationAuthoritative() {
        KineticEnergyBuffer buffer = new KineticEnergyBuffer(16, 32, 64, 64);
        AtomicInteger changes = new AtomicInteger();
        KineticEnergyCapabilityAdapter adapter = new KineticEnergyCapabilityAdapter(
            buffer,
            changes::incrementAndGet
        );
        EnergyPacket packet = new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -32, 1);

        assertEquals(1, adapter.receive(packet, true));
        assertEquals(0, buffer.storedUnits());
        assertEquals(0, changes.get());
        assertEquals(1, adapter.receive(packet, false));
        assertEquals(32, buffer.storedUnits());
        assertEquals(1, changes.get());
        assertEquals(1, adapter.receive(packet, false));
        assertEquals(64, buffer.storedUnits());
        assertEquals(2, changes.get());
        assertEquals(0, adapter.receive(packet, false));
        assertEquals(2, changes.get());
    }
}
