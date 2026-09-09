// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TreeProductCycleTest {
    @Test void sourceCanopyProbesHaveExactIdealCounts() {
        assertEquals(86, TreeProductRules.probes(TreeProductRules.Type.RUBBER).size());
        assertEquals(306, TreeProductRules.probes(TreeProductRules.Type.MAPLE).size());
        assertEquals(271, TreeProductRules.probes(TreeProductRules.Type.RAINBOWOOD).size());
    }
    @Test void healthyRubberRegeneratesOnlyOnSixHundredthTickAndHarvestResetsOnce() {
        var state = new TreeProductCycle(0, false);
        for (int tick = 1; tick < 600; tick++) {
            state = state.advance(TreeProductRules.Type.RUBBER, 86, bound -> fail("premature roll"));
            assertFalse(state.available());
        }
        state = state.advance(TreeProductRules.Type.RUBBER, 86, bound -> { assertEquals(260, bound); return 25; });
        assertTrue(state.available());
        var spent = state.harvest();
        assertFalse(spent.available());
        assertSame(spent, spent.harvest());
    }
    @Test void removedOrUnhealthyCanopyCannotRegenerateAndProbabilityBoundaryIsStrict() {
        for (var type : TreeProductRules.Type.values()) {
            var due = new TreeProductCycle(599, false);
            assertFalse(due.advance(type, type.minimumLeaves(), bound -> fail("unhealthy roll")).available());
            assertFalse(due.advance(type, type.minimumLeaves() + 1, bound -> 1).available());
            assertTrue(due.advance(type, type.minimumLeaves() + 1, bound -> 0).available());
        }
    }
    @Test void invalidPersistedCycleIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new TreeProductCycle(-1, false));
        assertThrows(IllegalArgumentException.class, () -> new TreeProductCycle(600, true));
    }
    @Test void loadedSixHundredTickPhaseContinuesWhileProductWaitsForHarvest() {
        var state = new TreeProductCycle(0, true);
        for (int tick = 0; tick < 599; tick++) {
            state = state.advance(TreeProductRules.Type.RUBBER, 86, bound -> fail("ready product rerolled"));
        }
        state = state.harvest().advance(TreeProductRules.Type.RUBBER, 86, bound -> 0);
        assertTrue(state.available(), "harvest must not reset the source loaded-timer phase");
    }
}
