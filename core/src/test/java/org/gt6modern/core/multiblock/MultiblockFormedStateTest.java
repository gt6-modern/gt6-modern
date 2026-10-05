// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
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

    /**
     * Pins the accepted save layout bit by bit: bit 0 = formed, bits 1..32 = design, bits 33..63 =
     * mode. A shift or mask change reinterprets existing saves, so this test asserts the exact packed
     * value and each field's bit range instead of only round-tripping.
     */
    @Test
    void packedLayoutIsPinnedBitByBit() {
        MultiblockFormedState state = MultiblockFormedState.of(5, 6);
        // Hand-computed: bit0 + (5 << 1) + (6 << 33) = 1 + 10 + 51_539_607_552
        assertEquals(51_539_607_563L, state.packed());

        assertEquals(1L, state.packed() & 1L, "formed must be bit 0");
        assertEquals(5L, (state.packed() >>> 1) & 0xFFFFFFFFL, "design must start at bit 1");
        assertEquals(6L, (state.packed() >>> 33) & 0x7FFFFFFFL, "mode must start at bit 33");

        assertEquals(0L, MultiblockFormedState.UNFORMED.packed(), "UNFORMED must be all zero");
        assertEquals(1L, MultiblockFormedState.of(5, 6).packed() & 1L);
    }

    @Test
    void designAndModeOccupyDisjointBitRanges() {
        long designOnly = MultiblockFormedState.of(1, 0).packed();
        long modeOnly = MultiblockFormedState.of(0, 1).packed();

        assertNotEquals(designOnly, modeOnly, "the same value in either field must not collide");
        assertEquals(1L << 1, designOnly & ~1L, "design=1 lands in the low segment");
        assertEquals(1L << 33, modeOnly & ~1L, "mode=1 lands in the high segment");
        assertEquals(MultiblockFormedState.of(1, 1).packed(), designOnly | modeOnly,
            "the two fields must not overlap");
    }

    /**
     * Measured, not assumed: {@code mode} is a 31-bit field (bits 33..63) while the constructor admits
     * every non-negative int, whose maximum {@link Integer#MAX_VALUE} is exactly 31 bits wide. So the
     * largest admitted value fills the field without losing a bit - there is no silent truncation to
     * pin, and the asymmetric width (design 32 bits, mode 31 bits) is sufficient for both domains.
     */
    @Test
    void modeFieldCoversTheWholeAdmittedRange() {
        MultiblockFormedState maxMode = new MultiblockFormedState(true, 0, Integer.MAX_VALUE);

        assertEquals(1L, maxMode.packed() & 1L);
        assertEquals(0x7FFFFFFFL << 33, maxMode.packed() & ~1L,
            "Integer.MAX_VALUE must fill bits 33..63, top bit included");
        assertEquals(Integer.MAX_VALUE, MultiblockFormedState.unpack(maxMode.packed()).mode());
    }
}
