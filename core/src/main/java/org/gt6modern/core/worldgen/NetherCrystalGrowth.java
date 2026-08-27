// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.core.worldgen;

/** Pure, production-used legacy growth planner.  Each attempt consumes five draws. */
public final class NetherCrystalGrowth {
    private NetherCrystalGrowth() { }

    public static void grow(int seedX, int seedY, int seedZ, RandomDraws random, Access access) {
        for (int attempt = 0; attempt < NetherCrystalCatalog.GROWTH_ATTEMPTS; attempt++) {
            int x = seedX + random.nextInt(8) - random.nextInt(8);
            int y = seedY - random.nextInt(12);
            int z = seedZ + random.nextInt(8) - random.nextInt(8);
            if (access.isAir(x, y, z) && access.crystalNeighbors(x, y, z) == 1) {
                access.placeCrystal(x, y, z);
            }
        }
    }

    public interface RandomDraws { int nextInt(int bound); }
    public interface Access {
        boolean isAir(int x, int y, int z);
        int crystalNeighbors(int x, int y, int z);
        void placeCrystal(int x, int y, int z);
    }
}
