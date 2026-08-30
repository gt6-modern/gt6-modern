// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

/** Host-rock families with explicitly reviewed GT6 carrier behavior. */
public enum OreHostRock {
    STONE,
    DEEPSLATE,
    /** T127G-W-I1 (D099): exact vanilla netherrack, never a broad Nether tag. */
    NETHERRACK,
    /** T127G-W-END (D122; renumbers the void predeclared D103): exact
     * vanilla end stone, the legacy {@code BlocksGT.oreEndstone}/
     * {@code oreSmallEndstone} lane. */
    END_STONE
}
