// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import com.mojang.serialization.Codec;
import org.gt6modern.core.worldgen.OverworldSurfaceWaters;

/**
 * T127G task 10 (D097): the configuration of one surface-water pass -
 * which of the three legacy registrations (ocean.seawater /
 * river.riverwater / swamp.dirtywater) the placed feature executes.
 * Serialized as the lower-case kind name ("ocean" / "river" / "swamp").
 */
public record SurfaceWaterFeatureConfiguration(OverworldSurfaceWaters.Kind kind)
        implements net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration {

    public static final Codec<SurfaceWaterFeatureConfiguration> CODEC =
        Codec.STRING.fieldOf("kind").xmap(
            SurfaceWaterFeatureConfiguration::parse,
            config -> config.kind().name().toLowerCase(java.util.Locale.ROOT)
        ).codec();

    private static SurfaceWaterFeatureConfiguration parse(String value) {
        return new SurfaceWaterFeatureConfiguration(
            OverworldSurfaceWaters.Kind.valueOf(value.toUpperCase(java.util.Locale.ROOT))
        );
    }
}
