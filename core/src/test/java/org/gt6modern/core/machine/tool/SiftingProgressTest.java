// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine.tool;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class SiftingProgressTest {
    @Test void ordinarySourceParticipantNeedsEightFiveTickAdvancesRatherThanRecipeDuration() {
        var state = new SiftingProgress();
        for (int i = 0; i < 7; i++) assertFalse(state.advance(1, 2, false, true));
        assertEquals(7, state.progress());
        assertTrue(state.advance(1, 2, false, true));
        assertEquals(0, state.progress());
    }
    @Test void hasteAndFatigueUseDifferentSourceOffsets() {
        var state = new SiftingProgress();
        for (int i = 0; i < 5; i++) assertFalse(state.advance(2, 3, false, true));
        assertTrue(state.advance(2, 3, false, true));
    }
    @Test void occupiedOutputBlocksEvenCreativeAndDoesNotAdvanceRestoredProgress() {
        var state = new SiftingProgress();
        state.restore(7);
        assertFalse(state.advance(1, 2, true, false));
        assertEquals(7, state.progress());
        assertTrue(state.advance(1, 2, true, true));
        assertEquals(0, state.progress());
    }
    @Test void sourceSevenBitSaturationAndNewInputResetRemainExplicit() {
        var state = new SiftingProgress();
        state.restore(126);
        assertFalse(state.advance(10, 32, false, true));
        assertEquals(127, state.progress());
        state.reset();
        assertEquals(0, state.progress());
    }
}
