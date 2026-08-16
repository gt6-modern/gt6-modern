// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SteamEngineControlValidationTest {
    @Test
    void allowsOnlyLiveNearbyAuthorizedPlayersAndLoadedEngineTargets() {
        assertEquals(SteamEngineControlDecision.ALLOW, valid().decision());
        assertEquals(
            SteamEngineControlDecision.ALLOW,
            context(true, false, true, true, 64.0D, true, true).decision()
        );
        assertEquals(
            SteamEngineControlDecision.REJECT_PLAYER,
            context(false, false, true, true, 1.0D, true, true).decision()
        );
        assertEquals(
            SteamEngineControlDecision.REJECT_PLAYER,
            context(true, true, true, true, 1.0D, true, true).decision()
        );
        assertEquals(
            SteamEngineControlDecision.REJECT_POSITION,
            context(true, false, false, false, 1.0D, false, false).decision()
        );
        assertEquals(
            SteamEngineControlDecision.REJECT_UNLOADED_CHUNK,
            context(true, false, true, false, 1.0D, true, false).decision()
        );
        assertEquals(
            SteamEngineControlDecision.REJECT_DISTANCE,
            context(true, false, true, true, 64.0001D, true, true).decision()
        );
        assertEquals(
            SteamEngineControlDecision.REJECT_DISTANCE,
            context(true, false, true, true, Double.NaN, true, true).decision()
        );
        assertEquals(
            SteamEngineControlDecision.REJECT_PERMISSION,
            context(true, false, true, true, 1.0D, false, true).decision()
        );
        assertEquals(
            SteamEngineControlDecision.REJECT_TARGET,
            context(true, false, true, true, 1.0D, true, false).decision()
        );
    }

    private static SteamEngineControlValidation valid() {
        return context(true, false, true, true, 1.0D, true, true);
    }

    private static SteamEngineControlValidation context(
        boolean alive,
        boolean spectator,
        boolean inWorld,
        boolean loaded,
        double distanceSquared,
        boolean mayInteract,
        boolean engine
    ) {
        return new SteamEngineControlValidation(
            alive,
            spectator,
            inWorld,
            loaded,
            distanceSquared,
            mayInteract,
            engine
        );
    }
}
