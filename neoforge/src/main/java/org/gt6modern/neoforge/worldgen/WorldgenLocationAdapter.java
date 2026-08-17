// SPDX-License-Identifier: LGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Collection;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.WorldgenLocation;

/** Converts registry-backed 1.21.1 world identities into pure-core snapshots. */
public final class WorldgenLocationAdapter {
    private WorldgenLocationAdapter() {
    }

    public static WorldgenLocation from(WorldGenLevel level, BlockPos biomeSample) {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(biomeSample, "biomeSample");
        ServerLevel serverLevel = level.getLevel();
        Holder<Biome> biome = level.getBiome(biomeSample);
        ResourceLocation biomeId = biome.unwrapKey()
            .orElseThrow(() -> new IllegalStateException(
                "World generation returned an unregistered biome"
            ))
            .location();
        return fromRegistryIdentities(
            serverLevel.dimension().location(),
            serverLevel.dimensionTypeRegistration().tags()
                .map(TagKey::location)
                .toList(),
            biomeId,
            biome.tags().map(TagKey::location).toList()
        );
    }

    static WorldgenLocation fromRegistryIdentities(
        ResourceLocation dimensionId,
        Collection<ResourceLocation> dimensionTypeTags,
        ResourceLocation biomeId,
        Collection<ResourceLocation> biomeTags
    ) {
        Objects.requireNonNull(dimensionTypeTags, "dimensionTypeTags");
        Objects.requireNonNull(biomeTags, "biomeTags");
        return new WorldgenLocation(
            adapt(Objects.requireNonNull(dimensionId, "dimensionId")),
            dimensionTypeTags.stream().map(WorldgenLocationAdapter::adapt).collect(
                java.util.stream.Collectors.toUnmodifiableSet()
            ),
            adapt(Objects.requireNonNull(biomeId, "biomeId")),
            biomeTags.stream().map(WorldgenLocationAdapter::adapt).collect(
                java.util.stream.Collectors.toUnmodifiableSet()
            )
        );
    }

    public static NamespacedId adapt(ResourceLocation id) {
        return new NamespacedId(id.getNamespace(), id.getPath());
    }
}
