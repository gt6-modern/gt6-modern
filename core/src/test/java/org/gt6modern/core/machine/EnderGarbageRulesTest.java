// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class EnderGarbageRulesTest {
    @Test void exactNaturalPhase() {
        for (long tick = 0; tick < 350; tick++) {
            assertEquals(tick == 50 || tick == 150 || tick == 250,
                EnderGarbageRules.shouldTrash(tick, false, false));
        }
        assertFalse(EnderGarbageRules.shouldTrash(-50, false, false));
    }
    @Test void neighborTriggerAndRedstoneGate() {
        assertTrue(EnderGarbageRules.shouldTrash(1, true, false));
        assertFalse(EnderGarbageRules.shouldTrash(50, false, true));
        assertFalse(EnderGarbageRules.shouldTrash(50, true, true));
        assertFalse(EnderGarbageRules.shouldTrash(1, true, true));
    }
    @Test void saturatesWithoutOverflowOrLosingOrdinaryAmounts() {
        assertEquals(42, EnderGarbageRules.saturatedAdd(17, 25));
        assertEquals(Long.MAX_VALUE, EnderGarbageRules.saturatedAdd(Long.MAX_VALUE, 1));
        assertEquals(Long.MAX_VALUE, EnderGarbageRules.saturatedAdd(Long.MAX_VALUE - 2, 2));
        assertEquals(Long.MAX_VALUE, EnderGarbageRules.saturatedAdd(Long.MAX_VALUE - 2, 3));
        assertEquals(Long.MAX_VALUE, EnderGarbageRules.saturatedAdd(0, Long.MAX_VALUE));
        assertEquals(0, EnderGarbageRules.saturatedAdd(0, 0));
    }
    @Test void rejectsNegativeQuantities() {
        assertThrows(IllegalArgumentException.class, () -> EnderGarbageRules.saturatedAdd(-1, 1));
        assertThrows(IllegalArgumentException.class, () -> EnderGarbageRules.saturatedAdd(1, -1));
    }
}
