// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.gt6modern.core.worldgen.SurfaceRockDefinition;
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
        assertEquals(
            1,
            decode("{\"amount\":1,\"probability\":1}").amount()
        );
        assertEquals(
            SurfaceRockDefinition.MAX_AMOUNT,
            decode("{\"amount\":256,\"probability\":3}").amount()
        );
        assertTrue(codecRejects("{\"amount\":0,\"probability\":3}"));
        assertTrue(codecRejects("{\"amount\":257,\"probability\":3}"));
        assertThrows(
            IllegalArgumentException.class,
            () -> new SurfaceRockFeatureConfiguration(0, 3)
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new SurfaceRockFeatureConfiguration(
                SurfaceRockDefinition.MAX_AMOUNT + 1,
                3
            )
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new SurfaceRockFeatureConfiguration(2, 0)
        );
    }

    private static SurfaceRockFeatureConfiguration decode(String json) {
        return SurfaceRockFeatureConfiguration.CODEC.parse(
            JsonOps.INSTANCE,
            JsonParser.parseString(json)
        ).result().orElseThrow();
    }

    private static boolean codecRejects(String json) {
        return SurfaceRockFeatureConfiguration.CODEC.parse(
            JsonOps.INSTANCE,
            JsonParser.parseString(json)
        ).error().isPresent();
    }
}
