// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** Data-pack-facing reference to a code-validated pure-core small-ore catalog. */
public record Gt6SmallOreFeatureConfiguration(ResourceLocation catalog)
    implements FeatureConfiguration {
    public static final Codec<Gt6SmallOreFeatureConfiguration> CODEC =
        RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("catalog")
                .forGetter(Gt6SmallOreFeatureConfiguration::catalog)
        ).apply(instance, Gt6SmallOreFeatureConfiguration::new));

    public Gt6SmallOreFeatureConfiguration {
        Objects.requireNonNull(catalog, "catalog");
    }
}
