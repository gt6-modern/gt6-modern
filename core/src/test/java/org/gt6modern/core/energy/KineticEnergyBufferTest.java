// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class KineticEnergyBufferTest {
    @Test
    void signedWholePacketsRespectFamilyWindowCapacityAndSimulation() {
        KineticEnergyBuffer buffer = crusherBuffer();
        EnergyPacket push = new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, 16, 4);

        assertEquals(4, buffer.receive(push, true));
        assertEquals(0, buffer.storedUnits());
        assertEquals(4, buffer.receive(push, false));
        assertEquals(64, buffer.storedUnits());
        assertEquals(Optional.of(KineticPhase.PUSH), buffer.lastPhase());
        assertEquals(
            0,
            buffer.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -16, 1), false)
        );

        assertTrue(buffer.consumeExact(32, false));
        assertEquals(32, buffer.storedUnits());
        assertEquals(
            2,
            buffer.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -16, 2), false)
        );
        assertEquals(Optional.of(KineticPhase.PULL), buffer.lastPhase());
    }

    @Test
    void invalidFamilySizeCountAndConsumptionFailClosed() {
        KineticEnergyBuffer buffer = crusherBuffer();
        assertEquals(
            0,
            buffer.receive(new EnergyPacket(EnergyTypeId.gt6Modern("rotation"), 16, 1), false)
        );
        assertEquals(
            0,
            buffer.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, 15, 1), false)
        );
        assertEquals(
            0,
            buffer.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, 65, 1), false)
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, 0, 1)
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, 16, 0)
        );
        assertThrows(
            ArithmeticException.class,
            () -> new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, Long.MIN_VALUE, 1)
        );
        assertFalse(buffer.consumeExact(16, false));
        assertThrows(IllegalArgumentException.class, () -> buffer.consumeExact(0, false));
    }

    @Test
    void snapshotRoundTripValidatesFamilyCapacityAndPhase() {
        KineticEnergyBuffer original = crusherBuffer();
        original.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -32, 1), false);
        KineticEnergyBuffer restored = crusherBuffer();
        restored.restore(original.snapshot());
        assertEquals(original.snapshot(), restored.snapshot());

        assertThrows(
            IllegalArgumentException.class,
            () -> restored.restore(new KineticEnergySnapshot(
                2,
                StarterEnergyTypes.KINETIC_PUSH,
                0,
                Optional.empty()
            ))
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> restored.restore(new KineticEnergySnapshot(
                1,
                EnergyTypeId.gt6Modern("rotation"),
                0,
                Optional.empty()
            ))
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> restored.restore(new KineticEnergySnapshot(
                1,
                StarterEnergyTypes.KINETIC_PUSH,
                65,
                Optional.of(KineticPhase.PUSH)
            ))
        );
    }

    @Test
    void depletedBufferRetainsOnlyLastAcceptedPhaseAcrossSnapshot() {
        KineticEnergyBuffer buffer = crusherBuffer();
        buffer.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, 16, 1), false);
        assertTrue(buffer.consumeExact(16, false));
        assertEquals(Optional.of(KineticPhase.PUSH), buffer.lastPhase());
        assertEquals(0, buffer.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -15, 1), false));
        assertEquals(Optional.of(KineticPhase.PUSH), buffer.lastPhase());
        assertEquals(1, buffer.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -16, 1), false));
        assertEquals(Optional.of(KineticPhase.PULL), buffer.lastPhase());
        KineticEnergyBuffer restored = crusherBuffer();
        restored.restore(buffer.snapshot());
        assertEquals(Optional.of(KineticPhase.PULL), restored.lastPhase());
    }

    @Test
    void simulationWholePacketsAndDepletionPreserveTheEstablishedPhase() {
        KineticEnergyBuffer buffer = crusherBuffer();
        assertEquals(1, buffer.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, 32, 1), false));
        assertEquals(Optional.of(KineticPhase.PUSH), buffer.lastPhase());
        assertEquals(1, buffer.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, -32, 1), true));
        assertEquals(32, buffer.storedUnits());
        assertEquals(Optional.of(KineticPhase.PUSH), buffer.lastPhase());
        assertTrue(buffer.consumeExact(32, false));
        assertEquals(0, buffer.storedUnits());
        assertEquals(Optional.of(KineticPhase.PUSH), buffer.lastPhase());
        assertEquals(1, buffer.receive(new EnergyPacket(StarterEnergyTypes.KINETIC_PUSH, 64, 1), false));
        assertEquals(64, buffer.storedUnits());
        assertEquals(Optional.of(KineticPhase.PUSH), buffer.lastPhase());
        assertTrue(buffer.consumeExact(64, false));
        KineticEnergyBuffer restored = crusherBuffer();
        restored.restore(buffer.snapshot());
        assertEquals(Optional.of(KineticPhase.PUSH), restored.lastPhase());
    }

    private static KineticEnergyBuffer crusherBuffer() {
        return new KineticEnergyBuffer(16, 32, 64, 64);
    }
}
