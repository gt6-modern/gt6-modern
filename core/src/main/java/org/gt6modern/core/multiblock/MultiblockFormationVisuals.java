// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.multiblock;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure geometry/feedback math for multiblock formation visuals (H03 S10).
 *
 * <p>Legacy anchor: a formed {@code MultiTileEntityMultiBlockPart} shows the
 * structure state through per-part texture switching and the controller plays
 * a formation effect once {@code checkStructure} succeeds. The modern port
 * splits that feedback into (a) the shared {@code machine_state} blockstate
 * channel (D145) and (b) optional client-side outline rendering of the
 * structure bounds. This class owns the pure part: which cells receive the
 * formation feedback and which line segments make up the structure outline.
 * All coordinates stay in controller-relative definition space; the platform
 * layer rotates them into world space.</p>
 */
public final class MultiblockFormationVisuals {

    private MultiblockFormationVisuals() {
    }

    /** Inclusive axis-aligned bounds of a structure in definition space. */
    public record Bounds(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        public Bounds {
            if (minX > maxX || minY > maxY || minZ > maxZ) {
                throw new IllegalArgumentException("inverted bounds");
            }
        }
    }

    /** A definition-space corner point of the outline. */
    public record Corner(int dx, int dy, int dz) {
    }

    /** One outline line segment between two corners. */
    public record Edge(Corner a, Corner b) {
    }

    /** Inclusive bounds over every required cell of the structure. */
    public static Bounds boundsOf(MultiblockStructureDefinition definition) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (MultiblockPartSpec spec : definition.parts()) {
            minX = Math.min(minX, spec.dx());
            minY = Math.min(minY, spec.dy());
            minZ = Math.min(minZ, spec.dz());
            maxX = Math.max(maxX, spec.dx());
            maxY = Math.max(maxY, spec.dy());
            maxZ = Math.max(maxZ, spec.dz());
        }
        return new Bounds(minX, minY, minZ, maxX, maxY, maxZ);
    }

    /**
     * The 12 axis-aligned edges of the structure bounding box, in definition
     * space. Degenerate axes (1-cell thick boxes) still produce the full set;
     * duplicate/collapsed segments are the renderer's concern.
     */
    public static List<Edge> outlineEdges(Bounds b) {
        List<Corner> corners = new ArrayList<>(8);
        for (int x = 0; x < 2; x++) {
            for (int y = 0; y < 2; y++) {
                for (int z = 0; z < 2; z++) {
                    corners.add(new Corner(
                        x == 0 ? b.minX() : b.maxX(),
                        y == 0 ? b.minY() : b.maxY(),
                        z == 0 ? b.minZ() : b.maxZ()));
                }
            }
        }
        List<Edge> edges = new ArrayList<>(12);
        for (int i = 0; i < 8; i++) {
            for (int j = i + 1; j < 8; j++) {
                Corner a = corners.get(i);
                Corner c = corners.get(j);
                int differing = (a.dx() != c.dx() ? 1 : 0) + (a.dy() != c.dy() ? 1 : 0)
                    + (a.dz() != c.dz() ? 1 : 0);
                if (differing == 1) {
                    edges.add(new Edge(a, c));
                }
            }
        }
        return edges;
    }

    /**
     * Cells that receive the one-shot formation feedback (particle burst):
     * every MACHINE_PART cell plus the controller itself. AIR cells and the
     * legacy force-cleared interior cell get no feedback.
     */
    public static List<Corner> feedbackCells(MultiblockStructureDefinition definition) {
        List<Corner> cells = new ArrayList<>();
        for (MultiblockPartSpec spec : definition.parts()) {
            if (spec.kind() == MultiblockPartSpec.Kind.MACHINE_PART
                    || spec.kind() == MultiblockPartSpec.Kind.CONTROLLER) {
                cells.add(new Corner(spec.dx(), spec.dy(), spec.dz()));
            }
        }
        return cells;
    }
}
