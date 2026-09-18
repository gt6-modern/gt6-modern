// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.gt6modern.core.energy.EnergyPacket;
import org.gt6modern.core.energy.StarterEnergyTypes;
import org.junit.jupiter.api.Test;

class AutoToolStateTest {
    @Test void igniterSimulationCannotChargeAndRealOfferAcceptsOnlyOnePacket() {
        var state = new AutoToolState(false, 32);
        var offer = new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 8);
        assertEquals(1, state.receive(offer, true).acceptedPackets());
        assertEquals(0, state.energy());
        assertEquals(1, state.receive(offer, false).acceptedPackets());
        assertEquals(32, state.energy());
    }

    @Test void hammerNegativePacketSetsReturnStrokeWithoutChargingItsAbsoluteEnergy() {
        var state = new AutoToolState(true, 32);
        state.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, 32, 3), false);
        state.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -32, 1), false);
        assertEquals(96, state.energy());
        assertEquals(true, state.snapshot().pullingBack());
        var before = state.snapshot();
        state.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, 32, 1), true);
        assertEquals(before, state.snapshot());
    }

    @Test void incompatibleSaveCannotPartiallyOverwriteRealEnergy() {
        var state = new AutoToolState(false, 32);
        state.receive(new EnergyPacket(StarterEnergyTypes.ELECTRICITY, 32, 1), false);
        var before = state.snapshot();
        assertThrows(IllegalArgumentException.class, () -> state.restore(
            new AutoToolState.Snapshot(1, false, 32, 999, false, true, 11)));
        assertEquals(before, state.snapshot());
    }
}
