// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
        assertEquals(1, original.schemaVersion());
        assertEquals(0, original.overflowDiscarded());
    }

    @Test
    void emissionConsumesConversionLossFromBuffer() {
        EnergyMachineState machine = new EnergyMachineState(
            new EnergyMachineSnapshot(HU, KU, 200, 6400, 0, 8000, 0, 0, 0, 1)
        );
        EnergyTickResult result = machine.tick(false, 100);
        assertEquals(EnergyMachinePhase.EMITTED, result.phase());
        assertEquals(100, result.emittedUnits());
        assertEquals(80, machine.snapshot().storedUnits());
        assertEquals(20, machine.snapshot().conversionLoss());
    }

    @Test
    void shortBufferScalesBackEmissionAndLoss() {
        EnergyMachineState machine = new EnergyMachineState(
            new EnergyMachineSnapshot(HU, KU, 100, 6400, 0, 8000, 0, 0, 0, 1)
        );
        EnergyTickResult result = machine.tick(false, 1000);
        assertEquals(EnergyMachinePhase.EMITTED, result.phase());
        assertEquals(83, result.emittedUnits());
        assertEquals(0, machine.snapshot().storedUnits());
        assertEquals(17, machine.snapshot().conversionLoss());
    }

    @Test
    void overflowAccumulatesAcrossTicks() {
        EnergyMachineState machine = new EnergyMachineState(
            new EnergyMachineSnapshot(HU, KU, 6000, 6400, 1000, 10000, 0, 0, 0, 1)
        );
        machine.tick(true, 0);
        assertEquals(600, machine.snapshot().overflowDiscarded());
        machine.tick(true, 0);
        assertEquals(1600, machine.snapshot().overflowDiscarded());
    }

    @Test
    void fullStoreContinuesEmittingAcrossProductionOverflowTicks() {
        EnergyMachineState machine = new EnergyMachineState(
            new EnergyMachineSnapshot(HU, KU, 1000, 1000, 200, 8000, 0, 0, 0, 1)
        );
        long totalEmitted = 0;
        long totalLoss = 0;
        for (int tick = 1; tick <= 3; tick++) {
            EnergyTickResult result = machine.tick(true, 100);
            assertEquals(EnergyMachinePhase.EMITTED, result.phase());
            assertEquals(100, result.emittedUnits());
            assertEquals(tick == 1 ? 200 : 80, result.overflowDiscarded());
            assertEquals(880, result.state().storedUnits());
            assertEquals(20, result.state().conversionLoss());
            assertEquals(100, result.state().demandFulfilled());
            totalEmitted += result.emittedUnits();
            totalLoss += result.state().conversionLoss();
            assertEquals(1000 + tick * 200,
                result.state().storedUnits() + totalEmitted + totalLoss
                    + result.state().overflowDiscarded());
        }
        assertEquals(360, machine.snapshot().overflowDiscarded());
    }

    @Test
    void productionExactlyFillingCapacityStillEmitsWithoutOverflow() {
        EnergyMachineState machine = new EnergyMachineState(
            new EnergyMachineSnapshot(HU, KU, 800, 1000, 200, 8000, 0, 0, 0, 1)
        );
        EnergyTickResult result = machine.tick(true, 100);
        assertEquals(EnergyMachinePhase.EMITTED, result.phase());
        assertEquals(100, result.emittedUnits());
        assertEquals(0, result.overflowDiscarded());
        assertEquals(880, result.state().storedUnits());
        assertEquals(20, result.state().conversionLoss());
        assertEquals(1000, result.state().storedUnits() + result.emittedUnits()
            + result.state().conversionLoss());
    }

    @Test
    void productionLargerThanCapacityDiscardsBeforeScalingEmissionAndLoss() {
        EnergyMachineState machine = new EnergyMachineState(
            new EnergyMachineSnapshot(HU, KU, 0, 100, 250, 8000, 0, 0, 0, 1)
        );
        EnergyTickResult result = machine.tick(true, 200);
        assertEquals(EnergyMachinePhase.EMITTED, result.phase());
        assertEquals(150, result.overflowDiscarded());
        assertEquals(83, result.emittedUnits());
        assertEquals(17, result.state().conversionLoss());
        assertEquals(0, result.state().storedUnits());
        assertEquals(250, result.overflowDiscarded() + result.emittedUnits()
            + result.state().conversionLoss() + result.state().storedUnits());
    }

    @Test
    void overflowWithoutDemandClearsPreviousTickEmissionAccounting() {
        EnergyMachineState machine = new EnergyMachineState(
            new EnergyMachineSnapshot(HU, KU, 1000, 1000, 200, 8000, 0, 0, 0, 1)
        );
        machine.tick(false, 100);
        EnergyTickResult result = machine.tick(true, 0);
        assertEquals(EnergyMachinePhase.OVERFLOW_DISCARDED, result.phase());
        assertEquals(80, result.overflowDiscarded());
        assertEquals(1000, result.state().storedUnits());
        assertEquals(0, result.emittedUnits());
        assertEquals(0, result.state().conversionLoss());
        assertEquals(0, result.state().demandFulfilled());
    }

    @Test
    void disablingProductionStillLetsDemandUseStoredEnergy() {
        EnergyMachineState machine = new EnergyMachineState(
            new EnergyMachineSnapshot(HU, KU, 1000, 1000, 200, 8000, 0, 0, 0, 1)
        );
        EnergyTickResult result = machine.tick(false, 100);
        assertEquals(EnergyMachinePhase.EMITTED, result.phase());
        assertEquals(100, result.emittedUnits());
        assertEquals(880, result.state().storedUnits());
        assertEquals(20, result.state().conversionLoss());
        assertEquals(0, result.overflowDiscarded());
        assertEquals(1000, result.state().storedUnits() + result.emittedUnits()
            + result.state().conversionLoss());
    }

    @Test
    void restoredOverflowStateContinuesWithoutRepeatingPreviousEmission() {
        EnergyMachineState original = new EnergyMachineState(
            new EnergyMachineSnapshot(HU, KU, 1000, 1000, 200, 8000, 0, 0, 0, 1)
        );
        original.tick(true, 100);
        EnergyMachineState restored = EnergyMachineState.idle(HU, KU, 1000)
            .restore(original.snapshot());
        EnergyTickResult result = restored.tick(true, 100);
        assertEquals(original.tick(true, 100), result);
        assertEquals(100, result.emittedUnits());
        assertEquals(80, result.overflowDiscarded());
        assertEquals(280, result.state().overflowDiscarded());
        assertEquals(880, result.state().storedUnits());
        assertEquals(1400, result.state().storedUnits() + 200 + 40
            + result.state().overflowDiscarded());
    }

    @Test
    void undeliveredOverflowTickOutputReturnsWithoutRefundingConversionLoss() {
        EnergyMachineState machine = new EnergyMachineState(
            new EnergyMachineSnapshot(HU, KU, 1000, 1000, 200, 8000, 0, 0, 0, 1)
        );
        EnergyTickResult result = machine.tick(true, 100);
        assertEquals(100, result.emittedUnits());
        machine.returnUndelivered(30);
        assertEquals(910, machine.snapshot().storedUnits());
        assertEquals(20, machine.snapshot().conversionLoss());
        assertEquals(200, machine.snapshot().overflowDiscarded());
        assertEquals(1200, machine.snapshot().storedUnits() + 70
            + machine.snapshot().conversionLoss() + machine.snapshot().overflowDiscarded());
    }

    @Test
    void returnUndeliveredCreditsBackToBuffer() {
        EnergyMachineState machine = new EnergyMachineState(
            new EnergyMachineSnapshot(HU, KU, 200, 6400, 0, 8000, 0, 0, 0, 1)
        );
        EnergyTickResult result = machine.tick(false, 100);
        assertEquals(100, result.emittedUnits());
        assertEquals(80, machine.snapshot().storedUnits());

        machine.returnUndelivered(30);
        assertEquals(110, machine.snapshot().storedUnits());
        assertEquals(20, machine.snapshot().conversionLoss());
    }

    @Test
    void returnUndeliveredIsCappedAtCapacity() {
        EnergyMachineState machine = new EnergyMachineState(
            new EnergyMachineSnapshot(HU, KU, 6000, 6400, 0, 8000, 0, 0, 0, 1)
        );
        machine.returnUndelivered(1000);
        assertEquals(6400, machine.snapshot().storedUnits());
        assertEquals(600, machine.snapshot().overflowDiscarded());
    }

    @Test
    void receivePacketOverflowIsSafe() {
        EnergyMachineState machine = EnergyMachineState.idle(KU, HU, 1000);
        long admitted = machine.receivePacket(Long.MAX_VALUE, 2, false);
        assertEquals(0, admitted);
        assertEquals(0, machine.snapshot().storedUnits());
    }

    @Test
    void emissionDrainsBufferExactlyWhenDemandMatchesBuffer() {
        EnergyMachineState machine = new EnergyMachineState(
            new EnergyMachineSnapshot(HU, KU, 120, 6400, 0, 8000, 0, 0, 0, 1)
        );
        EnergyTickResult result = machine.tick(false, 100);
        assertEquals(EnergyMachinePhase.EMITTED, result.phase());
        assertEquals(100, result.emittedUnits());
        assertEquals(0, machine.snapshot().storedUnits());
        assertEquals(20, machine.snapshot().conversionLoss());
    }

    @Test
    void accountingFieldsResetWhenNoDemandArrives() {
        EnergyMachineState machine = new EnergyMachineState(
            new EnergyMachineSnapshot(HU, KU, 200, 6400, 0, 8000, 0, 0, 0, 1)
        );
        machine.tick(false, 100); // EMITTED: demandFulfilled=100, conversionLoss=20
        assertEquals(100, machine.snapshot().demandFulfilled());

        EnergyTickResult next = machine.tick(false, 0);
        assertEquals(EnergyMachinePhase.STORED, next.phase());
        assertEquals(80, machine.snapshot().storedUnits());
        assertEquals(0, machine.snapshot().demandFulfilled());
        assertEquals(0, machine.snapshot().conversionLoss());
    }

    @Test
    void returnUndeliveredIgnoresNonPositiveUnits() {
        EnergyMachineState machine = new EnergyMachineState(
            new EnergyMachineSnapshot(HU, KU, 200, 6400, 0, 8000, 0, 0, 0, 1)
        );
        machine.returnUndelivered(0);
        machine.returnUndelivered(-10);
        assertEquals(200, machine.snapshot().storedUnits());
        assertEquals(0, machine.snapshot().overflowDiscarded());
    }

    @Test
    void receivePacketRejectsZeroOrNegativePackets() {
        EnergyMachineState machine = EnergyMachineState.idle(KU, HU, 1000);
        assertEquals(0, machine.receivePacket(0, 5, false));
        assertEquals(0, machine.receivePacket(5, 0, false));
        assertEquals(0, machine.receivePacket(-5, 5, false));
        assertEquals(0, machine.snapshot().storedUnits());
    }
}
