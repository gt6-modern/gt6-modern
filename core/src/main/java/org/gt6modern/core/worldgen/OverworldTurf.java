// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import org.gt6modern.core.registry.NamespacedId;

/**
 * T127G task 10 (D097): the legacy {@code WorldgenTurf} registration
 * ("swamp.turf", Loader_Worldgen.java L580).
 *
 * <p>Legacy semantics (WorldgenTurf.java L51-L75): a 1/32 chunk roll (with
 * the empty modern {@code checkForMajorWorldgen} yield, D097); biomes must
 * contain BIOMES_SWAMP; the same 48x48 {@code WorldgenPit.SHAPE} footprint
 * from {@code (minX-16, minZ-16)} replaces up to two plain-dirt cells per
 * column between {@code waterLevel-12} and {@code waterLevel+1} with the
 * peat block ({@code BlocksGT.Diggables} meta 2 "Turf", BlockDiggable.java
 * L38).</p>
 */
public final class OverworldTurf {
    /** 1/32 chunk probability (WorldgenTurf.java L52). */
    public static final int PROBABILITY = 32;
    /** seaLevel-12 (L53). */
    public static final int LOWER_OFFSET = 12;
    /** seaLevel+1 exclusive-lower bound edge (L53: {@code > tLowerBound}). */
    public static final int UPPER_OFFSET = 1;
    /** The footprint origin offset from the chunk corner (L53). */
    public static final int SHAPE_ORIGIN_OFFSET = 16;
    /** The peat block (legacy Diggables meta 2). */
    public static final NamespacedId PEAT_BLOCK =
        NamespacedId.parse("gt6modern:peat");

    /** The registration name (audit lock). */
    public static final String REGISTRATION_NAME = "swamp.turf";

    private OverworldTurf() {
    }
}
