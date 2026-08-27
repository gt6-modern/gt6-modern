// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

import java.util.Random;

/** Pure replay of {@code WorldgenFluidSpring}'s surface indicator loop (L82-L100). */
public final class FluidSpringGrassPlanner {
    public enum CellKind { LIQUID, FARMLAND, NON_OPAQUE, WOOD, LEAVES, PLANTABLE_GRASS, OTHER_OPAQUE }

    public interface Access {
        CellKind cell(int x, int y, int z);
        void placeIndicator(int x, int y, int z, int indicatorType);
    }

    public static void place(Access access, int minX, int minZ, int maxHeight,
                             int waterLevel, int indicatorType, Random random) {
        if (indicatorType < 1 || indicatorType > 3) return;
        int minHeight = Math.min(maxHeight - 2, waterLevel - 1);
        int maxHeightScan = Math.min(maxHeight - 1, minHeight * 2 + 16);
        for (int attempt = 0; attempt < 6; attempt++) {
            int x = minX + 4 + random.nextInt(8);
            int z = minZ + 4 + random.nextInt(8);
            for (int y = maxHeightScan; y > minHeight; y--) {
                CellKind contact = access.cell(x, y, z);
                if (contact == CellKind.LIQUID || contact == CellKind.FARMLAND) break;
                if (contact == CellKind.NON_OPAQUE || contact == CellKind.WOOD || contact == CellKind.LEAVES) continue;
                if (contact != CellKind.PLANTABLE_GRASS) break;
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    if (random.nextBoolean() && access.cell(x + dx, y, z + dz) == CellKind.PLANTABLE_GRASS) {
                        access.placeIndicator(x + dx, y, z + dz, indicatorType);
                    }
                }
                break;
            }
        }
    }

    private FluidSpringGrassPlanner() { }
}
