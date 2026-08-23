// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** Data-pack-facing parameters for the reviewed vanilla-clay pit. */
public record ClayPitFeatureConfiguration(
    int chance,
    int divider,
    int maximumLayers,
    int upperSeaLevelOffset,
    int lowerSeaLevelOffset
) implements FeatureConfiguration {
    public static final Codec<ClayPitFeatureConfiguration> CODEC =
        RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("chance")
                .forGetter(ClayPitFeatureConfiguration::chance),
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf("divider")
                .forGetter(ClayPitFeatureConfiguration::divider),
            Codec.intRange(1, 64).optionalFieldOf("maximum_layers", 7)
                .forGetter(ClayPitFeatureConfiguration::maximumLayers),
            Codec.intRange(0, 64).optionalFieldOf("upper_sea_level_offset", 16)
                .forGetter(ClayPitFeatureConfiguration::upperSeaLevelOffset),
            Codec.intRange(0, 64).optionalFieldOf("lower_sea_level_offset", 8)
                .forGetter(ClayPitFeatureConfiguration::lowerSeaLevelOffset)
        ).apply(instance, ClayPitFeatureConfiguration::new));

    public ClayPitFeatureConfiguration {
        if (chance < 0 || divider <= 0 || chance > divider) {
            throw new IllegalArgumentException("Chance must be between zero and divider");
        }
        if (maximumLayers < 1 || maximumLayers > 64) {
            throw new IllegalArgumentException("Maximum layers must be between 1 and 64");
        }
        if (upperSeaLevelOffset < 0 || upperSeaLevelOffset > 64
            || lowerSeaLevelOffset < 0 || lowerSeaLevelOffset > 64) {
            throw new IllegalArgumentException("Sea-level offsets must be between 0 and 64");
        }
    }
}
