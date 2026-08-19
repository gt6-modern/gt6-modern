// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class FluidPipeFlowTest {
    @Test
    void fullMediumBronzePipeEqualizesHalfIntoOneEmptyPipe() {
        FluidPipeFlowPlan plan = plan(900, List.of(pipe(0, 0)));

        assertEquals(List.of(new FluidPipeFlowAllocation(0, 450)), plan.allocations());
    }

    @Test
    void pressureIsSharedAcrossMultipleTargetsWithoutExceedingAnyEdge() {
        FluidPipeFlowPlan plan = plan(
            900,
            List.of(pipe(0, 0), pipe(1, 0), endpoint(2, 900))
        );

        assertEquals(675, plan.totalAllocatedMb());
        assertEquals(3, plan.allocations().size());
        assertTrue(plan.allocations().stream().allMatch(allocation -> allocation.amountMb() <= 450));
    }

    @Test
    void nearlyBalancedPipeReceivesOnlyAvailablePressureAndSpace() {
        FluidPipeFlowPlan plan = plan(900, List.of(pipe(0, 800)));

        assertEquals(List.of(new FluidPipeFlowAllocation(0, 100)), plan.allocations());
    }

    @Test
    void everyPlanConservesSourceAcrossAWideDeterministicInputRange() {
        for (long source = 0; source <= 900; source += 17) {
            FluidPipeFlowPlan plan = plan(
                source,
                List.of(pipe(0, source / 3), pipe(1, source / 2), endpoint(2, 275))
            );
            assertTrue(plan.totalAllocatedMb() <= source);
            assertTrue(plan.allocations().stream().allMatch(allocation -> allocation.amountMb() <= 450));
        }
    }

    @Test
    void malformedStorageAndDuplicateTargetsFailClosed() {
        assertThrows(
            IllegalArgumentException.class,
            () -> FluidPipeFlow.plan(901, 900, 450, List.of())
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> plan(100, List.of(pipe(0, 0), endpoint(0, 100)))
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new FluidPipeFlowTarget(0, true, 901, 900)
        );
    }

    private static FluidPipeFlowPlan plan(long source, List<FluidPipeFlowTarget> targets) {
        return FluidPipeFlow.plan(source, 900, 450, targets);
    }

    private static FluidPipeFlowTarget pipe(int index, long stored) {
        return new FluidPipeFlowTarget(index, true, stored, 900);
    }

    private static FluidPipeFlowTarget endpoint(int index, long availableSpace) {
        return new FluidPipeFlowTarget(index, false, 0, availableSpace);
    }
}
