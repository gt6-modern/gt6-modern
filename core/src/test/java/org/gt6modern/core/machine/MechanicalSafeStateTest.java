// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class MechanicalSafeStateTest {
    private static final UUID OWNER = UUID.fromString("4cbb55d1-89bb-4d8d-96cb-62064d9cd870");
    private static final UUID OTHER = UUID.fromString("851f6b47-964d-4cd1-8710-d43a651ab062");

    @Test void fixedInventoryMatchesSource() {
        assertEquals(15, MechanicalSafeState.SLOT_COUNT);
        assertEquals(64, MechanicalSafeState.SLOT_LIMIT);
    }

    @Test void permissionQueriesDoNotClaimAnUnownedSafe() {
        var state = new MechanicalSafeState();
        assertTrue(state.permits(OWNER));
        assertTrue(state.permits(OTHER));
        assertTrue(state.permits(null));
        assertNull(state.owner());
        assertTrue(state.allowInteraction(null));
        assertNull(state.owner());
    }

    @Test void firstProtectedInteractionWinsAndCannotBeReplaced() {
        var state = new MechanicalSafeState();
        assertTrue(state.allowInteraction(OWNER));
        assertEquals(OWNER, state.owner());
        assertFalse(state.allowInteraction(OTHER));
        assertFalse(state.allowInteraction(null));
        assertEquals(OWNER, state.owner());
        assertTrue(state.allowInteraction(UUID.fromString(OWNER.toString())));
    }

    @Test void ordinaryPlacementAllowsAnotherPlayerToBecomeTheOwner() {
        var state = new MechanicalSafeState();
        state.placedBy(OWNER, false);
        assertNull(state.owner());
        assertTrue(state.allowInteraction(OTHER));
        assertEquals(OTHER, state.owner());
    }

    @Test void sneakingPlacementClaimsImmediatelyAndNullPlacementCannotClaim() {
        var state = new MechanicalSafeState();
        state.placedBy(null, true);
        assertNull(state.owner());
        state.placedBy(OWNER, true);
        assertEquals(OWNER, state.owner());
        state.placedBy(OTHER, true);
        assertEquals(OWNER, state.owner());
    }

    @Test void savedOwnerRemainsAuthoritativeWithoutAnyOnlineAccountLookup() {
        var state = new MechanicalSafeState();
        state.loadOwner(OWNER);
        assertFalse(state.permits(OTHER));
        assertFalse(state.permits(null));
        assertTrue(state.permits(OWNER));
        state.loadOwner(null);
        assertNull(state.owner());
        assertTrue(state.allowInteraction(OTHER));
    }
}
