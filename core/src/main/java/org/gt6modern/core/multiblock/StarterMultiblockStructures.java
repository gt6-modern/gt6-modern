// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

/**
 * First batch of concrete structure definitions, anchored on the pinned
 * legacy shapes. Definitions are data; per-structure behavior classes are
 * added by later E09 slices (processing, failure, output routing).
 */
public final class StarterMultiblockStructures {

    /** Catalog family id used by all part shells ported in H03 S9 (45 multiblock_part machines). */
    public static final String PART_FAMILY = "multiblock_part";

    /** Legacy MTE 18000: the Fire Bricks casing (Loader_MultiTileEntities L1138). */
    public static final int FIRE_BRICK_LEGACY_ID = 18000;

    /**
     * Legacy Coke Oven (MultiTileEntityCokeOven): 3x3x3 hollow of 26 fire
     * bricks around one interior air cell; the controller sits centered on
     * the back face and faces outwards. In definition space the interior air
     * cell is one cell forward of the controller.
     */
    public static MultiblockStructureDefinition cokeOven() {
        // Legacy checkStructure2 requires part MTE 18000 (fire bricks) for
        // every casing cell; any other multiblock_part machine must fail the
        // check, so the spec carries the concrete casing identity.
        return MultiblockStructureDefinition.hollowBox(
                "coke_oven",
                "gt6modern.structure.coke_oven",
                PART_FAMILY,
                FIRE_BRICK_LEGACY_ID,
                0, 0, 1,   // interior air cell, one step along facing
                1, 1, 0, 2 // x: -1..1, y: -1..1, z: 0..2 (27 cells)
        );
    }

    private StarterMultiblockStructures() {
    }
}
