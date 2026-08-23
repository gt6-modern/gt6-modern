// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

class SurfaceRockFeatureConfigurationTest {
    @Test
    void reviewedLegacyParametersRoundTripThroughTheCodec() {
        SurfaceRockFeatureConfiguration decoded =
            SurfaceRockFeatureConfiguration.CODEC.parse(
                JsonOps.INSTANCE,
                JsonParser.parseString("{\"amount\":2,\"probability\":3}")
            ).result().orElseThrow();

        assertEquals(2, decoded.amount());
        assertEquals(3, decoded.probability());
        assertEquals(
            2,
            SurfaceRockFeatureConfiguration.CODEC.encodeStart(JsonOps.INSTANCE, decoded)
                .result().orElseThrow().getAsJsonObject().get("amount").getAsInt()
        );
    }

    @Test
    void rejectsInvalidSchedulingParameters() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new SurfaceRockFeatureConfiguration(0, 3)
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new SurfaceRockFeatureConfiguration(2, 0)
        );
    }
}
