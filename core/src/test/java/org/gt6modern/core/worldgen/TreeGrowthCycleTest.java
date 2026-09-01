// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TreeGrowthCycleTest {
    @Test
    void acceptedTriggersPreserveTheLegacyTwoStageGate() {
        org.junit.jupiter.api.Assertions.assertEquals(
            TreeGrowthCycle.Action.ADVANCE_STAGE,
            TreeGrowthCycle.actionForStage(TreeGrowthCycle.NEW_STAGE)
        );
        org.junit.jupiter.api.Assertions.assertEquals(
            TreeGrowthCycle.Action.GROW_TREE,
            TreeGrowthCycle.actionForStage(TreeGrowthCycle.MATURE_STAGE)
        );
        assertThrows(IllegalArgumentException.class, () -> TreeGrowthCycle.actionForStage(2));
    }

    @Test
    void randomTickRequiresLightNineAndTheZeroOfSevenRoll() {
        assertFalse(TreeGrowthCycle.acceptsRandomTick(8, 0));
        assertTrue(TreeGrowthCycle.acceptsRandomTick(9, 0));
        assertFalse(TreeGrowthCycle.acceptsRandomTick(15, 1));
        assertThrows(IllegalArgumentException.class, () -> TreeGrowthCycle.acceptsRandomTick(15, 7));
    }

    @Test
    void bonemealUsesTheLegacyFortyFivePercentBoundary() {
        assertTrue(TreeGrowthCycle.acceptsBonemeal(0.449_999F));
        assertFalse(TreeGrowthCycle.acceptsBonemeal(0.45F));
        assertThrows(IllegalArgumentException.class, () -> TreeGrowthCycle.acceptsBonemeal(1.0F));
    }
}
