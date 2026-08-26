// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import org.gt6modern.core.worldgen.ClayPitCandidate;
import org.gt6modern.core.worldgen.OverworldColoredClayPits;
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
        assertEquals(ResourceLocation.withDefaultNamespace("clay"), decoded.targetBlock());
        assertEquals(ClayPitCandidate.VANILLA_SELECTION_SALT, decoded.selectionSalt());
        assertFalse(
            ClayPitFeatureConfiguration.CODEC.encodeStart(JsonOps.INSTANCE, decoded)
                .result().orElseThrow().getAsJsonObject().entrySet().isEmpty()
        );
    }

    @Test
    void coloredTargetAndSaltRoundTripThroughTheCodec() {
        ClayPitFeatureConfiguration expected = new ClayPitFeatureConfiguration(
            1,
            320,
            7,
            16,
            8,
            ResourceLocation.fromNamespaceAndPath("gt6modern", "brown_clay"),
            OverworldColoredClayPits.BROWN_SELECTION_SALT
        );

        var encoded = ClayPitFeatureConfiguration.CODEC.encodeStart(JsonOps.INSTANCE, expected)
            .result().orElseThrow();
        assertEquals(
            expected,
            ClayPitFeatureConfiguration.CODEC.parse(JsonOps.INSTANCE, encoded)
                .result().orElseThrow()
        );
    }

    @Test
    void rejectsChanceAboveDivider() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new ClayPitFeatureConfiguration(
                2,
                1,
                7,
                16,
                8,
                ResourceLocation.withDefaultNamespace("clay"),
                ClayPitCandidate.VANILLA_SELECTION_SALT
            )
        );
    }

    @Test
    void rejectsAirTargetsAndZeroSalts() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new ClayPitFeatureConfiguration(
                1, 320, 7, 16, 8,
                ResourceLocation.withDefaultNamespace("air"),
                ClayPitCandidate.VANILLA_SELECTION_SALT
            )
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new ClayPitFeatureConfiguration(
                1, 320, 7, 16, 8,
                ResourceLocation.withDefaultNamespace("clay"),
                0L
            )
        );
    }
}
