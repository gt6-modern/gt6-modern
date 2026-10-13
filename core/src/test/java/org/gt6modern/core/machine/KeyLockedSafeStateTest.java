// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class KeyLockedSafeStateTest {
    @Test void blankSafeStartsClosedAndZeroCannotBindOrToggle() {
        var state = new KeyLockedSafeState();
        assertEquals(0, state.keyId()); assertFalse(state.opened()); assertFalse(state.canCloneKey());
        assertFalse(state.useKey(0)); assertEquals(0, state.keyId()); assertFalse(state.opened());
    }
    @Test void firstNonzeroKeyBindsAndMatchingKeysToggleWithoutAnyOwner() {
        for (long key : new long[] {1, -1, Long.MAX_VALUE, Long.MIN_VALUE}) {
            var state = new KeyLockedSafeState();
            assertTrue(state.useKey(key)); assertEquals(key, state.keyId()); assertTrue(state.opened());
            assertTrue(state.canCloneKey());
            assertTrue(state.useKey(key)); assertFalse(state.opened()); assertFalse(state.canCloneKey());
            assertTrue(state.useKey(key)); assertTrue(state.opened());
        }
    }
    @Test void wrongOrBlankKeyLeavesBothOpenAndClosedStatesAlone() {
        var state = new KeyLockedSafeState(); state.useKey(41);
        for (boolean opened : new boolean[] {true, false}) {
            state.load(41, opened);
            assertFalse(state.useKey(42)); assertFalse(state.useKey(0));
            assertEquals(41, state.keyId()); assertEquals(opened, state.opened());
        }
    }
    @Test void worldStateRestoresOpenAndClosedLocksAndCloneQueriesNeverToggle() {
        var state = new KeyLockedSafeState();
        state.load(712, true);
        assertTrue(state.canCloneKey()); assertTrue(state.canCloneKey());
        assertTrue(state.opened()); assertEquals(712, state.keyId());
        state.load(712, false); assertFalse(state.canCloneKey()); assertFalse(state.opened());
    }
}
