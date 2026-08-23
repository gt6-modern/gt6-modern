// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import org.gt6modern.core.worldgen.SurfaceRockDefinition;

/** Data-pack-facing scheduling parameters for the Overworld surface-rock pass. */
public record SurfaceRockFeatureConfiguration(int amount, int probability)
    implements FeatureConfiguration {
    public static final Codec<SurfaceRockFeatureConfiguration> CODEC =
        RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, SurfaceRockDefinition.MAX_AMOUNT).fieldOf("amount")
                .forGetter(SurfaceRockFeatureConfiguration::amount),
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf("probability")
                .forGetter(SurfaceRockFeatureConfiguration::probability)
        ).apply(instance, SurfaceRockFeatureConfiguration::new));

    public SurfaceRockFeatureConfiguration {
        if (amount < 1 || amount > SurfaceRockDefinition.MAX_AMOUNT) {
            throw new IllegalArgumentException(
                "Surface-rock amount must be between one and "
                    + SurfaceRockDefinition.MAX_AMOUNT
            );
        }
        if (probability < 1) {
            throw new IllegalArgumentException(
                "Surface-rock probability must be at least one"
            );
        }
    }
}
