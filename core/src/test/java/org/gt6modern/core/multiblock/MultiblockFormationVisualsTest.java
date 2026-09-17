// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class MultiblockFormationVisualsTest {

    private static MultiblockStructureDefinition cokeOven() {
        return StarterMultiblockStructures.cokeOven();
    }

    @Test
    void boundsCoverEveryRequiredCell() {
        MultiblockFormationVisuals.Bounds b =
                MultiblockFormationVisuals.boundsOf(cokeOven());
        for (MultiblockPartSpec spec : cokeOven().parts()) {
            assertTrue(spec.dx() >= b.minX() && spec.dx() <= b.maxX());
            assertTrue(spec.dy() >= b.minY() && spec.dy() <= b.maxY());
            assertTrue(spec.dz() >= b.minZ() && spec.dz() <= b.maxZ());
        }
        assertEquals(-1, b.minX());
        assertEquals(-1, b.minY());
        assertEquals(0, b.minZ());
        assertEquals(1, b.maxX());
        assertEquals(1, b.maxY());
        assertEquals(2, b.maxZ());
    }

    @Test
    void boundsRejectInvertedRanges() {
        try {
            new MultiblockFormationVisuals.Bounds(1, 0, 0, -1, 0, 0);
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("inverted bounds must be rejected");
    }

    @Test
    void outlineHasTwelveAxisAlignedEdges() {
        List<MultiblockFormationVisuals.Edge> edges =
                MultiblockFormationVisuals.outlineEdges(
                        MultiblockFormationVisuals.boundsOf(cokeOven()));
        assertEquals(12, edges.size());
        Set<MultiblockFormationVisuals.Edge> unique = new HashSet<>(edges);
        assertEquals(12, unique.size(), "edges must be unique");
        for (MultiblockFormationVisuals.Edge edge : edges) {
            int differing = (edge.a().dx() != edge.b().dx() ? 1 : 0)
                    + (edge.a().dy() != edge.b().dy() ? 1 : 0)
                    + (edge.a().dz() != edge.b().dz() ? 1 : 0);
            assertEquals(1, differing, "each edge differs on exactly one axis");
        }
    }

    @Test
    void feedbackCellsIncludePartsAndControllerButNotAir() {
        List<MultiblockFormationVisuals.Corner> cells =
                MultiblockFormationVisuals.feedbackCells(cokeOven());
        long parts = cokeOven().parts().stream()
                .filter(s -> s.kind() == MultiblockPartSpec.Kind.MACHINE_PART).count();
        long controllers = cokeOven().parts().stream()
                .filter(s -> s.kind() == MultiblockPartSpec.Kind.CONTROLLER).count();
        long air = cokeOven().parts().stream()
                .filter(s -> s.kind() == MultiblockPartSpec.Kind.AIR).count();
        assertTrue(air > 0, "coke oven fixture must contain an air cell");
        assertEquals(parts + controllers, cells.size());
        for (MultiblockFormationVisuals.Corner cell : cells) {
            MultiblockPartSpec spec = cokeOven().cellAt(cell.dx(), cell.dy(), cell.dz());
            assertTrue(spec.kind() == MultiblockPartSpec.Kind.MACHINE_PART
                    || spec.kind() == MultiblockPartSpec.Kind.CONTROLLER,
                    "air cells must not receive formation feedback");
        }
    }
}
