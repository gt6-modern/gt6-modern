// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.List;
import org.gt6modern.core.registry.NamespacedId;

/**
 * T127G task 10 (D097): the legacy {@code WorldgenBlackSand} registration
 * ("river.magnetite", Loader_Worldgen.java L579).
 *
 * <p>Legacy semantics (WorldgenBlackSand.java L51-L90): a 1/64 chunk roll
 * (after the {@code checkForMajorWorldgen} yield - empty set in the modern
 * port, D097); biomes must contain BIOMES_RIVER and must not contain
 * BIOMES_OCEAN_BEACH or BIOMES_SWAMP; then the 48x48 {@code WorldgenPit
 * .SHAPE} footprint from {@code (minX-16, minZ-16)} replaces up to two
 * cells per column between {@code waterLevel-12} and {@code waterLevel+1}
 * ({@link DecorColumnReplacement}) with the GT sand variant
 * {@code meta = NoiseGenerator(minX/4, 360, minZ/4, 3)}.</p>
 *
 * <p>Block-name correction over the task brief: the legacy
 * {@code BlocksGT.Sands} family (BlockSands.java L34-L36) has exactly
 * three metas - 0 "Black Sand", 1 "Basaltic Black Sand", 2 "Granitic
 * Black Sand" - and the noise call uses option count 3, so the reachable
 * variants are 0-2, not sixteen (recorded in D097).</p>
 */
public final class OverworldBlackSand {
    /** 1/64 chunk probability (WorldgenBlackSand.java L52). */
    public static final int PROBABILITY = 64;
    /** seaLevel-12 (L59). */
    public static final int LOWER_OFFSET = 12;
    /** seaLevel+1 inclusive upper bound (L59). */
    public static final int UPPER_OFFSET = 1;
    /** The footprint origin offset from the chunk corner (L59). */
    public static final int SHAPE_ORIGIN_OFFSET = 16;
    /** The GT sand variants, noise meta order (BlockSands.java L34-L36). */
    public static final List<NamespacedId> SAND_VARIANTS = List.of(
        NamespacedId.parse("gt6modern:sand_magnetite"),
        NamespacedId.parse("gt6modern:sand_basaltic_mineral"),
        NamespacedId.parse("gt6modern:sand_granitic_mineral")
    );

    /** The registration name (audit lock). */
    public static final String REGISTRATION_NAME = "river.magnetite";

    private OverworldBlackSand() {
    }
}
