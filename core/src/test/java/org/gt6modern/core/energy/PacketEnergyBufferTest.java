// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PacketEnergyBufferTest {
    private final CompleteEnergyCatalog catalog = CompleteEnergyCatalog.loadDefault();

    @Test
    void receivesOnlyWholeFamilyQualifiedPacketsAndSimulationIsPure() {
        PacketEnergyBuffer buffer = new PacketEnergyBuffer(
            catalog.require(StarterEnergyTypes.ELECTRICITY), 8, 32, 64, 100
        );

        EnergyReception simulated = buffer.receive(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 4), true
        );
        assertEquals(3, simulated.acceptedPackets());
        assertEquals(0, buffer.storedUnits());
        assertEquals(0, buffer.receive(
            new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, 32, 1), false
        ).acceptedPackets());

        assertEquals(3, buffer.receive(
            new EnergyPacket(StarterEnergyTypes.ELECTRICITY, -32, 4), false
        ).acceptedPackets());
        assertEquals(96, buffer.storedUnits());
        assertEquals(-1, buffer.snapshot().lastSign());
        assertFalse(buffer.consumeExact(97, false));
        assertTrue(buffer.consumeExact(96, false));
        assertEquals(0, buffer.snapshot().lastSign());
    }

    @Test
    void heatUsesUnitSizeRejectsNegativeAndRestoresExactly() {
        PacketEnergyBuffer buffer = new PacketEnergyBuffer(
            catalog.require(StarterEnergyTypes.HEAT), 1, 1, 1, 8
        );
        assertEquals(4, buffer.receive(
            new EnergyPacket(StarterEnergyTypes.HEAT, 9_999, 4), false
        ).acceptedPackets());
        assertEquals(4, buffer.storedUnits());
        assertEquals(0, buffer.receive(
            new EnergyPacket(StarterEnergyTypes.HEAT, -1, 2), false
        ).acceptedPackets());

        PacketEnergySnapshot snapshot = buffer.snapshot();
        PacketEnergyBuffer restored = new PacketEnergyBuffer(
            catalog.require(StarterEnergyTypes.HEAT), 1, 1, 1, 8
        );
        restored.restore(snapshot);
        assertEquals(4, restored.storedUnits());
        assertThrows(IllegalArgumentException.class, () -> new PacketEnergyBuffer(
            catalog.require(StarterEnergyTypes.ELECTRICITY), 1, 1, 1, 8
        ).restore(snapshot));
    }

    @Test
    void explosiveOverchargeConsumesOfferWithoutStoringIt() {
        PacketEnergyBuffer buffer = new PacketEnergyBuffer(
            catalog.require(StarterEnergyTypes.KINETIC_ROTATION), 4, 16, 32, 128
        );
        EnergyReception result = buffer.receive(
            new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, 64, 3), false
        );
        assertTrue(result.overcharged());
        assertEquals(3, result.acceptedPackets());
        assertEquals(0, buffer.storedUnits());
    }
}
