// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import org.gt6modern.core.worldgen.ClayPitCandidate;

/** Data-pack-facing parameters shared by the reviewed vanilla and colored clay pits. */
public record ClayPitFeatureConfiguration(
    int chance,
    int divider,
    int maximumLayers,
    int upperSeaLevelOffset,
    int lowerSeaLevelOffset,
    ResourceLocation targetBlock,
    long selectionSalt
) implements FeatureConfiguration {
    private static final ResourceLocation VANILLA_CLAY = ResourceLocation.withDefaultNamespace(
        "clay"
    );
    private static final Codec<Long> NON_ZERO_SALT_CODEC = Codec.LONG.validate(salt ->
        salt == 0L
            ? DataResult.error(() -> "Clay-pit selection salt must not be zero")
            : DataResult.success(salt)
    );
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
                .forGetter(ClayPitFeatureConfiguration::lowerSeaLevelOffset),
            ClayPitTargetResolver.CODEC.optionalFieldOf("target_block", VANILLA_CLAY)
                .forGetter(ClayPitFeatureConfiguration::targetBlock),
            NON_ZERO_SALT_CODEC.optionalFieldOf(
                "selection_salt",
                ClayPitCandidate.VANILLA_SELECTION_SALT
            ).forGetter(ClayPitFeatureConfiguration::selectionSalt)
        ).apply(instance, ClayPitFeatureConfiguration::new));

    public ClayPitFeatureConfiguration {
        Objects.requireNonNull(targetBlock, "targetBlock");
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
        ClayPitTargetResolver.requireValid(targetBlock);
        if (selectionSalt == 0L) {
            throw new IllegalArgumentException("Clay-pit selection salt must not be zero");
        }
    }
}
