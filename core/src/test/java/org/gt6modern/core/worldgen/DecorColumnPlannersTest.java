// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * T127G task 10 (D097): the pure decor column planners locked to the
 * legacy scan loops (WorldgenOcean/River/Swamp.java L56-L66,
 * WorldgenBlackSand.java L66-L90, WorldgenTurf.java L59-L75).
 */
class DecorColumnPlannersTest {

    @Test
    void surfaceWaterColumnReplacesWaterAboveFirstOpaque() {
        var planner = SurfaceWaterColumnPlanner.class;
        // A sea column: water at the top three cells, a plant cell in
        // between, water below, then the floor.
        var cells = new SurfaceWaterColumnPlanner.Cell[] {
            SurfaceWaterColumnPlanner.Cell.replaceableWater(),
            SurfaceWaterColumnPlanner.Cell.replaceableWater(),
            SurfaceWaterColumnPlanner.Cell.other(),
            SurfaceWaterColumnPlanner.Cell.replaceableWater(),
            SurfaceWaterColumnPlanner.Cell.opaque(),
            SurfaceWaterColumnPlanner.Cell.replaceableWater()
        };
        assertEquals(List.of(0, 1, 3), SurfaceWaterColumnPlanner.plan(cells));
        // All-opaque column yields nothing.
        assertEquals(
            List.of(),
            SurfaceWaterColumnPlanner.plan(
                new SurfaceWaterColumnPlanner.Cell[] {
                    SurfaceWaterColumnPlanner.Cell.opaque()
                }
            )
        );
        // Non-water cells never become water.
        assertEquals(
            List.of(),
            SurfaceWaterColumnPlanner.plan(
                new SurfaceWaterColumnPlanner.Cell[] {
                    SurfaceWaterColumnPlanner.Cell.other()
                }
            )
        );
    }

    @Test
    void preservedWaterFamilyCellsKeepTheColumnContinuousWithoutBecomingWrites() {
        var cells = new SurfaceWaterColumnPlanner.Cell[] {
            SurfaceWaterColumnPlanner.Cell.replaceableWater(),
            SurfaceWaterColumnPlanner.Cell.preservedWater(),
            SurfaceWaterColumnPlanner.Cell.preservedWater(),
            SurfaceWaterColumnPlanner.Cell.replaceableWater(),
            SurfaceWaterColumnPlanner.Cell.opaque()
        };

        assertEquals(List.of(0, 3), SurfaceWaterColumnPlanner.plan(cells));
        assertEquals(
            SurfaceWaterColumnPlanner.CellKind.WATER,
            cells[1].kind(),
            "a preserved waterlogged host remains part of the water family"
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new SurfaceWaterColumnPlanner.Cell(
                SurfaceWaterColumnPlanner.CellKind.OTHER,
                true
            )
        );
    }

    @Test
    void blackSandColumnReplacesAtMostTwoTargets() {
        var target = DecorColumnReplacement.CellKind.TARGET;
        var already = DecorColumnReplacement.CellKind.ALREADY_GENERATED;
        var rock = DecorColumnReplacement.CellKind.ROCK;
        var air = DecorColumnReplacement.CellKind.NOT_OPAQUE;
        // dirt, dirt, dirt: only the top two are replaced.
        assertEquals(
            List.of(0, 1),
            DecorColumnReplacement.plan(
                new DecorColumnReplacement.CellKind[] {target, target, target}, false
            )
        );
        // Air above dirt passes through before, stops after.
        assertEquals(
            List.of(1),
            DecorColumnReplacement.plan(new DecorColumnReplacement.CellKind[] {air, target}, false)
        );
        assertEquals(
            List.of(0),
            DecorColumnReplacement.plan(new DecorColumnReplacement.CellKind[] {target, air}, false)
        );
        // Already-generated cells count toward the limit (L71-L72).
        assertEquals(
            List.of(1),
            DecorColumnReplacement.plan(
                new DecorColumnReplacement.CellKind[] {already, target, target}, false
            )
        );
        // Rock passes through while nothing was generated (L84-L88).
        assertEquals(
            List.of(1),
            DecorColumnReplacement.plan(new DecorColumnReplacement.CellKind[] {rock, target}, false)
        );
        // The wood/gourd guard skips the first target but keeps scanning
        // (L81-L83).
        assertEquals(
            List.of(1),
            DecorColumnReplacement.plan(
                new DecorColumnReplacement.CellKind[] {target, target}, true
            )
        );
        assertEquals(
            List.of(),
            DecorColumnReplacement.plan(
                new DecorColumnReplacement.CellKind[] {target, rock}, true
            )
        );
        // A non-rock opaque block ends the scan after a replacement.
        assertEquals(
            List.of(0),
            DecorColumnReplacement.plan(
                new DecorColumnReplacement.CellKind[] {
                    target, DecorColumnReplacement.CellKind.OTHER_OPAQUE, target
                },
                false
            )
        );
    }
}
