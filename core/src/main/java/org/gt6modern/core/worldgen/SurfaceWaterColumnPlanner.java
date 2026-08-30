// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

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
 * (legacy {@code continue}). D127 extends the water-family classification
 * for modern water-bearing host blocks: they keep the scan continuous but
 * are never selected for replacement.</p>
 */
public final class SurfaceWaterColumnPlanner {
    /** The classification of one cell of a column (world dependency removed). */
    public enum CellKind {
        OPAQUE, WATER, OTHER
    }

    /**
     * One classified cell plus the mutation policy for that exact block.
     * Only water-family cells may be replaceable; this makes it impossible
     * for a preserved waterlogged host to be planned as a write by mistake.
     */
    public record Cell(CellKind kind, boolean replaceable) {
        private static final Cell OPAQUE = new Cell(CellKind.OPAQUE, false);
        private static final Cell REPLACEABLE_WATER = new Cell(CellKind.WATER, true);
        private static final Cell PRESERVED_WATER = new Cell(CellKind.WATER, false);
        private static final Cell OTHER = new Cell(CellKind.OTHER, false);

        public Cell {
            Objects.requireNonNull(kind, "kind");
            if (replaceable && kind != CellKind.WATER) {
                throw new IllegalArgumentException(
                    "Only water-family cells may be replaceable"
                );
            }
        }

        public static Cell opaque() {
            return OPAQUE;
        }

        public static Cell replaceableWater() {
            return REPLACEABLE_WATER;
        }

        public static Cell preservedWater() {
            return PRESERVED_WATER;
        }

        public static Cell other() {
            return OTHER;
        }
    }

    /**
     * Plans the water cells of one column.
     *
     * @param cells the column classification indexed as
     *        {@code cells[i] = kind of (seaLevel - i)} for
     *        {@code i = 0 .. seaLevel - minY - 1} (top first, exactly the
     *        legacy scan order)
     * @return the indices {@code i} whose cells are replaceable water above
     *         the first opaque cell (preserved water-family hosts are omitted)
     */
    public static List<Integer> plan(Cell[] cells) {
        List<Integer> water = new ArrayList<>();
        for (int i = 0; i < cells.length; i++) {
            Cell cell = Objects.requireNonNull(cells[i], "cell");
            if (cell.kind() == CellKind.OPAQUE) {
                break;
            }
            if (cell.kind() == CellKind.WATER && cell.replaceable()) {
                water.add(i);
            }
        }
        return water;
    }

    private SurfaceWaterColumnPlanner() {
    }
}
