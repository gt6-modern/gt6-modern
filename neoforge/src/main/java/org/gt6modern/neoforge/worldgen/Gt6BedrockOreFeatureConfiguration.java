// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** Data-pack-facing reference to a code-validated pure-core bedrock-ore catalog. */
public record Gt6BedrockOreFeatureConfiguration(ResourceLocation catalog)
    implements FeatureConfiguration {
    public static final Codec<Gt6BedrockOreFeatureConfiguration> CODEC =
        RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("catalog")
                .forGetter(Gt6BedrockOreFeatureConfiguration::catalog)
        ).apply(instance, Gt6BedrockOreFeatureConfiguration::new));

    public Gt6BedrockOreFeatureConfiguration {
        Objects.requireNonNull(catalog, "catalog");
    }
}
