// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import org.gt6modern.core.registry.NamespacedId;

/**
 * T127G task 10 (D097): the legacy CS.java {@code BIOMES_*} name sets used by
 * the Overworld decoration registrations (trees, ground logs, plants, surface
 * water, black sand, turf, deep-ocean pylons) mapped onto the modern
 * {@code gt6modern:decor_biomes/<group>} biome tags.
 *
 * <p>Mapping policy (D097, following the task-7 {@code stone_layer_biomes}
 * precedent): each legacy set contributes its vanilla members from the pinned
 * 1.7.10 baseline ({@code BiomeGenBase} constants only; the many modded
 * biome-name strings are Overworld-shaped but absent from a clean 1.21.1
 * install and are dropped), translated to their 1.21.1 vanilla successors.
 * The modded names deliberately have no modern member; the intentional
 * coverage difference is recorded in D097.</p>
 */
public enum DecorBiomeGroup {
    /**
     * CS.java BIOMES_OCEAN vanilla members: ocean, frozenOcean, deepOcean.
     * 1.21.1 adds the temperature-qualified ocean biomes; the four deep
     * variants are covered by {@link #DEEP_OCEAN} but also belong to the
     * ocean family in 1.21.1 (deep_ocean IS an is_ocean biome).
     */
    OCEAN("ocean"),
    /** CS.java BIOMES_RIVER vanilla members: river, frozenRiver. */
    RIVER("river"),
    /** CS.java BIOMES_SWAMP vanilla member: swampland (+ 1.21.1 mangrove_swamp). */
    SWAMP("swamp"),
    /**
     * CS.java BIOMES_OCEAN_BEACH vanilla members: ocean, frozenOcean,
     * deepOcean, beach, coldBeach, stoneBeach, mushroomIslandShore. Used
     * only as the black-sand exclusion, so the ocean family itself is not
     * repeated; the beach members are.
     */
    OCEAN_BEACH("ocean_beach"),
    /**
     * WorldgenDeepOcean.java gates on the single vanilla deepOcean biome
     * name; the 1.21.1 temperature-qualified deep variants are the closest
     * successors (D097 mapping difference).
     */
    DEEP_OCEAN("deep_ocean"),
    /** CS.java BIOMES_RUBBER/TAIGA vanilla members: the six taiga biomes. */
    TAIGA("taiga"),
    /** CS.java BIOMES_MAPLE vanilla members: forest, forestHills. */
    MAPLE_FOREST("maple_forest"),
    /** CS.java BIOMES_BLUEMAHOE/CINNAMON/JUNGLE vanilla members. */
    JUNGLE("jungle"),
    /** CS.java BIOMES_PLAINS/HAZEL vanilla members: plains, Sunflower Plains. */
    PLAINS("plains"),
    /** CS.java BIOMES_COCONUT vanilla member: beach. */
    BEACH("beach"),
    /**
     * CS.java BIOMES_MOUNTAINS/BLUESPRUCE vanilla members: extremeHills,
     * extremeHillsEdge, extremeHillsPlus, stoneBeach.
     */
    MOUNTAINS("mountains"),
    /** CS.java BIOMES_FROZEN vanilla members (1.21.1 frozen family). */
    FROZEN("frozen"),
    /**
     * CS.java BIOMES_WOODS vanilla members: forest, forestHills,
     * roofedForest, birchForest, birchForestHills.
     */
    WOODS("woods"),
    /** CS.java BIOMES_SAVANNA vanilla members: savanna, savannaPlateau. */
    SAVANNA("savanna"),
    /** CS.java BIOMES_DESERT vanilla members: desert, desertHills. */
    DESERT("desert"),
    /** CS.java BIOMES_MESA vanilla members: mesa, mesaPlateau(_F). */
    MESA("mesa"),
    /**
     * CS.java BIOMES_RAINBOWOOD contains only the Thaumcraft "Enchanted
     * Forest" name - no vanilla member exists (the tag stays empty; the
     * 1/8192 fallback roll still applies, D097).
     */
    RAINBOWOOD("rainbowood");

    private final NamespacedId tagId;

    DecorBiomeGroup(String path) {
        this.tagId = NamespacedId.parse("gt6modern:decor_biomes/" + path);
    }

    /** The modern biome tag id ({@code gt6modern:decor_biomes/<group>}). */
    public NamespacedId tagId() {
        return tagId;
    }
}
