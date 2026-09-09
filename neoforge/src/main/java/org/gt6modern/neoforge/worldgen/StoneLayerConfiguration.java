// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Set;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import org.gt6modern.core.worldgen.StoneLayerOreSettings;

/** Backward-compatible empty configuration with default-on source site settings. */
public record StoneLayerConfiguration(StoneLayerOreSettings settings) implements FeatureConfiguration {
    public static final StoneLayerConfiguration DEFAULT =
        new StoneLayerConfiguration(StoneLayerOreSettings.DEFAULT);
    public static final Codec<StoneLayerConfiguration> CODEC = RecordCodecBuilder.create(instance ->
        instance.group(
            Codec.BOOL.optionalFieldOf("enabled", true)
                .forGetter(value -> value.settings().enabled()),
            Codec.STRING.listOf().optionalFieldOf("disabled_sites", List.of())
                .forGetter(value -> value.settings().disabledSites().stream().sorted().toList())
        ).apply(instance, (enabled, disabled) ->
            new StoneLayerConfiguration(new StoneLayerOreSettings(enabled, Set.copyOf(disabled)))));
}
