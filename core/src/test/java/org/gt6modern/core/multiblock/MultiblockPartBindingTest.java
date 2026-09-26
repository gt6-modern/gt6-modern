// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

class MultiblockPartBindingTest {

    @Test
    void unboundIsTheDefaultAndIsAllZero() {
        MultiblockPartBinding b = MultiblockPartBinding.UNBOUND;
        assertFalse(b.bound());
        assertEquals(0L, b.controllerPos());
        assertEquals(0, b.design());
        assertEquals(0, b.mode());
    }

    @Test
    void boundBindingCarriesControllerDesignAndMode() {
        MultiblockPartBinding b = MultiblockPartBinding.of("coke_oven", 0x0102030405060708L, 7, 9);
        assertTrue(b.bound());
        assertEquals("coke_oven", b.structureId());
        assertEquals(0x0102030405060708L, b.controllerPos());
        assertEquals(7, b.design());
        assertEquals(9, b.mode());
    }

    @Test
    void packedFlagsRoundTripDesignAndMode() {
        MultiblockPartBinding b = MultiblockPartBinding.of("s", 123L, Integer.MAX_VALUE, 12345);
        MultiblockPartBinding back = new MultiblockPartBinding("s", 123L,
                (int) ((b.packedFlags() >>> 1) & 0xFFFFFFFFL),
                (int) ((b.packedFlags() >>> 33) & 0x7FFFFFFFL));
        assertEquals(b, back);
    }

    @Test
    void unboundMustBeAllZero() {
        assertThrows(IllegalArgumentException.class, () -> new MultiblockPartBinding(null, 5L, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new MultiblockPartBinding(null, 0L, 1, 0));
    }

    @Test
    void boundRequiresAPositiveControllerPosition() {
        assertThrows(IllegalArgumentException.class, () -> new MultiblockPartBinding("s", 0L, 0, 0));
    }

    @Test
    void unboundFactoryReturnsCanonicalUnbound() {
        assertEquals(MultiblockPartBinding.UNBOUND,
                MultiblockPartBinding.of("s", 1L, 0, 0).unbound());
    }
}
