// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.List;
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
        org.gt6modern.neoforge.registration.Gt6Blocks.coloredClayPitBlocks();
        for (var definition : OverworldColoredClayPits.definitions()) {
            ClayPitFeatureConfiguration expected = new ClayPitFeatureConfiguration(
                1,
                320,
                7,
                16,
                8,
                ResourceLocation.parse(definition.targetBlock().toString()),
                definition.selectionSalt()
            );

            var encoded = ClayPitFeatureConfiguration.CODEC.encodeStart(JsonOps.INSTANCE, expected)
                .result().orElseThrow();
            assertEquals(
                expected,
                ClayPitFeatureConfiguration.CODEC.parse(JsonOps.INSTANCE, encoded)
                    .result().orElseThrow()
            );
        }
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
    void codecAndConstructorRejectUnknownAndEveryAirTarget() {
        for (ResourceLocation invalid : List.of(
            ResourceLocation.fromNamespaceAndPath("gt6modern", "not_registered"),
            ResourceLocation.withDefaultNamespace("air"),
            ResourceLocation.withDefaultNamespace("cave_air"),
            ResourceLocation.withDefaultNamespace("void_air")
        )) {
            JsonObject encoded = baseConfiguration();
            encoded.addProperty("target_block", invalid.toString());
            assertTrue(
                ClayPitFeatureConfiguration.CODEC.parse(JsonOps.INSTANCE, encoded)
                    .error().isPresent(),
                () -> "Codec accepted invalid target " + invalid
            );
            assertThrows(
                IllegalArgumentException.class,
                () -> new ClayPitFeatureConfiguration(
                    1, 320, 7, 16, 8, invalid, ClayPitCandidate.VANILLA_SELECTION_SALT
                )
            );
        }
    }

    @Test
    void codecAndConstructorRejectZeroSalt() {
        JsonObject encoded = baseConfiguration();
        encoded.addProperty("selection_salt", 0L);
        assertTrue(
            ClayPitFeatureConfiguration.CODEC.parse(JsonOps.INSTANCE, encoded)
                .error().isPresent()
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

    private static JsonObject baseConfiguration() {
        JsonObject encoded = new JsonObject();
        encoded.addProperty("chance", 1);
        encoded.addProperty("divider", 320);
        return encoded;
    }
}
