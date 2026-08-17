// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class Gt6OreVeinFeatureConfigurationTest {
    @Test
    void catalogIdentityRoundTripsThroughTheConfiguredFeatureCodec() {
        Gt6OreVeinFeatureConfiguration decoded =
            Gt6OreVeinFeatureConfiguration.CODEC.parse(
                JsonOps.INSTANCE,
                JsonParser.parseString("{\"catalog\":\"gt6modern:starter_overworld\"}")
            ).result().orElseThrow();

        assertEquals(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "starter_overworld"),
            decoded.catalog()
        );
        assertEquals(3, decoded.gridSpacingChunks());
        assertTrue(
            Gt6OreVeinFeatureConfiguration.CODEC.encodeStart(JsonOps.INSTANCE, decoded)
                .result()
                .orElseThrow()
                .getAsJsonObject()
                .has("catalog")
        );

        Gt6OreVeinFeatureConfiguration tuned =
            Gt6OreVeinFeatureConfiguration.CODEC.parse(
                JsonOps.INSTANCE,
                JsonParser.parseString(
                    "{\"catalog\":\"gt6modern:starter_overworld\"," +
                        "\"grid_spacing_chunks\":5}"
                )
            ).result().orElseThrow();
        assertEquals(5, tuned.gridSpacingChunks());
    }
}
