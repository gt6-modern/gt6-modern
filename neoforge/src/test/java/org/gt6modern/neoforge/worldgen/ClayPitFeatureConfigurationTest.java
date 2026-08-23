// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

class ClayPitFeatureConfigurationTest {
    @Test
    void legacyDefaultsRoundTripThroughTheConfiguredFeatureCodec() {
        ClayPitFeatureConfiguration decoded = ClayPitFeatureConfiguration.CODEC.parse(
            JsonOps.INSTANCE,
            JsonParser.parseString("{\"chance\":1,\"divider\":320}")
        ).result().orElseThrow();

        assertEquals(1, decoded.chance());
        assertEquals(320, decoded.divider());
        assertEquals(7, decoded.maximumLayers());
        assertEquals(16, decoded.upperSeaLevelOffset());
        assertEquals(8, decoded.lowerSeaLevelOffset());
        assertFalse(
            ClayPitFeatureConfiguration.CODEC.encodeStart(JsonOps.INSTANCE, decoded)
                .result().orElseThrow().getAsJsonObject().entrySet().isEmpty()
        );
    }

    @Test
    void rejectsChanceAboveDivider() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new ClayPitFeatureConfiguration(2, 1, 7, 16, 8)
        );
    }
}
