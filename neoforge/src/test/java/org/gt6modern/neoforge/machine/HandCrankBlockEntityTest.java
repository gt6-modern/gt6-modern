// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicReference;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.EnergyReception;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.gt6modern.neoforge.energy.Gt6EnergyHandler;
import org.junit.jupiter.api.Test;

class HandCrankBlockEntityTest {
    @Test
    void captureReceiverGetsTheExactNativeRuPacket() {
        EnergyPacket offered = new EnergyPacket(StarterEnergyTypes.KINETIC_ROTATION, -16, 1);
        AtomicReference<EnergyPacket> captured = new AtomicReference<>();
        Gt6EnergyHandler receiver = new Gt6EnergyHandler() {
            @Override public org.gt6modern.core.energy.EnergyTypeId energyType() {
                return StarterEnergyTypes.KINETIC_ROTATION;
            }
            @Override public EnergyReception receive(EnergyPacket packet, boolean simulate) {
                assertFalse(simulate);
                captured.set(packet);
                return new EnergyReception(1, 0, false);
            }
        };
        assertEquals(1, HandCrankBlockEntity.deliver(receiver, offered));
        assertEquals(StarterEnergyTypes.KINETIC_ROTATION, captured.get().energyType());
        assertEquals(-16, captured.get().signedSize());
        assertEquals(1, captured.get().packetCount());
    }
}
