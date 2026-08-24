// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.List;

/**
 * T127G task 10 (D097): pure column planner for the legacy
 * WorldgenOcean/WorldgenRiver/WorldgenSwamp passes (each L48-L66 of the
 * respective files).
 *
 * <p>Legacy semantics (identical in all three passes): for every column,
 * scan {@code tY} from the sea level down to 1; the first
 * {@code isOpaqueCube()} block stops the scan; every water or flowing-water
 * block encountered before that is replaced with the pass's GT fluid block
 * (the first one through the world placement gate, the rest as direct
 * storage writes - the modern feature treats both the same, D097). Blocks
 * that are neither opaque nor water are skipped and the scan continues
 * (legacy {@code continue}).</p>
 */
public final class SurfaceWaterColumnPlanner {
    /** The classification of one cell of a column (world dependency removed). */
    public enum CellKind {
        OPAQUE, WATER, OTHER
    }

    /**
     * Plans the water cells of one column.
     *
     * @param cells the column classification indexed as
     *        {@code cells[i] = kind of (seaLevel - i)} for
     *        {@code i = 0 .. seaLevel - minY - 1} (top first, exactly the
     *        legacy scan order)
     * @return the indices {@code i} whose cells are water above the first
     *         opaque cell (empty when the column has no such water)
     */
    public static List<Integer> plan(CellKind[] cells) {
        List<Integer> water = new ArrayList<>();
        for (int i = 0; i < cells.length; i++) {
            CellKind kind = cells[i];
            if (kind == CellKind.OPAQUE) {
                break;
            }
            if (kind == CellKind.WATER) {
                water.add(i);
            }
        }
        return water;
    }

    private SurfaceWaterColumnPlanner() {
    }
}
