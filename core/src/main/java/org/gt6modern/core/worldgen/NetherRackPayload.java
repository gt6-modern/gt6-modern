// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Locale;

/**
 * T127G-W-I3b (D102): reviewed payload identities carried by the Nether surface
 * rack (legacy WorldgenRacks, Loader_Worldgen.java L619, MTE block 32757).
 * Mirrors the 24-branch switch verbatim. Every payload is DECORATIVE CONTENT
 * of a surface rack (R6 boundary, D098): racks drop the corresponding GT
 * material form or reviewed vanilla item but register NO ore block and open NO ore
 * registration lane. A rack carrying an AncientDebris raw-ore/rock payload is
 * explicitly NOT a NetherBedrockOre / small-ore registration and therefore does
 * not violate D098's parity-by-absence ruling for ancientdebris.
 */
public enum NetherRackPayload {
    /** NetherQuartz gem (branches 0, 3, 8-11). */
    NETHER_QUARTZ_GEM,
    /** Glowstone gem (branches 1, 4). */
    GLOWSTONE_GEM,
    /** Ancient Debris raw ore (1/4 of debris branches). */
    ANCIENT_DEBRIS_RAW_ORE,
    /** Ancient Debris rock (3/4 of debris branches). */
    ANCIENT_DEBRIS_ROCK,
    /** Obsidian rock (branches 5, 12). */
    OBSIDIAN_ROCK,
    /** Gloomstone gem (branches 6, 7). */
    GLOOMSTONE_GEM,
    /** Basalt rock (branches 13-15). */
    BASALT_ROCK,
    /** Blackstone rock (branches 16-23). */
    BLACKSTONE_ROCK,
    /** Flint (gravel contact, branches 6-11, 16-23). */
    FLINT,
    /** Empty rack (legacy default branch: no indicator placed). */
    EMPTY;

    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static NetherRackPayload parse(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Nether rack payload must not be blank");
        }
        try {
            return valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Unknown nether rack payload: " + value, exception);
        }
    }
}
