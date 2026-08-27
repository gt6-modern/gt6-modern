// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.machine;

import static org.junit.jupiter.api.Assertions.*;

import org.gt6modern.core.energy.StarterEnergyTypes;
import org.junit.jupiter.api.Test;

class HandCrankStateTest {
    @Test
    void defaultPlayerPulseIsNegativeSixteenRuWhileNominalOfferIsSixteen() {
        HandCrankState state = new HandCrankState();
        assertEquals(0, HandCrankState.nominalRuOffer(state.active()));
        state.activate();
        assertEquals(16, HandCrankState.nominalRuOffer(state.active()));
        var packet = state.tickPlayer(HandCrankState.PlayerEffort.DEFAULT).orElseThrow();
        assertEquals(StarterEnergyTypes.KINETIC_ROTATION, packet.energyType());
        assertEquals(-16, packet.signedSize(), "default player must not regress to -8 or +16");
        assertEquals(1, packet.packetCount());
        assertFalse(state.active());
        assertTrue(state.tickPlayer(HandCrankState.PlayerEffort.DEFAULT).isEmpty());
    }

    @Test
    void potionNormalizedFactorsPreserveLegacyCeilingAndPacketAmount() {
        HandCrankState state = new HandCrankState(true);
        var weakness = state.tickPlayer(new HandCrankState.PlayerEffort(2, 2, 1)).orElseThrow();
        assertEquals(-8, weakness.signedSize());
        state.activate();
        var strength = state.tickPlayer(new HandCrankState.PlayerEffort(3, 1, 1)).orElseThrow();
        assertEquals(-24, strength.signedSize());
        state.activate();
        var haste = state.tickPlayer(new HandCrankState.PlayerEffort(2, 1, 2)).orElseThrow();
        assertEquals(-16, haste.signedSize());
        assertEquals(2, haste.packetCount());
    }

    @Test
    void rejectsImpossiblePlayerFactors() {
        assertThrows(IllegalArgumentException.class, () -> new HandCrankState.PlayerEffort(0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new HandCrankState.PlayerEffort(1, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new HandCrankState.PlayerEffort(1, 1, 0));
    }
}
