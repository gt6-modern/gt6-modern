// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.List;

/**
 * T127G task 10 (D097): pure column planner shared by the legacy
 * {@code WorldgenBlackSand} (L63-L90) and {@code WorldgenTurf} (L54-L75)
 * passes.
 *
 * <p>Both legacy passes walk the 48x48 {@code WorldgenPit.SHAPE} footprint
 * from {@code (minX-16, minZ-16)}, scanning each column from
 * {@code waterLevel+1} down to {@code waterLevel-12} and replacing at most
 * two blocks per column:</p>
 *
 * <ul>
 * <li>a cell that is already the target (GT sand with the column's noise
 *     meta / Diggables meta 2) counts toward the limit and continues;</li>
 * <li>a non-opaque cell continues the scan while nothing was generated and
 *     stops it otherwise;</li>
 * <li>a replaceable target cell (dirt meta&lt;2 / gravel / sand / clay /
 *     GT gravel-sand ores for black sand; dirt for turf) is skipped when
 *     nothing was generated yet and the cell above is wood or a gourd
 *     (don't take the dirt below trees/plants), otherwise replaced;</li>
 * <li>any other opaque cell stops the scan once something was generated
 *     and requires rock material to continue otherwise (legacy
 *     {@code continue} - the scan passes through rock looking for the
 *     first replaceable band).</li>
 * </ul>
 */
public final class DecorColumnReplacement {
    /** The classification of one cell of a column (world dependency removed). */
    public enum CellKind {
        /** The target of this pass (replaceable dirt-family block). */
        TARGET,
        /** Already the pass's own output block (GT sand with this meta / peat). */
        ALREADY_GENERATED,
        /** An opaque rock-family block (scan may pass through). */
        ROCK,
        /** Any other opaque block (stops the scan after a replacement). */
        OTHER_OPAQUE,
        /** Air / fluids / plants (skipped before, stops after). */
        NOT_OPAQUE
    }

    /**
     * Plans the replacement cells of one column.
     *
     * @param cells the column classification indexed as
     *        {@code cells[i] = kind of (waterLevel+1-i)} for
     *        {@code i = 0 .. 12} (top first, exactly the legacy scan order
     *        from {@code upperBound} down to {@code lowerBound})
     * @param aboveWoodOrGourd whether the cell above the column window
     *        ({@code waterLevel+2}) is wood or a gourd (the legacy
     *        {@code tLastBlock} seed)
     * @return the indices {@code i} whose cells get replaced (at most two,
     *         in scan order; empty when the column produces nothing)
     */
    public static List<Integer> plan(CellKind[] cells, boolean aboveWoodOrGourd) {
        List<Integer> replacements = new ArrayList<>();
        boolean lastWoodOrGourd = aboveWoodOrGourd;
        int generated = 0;
        for (int i = 0; i < cells.length && generated < 2; i++) {
            CellKind kind = cells[i];
            switch (kind) {
                case ALREADY_GENERATED -> {
                    generated++;
                    lastWoodOrGourd = false;
                }
                case NOT_OPAQUE -> {
                    if (generated > 0) {
                        return replacements;
                    }
                    lastWoodOrGourd = false;
                }
                case TARGET -> {
                    if (generated <= 0 && lastWoodOrGourd) {
                        // Legacy L82-L83/L67-L68: don't take away the dirt
                        // below trees, bushes and other plants.
                        lastWoodOrGourd = false;
                        continue;
                    }
                    replacements.add(i);
                    generated++;
                    lastWoodOrGourd = false;
                }
                case ROCK -> lastWoodOrGourd = false;
                case OTHER_OPAQUE -> {
                    if (generated > 0) {
                        return replacements;
                    }
                    lastWoodOrGourd = false;
                }
            }
        }
        return replacements;
    }

    private DecorColumnReplacement() {
    }
}
