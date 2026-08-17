// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** Data-pack-facing reference to a code-validated pure-core vein catalog. */
public record Gt6OreVeinFeatureConfiguration(
    ResourceLocation catalog,
    int gridSpacingChunks
) implements FeatureConfiguration {
    public static final Codec<Gt6OreVeinFeatureConfiguration> CODEC =
        RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("catalog")
                .forGetter(Gt6OreVeinFeatureConfiguration::catalog),
            Codec.intRange(1, 64).optionalFieldOf(
                "grid_spacing_chunks",
                org.gt6modern.core.worldgen.OreVeinRegion.LEGACY_GRID_SPACING_CHUNKS
            ).forGetter(Gt6OreVeinFeatureConfiguration::gridSpacingChunks)
        ).apply(instance, Gt6OreVeinFeatureConfiguration::new));

    public Gt6OreVeinFeatureConfiguration {
        Objects.requireNonNull(catalog, "catalog");
        if (gridSpacingChunks < 1 || gridSpacingChunks > 64) {
            throw new IllegalArgumentException("Grid spacing must be between 1 and 64 chunks");
        }
    }
}
