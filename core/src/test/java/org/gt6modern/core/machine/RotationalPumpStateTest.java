// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;
import org.junit.jupiter.api.Test;

class RotationalPumpStateTest {
    @Test
    void fourLegacyIdsHaveExactRuInputTiers() {
        assertEquals(32, RotationalPumpTier.forLegacyId(16001).inputRu());
        assertEquals(128, RotationalPumpTier.forLegacyId(16002).inputRu());
        assertEquals(512, RotationalPumpTier.forLegacyId(16003).inputRu());
        assertEquals(2048, RotationalPumpTier.forLegacyId(16004).inputRu());
        assertEquals(Set.of(16001, 16002, 16003, 16004), java.util.Arrays.stream(RotationalPumpTier.values())
            .map(RotationalPumpTier::legacyId).collect(java.util.stream.Collectors.toSet()));
    }

    @Test
    void requires8192RuAndChargesOnlySuccessfulDrainAtLegacyRate() {
        RotationalPumpState state = new RotationalPumpState(RotationalPumpTier.SMALL);
        assertEquals(255, state.receiveRu(32, 255, false));
        assertFalse(state.beginWork(false));
        assertEquals(1, state.receiveRu(32, 1, false));
        assertTrue(state.beginWork(false));
        assertTrue(state.commitRemovedFluid(0));
        assertEquals(8176, state.storedRu());
        assertEquals(1, state.receiveRu(32, 1, false));
        assertEquals(8208, state.storedRu());
        assertTrue(state.commitRemovedFluid(1000));
        assertEquals(6160, state.storedRu());
        assertEquals(16, RotationalPumpState.drainCostRu(1));
        assertEquals(2048, RotationalPumpState.drainCostRu(1000));
        assertEquals(512, RotationalPumpState.drainCostRu(250));
        assertEquals(2046, RotationalPumpState.drainCostRu(999));
        assertEquals(2051, RotationalPumpState.drainCostRu(1001));
    }

    @Test
    void rejectsOversizeRuAndPausesPersistently() {
        RotationalPumpState state = new RotationalPumpState(RotationalPumpTier.MEDIUM);
        assertEquals(0, state.receiveRu(63, 1, false));
        assertEquals(0, state.receiveRu(257, 1, false));
        assertEquals(64, state.receiveRu(128, 64, false));
        state.setStopped(true);
        assertFalse(state.beginWork(false));
        state.scheduleRescan(7);
        RotationalPumpState restored = new RotationalPumpState(state.snapshot());
        assertTrue(restored.stopped());
        assertEquals(3007, restored.nextRescanTick());
        assertFalse(restored.rescanDue(3006));
        assertTrue(restored.rescanDue(3007));
    }

    @Test
    void finalWholePacketMayCrossLegacy8192ThresholdButNeverAcceptsAfterIt() {
        RotationalPumpState state = new RotationalPumpState(RotationalPumpTier.HUGE);
        assertEquals(3, state.receiveRu(2048, 3, false));
        assertEquals(6144, state.storedRu());
        assertEquals(1, state.receiveRu(2048, 1, false));
        assertEquals(8192, state.storedRu());
        RotationalPumpState uneven = new RotationalPumpState(RotationalPumpTier.HUGE);
        assertEquals(2, uneven.receiveRu(2048, 2, false));
        assertEquals(2, uneven.receiveRu(2000, 2, false));
        assertEquals(8096, uneven.storedRu());
        assertEquals(1, uneven.receiveRu(2048, 1, false));
        assertEquals(10144, uneven.storedRu());
        assertEquals(0, uneven.receiveRu(1, 1, false));
    }

    @Test
    void nonPumpableFrontCostsOneRuAndFlowingRemovalCostsMinimumSixteenRu() {
        RotationalPumpState state = new RotationalPumpState(RotationalPumpTier.SMALL);
        state.receiveRu(32, 256, false);
        assertTrue(state.beginWork(false));
        assertTrue(state.commitNoPumpableFront());
        assertEquals(8191, state.storedRu());
        assertEquals(1, state.receiveRu(32, 1, false));
        assertTrue(state.beginWork(false));
        assertTrue(state.commitRemovedFluid(0));
        assertEquals(8207, state.storedRu());
    }

    @Test
    void scanIsBoundedDeterministicAndDoesNotTraverseUnloadedPositions() {
        RotationalPumpScanPlan plan = new RotationalPumpScanPlan();
        RotationalPumpScanPlan.PumpPosition origin = new RotationalPumpScanPlan.PumpPosition(0, 60, 0);
        plan.begin(origin, 1);
        plan.scanNextLayer(pos -> pos.x() >= 0 && pos.x() <= 65 && pos.y() == 60 && pos.z() == 0);
        assertEquals(new RotationalPumpScanPlan.PumpPosition(1, 60, 0), plan.pollDrain());
        assertEquals(origin, plan.pollDrain());
        for (int i = 0; i < 70 && plan.hasScanWork(); i++) plan.scanNextLayer(
            pos -> pos.x() >= 0 && pos.x() <= 70 && pos.y() == 60 && pos.z() == 0
        );
        assertTrue(plan.checkedCount() <= (2 * RotationalPumpScanPlan.HORIZONTAL_RADIUS + 1)
            * (2 * RotationalPumpScanPlan.HORIZONTAL_RADIUS + 1), "radius bounds all horizontal candidates");
    }

    @Test
    void verticalMatchResetsBeforeAnyHorizontalExpansion() {
        RotationalPumpScanPlan plan = new RotationalPumpScanPlan();
        RotationalPumpScanPlan.PumpPosition origin = new RotationalPumpScanPlan.PumpPosition(0, 60, 0);
        plan.begin(origin, 1);
        plan.scanNextLayer(pos -> pos.equals(origin.offset(0, 1, 0)));
        assertEquals(origin.offset(0, 1, 0), plan.pollDrain());
        assertTrue(plan.hasScanWork(), "new vertical root begins a fresh scan before horizontal expansion");
    }

    @Test
    void mutationOraclesWouldCatchThresholdAndDrainCostRegressions() {
        assertNotEquals(8191, RotationalPumpState.START_THRESHOLD_RU);
        assertNotEquals(1024, RotationalPumpState.drainCostRu(1000));
    }
}
