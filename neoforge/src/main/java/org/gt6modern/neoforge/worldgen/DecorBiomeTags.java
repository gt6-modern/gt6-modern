// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import org.gt6modern.core.registry.NamespacedId;
import org.gt6modern.core.worldgen.DecorBiomeGroup;

/** T127G task 10 (D097): the decor biome tag lookup (static, immutable). */
final class DecorBiomeTags {
    private static final Map<DecorBiomeGroup, TagKey<Biome>> TAGS = build();

    private DecorBiomeTags() {
    }

    static TagKey<Biome> of(DecorBiomeGroup group) {
        return TAGS.get(group);
    }

    private static Map<DecorBiomeGroup, TagKey<Biome>> build() {
        Map<DecorBiomeGroup, TagKey<Biome>> tags =
            new EnumMap<>(DecorBiomeGroup.class);
        for (DecorBiomeGroup group : DecorBiomeGroup.values()) {
            NamespacedId tagId = group.tagId();
            tags.put(
                group,
                TagKey.create(
                    Registries.BIOME,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        tagId.namespace(), tagId.path()
                    )
                )
            );
        }
        return java.util.Collections.unmodifiableMap(tags);
    }
}
