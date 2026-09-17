// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MultiblockFormedStateTest {

    @Test
    void unformedIsTheDefaultState() {
        MultiblockFormedState s = MultiblockFormedState.UNFORMED;
        assertFalse(s.formed());
        assertEquals(0, s.design());
        assertEquals(0, s.mode());
    }

    @Test
    void packedRoundTripPreservesAllFacts() {
        MultiblockFormedState s = MultiblockFormedState.of(1234567, 42);
        MultiblockFormedState back = MultiblockFormedState.unpack(s.packed());
        assertTrue(back.formed());
        assertEquals(1234567, back.design());
        assertEquals(42, back.mode());
    }

    @Test
    void unformedPacksToZero() {
        assertEquals(0L, MultiblockFormedState.UNFORMED.packed());
    }

    @Test
    void negativeDesignOrModeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new MultiblockFormedState(true, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> new MultiblockFormedState(true, 0, -1));
    }

    @Test
    void withFormedKeepsDesignAndMode() {
        MultiblockFormedState s = MultiblockFormedState.of(5, 6).withFormed(false);
        assertFalse(s.formed());
        assertEquals(5, s.design());
        assertEquals(6, s.mode());
    }

    @Test
    void maxValuesSurviveThePacking() {
        MultiblockFormedState s = new MultiblockFormedState(true, Integer.MAX_VALUE, Integer.MAX_VALUE);
        MultiblockFormedState back = MultiblockFormedState.unpack(s.packed());
        assertEquals(Integer.MAX_VALUE, back.design());
        assertEquals(Integer.MAX_VALUE, back.mode());
    }
}
