// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class SurfaceRockPayloadTest {
    @Test
    void payloadNamesRoundTripAndRejectUnknownState() {
        for (SurfaceRockPayload payload : SurfaceRockPayload.values()) {
            assertEquals(payload, SurfaceRockPayload.parse(payload.serializedName()));
        }
        assertThrows(IllegalArgumentException.class, () -> SurfaceRockPayload.parse("moon_rock"));
    }
}
