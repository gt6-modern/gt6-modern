// SPDX-License-Identifier: AGPL-3.0-or-later
package org.gt6modern.neoforge.worldgen;

import java.util.Random;
import net.minecraft.world.level.LevelAccessor;
import org.gt6modern.core.worldgen.NetherCrystalCatalog;
import org.gt6modern.core.worldgen.NetherCrystalGrowth;
import org.gt6modern.core.worldgen.StoneLayerNoise;

/** Legacy-order crystal placement, deliberately package-private so the real adapter is exercised by tests. */
public final class CrystalPlacementPlanner {
    private CrystalPlacementPlanner() { }

    /** Public integration entry while the placement protocol itself stays package-private. */
    public static boolean place(LevelAccessor level, int minX, int minZ, int minY,
        int logicalCeilingExclusive, long worldSeed, Random random) {
        return place(new CrystalPlacementAccessAdapter(level), minX, minZ, minY, logicalCeilingExclusive, worldSeed, random);
    }

    public static boolean place(CrystalPlacementAccess access, int minX, int minZ, int minY,
        int logicalCeilingExclusive, long worldSeed, Random random) {
        if (random.nextBoolean()) return false;
        int x = minX + random.nextInt(16);
        int z = minZ + random.nextInt(16);
        int contactY = Gt6NetherCrystalsFeature.WATERLINE;
        do { contactY++; }
        while (contactY < logicalCeilingExclusive && access.isAir(x, contactY, z));
        if (contactY >= logicalCeilingExclusive || !access.isRockContact(x, contactY, z)) return false;
        int seedY = contactY - 1;
        if (seedY - 10 < Gt6NetherCrystalsFeature.WATERLINE) return false;
        int variant = new StoneLayerNoise(worldSeed, -1).index(x / 2, 360, z / 2,
            NetherCrystalCatalog.MATERIAL_IDS.size());
        if (!access.canWrite(x, seedY, z) || !access.setCrystal(x, seedY, z, variant)) return false;
        NetherCrystalGrowth.grow(x, seedY, z, random::nextInt, new NetherCrystalGrowth.Access() {
            @Override public boolean isAir(int tx, int ty, int tz) {
                return ty >= minY && ty < logicalCeilingExclusive && access.isAir(tx, ty, tz);
            }
            @Override public int crystalNeighbors(int tx, int ty, int tz) {
                int count = 0;
                for (var direction : net.minecraft.core.Direction.values()) {
                    if (access.isCrystal(tx + direction.getStepX(), ty + direction.getStepY(), tz + direction.getStepZ())) count++;
                }
                return count;
            }
            @Override public void placeCrystal(int tx, int ty, int tz) {
                if (access.canWrite(tx, ty, tz)) access.setCrystal(tx, ty, tz, variant);
            }
        });
        return true;
    }
}
