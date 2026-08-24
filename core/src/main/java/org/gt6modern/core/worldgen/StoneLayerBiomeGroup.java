// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import org.gt6modern.core.registry.NamespacedId;

/**
 * T127G task 8 (D094): the legacy biome-name groups referenced by the
 * migrated {@code StoneLayerOres} sites (legacy {@code CS.java} L248-L296
 * {@code BIOMES_*} {@code BiomeNameSet} constants).
 *
 * <p>Legacy matched 1.7.10 biome objects and mod-biome display names
 * (StoneLayerOres.java L87 {@code mTargetBiomes.contains(aBiome)}); the
 * modern counterpart is a namespaced biome tag
 * ({@code gt6modern:stone_layer_biomes/<group>}) whose membership is the
 * 1.21.1 successor mapping of the vanilla 1.7.10 members, recorded in
 * {@code neoforge/src/main/resources/data/gt6modern/tags/worldgen/biome/}
 * and locked by {@code StoneLayerBiomeTagsTest}. Groups whose legacy
 * membership is entirely mod biomes (VOLCANIC, MAGICAL, RADIOACTIVE) map to
 * intentionally empty tags: in a clean modern install those sites never
 * fire, exactly as in a clean 1.7.10 install without the host mods.</p>
 */
public enum StoneLayerBiomeGroup {
    MOUNTAINS,
    JUNGLE,
    VOLCANIC,
    FROZEN,
    TAIGA,
    DESERT,
    PLAINS,
    SWAMP,
    OCEAN,
    OCEAN_BEACH,
    RIVER_LAKE,
    FOREST,
    DARK_FOREST,
    MAGICAL,
    RADIOACTIVE,
    MESA,
    SAVANNA,
    SHROOM,
    WOODS;

    private final NamespacedId tagId;

    StoneLayerBiomeGroup() {
        this.tagId = NamespacedId.parse(
            "gt6modern:stone_layer_biomes/" + name().toLowerCase(java.util.Locale.ROOT)
        );
    }

    /** The biome tag identity used by the NeoForge feature and the resource pack. */
    public NamespacedId tagId() {
        return tagId;
    }
}
