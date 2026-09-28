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

    /** Legacy MTE 18103: "Bedrock Mining Drill Head" (MT.TungstenSteel, Loader_MultiTileEntities L1178). */
    public static final int BEDROCK_DRILL_HEAD_LEGACY_ID = 18103;
    /** Legacy MTE 18026: "Dense Titanium Wall" (MT.Ti, Loader_MultiTileEntities L1160). */
    public static final int DENSE_TITANIUM_WALL_LEGACY_ID = 18026;
    /** Legacy MTE 17999: "Bedrock Mining Drill Controller" (MT.Ti). */
    public static final int BEDROCK_DRILL_CONTROLLER_LEGACY_ID = 17999;
    /**
     * Legacy y-1 part design on the four wall edge midpoints (the {@code 3}
     * argument of {@code checkStructure2}'s L113 call).
     */
    public static final int DENSE_WALL_ENERGY_DESIGN = 3;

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

    /**
     * Legacy Bedrock Mining Drill ({@code MultiTileEntityBedrockDrill.checkStructure2}
     * L82-L119). Authority, cell by cell, in definition space (+Z along the
     * controller's horizontal facing, +Y up):
     * <ul>
     *   <li>{@code (i, -4, j)} for {@code i, j} in -1..1: nine MTE
     *       {@value #BEDROCK_DRILL_HEAD_LEGACY_ID} drill heads, design 0.</li>
     *   <li>{@code (i, -3, j)} and {@code (i, -2, j)}: nine MTE
     *       {@value #DENSE_TITANIUM_WALL_LEGACY_ID} walls each, design 0.</li>
     *   <li>{@code (i, -1, j)}: walls; the four edge midpoints — exactly one of
     *       {@code i}, {@code j} being 0 — carry part design
     *       {@value #DENSE_WALL_ENERGY_DESIGN}, the other five carry design 0.</li>
     *   <li>{@code (i, 0, j)}: the eight top-ring walls around the controller
     *       itself, design 0.</li>
     * </ul>
     *
     * <p>Legacy additionally pinned each cell's part capability bitmask
     * ({@code NOTHING} on the heads, {@code ONLY_FLUID_IN} on most walls,
     * {@code ONLY_ENERGY_IN} on the four edge midpoints). The modern spec has a
     * single design number, so only the numeric design is represented here; the
     * capability bitmask is carried by the registered part machine instead and
     * the difference is recorded in D156.</p>
     *
     * <p>The deposit layer {@code (i, -5, j)} is <b>not</b> part of this
     * definition: it is a world condition owned by {@link BedrockDrillDeposit}
     * (legacy {@code isInsideStructure} included it, the modern structure
     * volume does not).</p>
     */
    public static MultiblockStructureDefinition bedrockDrill() {
        var parts = new java.util.ArrayList<MultiblockPartSpec>();
        parts.add(MultiblockPartSpec.controller(0, 0, 0));
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                parts.add(MultiblockPartSpec.casing(i, -4, j, PART_FAMILY,
                    BEDROCK_DRILL_HEAD_LEGACY_ID, MultiblockPartSpec.MODE_DEFAULT));
                parts.add(MultiblockPartSpec.casing(i, -3, j, PART_FAMILY,
                    DENSE_TITANIUM_WALL_LEGACY_ID, MultiblockPartSpec.MODE_DEFAULT));
                parts.add(MultiblockPartSpec.casing(i, -2, j, PART_FAMILY,
                    DENSE_TITANIUM_WALL_LEGACY_ID, MultiblockPartSpec.MODE_DEFAULT));
                boolean edgeMidpoint = (i == 0) != (j == 0);
                parts.add(MultiblockPartSpec.casing(i, -1, j, PART_FAMILY,
                    DENSE_TITANIUM_WALL_LEGACY_ID,
                    edgeMidpoint ? DENSE_WALL_ENERGY_DESIGN : MultiblockPartSpec.MODE_DEFAULT));
                if (i != 0 || j != 0) {
                    parts.add(MultiblockPartSpec.casing(i, 0, j, PART_FAMILY,
                        DENSE_TITANIUM_WALL_LEGACY_ID, MultiblockPartSpec.MODE_DEFAULT));
                }
            }
        }
        return new MultiblockStructureDefinition(
            "bedrock_drill",
            "gt6modern.structure.bedrock_drill",
            0, 0, 0,
            parts
        );
    }

    private StarterMultiblockStructures() {
    }
}
