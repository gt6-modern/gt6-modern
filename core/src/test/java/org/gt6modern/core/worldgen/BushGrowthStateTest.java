// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** Locks the pinned MultiTileEntityBush stage/progress/harvest invariants. */
class BushGrowthStateTest {
    @Test
    void exactlyTwoHundredFiftySixIncrementsAdvanceOneStage() {
        BushGrowthState state = BushGrowthState.immature().advance(255);
        assertEquals(0, state.stage());
        assertEquals(255, state.progress());

        state = state.advance(1);
        assertEquals(1, state.stage());
        assertEquals(0, state.progress());
    }

    @Test
    void skyRainAndCoveredLightKeepLegacyGrowthBoundaries() {
        assertEquals(1, BushGrowthState.growthIncrements(1, true, false, 0));
        assertEquals(2, BushGrowthState.growthIncrements(1, true, true, 0));
        assertEquals(0, BushGrowthState.growthIncrements(1, false, false, 9));
        assertEquals(1, BushGrowthState.growthIncrements(1, false, false, 10));
        assertEquals(0, BushGrowthState.growthIncrements(0, true, true, 15));
    }

    @Test
    void threeLegacyStagesReachMaturityAndThenStop() {
        BushGrowthState mature = BushGrowthState.immature().advance(3 * 256);
        assertEquals(BushGrowthState.mature(), mature);
        assertSame(mature, mature.advance(4));
    }

    @Test
    void immatureHarvestIsANonMutatingRngFreeNoOp() {
        AtomicInteger rolls = new AtomicInteger();
        BushGrowthState state = new BushGrowthState(2, 255);
        BushGrowthState.HarvestResult result = state.harvest(() -> {
            rolls.incrementAndGet();
            return 1;
        });

        assertFalse(result.harvested());
        assertEquals(0, result.berryCount());
        assertSame(state, result.state());
        assertEquals(0, rolls.get());
    }

    @Test
    void matureHarvestGivesOneOrTwoAndResetsOnlyStage() {
        BushGrowthState state = new BushGrowthState(3, 17);
        var one = state.harvest(() -> 0);
        var two = state.harvest(() -> 1);

        assertTrue(one.harvested());
        assertEquals(1, one.berryCount());
        assertEquals(new BushGrowthState(0, 17), one.state());
        assertEquals(2, two.berryCount());
        assertEquals(new BushGrowthState(0, 17), two.state());
    }

    @Test
    void applyingTheFirstHarvestPreventsDuplicateOutput() {
        AtomicInteger rolls = new AtomicInteger();
        var first = BushGrowthState.mature().harvest(() -> rolls.getAndIncrement());
        var second = first.state().harvest(() -> rolls.getAndIncrement());

        assertEquals(1, first.berryCount());
        assertEquals(0, second.berryCount());
        assertFalse(second.harvested());
        assertEquals(1, rolls.get());
    }

    @Test
    void malformedPersistentValuesAndHarvestRollsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new BushGrowthState(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> new BushGrowthState(4, 0));
        assertThrows(IllegalArgumentException.class, () -> new BushGrowthState(0, 256));
        assertThrows(IllegalArgumentException.class,
            () -> BushGrowthState.mature().harvest(() -> 2));
    }
}
