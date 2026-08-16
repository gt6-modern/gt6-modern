// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DisconnectedPayloadTest {
    @Test
    void disconnectedSenderIsRejectedEvenWhenAllTargetFactsAreOtherwiseValid() {
        SteamEngineControlValidation disconnected = new SteamEngineControlValidation(
            false,
            true,
            false,
            true,
            true,
            1.0D,
            true,
            true
        );

        assertEquals(SteamEngineControlDecision.REJECT_PLAYER, disconnected.decision());
    }
}
