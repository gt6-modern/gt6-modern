// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.gt6modern.core.energy.CompleteEnergyCatalog;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.PacketEnergyBuffer;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.junit.jupiter.api.Test;

class PacketEnergyCapabilityAdapterTest {
    @Test
    void exposesFamilyWithoutForgeConversionAndNotifiesOnlyAuthoritativeChanges() {
        PacketEnergyBuffer buffer = new PacketEnergyBuffer(
            CompleteEnergyCatalog.loadDefault().require(StarterEnergyTypes.KINETIC_ROTATION),
            8, 32, 64, 128
        );
        AtomicInteger changes = new AtomicInteger();
        Gt6EnergyHandler handler = new PacketEnergyCapabilityAdapter(
            buffer, changes::incrementAndGet
        );

        assertEquals(StarterEnergyTypes.KINETIC_ROTATION, handler.energyType());
        assertEquals(2, handler.receive(new EnergyPacket(
            StarterEnergyTypes.KINETIC_ROTATION, -32, 2
        ), true).acceptedPackets());
        assertEquals(0, changes.get());
        assertEquals(2, handler.receive(new EnergyPacket(
            StarterEnergyTypes.KINETIC_ROTATION, -32, 2
        ), false).acceptedPackets());
        assertEquals(1, changes.get());
        assertTrue(handler.receive(new EnergyPacket(
            StarterEnergyTypes.KINETIC_ROTATION, 128, 1
        ), false).overcharged());
        assertEquals(2, changes.get());
    }
}
