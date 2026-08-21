// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gt6modern.core.energy.EnergyTypeId;
import org.junit.jupiter.api.Test;

class EnergyMachineStateTest {
    private static final EnergyTypeId HU = EnergyTypeId.gt6Modern("hu");
    private static final EnergyTypeId KU = EnergyTypeId.gt6Modern("ku");

    @Test
    void producesAndEmitsWithConservation() {
        EnergyMachineState machine = EnergyMachineState.idle(HU, KU, 6400)
            .restore(new EnergyMachineSnapshot(HU, KU, 0, 6400, 100, 10000, 0, 0, 0, 1));
        EnergyTickResult first = machine.tick(true, 0);
        assertEquals(EnergyMachinePhase.STORED, first.phase());
        assertEquals(100, machine.snapshot().storedUnits());

        EnergyTickResult second = machine.tick(true, 50);
        assertEquals(EnergyMachinePhase.EMITTED, second.phase());
        assertEquals(50, second.emittedUnits());
        assertEquals(100 + 100 - 50, machine.snapshot().storedUnits());
    }

    @Test
    void overflowIsExplicitlyDiscardedNotLostSilently() {
        EnergyMachineState machine = new EnergyMachineState(
            new EnergyMachineSnapshot(HU, KU, 6000, 6400, 1000, 10000, 0, 0, 0, 1)
        );
        EnergyTickResult result = machine.tick(true, 0);
        assertEquals(EnergyMachinePhase.OVERFLOW_DISCARDED, result.phase());
        assertEquals(600, result.overflowDiscarded());
        assertEquals(6400, machine.snapshot().storedUnits());
    }

    @Test
    void pausedWithoutFuelKeepsStoredEnergy() {
        EnergyMachineState machine = EnergyMachineState.idle(HU, KU, 6400)
            .restore(new EnergyMachineSnapshot(HU, KU, 500, 6400, 100, 10000, 0, 0, 0, 1));
        EnergyTickResult result = machine.tick(false, 0);
        assertEquals(EnergyMachinePhase.STORED, result.phase());
        assertEquals(500, machine.snapshot().storedUnits());
    }

    @Test
    void receivePacketAdmitsOnlyUpToCapacity() {
        EnergyMachineState machine = EnergyMachineState.idle(KU, HU, 1000);
        long admitted = machine.receivePacket(400, 3, false); // 1200 units, room 1000
        assertEquals(1000, admitted);
        assertEquals(1000, machine.snapshot().storedUnits());
    }

    @Test
    void snapshotRestoreIsStable() {
        EnergyMachineSnapshot original = new EnergyMachineSnapshot(
            HU, KU, 300, 6400, 100, 8000, 0, 0, 0, 1
        );
        EnergyMachineState machine = new EnergyMachineState(original);
        assertEquals(original, machine.snapshot());
        assertTrue(original.schemaVersion() == 1);
        assertFalse(original.overflowDiscarded() != 0);
    }
}
