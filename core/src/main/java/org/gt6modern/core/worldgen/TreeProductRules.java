// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.ArrayList;
import java.util.List;

/** Exact canopy probes of the three TreeHole subclasses, pinned source 3703e403. */
public final class TreeProductRules {
    public enum Type {
        RUBBER(32762, 60, 260, 10, "fluidrubbertreesap", OverworldTrees.Species.RUBBER),
        MAPLE(32761, 250, 560, 12, "maplesap", OverworldTrees.Species.MAPLE),
        RAINBOWOOD(32760, 250, 420, 12, "rainbowsap", OverworldTrees.Species.RAINBOWOOD);
        private final int legacyId, minimumLeaves, denominator, scanLimit;
        private final String fluidName;
        private final OverworldTrees.Species species;
        Type(int id, int minimum, int denominator, int scanLimit, String fluid, OverworldTrees.Species species) {
            this.legacyId = id; this.minimumLeaves = minimum; this.denominator = denominator;
            this.scanLimit = scanLimit; this.fluidName = fluid; this.species = species;
        }
        public int legacyId() { return legacyId; }
        public int minimumLeaves() { return minimumLeaves; }
        public int denominator() { return denominator; }
        public int scanLimit() { return scanLimit; }
        public String fluidName() { return fluidName; }
        public OverworldTrees.Species species() { return species; }
        public static Type forLegacyId(int id) {
            for (Type type : values()) if (type.legacyId == id) return type;
            throw new IllegalArgumentException("not a tree hole: " + id);
        }
    }
    public record Cell(int x, int y, int z) { }
    public static List<Cell> probes(Type type) {
        List<Cell> cells = new ArrayList<>();
        if (type == Type.RUBBER) {
            cells.add(new Cell(0, 0, 0)); cells.add(new Cell(0, 1, 0));
            ring(cells, 1, -1, 100, false);
            ring(cells, 2, -2, 2, false);
            ring(cells, 2, -3, 4, false);
            ring(cells, 2, -4, 4, false);
            ring(cells, 2, -5, 100, false);
        } else if (type == Type.MAPLE) {
            ring(cells, 1, 1, 100, true);
            ring(cells, 2, 0, 100, true);
            ring(cells, 2, -7, 4, false);
            ring(cells, 2, -1, 100, false);
            for (int y : new int[] {-2, -3, -6}) ring(cells, 3, y, 9, false);
            for (int y : new int[] {-4, -5}) ring(cells, 3, y, 100, false);
        } else {
            ring(cells, 2, 2, 100, true);
            ring(cells, 2, -4, 100, false);
            for (int y : new int[] {-1, -2, -3}) ring(cells, 3, y, 9, false);
            ring(cells, 3, 0, 9, true); ring(cells, 3, 1, 9, true);
        }
        return List.copyOf(cells);
    }
    private static void ring(List<Cell> cells, int radius, int y, int productLimit, boolean center) {
        for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
            if ((center || x != 0 || z != 0) && Math.abs(x * z) < productLimit) cells.add(new Cell(x, y, z));
        }
    }
    private TreeProductRules() { }
}
