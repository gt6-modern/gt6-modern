// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * ISSUE-185 follow-up: locks the decision-path precedence order and the
 * non-finite distance guards that the moved test classes left implicit.
 */
class SteamEngineControlDecisionPathTest {
    @Test
    void simultaneousFaultsCollapseToTheEarliestDecisionInChecksOrder() {
        // Player faults outrank position, chunk, distance, permission, target.
        assertEquals(
            SteamEngineControlDecision.REJECT_PLAYER,
            brokenEverything().decision()
        );
        // Position outranks unloaded chunk, distance, permission and target.
        assertEquals(
            SteamEngineControlDecision.REJECT_POSITION,
            new SteamEngineControlValidation(
                true, true, false, false, false,
                Double.POSITIVE_INFINITY, false, false
            ).decision()
        );
        // Unloaded chunk outranks distance, permission and target.
        assertEquals(
            SteamEngineControlDecision.REJECT_UNLOADED_CHUNK,
            new SteamEngineControlValidation(
                true, true, false, true, false,
                Double.POSITIVE_INFINITY, false, false
            ).decision()
        );
        // Distance outranks permission and target.
        assertEquals(
            SteamEngineControlDecision.REJECT_DISTANCE,
            new SteamEngineControlValidation(
                true, true, false, true, true,
                Double.POSITIVE_INFINITY, false, false
            ).decision()
        );
        // Permission outranks target.
        assertEquals(
            SteamEngineControlDecision.REJECT_PERMISSION,
            new SteamEngineControlValidation(
                true, true, false, true, true, 1.0D, false, false
            ).decision()
        );
    }

    @Test
    void nonFiniteDistancesAreRejectedRegardlessOfSign() {
        assertEquals(
            SteamEngineControlDecision.REJECT_DISTANCE,
            new SteamEngineControlValidation(
                true, true, false, true, true,
                Double.POSITIVE_INFINITY, true, true
            ).decision()
        );
        assertEquals(
            SteamEngineControlDecision.REJECT_DISTANCE,
            new SteamEngineControlValidation(
                true, true, false, true, true,
                Double.NEGATIVE_INFINITY, true, true
            ).decision()
        );
    }

    private static SteamEngineControlValidation brokenEverything() {
        return new SteamEngineControlValidation(
            false,   // disconnected
            false,   // dead
            true,    // spectator
            false,   // outside the world
            false,   // chunk unloaded
            Double.NaN,
            false,   // no permission
            false    // not an engine
        );
    }
}
